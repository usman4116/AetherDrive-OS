package os.aether;

import android.graphics.*;
import android.view.*;
import java.util.*;

class Atlas extends View {
  final Dash d;
  Roads roads;
  Roads.Node target, origin;
  List<Roads.Edge> path,alternate;

  void swapRoute(){
    if(!d.parked())return;
    if(alternate==null){d.say("No distinct alternative available for this route");return;}
    List<Roads.Edge> other=alternate;
    alternate=path;overview=true;browsing=false;
    d.guidance.reset();applyRoute(other);d.refresh();
  }
  String cue = "";
  double remaining;
  static long minutes(double meters, double kmh) {
    return meters>0 && kmh>=5 ? (long)Math.ceil(meters*.06/kmh) : 0;
  }
  float zoom=1;
  String region="Lahore";
  double cameraX,cameraY,unitsX,unitsY,viewX,viewY;
  boolean browsing,overview;
  String destination="";
  final ArrayList<Roads.Edge> visible=new ArrayList<>();
  volatile long request;
  void start(Roads.Node point,String label){
    center();request++;alternate=null;path=null;origin=null;target=point;destination=label;
    overview=true;d.guidance.reset();update();d.page(1);
  }
  void pin(float px,float py){
    if(roads==null || unitsX<=0 || !d.parked())return;
    double lat=cameraX-(py-getHeight()/2.)/unitsY;
    double lon=cameraY+(px-getWidth()/2.)/unitsX;
    Roads.Node point=roads.nearest(lat,lon);
    if(Motion.distance(lat,lon,point.x,point.y)>150){d.say("No mapped road nearby. Zoom in or choose another point.");return;}
    String label=String.format(Locale.US,"Pin %.5f, %.5f",point.x,point.y);
    d.select(label,new String[]{"Navigate to this point"},i->start(point,label));
  }
  void center(){overview=false;browsing=false;zoom=1;invalidate();}
  boolean previewing(){
    if(d.preview==null||d.m.fresh(d.time(),d.m.fix))return false;
    long age=d.time()-d.preview.getElapsedRealtimeNanos()/1000000;
    return age>=0&&age<120000;
  }
  long lastPreview=-1;
  boolean nearPreview;
  final Paint roadText=new Paint(3);

  float[] segments = new float[0];
  boolean inside = true;
  long seen = -2;
  Roads seenRoads;

  void invalidateFix() {
    if (roads != seenRoads || seen != d.m.fix) {
      seenRoads = roads;
      seen = d.m.fix;
      if (roads != null && seen >= 0) {
        Roads.Node a = roads.nearest(d.m.lat, d.m.lon);
        inside = Motion.distance(a.x, a.y, d.m.lat, d.m.lon) < 2000;
      }
      invalidate();
    }
  }

  final Paint p = new Paint(3);

  Atlas(Dash dash) {
    super(dash);
    d = dash;
    ScaleGestureDetector scale=new ScaleGestureDetector(dash,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
      public boolean onScale(ScaleGestureDetector gesture){
        overview=false;zoom=Math.max(.1f,Math.min(24,zoom*gesture.getScaleFactor()));
        invalidate();return true;
      }
    });
    GestureDetector pan=new GestureDetector(dash,new GestureDetector.SimpleOnGestureListener(){
      public boolean onDown(MotionEvent e){return true;}
      public void onLongPress(MotionEvent e){pin(e.getX(),e.getY());}
      public boolean onDoubleTap(MotionEvent e){overview=false;zoom=Math.min(24,zoom*1.8f);invalidate();return true;}
      public boolean onSingleTapConfirmed(MotionEvent e){performClick();return true;}
      public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
        if(scale.isInProgress()||unitsX<=0||!d.allowed())return false;
        overview=false;
        if(!browsing){viewX=cameraX;viewY=cameraY;browsing=true;}
        viewX=Math.max(-85,Math.min(85,viewX-dy/unitsY));viewY=Math.max(-180,Math.min(180,viewY+dx/unitsX));
        invalidate();return true;
      }
    });
    setOnTouchListener((v,e)->{scale.onTouchEvent(e);pan.onTouchEvent(e);return true;});
    setOnClickListener(
        v -> {
          if (d.parked()) d.search();
        });
  }

  void applyRoute(List<Roads.Edge> result) {
    path=result;
    remaining=0;
    if(result!=null)for(Roads.Edge edge:result)remaining+=edge.length;
    cue=Roads.guide(path);
    d.guidance.announce(path);
    invalidate();
  }

  void update() {
    Motion m = d.m;
    if (roads == null || target == null) {
      cue = "";overview=false;destination="";
      alternate=null;path = null;
      origin = null;
      return;
    }
    if (!m.fresh(d.time(), m.fix)) {
      cue = "Waiting for GPS";
      alternate=null;path = null;
      origin = null;
      return;
    }
    Roads.Node n = roads.nearest(m.lat, m.lon);
    if (Motion.distance(m.lat, m.lon, n.x, n.y) > 100) {
      cue = "Outside road coverage";
      alternate=null;path = null;
      origin = null;
      return;
    }
    if(!d.allowed())alternate=null;
    if (n == origin) return;
    alternate=null;
    // Advance along the known path without clearing or recomputing the polyline.
    if(path!=null){
      int count=0;
      for(Roads.Edge edge:path){
        count++;
        if(edge.b==n){
          origin=n;request++;
          applyRoute(new ArrayList<>(path.subList(count,path.size())));
          return;
        }
        if(count>=20)break;
      }
    }
    origin = n;
    Roads.Node end = target;
    Roads data = roads;
    boolean compare=d.allowed();
    long ticket=++request;
    cue = path==null?"Calculating…":"Recalculating…";
    d.worker.execute(
        () -> {
          if(request!=ticket)return;
          List<Roads.Edge> result = data.route(n, end);
          List<Roads.Edge> other=compare && ticket==request?data.alternative(n,end,result):null;
          d.h.post(
              () -> {
                if(ticket==request && origin==n && target==end && data==roads) {
                  alternate=d.allowed()?other:null;
                  applyRoute(result);
                  d.refresh();
                }
              });
        });
  }

  protected void onDraw(Canvas c) {
    int w = getWidth(), h = getHeight();
    Motion m = d.m;
    boolean gps = m.fresh(d.time(), m.fix);
    c.drawColor(d.panel);
    p.setColor(d.ink);
    p.setTextSize(d.dp(14));
    p.setTextAlign(Paint.Align.CENTER);
    if (roads == null) {
      c.drawText(d.readingMap ? "Opening offline streets…" : "Offline maps", w / 2, h * .42f, p);
      p.setColor(d.accent);
      c.drawText(
          d.readingMap ? "Local storage" : "Import a region when parked", w / 2, h * .62f, p);
      return;
    }
    boolean outside = gps && !inside;
    gps = gps && !outside;
    if(previewing() && lastPreview!=d.preview.getElapsedRealtimeNanos()){
      lastPreview=d.preview.getElapsedRealtimeNanos();
      Roads.Node n=roads.nearest(d.preview.getLatitude(),d.preview.getLongitude());
      nearPreview=Motion.distance(n.x,n.y,d.preview.getLatitude(),d.preview.getLongitude())<1000;
    }
    boolean approximate=previewing()&&nearPreview&&target==null;
    Roads.Node a=roads.nodes[roads.nodes.length/2];
    boolean lahore=region.equals("Lahore");
    double x=gps?m.lat:target!=null?target.x:approximate?d.preview.getLatitude():lahore?31.466:a.x;
    double y=gps?m.lon:target!=null?target.y:approximate?d.preview.getLongitude():lahore?74.288:a.y;
    if(browsing){x=viewX;y=viewY;}

    float k=d.getResources().getDisplayMetrics().density*zoom*(gps?(m.speed>55?.25f:.48f):target!=null?.32f:approximate?.09f:.055f);
    if(overview && gps && target!=null && w>0 && h>0){
      double north=Math.max(m.lat,target.x),south=Math.min(m.lat,target.x);
      double east=Math.max(m.lon,target.y),west=Math.min(m.lon,target.y);
      if(path!=null)for(Roads.Edge e:path){
        north=Math.max(north,e.a.x);south=Math.min(south,e.a.x);
        east=Math.max(east,e.a.y);west=Math.min(west,e.a.y);
      }
      if(alternate!=null)for(Roads.Edge e:alternate){
        north=Math.max(north,e.a.x);south=Math.min(south,e.a.x);
        east=Math.max(east,e.a.y);west=Math.min(west,e.a.y);
      }
      x=(north+south)/2;y=(east+west)/2;
      k=(float)Math.min(Math.max(1,w-d.dp(58))/Math.max(240,(east-west)*111195*Math.cos(Math.toRadians(x))),
          Math.max(1,h-d.dp(64))/Math.max(240,(north-south)*111195));
    }
    cameraX=x;cameraY=y;
    double sy=unitsY=k*111195,sx=unitsX=sy*Math.cos(Math.toRadians(x));
    float dotX=(float)(((gps?m.lon:approximate?d.preview.getLongitude():y)-y)*sx+w/2);
    float dotY=(float)((x-(gps?m.lat:approximate?d.preview.getLatitude():x))*sy+h/2);
    p.setStrokeCap(Paint.Cap.ROUND);
    List<Roads.Edge> streets=roads.visible(x,y,w/(2*sx),h/(2*sy),visible);
    int needed=Math.max(streets.size(),path==null?0:path.size())*4;
    if(alternate!=null)needed=Math.max(needed,alternate.size()*4);
    if(segments.length<needed)segments=new float[needed+1024];
    for (int i = 0; i < 3; i++) {
      int count = 0;
      if (i == 1 && path == null) break;
      if(i==1 && (!overview||alternate==null))continue;
      p.setStrokeWidth(i==0 ? Math.max(1,Math.min(d.dp(2),k*16)) : d.dp(5));
      p.setColor(i == 0 ? (d.light ? 0xffbbc9d5 : 0xff425063) : i==1?0xffa68bef:d.accent);
      for (Roads.Edge e : i == 0 ? streets : i==1 ? alternate : path) {
        if(i==0 && k<.06f && e.road.equals("Road"))continue;
        float x1 = (float) ((e.a.y - y) * sx + w / 2),
            y1 = (float) ((x - e.a.x) * sy + h / 2),
            x2 = (float) ((e.b.y - y) * sx + w / 2),
            y2 = (float) ((x - e.b.x) * sy + h / 2);
        if (Math.max(x1, x2) < 0
            || Math.min(x1, x2) > w
            || Math.max(y1, y2) < 0
            || Math.min(y1, y2) > h) continue;
        if (count + 4 <= segments.length) {
          segments[count++] = x1;
          segments[count++] = y1;
          segments[count++] = x2;
          segments[count++] = y2;
        }
      }
      if (count > 0) c.drawLines(segments, 0, count, p);
    }
    roadText.setTextSize(d.dp(11));
    roadText.setTextAlign(Paint.Align.CENTER);
    float[] coords=new float[20];
    int labels=0;
    for(Map.Entry<String,Roads.Node> entry:roads.index.entrySet()){
      Roads.Node n=entry.getValue();
      float tx=(float)((n.y-y)*sx+w/2),ty=(float)((x-n.x)*sy+h/2);
      if(tx<d.dp(44)||tx>w-d.dp(44)||ty<d.dp(22)||ty>h-d.dp(28))continue;
      boolean space=true;
      for(int i=0;i<labels;i++) if(Math.abs(coords[i*2]-tx)<d.dp(120)&&Math.abs(coords[i*2+1]-ty)<d.dp(31))space=false;
      if(!space||entry.getKey().length()>24)continue;
      coords[labels*2]=tx;coords[labels*2+1]=ty;
      roadText.setStyle(Paint.Style.STROKE);roadText.setStrokeWidth(d.dp(3));roadText.setColor(d.panel);
      c.drawText(entry.getKey(),tx,ty,roadText);
      roadText.setStyle(Paint.Style.FILL);roadText.setColor(d.ink);
      c.drawText(entry.getKey(),tx,ty,roadText);
      if(++labels==10)break;
    }
    if(approximate){
      p.setColor(0x406ca7ff);
      c.drawCircle(dotX,dotY,Math.min(w/3f,Math.max(d.dp(15),d.preview.getAccuracy()*k)),p);
      p.setColor(0xff87aaff);c.drawCircle(dotX,dotY,d.dp(5),p);
    }
    if (outside) {
      p.setColor(d.panel);
      c.drawRect(0, 0, w, d.dp(30), p);
      p.setColor(d.ink);
      c.drawText("GPS outside region · overview", w / 2, d.dp(20), p);
    }
    if (target != null) {
      p.setColor(Color.WHITE);
      c.drawCircle((float)((target.y-y)*sx+w/2),(float)((x-target.x)*sy+h/2),d.dp(10),p);
      p.setColor(0xffff794d);
      c.drawCircle(
          (float) ((target.y - y) * sx + w / 2), (float) ((x - target.x) * sy + h / 2), d.dp(8), p);
    }
    if (gps) {
      p.setColor(Color.WHITE);
      c.drawCircle(dotX, dotY, d.dp(10), p);
      p.setColor(0xff216bed);
      c.drawCircle(dotX, dotY, d.dp(7), p);
      if (!Double.isNaN(m.bearing) && m.speed >= 3) {
        c.save();
        c.rotate((float) m.bearing, dotX, dotY);
        c.drawLine(dotX, dotY, dotX, dotY - d.dp(19), p);
        c.restore();
      }
    }
    p.setTextAlign(Paint.Align.LEFT);
    p.setColor(d.panel);
    c.drawRect(0, h - d.dp(21), w, h, p);
    p.setColor(d.ink);
    p.setTextSize(d.dp(11));
    c.drawText("© OpenStreetMap contributors · ODbL   /   N ↑", 8, h - 6, p);
  }
}
