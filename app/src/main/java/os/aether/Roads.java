package os.aether;

import java.io.*;
import java.security.MessageDigest;
import java.util.*;

final class Roads {
  static class Node {
    double x, y;
    List<Edge> out = new ArrayList<>();
    int id;

    Node(int i, double a, double b) {
      id = i;
      x = a;
      y = b;
    }

    double dist(Node n) {
      return Motion.distance(x, y, n.x, n.y);
    }
  }

  static class Edge {
    Node a, b;
    String road;
    double length;

    Edge(Node u, Node v, String r) {
      this(u, v, r, u.dist(v));
    }

    Edge(Node u, Node v, String r, double meters) {
      a = u;
      b = v;
      road = r;
      length = meters;
      u.out.add(this);
    }

    double angle() {
      return Math.toDegrees(Math.atan2((b.y - a.y) * Math.cos(Math.toRadians(a.x)), b.x - a.x));
    }
  }

  final Node[] nodes;
  final List<Edge> lines = new ArrayList<>();
  final TreeMap<String, Node> index = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

  static byte[] bytes(InputStream stream, int cap) throws IOException {
    try (InputStream in = stream;
        ByteArrayOutputStream buf = new ByteArrayOutputStream()) {
      byte[] part = new byte[8192];
      int n;
      while ((n = in.read(part)) != -1) {
        if (buf.size() + n > cap) throw new IOException();
        buf.write(part, 0, n);
      }
      return buf.toByteArray();
    }
  }

  static byte[] checked(byte[] data) throws Exception {
    if (data.length < 66 || data[64] != 10) throw new IOException();
    byte[] body = Arrays.copyOfRange(data, 65, data.length);
    StringBuilder hash = new StringBuilder();
    for (byte b : MessageDigest.getInstance("SHA-256").digest(body))
      hash.append(String.format(Locale.ROOT, "%02x", b & 255));
    if (!hash.toString().equals(new String(data, 0, 64, "US-ASCII"))) throw new IOException();
    return body;
  }

  // Only for the APK asset produced by scripts/package-map.py. Never use on external files.
  Roads(InputStream asset) throws Exception {
    try (DataInputStream in = new DataInputStream(new BufferedInputStream(asset, 65536))) {
      int n = in.readInt(), count = in.readInt(), strings = in.readInt();
      if (n < 2 || n > 250000 || count < 1 || count > 320000 || strings < 1 || strings > count)
        throw new IOException();
      nodes = new Node[n];
      for (int i = 0; i < n; i++) nodes[i] = new Node(i, in.readDouble(), in.readDouble());
      String[] labels = new String[strings];
      boolean[] used = new boolean[strings];
      for (int i = 0; i < strings; i++) {
        int size = in.readUnsignedShort();
        if (size > 512) throw new IOException();
        byte[] label = new byte[size];
        in.readFully(label);
        labels[i] = new String(label, "UTF-8");
      }
      for (int i = 0; i < count; i++) {
        Node a = nodes[in.readInt()], b = nodes[in.readInt()];
        boolean both = in.readBoolean();
        int key = in.readUnsignedShort();
        String road = labels[key];
        double meters = in.readFloat();
        if (!(meters >= 0 && meters <= 5000)) throw new IOException();
        lines.add(new Edge(a, b, road, meters));
        if (both) new Edge(b, a, road, meters);
        if (!used[key] && !road.equals("Road")) {
          index.putIfAbsent(road, b);
          used[key] = true;
        }
      }
      if (in.read() != -1) throw new IOException();
      for(Edge e:lines) {
        tiles.computeIfAbsent(tile(e.a.x,e.a.y),k->new ArrayList<>()).add(e);
        marginX=Math.max(marginX, Math.abs(e.a.x-e.b.x));
        marginY=Math.max(marginY, Math.abs(e.a.y-e.b.y));
      }
      for(Node v:nodes) points.computeIfAbsent(tile(v.x,v.y),k->new ArrayList<>()).add(v);
    }
  }

  Roads(byte[] data) throws Exception {this(data,false);}
  Roads(byte[] data,boolean bundled) throws Exception {
    BufferedReader in =
        new BufferedReader(new InputStreamReader(new ByteArrayInputStream(checked(data)), "UTF-8"));
    int n = Integer.parseInt(in.readLine());
    if (n < 2 || n > (bundled?250000:60000)) throw new IOException();
    nodes = new Node[n];
    for (int i = 0; i < n; i++) {
      String[] p = in.readLine().split(" ", 2);
      double a = Double.parseDouble(p[0]), b = Double.parseDouble(p[1]);
      if (!(Math.abs(a) <= 85 && Math.abs(b) <= 180)) throw new IOException();
      nodes[i] = new Node(i, a, b);
    }
    String line;
    while ((line = in.readLine()) != null) {
      if (line.length() > 200 || lines.size() >= (bundled?320000:55000)) throw new IOException();
      String[] p = line.split(" ", 4);
      Node a = nodes[Integer.parseInt(p[0])], b = nodes[Integer.parseInt(p[1])];
      if (a == b || a.dist(b) > 5000 || !(p[2].equals("0") || p[2].equals("1")) || p[3].isEmpty())
        throw new IOException();
      lines.add(new Edge(a, b, p[3]));
      if (p[2].equals("1")) new Edge(b, a, p[3]);
      if (!p[3].equals("Road")) index.putIfAbsent(p[3], b);
    }
    if (lines.isEmpty()) throw new IOException();
  }

  // A short grid lookup avoids scanning the entire city on every GPS tick and draw.
  final Map<Integer,List<Edge>> tiles = new HashMap<>();
  final Map<Integer,List<Node>> points = new HashMap<>();
  double marginX,marginY;
  static int cell(double x){return (int)Math.floor(x*160);}
  static int tile(double x,double y){return cell(x)*65536+cell(y);}
  List<Edge> visible(double x,double y,double dx,double dy,List<Edge> scratch){
    if(tiles.isEmpty() || dx>.14 || dy>.18)return lines;
    scratch.clear();
    for(int a=cell(x-dx-marginX);a<=cell(x+dx+marginX);a++)
      for(int b=cell(y-dy-marginY);b<=cell(y+dy+marginY);b++){
        List<Edge> group=tiles.get(a*65536+b);
        if(group!=null)scratch.addAll(group);
      }
    return scratch;
  }
  void loadPlaces(InputStream input) throws IOException {
    try(BufferedReader in=new BufferedReader(new InputStreamReader(input,"UTF-8"))){
      String line;
      while((line=in.readLine())!=null){
        int i=line.indexOf(' ');
        index.putIfAbsent(line.substring(i+1),nodes[Integer.parseInt(line.substring(0,i))]);
      }
    }
  }
  Node nearest(double x, double y) {
    if(!points.isEmpty()){
      Node best=null;
      double limit=.005*.005,k=Math.cos(Math.toRadians(x));
      for(int a=cell(x)-1;a<=cell(x)+1;a++)
        for(int b=cell(y)-1;b<=cell(y)+1;b++){
          List<Node> group=points.get(a*65536+b);
          if(group==null)continue;
          for(Node n:group){
            double dx=n.x-x,dy=(n.y-y)*k,score=dx*dx+dy*dy;
            if(score<limit){best=n;limit=score;}
          }
        }
      if(best!=null)return best;
    }
    Node best = null;
    double d = Double.MAX_VALUE, k = Math.cos(Math.toRadians(x));
    for (Node a : nodes) {
      double dx = x - a.x, dy = (y - a.y) * k, r = dx * dx + dy * dy;
      if (r < d) {
        d = r;
        best = a;
      }
    }
    return best;
  }

  static class Step implements Comparable<Step> {
    Node node;
    double cost, priority;

    Step(Node n, double c, Node end) {
      priority=c+n.dist(end);
      node = n;
      cost = c;
    }

    public int compareTo(Step s) {
      return Double.compare(priority, s.priority);
    }
  }

  List<Edge> route(Node start, Node finish) {
    return route(start,finish,Collections.emptySet());
  }

  List<Edge> alternative(Node start,Node finish,List<Edge> primary){
    if(primary==null || primary.isEmpty())return null;
    // Penalize overlapping directed edges without changing measured lengths.
    Set<Edge> used=new HashSet<>(primary);
    List<Edge> other=route(start,finish,used);
    if(other==null || other.equals(primary))return null;
    double distance=0, extra=0, original=0;
    for(Edge e:primary)original+=e.length;
    for(Edge e:other){distance+=e.length;if(!used.contains(e))extra+=e.length;}
    return distance<=original*1.6 && extra>Math.min(100,original*.15)?other:null;
  }

  private List<Edge> route(Node start, Node finish, Set<Edge> avoid) {
    PriorityQueue<Step> q = new PriorityQueue<>();
    double[] costs = new double[nodes.length];
    Arrays.fill(costs, Double.POSITIVE_INFINITY);
    Edge[] prev = new Edge[nodes.length];
    costs[start.id] = 0;
    q.add(new Step(start, 0, finish));
    while (!q.isEmpty()) {
      Step s = q.poll();
      if (s.node == finish) break;
      if (s.cost > costs[s.node.id]) continue;
      for (Edge e : s.node.out) {
        double next = s.cost + e.length*(avoid.contains(e)?2.2:1);
        if (next < costs[e.b.id]) {
          costs[e.b.id] = next;
          prev[e.b.id] = e;
          q.add(new Step(e.b, next, finish));
        }
      }
    }
    LinkedList<Edge> path = new LinkedList<>();
    for (Node p = finish; p != start; ) {
      Edge e = prev[p.id];
      if (e == null) return null;
      path.addFirst(e);
      p = e.a;
    }
    return path;
  }

  static String guide(List<Edge> path) {
    if (path == null) return "No connected route";
    if (path.isEmpty()) return "Near destination";
    double total = 0, at = 0;
    Edge last = null;
    String cue = null;
    for (Edge e : path) {
      if (last != null && cue == null) {
        double turn = Math.IEEEremainder(e.angle() - last.angle(), 360);
        if (Math.abs(turn) > 40 || !e.road.equals(last.road)) {
          cue =
              (Math.abs(turn) > 145
                      ? "Turn back"
                      : Math.abs(turn) < 25 ? "Continue" : turn > 0 ? "Right" : "Left")
                  + " onto "
                  + e.road;
          at = total;
        }
      }
      total += e.length;
      last = e;
    }
    return Math.round(total)
        + " m left  ·  "
        + (cue == null ? "Follow " + path.get(0).road : Math.round(at) + " m  " + cue);
  }
}
