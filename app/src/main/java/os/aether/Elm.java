package os.aether;

final class Elm {
  static int read(String raw, int pid) {
    for (String line : raw.split("[\\r\\n>]")) {
      String s = line.trim().replace(" ", "").toUpperCase(java.util.Locale.ROOT);
      String prefix = pid == 13 ? "410D" : pid == 12 ? "410C" : "4105";
      if (s.matches(prefix + (pid == 12 ? "[A-F0-9]{4}" : "[A-F0-9]{2}"))) {
        int n = Integer.parseInt(s.substring(4), 16);
        return pid == 12 ? n / 4 : pid == 5 ? n - 40 : n;
      }
    }
    return Integer.MIN_VALUE;
  }
}
