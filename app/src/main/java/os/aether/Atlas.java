package os.aether;

import android.graphics.*;
import android.view.*;
import java.util.*;

class Atlas extends View {
  final Dash d;
  Roads roads;
  Roads.Node target, origin;
  List<Roads.Edge> path;
  String cue = "";
  double remaining;
  static long minutes(double meters, double kmh) {
    return meters>0 && kmh>=5 ? (long)Math.ceil(meters*.06/kmh) : 0;
  }
  float zoom=1;
  String region="Lahore";
  double cameraX,cameraY,unitsX,unitsY,viewX,viewY;
  boolean browsing;
  void center(){browsing=false;zoom=1;invalidate();}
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
        zoom=Math.max(.1f,Math.min(24,zoom*gesture.getScaleFactor()));
        invalidate();return true;
      }
    });
    GestureDetector pan=new GestureDetector(dash,new GestureDetector.SimpleOnGestureListener(){
      public boolean onDown(MotionEvent e){return true;}
      public boolean onDoubleTap(MotionEvent e){zoom=Math.min(24,zoom*1.8f);invalidate();return true;}
      public boolean onSingleTapConfirmed(MotionEvent e){performClick();return true;}
      public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
        if(scale.isInProgress()||unitsX<=0||!d.allowed())return false;
        if(!browsing){viewX=cameraX;viewY=cameraY;browsing=true;}
        viewX-=dy/unitsY;viewY+=dx/unitsX;
        invalidate();return true;
      }
    });
    setOnTouchListener((v,e)->{scale.onTouchEvent(e);pan.onTouchEvent(e);return true;});
    setOnClickListener(
        v -> {
          if (d.parked()) d.search();
        });
  }

  void update() {
    Motion m = d.m;
    if (roads == null || target == null) {
      cue = "";
      path = null;
      origin = null;
      return;
    }
    if (!m.fresh(d.time(), m.fix)) {
      cue = "Waiting for GPS";
      path = null;
      origin = null;
      return;
    }
    Roads.Node n = roads.nearest(m.lat, m.lon);
    if (Motion.distance(m.lat, m.lon, n.x, n.y) > 100) {
      cue = "Outside road coverage";
      path = null;
      origin = null;
      return;
    }
    if (n == origin) return;
    origin = n;
    Roads.Node end = target;
    Roads data = roads;
    path = null;
    cue = "Calculating…";
    d.worker.execute(
        () -> {
          List<Roads.Edge> result = data.route(n, end);
          d.h.post(
              () -> {
                if (origin == n && target == end && data == roads) {
                  path = result;
                  remaining=0;
                  if (result!=null) for (Roads.Edge edge:result) remaining+=edge.length;
                  cue = Roads.guide(path);
                  d.guidance.announce(path);
                  invalidate();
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
    cameraX=x;cameraY=y;
    float k=d.getResources().getDisplayMetrics().density*zoom*(gps?(m.speed>55?.25f:.48f):target!=null?.32f:approximate?.09f:.055f);
    double sy=unitsY=k*111195,sx=unitsX=sy*Math.cos(Math.toRadians(x));
    float dotX=(float)(((gps?m.lon:approximate?d.preview.getLongitude():y)-y)*sx+w/2);
    float dotY=(float)((x-(gps?m.lat:approximate?d.preview.getLatitude():x))*sy+h/2);
    p.setStrokeCap(Paint.Cap.ROUND);
    if (segments.length < roads.lines.size() * 4) segments = new float[roads.lines.size() * 4];
    for (int i = 0; i < 2; i++) {
      int count = 0;
      if (i == 1 && path == null) break;
      p.setStrokeWidth(d.dp(i == 0 ? 2 : 5));
      p.setColor(i == 0 ? (d.light ? 0xffbbc9d5 : 0xff425063) : d.accent);
      for (Roads.Edge e : i == 0 ? roads.lines : path) {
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
