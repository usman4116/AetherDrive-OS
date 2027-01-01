package os.aether;

import android.graphics.*;
import android.widget.TextView;
import java.util.Locale;

/** Speed comes exclusively from Motion. The unfilled instrument represents an unknown speed. */
final class Dial extends TextView {
  final Dash d;
  final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
  final RectF rect=new RectF();
  Dial(Dash owner) {
    super(owner); d=owner;
    setOnClickListener(v->{if(d.parked())d.themes();});
    setContentDescription("Speed and themes");
  }
  protected void onDraw(Canvas c) {
    float w=getWidth(),h=getHeight(),u=Math.min(w,h*1.45f);
    if(u<=0)return;
    int t=d.appliedTheme;
    boolean bar=t==2||t==4||t==7, classic=t==3||t==5;
    float cx=w*.5f,cy=h*.55f,r=u*.40f;
    float ratio=Math.max(0,Math.min(1,(float)d.m.speed/180));
    pen.setStrokeCap(Paint.Cap.ROUND);
    pen.setStyle(Paint.Style.STROKE);
    if(bar){
      float start=w*.1f,step=w*.8f/28f;
      pen.setStrokeWidth(Math.max(1,step*.55f));
      for(int i=0;i<28;i++){
        pen.setColor(i<ratio*28?(i>22?0xffff663d:d.accent):d.accent);
        pen.setAlpha(i<ratio*28?255:54);
        float x=start+i*step,y=h*.26f;
        c.drawLine(x,y,x+(t==2?step*.54f:0),y-h*(t==2?.05f+.005f*i:t==4&&i%2==0?.15f:.09f),pen);
      }
      if(t==4){
        pen.setStrokeWidth(1);pen.setAlpha(90);
        for(int i=0;i<6;i++)c.drawLine(start,h*(.76f+i*.03f),w-start,h*(.76f+i*.03f),pen);
      }
    }else{
      rect.set(cx-r,cy-r,cx+r,cy+r);
      pen.setColor(d.accent);pen.setAlpha(55);pen.setStrokeWidth(t==6?u*.012f:u*.039f);
      c.drawArc(rect,153,234,false,pen);
      pen.setColor(d.accent);
      if(ratio>0)c.drawArc(rect,153,234*ratio,false,pen);
      if(classic||t==1)for(int i=0;i<=36;i++){
        double a=Math.toRadians(153+6.5*i);
        float x=(float)Math.cos(a),y=(float)Math.sin(a),length=(i%6==0?.19f:.08f)*r;
        pen.setStrokeWidth(i%6==0?u*.013f:u*.006f);
        pen.setColor(t==5&&i>29?0xffef743a:d.ink);pen.setAlpha(i%6==0?220:90);
        c.drawLine(cx+x*r*.90f,cy+y*r*.90f,cx+x*(r*.90f-length),cy+y*(r*.90f-length),pen);
      }
      if(classic && d.m.speed>=0){
        c.save();c.rotate(153+234*ratio,cx,cy);pen.setStrokeWidth(u*.019f);pen.setColor(0xffff764c);
        c.drawLine(cx+r*.66f,cy,cx+r*1.05f,cy,pen);c.restore();
      }
    }
    pen.setStyle(Paint.Style.FILL);pen.setColor(d.ink);pen.setTextAlign(Paint.Align.CENTER);
    pen.setTypeface(Typeface.create(classic?"serif":t==4?"monospace":t==2?"sans-serif-condensed":"sans-serif-medium", t==2?Typeface.BOLD_ITALIC:Typeface.NORMAL));
    pen.setTextSize(u*(bar?.35f:getText().length()>2?.245f:.31f));
    c.drawText(getText().toString(),cx,cy+u*.10f,pen);
    pen.setColor(d.accent);pen.setTextSize(Math.max(9,u*.083f));
    pen.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
    c.drawText(d.p.getBoolean("mph",false)?"MPH":"KM/H",cx,cy+u*.218f,pen);
  }
}
