package os.aether;

import android.bluetooth.*;
import java.io.*;
import java.util.*;

class Link {
  final Dash d;
  volatile BluetoothSocket socket;
  volatile String status = "OBD offline";
  volatile int generation;
  int rpm=-1, coolant=-100;
  long rpmAt=-1, coolantAt=-1;
  boolean connected;

  String display(long now) {
    if (!connected) return status;
    String rev = rpm>=0 && d.m.fresh(now,rpmAt) ? Integer.toString(rpm) : "—";
    String heat = coolant>=-40 && d.m.fresh(now,coolantAt) ? Integer.toString(coolant) : "—";
    return "OBD · " + rev + " rpm  " + heat + " °C";
  }

  void sample(int pid, int val, long time) {
    connected=true;
    if (pid==13 && val>=0 && val<=250) d.m.vehicle(time,val);
    if (pid==12) { rpm=val; rpmAt=time; }
    if (pid==5) { coolant=val; coolantAt=time; }
  }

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
    connected=false;
    rpmAt=coolantAt=-1;
  }

  void start(BluetoothDevice device) {
    close();
    connect(device,true);
  }

  private void connect(BluetoothDevice device, boolean retry) {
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
                if (generation!=id) return;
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
                  long now=d.time();
                  d.h.post(()->{
                    if (generation==id) sample(pid,val,now);
                  });
                  Thread.sleep(170);
                }
              } catch (Exception ex) {
                if (id == generation)
                  d.runOnUiThread(
                      () -> {
                        if (id == generation) {
                          boolean reconnect=retry && d.m.vehicle>=0 && !d.m.onlyGps;
                          close();
                          status = "OBD disconnected";
                          if(reconnect){
                            int marker=generation;
                            status="OBD · retrying";
                            d.h.postDelayed(()->{
                              if(marker!=generation)return;
                              status="OBD disconnected";
                              try{
                                if(!d.isDestroyed() && !d.m.onlyGps && device.getBondState()==BluetoothDevice.BOND_BONDED)
                                  connect(device,false);
                              }catch(SecurityException ignored){}
                            },3000);
                          }
                        }
                      });
              }
            },
            "ELM")
        .start();
  }
}
