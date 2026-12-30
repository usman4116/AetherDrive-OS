package os.aether;

import static java.lang.Math.*;

final class Motion {
  enum State {
    INITIALIZING,
    ESTIMATED_PARKED,
    TEMPORARILY_STOPPED,
    MOVING_FORWARD,
    MOVING_DIRECTION_UNKNOWN,
    ESTIMATED_REVERSING,
    TRIP_ENDED,
    UNKNOWN
  }

  State state = State.INITIALIZING;
  double lat,
      lon,
      acc,
      gps = -1,
      obd = -1,
      speed = -1,
      bearing = Double.NaN,
      heading = Double.NaN,
      meters,
      lastTrip;
  long fix = -1, vehicle = -1, still = -1, last = -1, oriented = -1, endDelay = 300000;
  int reverseVotes, forwardVotes;
  boolean active, onlyGps, derived;
  String source = "—";

  static double distance(double a, double b, double x, double y) {
    double h =
        pow(sin(toRadians(x - a) / 2), 2)
            + cos(toRadians(a)) * cos(toRadians(x)) * pow(sin(toRadians(y - b) / 2), 2);
    return 12742000 * asin(sqrt(min(1, h)));
  }

  boolean fresh(long now, long t) {
    return t >= 0 && now >= t && now - t <= 3500;
  }

  void vehicle(long now, int value) {
    if (!onlyGps && value >= 0 && value <= 250) {
      obd = value;
      vehicle = now;
    }
  }

  // Heading must come from a calibrated fixed mount, independently of travel course.
  void orientation(long t, double angle) {
    heading = angle;
    oriented = t;
  }

  boolean location(
      long now,
      long t,
      double x,
      double y,
      double error,
      double mps,
      double uncertainty,
      double course) {
    if (!fresh(now, t) || t <= fix || !(abs(x) <= 90 && abs(y) <= 180 && error > 0 && error <= 25))
      return false;
    double dt = (t - fix) / 1000., d = distance(lat, lon, x, y);
    boolean pair = fix >= 0 && dt <= 5;
    if (pair && d > 75 * dt + error + acc) return false;
    double v = -1;
    derived = !(mps >= 0 && mps <= 75 && uncertainty >= 0 && uncertainty <= 2);
    if (!derived) v = mps * 3.6;
    else if (pair && dt >= 0.7 && d > max(4, (error + acc) * 0.8) && d / dt <= 75) v = d * 3.6 / dt;
    if (v >= 0 && v < 1.8) v = 0;
    if (pair && gps >= 0 && v > 3 && gps > 3 && abs(v - gps) < 20) v = .7 * v + .3 * gps;
    gps = v;
    fix = t;
    lat = x;
    lon = y;
    acc = error;
    bearing = course;
    double delta = abs(IEEEremainder(course - heading, 360));
    boolean good =
        pair
            && fresh(t, oriented)
            && error <= 6
            && v >= 3
            && v <= 12
            && !derived
            && uncertainty <= 0.6;
    reverseVotes = good && delta > 160 ? reverseVotes + 1 : 0;
    forwardVotes = pair && fresh(t, oriented) && delta < 25 && v >= 3 ? forwardVotes + 1 : 0;
    return true;
  }

  void tick(long now) {
    boolean car = !onlyGps && fresh(now, vehicle);
    double v = car ? obd : fresh(now, fix) ? gps : -1;
    if (car && v == 0 && fresh(now, fix) && gps >= 4) {
      car = false;
      v = gps;
    }
    source = car ? "OBD" : v < 0 ? "—" : derived ? "GPS estimate" : "GPS";
    if (active && speed >= 0 && v >= 0 && last >= 0 && now - last <= 3500)
      meters += (speed + v) * (now - last) / 7200.;
    if (last >= 0 && now - last > 3500) still = -1;
    last = now;
    speed = v;
    if (v < 0) {
      state = State.UNKNOWN;
      still = -1;
      return;
    }
    if (v >= 3 || (v > 0 && active)) {
      still = -1;
      active = true;
      boolean ok = fresh(now, oriented) && fresh(now, fix);
      state =
          ok && reverseVotes >= 3 && v >= 3 && v <= 12
              ? State.ESTIMATED_REVERSING
              : ok && forwardVotes >= 3 ? State.MOVING_FORWARD : State.MOVING_DIRECTION_UNKNOWN;
    } else if (v == 0) {
      if (still < 0) still = now;
      if (active && now - still >= endDelay) {
        lastTrip = meters;
        meters = 0;
        active = false;
        state = State.TRIP_ENDED;
      } else
        state =
            active
                ? State.TEMPORARILY_STOPPED
                : now - still >= 10000 ? State.ESTIMATED_PARKED : State.INITIALIZING;
    } else {
      state = State.UNKNOWN;
      still = -1;
    }
  }
}
