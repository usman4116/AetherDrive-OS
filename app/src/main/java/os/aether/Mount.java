package os.aether;

import android.hardware.*;
import java.util.*;

/** Optional upright, rear-facing screen. Forward points through the back of the panel. */
final class Mount implements SensorEventListener {
  final Dash d;
  final SensorManager sm;
  final float[] matrix = new float[9];

  Mount(Dash dash) {
    d = dash;
    sm = d.getSystemService(SensorManager.class);
  }

  boolean available() {
    return sm != null && sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null;
  }

  void start() {
    stop();
    if (available() && d.db.getBoolean("upright", false))
      sm.registerListener(
          this,
          sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR),
          SensorManager.SENSOR_DELAY_NORMAL);
  }

  void stop() {
    if (sm != null) sm.unregisterListener(this);
    reset();
  }

  void reset() {
    d.m.oriented = -1;
    d.m.reverseVotes = d.m.forwardVotes = 0;
  }

  public void onAccuracyChanged(Sensor s, int a) {
    if (a != SensorManager.SENSOR_STATUS_ACCURACY_HIGH) reset();
  }

  public void onSensorChanged(SensorEvent e) {
    Motion m = d.m;
    if (e.accuracy != SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        || e.values.length < 5
        || !(e.values[4] >= 0 && e.values[4] < .18f)
        || !m.fresh(d.time(), m.fix)) {
      reset();
      return;
    }
    SensorManager.getRotationMatrixFromVector(matrix, e.values);
    if (Math.abs(matrix[8]) > .35f) {
      reset();
      return;
    }
    GeomagneticField field =
        new GeomagneticField((float) m.lat, (float) m.lon, 0, System.currentTimeMillis());
    double az = Math.toDegrees(Math.atan2(-matrix[2], -matrix[5])) + field.getDeclination();
    m.orientation(e.timestamp / 1000000, az);
  }
}
