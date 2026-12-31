package os.aether;

import android.content.SharedPreferences;
import java.io.*;
import java.security.*;
import java.util.Arrays;

/** Portable profile and journal only. No permissions, device addresses or trip state. */
final class ProfileBackup {
  private static byte[] digest(byte[] data) throws Exception {
    return MessageDigest.getInstance("SHA-256").digest(data);
  }

  static byte[] encode(SharedPreferences p) throws Exception {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    DataOutputStream out = new DataOutputStream(buffer);
    out.writeInt(0x41445001);
    out.writeUTF(p.getString("name", ""));
    out.writeUTF(p.getString("car", ""));
    out.writeUTF(p.getString("shape", Shape.types[0]));
    out.writeUTF(p.getString("log", ""));
    out.writeInt(p.getInt("theme", 1));
    out.writeInt(p.getInt("spokes", 6));
    out.writeInt(p.getInt("paint", 0xff91b9d8));
    out.writeInt(p.getInt("accent", 0xff67dcff));
    out.writeBoolean(p.getBoolean("mph", false));
    out.writeBoolean(p.getBoolean("night", false));
    out.write(digest(buffer.toByteArray()));
    return buffer.toByteArray();
  }

  static byte[] read(InputStream in) throws IOException {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    byte[] block = new byte[4096];
    int count;
    while ((count = in.read(block)) != -1) {
      if (count == 0 || buffer.size() + count > 40960) throw new IOException();
      buffer.write(block, 0, count);
    }
    return buffer.toByteArray();
  }

  static void restore(byte[] raw, SharedPreferences target) throws Exception {
    int end = raw.length - 32;
    if (end < 4 || raw.length > 40960
        || !MessageDigest.isEqual(digest(Arrays.copyOf(raw, end)), Arrays.copyOfRange(raw, end, raw.length)))
      throw new IOException();
    DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw, 0, end));
    if (in.readInt() != 0x41445001) throw new IOException();
    String name = in.readUTF(), car = in.readUTF(), body = in.readUTF(), log = in.readUTF();
    if (name.trim().isEmpty() || name.length() > 72 || car.trim().isEmpty() || car.length() > 60
        || body.length() > 256 || log.length() > 12000 || (name+car).matches("(?s).*\\p{Cntrl}.*"))
      throw new IOException();
    new Shape(body);
    int theme = in.readInt(), spokes = in.readInt(), paint = in.readInt(), accent = in.readInt();
    boolean mph = in.readBoolean(), night = in.readBoolean();
    if (theme < 0 || theme > 7 || (spokes != 5 && spokes != 6 && spokes != 10) || in.available() != 0
        || target.contains("name")) throw new IOException();
    target.edit().putString("name", name).putString("car", car).putString("shape", body)
        .putString("log", log).putInt("theme", theme).putInt("spokes", spokes)
        .putInt("paint", paint | 0xff000000).putInt("accent", accent | 0xff000000)
        .putBoolean("mph", mph).putBoolean("night", night).apply();
  }
}
