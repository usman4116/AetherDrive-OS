package os.aether;

final class Shape {
  final String name;
  final float length, height, cabin;

  Shape(String s) {
    String[] v = s.split(",", -1);
    if (v.length != 4 || !v[0].matches("[a-zA-Z0-9 -]{1,32}")) throw new IllegalArgumentException();
    name = v[0];
    length = Float.parseFloat(v[1]);
    height = Float.parseFloat(v[2]);
    cabin = Float.parseFloat(v[3]);
    if (!(length >= 3
        && length <= 5.5
        && height >= 1.3
        && height <= 2
        && cabin >= .45
        && cabin <= .85)) throw new IllegalArgumentException();
  }

  static final String[] types = {
    "Hatchback,3.7,1.52,.72", "Sedan,4.5,1.46,.61", "SUV,4.7,1.82,.78"
  };
}
