package os.aether;

import android.bluetooth.*;
import java.io.*;
import java.util.*;

class Link {
  final Dash d;
  volatile BluetoothSocket socket;
  volatile String status = "OBD offline";
  volatile int generation;

  Link(Dash dash) {
    d = dash;
  }

  void close() {
    generation++;
    BluetoothSocket old = socket;
    socket = null;
    try {
      if (old != null) old.close();
    } catch (IOException ignored) {
    }
    status = "OBD offline";
    d.m.vehicle = -1;
  }

  void start(BluetoothDevice device) {
    close();
    int id = generation;
    status = "Connecting…";
    new Thread(
            () -> {
              try (BluetoothSocket s =
                  device.createRfcommSocketToServiceRecord(
                      UUID.fromString("00001101-0000-1000-8000-00805f9b34fb"))) {
                if (id != generation) return;
                socket = s;
                s.connect();
                InputStream in = s.getInputStream();
                int rpm = -1, temp = -100;
                for (int i = 0; generation == id; i++) {
                  int pid = new int[] {13, 12, 13, 5}[i % 4];
                  s.getOutputStream()
                      .write(String.format(Locale.ROOT, "01%02X\r", pid).getBytes("US-ASCII"));
                  StringBuilder b = new StringBuilder();
                  long until = d.time() + (i == 0 ? 10000 : 2500);
                  while (true) {
                    if (generation != id) return;
                    if (d.time() > until || b.length() > 512) throw new IOException();
                    if (in.available() == 0) {
                      Thread.sleep(30);
                      continue;
                    }
                    int ch = in.read();
                    if (ch == '>') break;
                    if (ch < 0) throw new IOException();
                    b.append((char) ch);
                  }
                  int val = Elm.read(b.toString(), pid);
                  if (pid == 13 && val >= 0 && val <= 250) {
                    long now = d.time();
                    d.runOnUiThread(
                        () -> {
                          if (generation == id) d.m.vehicle(now, val);
                        });
                  }
                  if (pid == 12) rpm = val;
                  if (pid == 5) temp = val;
                  if (id == generation)
                    status =
                        "OBD · "
                            + (rpm < 0 ? "—" : rpm)
                            + " rpm  "
                            + (temp < -40 ? "—" : temp)
                            + " °C";
                  Thread.sleep(170);
                }
              } catch (Exception ex) {
                if (id == generation)
                  d.runOnUiThread(
                      () -> {
                        if (id == generation) {
                          close();
                          status = "OBD disconnected";
                        }
                      });
              }
            },
            "ELM")
        .start();
  }
}
