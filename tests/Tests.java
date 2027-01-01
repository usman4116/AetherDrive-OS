package os.aether;

import java.nio.file.*;
import java.util.*;

class Tests {
  static Motion m = new Motion();
  static long t = 0;

  static void fix(double speed, double course) {
    t += 1000;
    assert m.location(t, t, 31, 74, 3, speed, .3, course);
    m.tick(t);
  }

  public static void main(String[] args) throws Exception {
    EdgeCases.run();
    for (int i = 0; i < 12; i++) fix(.1, Double.NaN);
    assert m.state == Motion.State.ESTIMATED_PARKED;
    fix(5, 0);
    assert m.active && m.speed == 18;
    fix(10, 0);
    fix(5, 0);
    fix(0, 0);
    assert m.state == Motion.State.TEMPORARILY_STOPPED;
    for (int i = 0; i < 120; i++) fix(0, 0);
    assert m.active;
    fix(2, 180);
    assert m.state == Motion.State.MOVING_DIRECTION_UNKNOWN;
    for (int i = 0; i < 4; i++) {
      m.orientation(t, 0);
      fix(2, 180);
    }
    assert m.state == Motion.State.ESTIMATED_REVERSING;
    for (int i = 0; i <= 180; i += 10) {
      m.orientation(t, i);
      fix(2, i);
      assert m.state != Motion.State.ESTIMATED_REVERSING;
    }
    m.vehicle(t, 24);
    m.tick(t);
    assert m.speed == 24;
    m.vehicle(t, 999);
    m.tick(t);
    assert m.speed == 24;
    m.onlyGps = true;
    m.tick(t);
    assert m.speed < 10;
    m.onlyGps = false;
    t += 4000;
    m.tick(t);
    assert m.speed < 0 && m.active;
    assert !m.location(t, t, 31, 74, 100, 4, 1, 0);
    assert !m.location(t, t + 100, 31, 74, 3, 4, 1, 0);
    fix(3, 0);
    assert m.source.equals("GPS");
    assert !m.location(t + 1000, t + 1000, 35, 74, 3, 0, 1, 0);
    t += 1000;
    assert m.location(t, t, 31.0001, 74, 3, -1, 0, 0);
    assert m.derived && m.gps > 30;
    for (int i = 0; i <= 300; i++) fix(0, 0);
    assert !m.active && m.lastTrip > 0;
    System.out.println("Motion and fallback passed");
    assert Elm.read("010D\r41 0D 28>", 13) == 40;
    assert Elm.read("NO DATA>", 13) < 0;
    assert Elm.read("410C1AF8", 12) == 1726;
    for (String s : Shape.types) new Shape(s);
    try {
      new Shape("Hack,NaN,2,.6");
      throw new AssertionError();
    } catch (IllegalArgumentException ok) {
    }
    System.out.println("ELM and shape checks passed");
    byte[] raw = Files.readAllBytes(Paths.get("tests/roads.admap"));
    Roads r = new Roads(raw);
    assert r.route(r.nodes[0], r.nodes[2]).size() == 2;
    assert r.route(r.nodes[2], r.nodes[0]) == null;
    assert Roads.guide(r.route(r.nodes[0], r.nodes[2])).contains("Right");
    raw[66]++;
    try {
      new Roads(raw);
      throw new AssertionError();
    } catch (java.io.IOException ok) {
    }
    System.out.println("Routing, turn and integrity passed");
    if (args.length > 0) {
      r = new Roads(Files.readAllBytes(Paths.get(args[0])));
      System.out.println(r.lines.size() + " segments / " + r.index.size() + " named streets");
      int ok = 0;
      for (int i = 0; i < 20; i++)
        if (r.route(r.nodes[0], r.nodes[r.nodes.length - 1 - i]) != null) ok++;
      System.out.println(ok + " connected of 20 sampled routes");
      assert ok == (args[0].endsWith("lahore.admap") ? 17 : 20);
      if (args.length > 1) {
        Roads binary = new Roads(Files.newInputStream(Paths.get(args[1])));
        assert binary.lines.size() == r.lines.size()
            && binary.index.keySet().equals(r.index.keySet());
        for (int i = 0; i < r.lines.size(); i++) {
          Roads.Edge a = r.lines.get(i), b = binary.lines.get(i);
          assert a.a.id == b.a.id && a.b.id == b.b.id && a.road.equals(b.road);
          assert Math.abs(a.length - b.length) < .001;
          assert a.a.out.size() == b.a.out.size();
        }
        for (int i = 0; i < 20; i++)
          assert (binary.route(binary.nodes[0], binary.nodes[binary.nodes.length - 1 - i]) != null) == (r.route(r.nodes[0], r.nodes[r.nodes.length - 1 - i]) != null);
        System.out.println("Binary region equivalence and routing passed");
      }
    }
  }
}
