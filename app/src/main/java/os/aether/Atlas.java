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
  float zoom = 1;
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
    Roads.Node a = roads.nodes[roads.nodes.length / 2];
    double x = gps ? m.lat : target == null ? a.x : target.x,
        y = gps ? m.lon : target == null ? a.y : target.y;
    float k = d.dp(1) * zoom * (gps ? (m.speed > 55 ? .29f : .68f) : .085f);
    double sy = k * 111195, sx = sy * Math.cos(Math.toRadians(x));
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
      c.drawCircle(w / 2, h / 2, d.dp(10), p);
      p.setColor(0xff216bed);
      c.drawCircle(w / 2, h / 2, d.dp(7), p);
      if (!Double.isNaN(m.bearing) && m.speed >= 3) {
        c.save();
        c.rotate((float) m.bearing, w / 2, h / 2);
        c.drawLine(w / 2, h / 2, w / 2, h / 2 - d.dp(19), p);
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
