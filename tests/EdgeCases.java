package os.aether;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

final class EdgeCases {
  static byte[] packet(String body) throws Exception {
    byte[] data = body.getBytes("UTF-8");
    StringBuilder hex = new StringBuilder();
    for (byte b : MessageDigest.getInstance("SHA-256").digest(data))
      hex.append(String.format(Locale.ROOT, "%02x", b & 255));
    return (hex + "\n" + body).getBytes("UTF-8");
  }

  static void run() throws Exception {
    String base = "2\n31 74\n31.001 74\n";
    for (String body :
        new String[] {
          "-1",
          "35001",
          base,
          base + "0 2 1 Road",
          base + "1 1 1 Road",
          base + "0 1 X X",
          "2\nNaN 74\n31 74\n0 1 1 X",
          "2\n-31 0\n31 74\n0 1 1 X"
        }) {
      try {
        new Roads(packet(body));
        throw new AssertionError(body);
      } catch (Exception expected) {
      }
    }
    try {
      Roads.bytes(new ByteArrayInputStream(new byte[200]), 100);
      throw new AssertionError();
    } catch (IOException expected) {
    }
    for (String name : new String[] {"Compact", "Crossover", "Saloon"}) {
      byte[] data = Files.readAllBytes(Paths.get("vehicles/" + name + ".adbody"));
      assert new Shape(new String(Roads.checked(data), "UTF-8").trim()).name.equals(name);
    }
    Motion m = new Motion();
    m.tick(0);
    assert m.state == Motion.State.UNKNOWN;
    assert !m.location(5000, 1, 1, 2, 1, 0, 0, 0);
    assert !m.location(5000, 5000, Double.NaN, 2, 1, 0, 0, 0);
    assert m.location(5000, 5000, 31, 74, 4, 4, 1, 0);
    m.tick(5000);
    assert m.active;
    m.tick(9000);
    assert m.speed < 0 && m.active;
    for (int i = 10; i <= 65; i++) {
      long t = i * 1000;
      assert m.location(t, t, 31, 74, 3, 0, .2, 0);
      m.tick(t);
      assert m.state == Motion.State.TEMPORARILY_STOPPED;
    }
    m.tick(700000);
    assert m.state == Motion.State.UNKNOWN && m.active;
    m.vehicle(700001, 40);
    m.tick(700001);
    assert m.speed == 40;
    m.tick(704001);
    assert m.speed < 0;
    m.vehicle(704002, 0);
    m.tick(704002);
    assert m.state == Motion.State.TEMPORARILY_STOPPED;
    assert Elm.read("41 0D FFG", 13) == Integer.MIN_VALUE;
    assert Elm.read("7E804410D28", 13) == Integer.MIN_VALUE;
    assert Elm.read("41 05 77", 5) == 79;
    System.out.println(
        "Malformed maps, bundled shapes, interrupted stops and ELM validation passed");
  }
}
