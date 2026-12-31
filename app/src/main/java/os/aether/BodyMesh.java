package os.aether;

import android.util.JsonReader;
import java.io.StringReader;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
import javax.microedition.khronos.opengles.GL10;

/** Static GLB 2.0 body shells. X forward, Y up, positions and optional triangle indices. */
final class BodyMesh {
  static final int LIMIT = 2 * 1024 * 1024;
  final FloatBuffer positions;
  final ByteBuffer shades;
  int color;
  final float[] brightness;

  static void check(boolean ok) {
    if (!ok) throw new IllegalArgumentException("Unsupported GLB body");
  }

  static ByteBuffer data(JSONObject doc, ByteBuffer bin, int index, String type) throws Exception {
    JSONObject a=doc.getJSONArray("accessors").getJSONObject(index);
    check(type.equals(a.getString("type")) && !a.has("sparse") && !a.optBoolean("normalized"));
    int kind=a.getInt("componentType"), count=a.getInt("count");
    boolean vertex=type.equals("VEC3");
    check(vertex ? kind==5126 : kind==5123 || kind==5125);
    int width=vertex ? 12 : kind==5123 ? 2 : 4;
    check(count>=3 && count<=90000);
    JSONObject v=doc.getJSONArray("bufferViews").getJSONObject(a.getInt("bufferView"));
    int first=v.optInt("byteOffset",0), offset=a.optInt("byteOffset",0), size=v.getInt("byteLength");
    check(v.getInt("buffer")==0 && v.optInt("byteStride",width)==width && first>=0 && offset>=0
        && (long)offset+count*width<=size && (long)first+size<=bin.limit());
    ByteBuffer view=bin.duplicate();
    view.position(first+offset).limit(first+offset+count*width);
    return view.slice().order(ByteOrder.LITTLE_ENDIAN);
  }

  BodyMesh(byte[] bytes) throws Exception {
    check(bytes.length>=32 && bytes.length<=LIMIT);
    ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    check(b.getInt()==0x46546c67 && b.getInt()==2 && b.getInt()==bytes.length);
    int n=b.getInt();
    check(n>0 && n<=65536 && n%4==0 && b.getInt()==0x4e4f534a && n<=b.remaining()-8);
    String json=new String(bytes,20,n,StandardCharsets.UTF_8);
    // Check nesting before handing the bounded document to the recursive JSON decoder.
    try (JsonReader reader=new JsonReader(new StringReader(json))) {
      int depth=0;
      for(boolean done=false;!done;) {
        switch(reader.peek()) {
          case BEGIN_ARRAY: check(++depth<=24); reader.beginArray(); break;
          case BEGIN_OBJECT: check(++depth<=24); reader.beginObject(); break;
          case END_ARRAY: reader.endArray();depth--;break;
          case END_OBJECT: reader.endObject();depth--;break;
          case NAME: reader.nextName();break;
          case END_DOCUMENT: check(depth==0);done=true;break;
          default: reader.skipValue();
        }
      }
    }
    JSONObject doc=new JSONObject(json);
    check("2.0".equals(doc.getJSONObject("asset").getString("version"))
        && !doc.has("extensionsRequired") && !doc.has("skins") && !doc.has("animations")
        && !doc.has("images") && doc.getJSONArray("buffers").length()==1
        && doc.getJSONArray("meshes").length()==1 && doc.getJSONArray("nodes").length()==1);
    JSONObject node=doc.getJSONArray("nodes").getJSONObject(0);
    check(node.getInt("mesh")==0 && !node.has("matrix") && !node.has("rotation")
        && !node.has("scale") && !node.has("translation") && !node.has("children"));
    JSONObject buffer=doc.getJSONArray("buffers").getJSONObject(0);
    b.position(20+n);
    int length=b.getInt(), actual=buffer.getInt("byteLength");
    check(!buffer.has("uri") && b.getInt()==0x004e4942 && length==b.remaining()
        && actual>0 && length>=actual && length-actual<=3);
    ByteBuffer bin=b.slice();
    bin.limit(actual);
    JSONArray parts=doc.getJSONArray("meshes").getJSONObject(0).getJSONArray("primitives");
    JSONObject part=parts.getJSONObject(0);
    check(parts.length()==1 && part.optInt("mode",4)==4 && !part.has("targets"));
    FloatBuffer source=data(doc,bin,part.getJSONObject("attributes").getInt("POSITION"),"VEC3").asFloatBuffer();
    ByteBuffer idx=null;
    boolean small=false;
    if(part.has("indices")){
      int k=part.getInt("indices");
      idx=data(doc,bin,k,"SCALAR");
      small=doc.getJSONArray("accessors").getJSONObject(k).getInt("componentType")==5123;
    }
    int count=idx==null ? source.limit()/3 : idx.remaining()/(small?2:4);
    check(count%3==0 && count<=90000);
    float[] tri=new float[count*3], min={Float.MAX_VALUE,Float.MAX_VALUE,Float.MAX_VALUE},
        max={-Float.MAX_VALUE,-Float.MAX_VALUE,-Float.MAX_VALUE};
    for(int i=0;i<count;i++){
      int k=idx==null ? i : small ? idx.getShort()&65535 : idx.getInt();
      check(k>=0 && k<source.limit()/3);
      for(int j=0;j<3;j++){
        float v=source.get(3*k+j);
        check(Math.abs(v)<100000);
        tri[3*i+j]=v;
        min[j]=Math.min(min[j],v);
        max[j]=Math.max(max[j],v);
      }
    }
    float span=max[0]-min[0];
    check(span>.001 && max[1]>min[1] && max[2]>min[2] && max[1]-min[1]<=span && max[2]-min[2]<=span);
    for(int i=0;i<tri.length;i++) {
      int j=i%3;
      tri[i]=(tri[i]-(j==1?min[j]:(min[j]+max[j])/2))*3.8f/span;
    }
    brightness=new float[count/3];
    for(int i=0;i<tri.length;i+=9){
      float x=tri[i+3]-tri[i],y=tri[i+4]-tri[i+1],z=tri[i+5]-tri[i+2];
      float u=tri[i+6]-tri[i],v=tri[i+7]-tri[i+1],w=tri[i+8]-tri[i+2];
      float nx=y*w-z*v,ny=z*u-x*w,nz=x*v-y*u;
      double norm=Math.sqrt(nx*nx+ny*ny+nz*nz);
      brightness[i/9]=(float)(.38+.62*Math.abs(.3*nx+.8*ny+.5*nz)/Math.max(.000001,norm));
    }
    positions=ByteBuffer.allocateDirect(tri.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    positions.put(tri).rewind();
    shades=ByteBuffer.allocateDirect(count*4);
  }

  void draw(GL10 gl,int paint) {
    if (color!=paint) {
      color=paint;
      shades.clear();
      for(float f:brightness) for(int j=0;j<3;j++) {
        for(int shift=16;shift>=0;shift-=8) shades.put((byte)(((paint>>shift)&255)*f));
        shades.put((byte)255);
      }
      shades.rewind();
    }
    gl.glEnableClientState(GL10.GL_COLOR_ARRAY);
    gl.glColorPointer(4,GL10.GL_UNSIGNED_BYTE,0,shades);
    gl.glVertexPointer(3,GL10.GL_FLOAT,0,positions);
    gl.glDrawArrays(GL10.GL_TRIANGLES,0,positions.limit()/3);
    gl.glDisableClientState(GL10.GL_COLOR_ARRAY);
  }
}
