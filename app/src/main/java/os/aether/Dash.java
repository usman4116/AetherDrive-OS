package os.aether;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.hardware.*;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

@SuppressWarnings("deprecation")
public class Dash extends Activity implements LocationListener {
  final Motion m = new Motion();
  final Handler h = new Handler(Looper.getMainLooper());
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  final String[] themes = {
    "Minimal Light",
    "Midnight Dark",
    "Performance Sport",
    "Executive Luxury",
    "Cyber Futuristic",
    "Classic Automotive",
    "AMOLED",
    "Custom"
  };
  final int[] backgrounds = {
    0xffeef3f8, 0xff0b1019, 0xff140e11, 0xff181715, 0xff041923, 0xff162128, 0xff000000, 0xff17132a
  };
  final int[] accents = {
    0xff155ac9, 0xff7ac5ff, 0xffff626d, 0xffedc88b, 0xff4cecea, 0xff9fe3c1, 0xffffffff, 0xffc4a1ff
  };
  final String[] cars =
      ("Toyota Passo|Toyota Corolla|Toyota Yaris|Toyota Prius|Toyota Aqua|Toyota Fortuner|Toyota"
              + " Land Cruiser|Honda Civic|Honda City|Honda Vezel|Suzuki Alto|Suzuki Cultus|Suzuki"
              + " Swift|Suzuki Wagon R|Kia Sportage|Hyundai Tucson|Hyundai Sonata|Hyundai Elantra")
          .split("\\|");
  SharedPreferences db, p;
  LocationManager gps;
  Mount mount;
  Car car;
  Atlas atlas;
  Link link;
  Player player;
  Guidance guidance;
  int bodyVersion;
  boolean hot;
  long nextThermal;
  LinearLayout root, left, right, dock, top;
  TextView status, speed, label, name, vehicle, guide, details, track;
  int bg, ink, panel, accent, page, quality, profile;
  boolean light, running, setup, registered;
  AlertDialog modal;
  long lastSave, lastRender;
  boolean hadGps;
  String fileAction = "";

  int dp(float a) {
    return Math.round(a * getResources().getDisplayMetrics().density);
  }

  long time() {
    return SystemClock.elapsedRealtime();
  }

  void say(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }

  LinearLayout box(boolean vertical) {
    LinearLayout b = new LinearLayout(this);
    b.setOrientation(vertical ? 1 : 0);
    b.setGravity(Gravity.CENTER);
    return b;
  }

  void add(LinearLayout b, View v, int w, int height, float weight) {
    if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
    b.addView(v, new LinearLayout.LayoutParams(w, height, weight));
  }

  TextView txt(String s, int size) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(ink);
    v.setGravity(Gravity.CENTER);
    v.setSingleLine();
    v.setEllipsize(android.text.TextUtils.TruncateAt.END);
    v.setPadding(dp(6), 0, dp(6), 0);
    return v;
  }

  TextView btn(String s, Runnable fn) {
    TextView v = txt(s, 14);
    v.setMinHeight(dp(48));
    v.setMinWidth(dp(52));
    v.setTypeface(Typeface.create("sans-serif-medium", 0));
    v.setTextColor(accent);
    v.setOnClickListener(x -> fn.run());
    return v;
  }

  void key(LinearLayout b, String s, Runnable fn) {
    add(b, btn(s, fn), 0, -1, 1);
  }

  void row(LinearLayout b, String s, Runnable fn) {
    add(b, btn(s, fn), -1, dp(50), 0);
  }

  void onProfile() {
    profile = db.getInt("id", 0);
    p = getSharedPreferences("profile" + profile, 0);
    setup = !p.contains("name");
    m.onlyGps = p.getBoolean("only", false);
    m.active = p.getBoolean("trip", false);
    m.meters = p.getFloat("meters", 0);
    m.endDelay = p.getInt("delay", 5) * 60000L;
    quality = p.getInt("quality", getSystemService(ActivityManager.class).isLowRamDevice() ? 0 : 1);
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    guidance=new Guidance(this);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().setFlags(1024, 1024);
    db = getSharedPreferences("drive", 0);
    onProfile();
    gps = getSystemService(LocationManager.class);
    link = new Link(this);
    player = new Player(this);
    mount = new Mount(this);
    car = new Car(this);
    readBody(null);
    atlas = new Atlas(this);
    root = box(true);
    setContentView(root);
    render();
    root.postDelayed(
        () -> {
          if (!isDestroyed()) load(null);
        },
        350);
    if (!fine())
      requestPermissions(
          new String[] {
            "android.permission.ACCESS_COARSE_LOCATION", "android.permission.ACCESS_FINE_LOCATION"
          },
          7);
    else if (setup) welcome();
  }

  boolean fine() {
    return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
  }

  public void onRequestPermissionsResult(int code, String[] names, int[] results) {
    super.onRequestPermissionsResult(code, names, results);
    if (code == 7) {
      listen();
      if (setup) welcome();
    }
    if (code == 9 && results.length > 0 && results[0] == 0) obd();
  }

  void listen() {
    if (!registered && fine() && gps != null)
      try {
        gps.requestLocationUpdates("gps", 900, 0, this);
        registered = true;
      } catch (Exception ignored) {
      }
  }

  protected void onResume() {
    super.onResume();
    running = true;
    guidance.start();
    mount.start();
    car.onResume();
    listen();
    tick.run();
  }

  protected void onPause() {
    running = false;
    guidance.stop();
    mount.stop();
    h.removeCallbacks(tick);
    car.onPause();
    saveTrip();
    if (registered) {
      gps.removeUpdates(this);
      registered = false;
    }
    super.onPause();
  }

  protected void onDestroy() {
    link.close();
    player.clear();
    player.session.release();
    guidance.stop();
    worker.shutdownNow();
    super.onDestroy();
  }

  void saveTrip() {
    p.edit().putBoolean("trip", m.active).putFloat("meters", (float) m.meters).apply();
  }

  public void onProviderEnabled(String provider) {}

  public void onProviderDisabled(String provider) {
    m.fix = -1;
    m.gps = -1;
    refresh();
  }

  public void onStatusChanged(String s, int i, Bundle b) {}

  public void onLocationChanged(Location l) {
    if (!l.hasAccuracy()) return;
    double course =
        l.hasBearing() && l.hasBearingAccuracy() && l.getBearingAccuracyDegrees() < 18
            ? l.getBearing()
            : Double.NaN;
    if (m.location(
        time(),
        l.getElapsedRealtimeNanos() / 1000000,
        l.getLatitude(),
        l.getLongitude(),
        l.getAccuracy(),
        l.hasSpeed() ? l.getSpeed() : -1,
        l.hasSpeedAccuracy() ? l.getSpeedAccuracyMetersPerSecond() : 1.8,
        course)) refresh();
  }

  boolean allowed() {
    return m.state == Motion.State.ESTIMATED_PARKED
        && m.fresh(time(), m.last)
        && m.speed == 0
        && (m.source.equals("OBD") ? m.fresh(time(), m.vehicle) : m.fresh(time(), m.fix));
  }

  boolean parked() {
    if (allowed()) return true;
    say("Requires a stable parked estimate and fresh speed");
    return false;
  }

  void record(String text) {
    String all =
        new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(new Date())
            + "   "
            + text
            + "\n"
            + p.getString("log", "");
    p.edit().putString("log", all.substring(0, Math.min(12000, all.length()))).apply();
  }

  final Runnable tick =
      new Runnable() {
        public void run() {
          if (!running) return;
          long now = time();
          if(Build.VERSION.SDK_INT>=29 && now>=nextThermal){
            nextThermal=now+10000;
            try { hot=getSystemService(PowerManager.class).getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_MODERATE; }
            catch(RuntimeException ignored) { hot=false; }
          }
          if (now - lastRender >= 450) {
            refresh();
            lastRender = now;
          }
          if (car.velocity != 0) car.requestRender();
          h.postDelayed(
              this, car.velocity == 0 ? 500 : hot || quality == 0 ? 100 : quality == 1 ? 45 : 25);
        }
      };

  static void updateLabel(TextView view, String value) {
    if (!value.contentEquals(view.getText())) view.setText(value);
  }

  void refresh() {
    long now = time();
    if (p.getBoolean("night", false) && appliedTheme != themeAt(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        && (modal == null || !modal.isShowing())) {
      int previousPage = page;
      render();
      if (previousPage <= 2 || allowed()) page(previousPage);
      return;
    }
    boolean was = m.active;
    m.tick(now);
    if (was && !m.active) record("Trip · " + Math.round(m.lastTrip) + " m");
    if (was != m.active || now - lastSave > 5000) {
      saveTrip();
      lastSave = now;
    }
    if (!allowed() && (!setup || m.active || m.speed > 0)) {
      if (modal != null) modal.dismiss();
      if (page > 2) page(0);
    }
    boolean gpsOk = m.fresh(now, m.fix);
    String signal =
        gpsOk
            ? "GPS ±" + Math.round(m.acc) + " m"
            : !fine() ? "GPS permission off" : "Waiting for GPS";
    updateLabel(status,
        new SimpleDateFormat("EEE d MMM   HH:mm", Locale.US).format(new Date())
            + "     /     "
            + signal
            + "     /     "
            + link.display(now) + (hot ? " · Thermal limit" : "")
            + (due() && allowed() ? " · Service due" : ""));
    boolean miles = p.getBoolean("mph", false);
    updateLabel(speed, m.speed < 0 ? "—" : String.valueOf(Math.round(m.speed * (miles ? .621371 : 1))));
    updateLabel(label,
        (miles ? "mph" : "km/h")
            + "   ·   "
            + m.source
            + "   /   "
            + (m.state == Motion.State.MOVING_DIRECTION_UNKNOWN
                ? "Moving · direction unknown"
                : m.state.toString().replace('_', ' ').toLowerCase(Locale.ROOT)));
    updateLabel(vehicle,p.getString("car", "Choose vehicle") + "   ·   "
        + (car.mesh==null ? "Generic "+car.shape.name : "Imported GLB"));
    car.unlocked = allowed();
    float v = (float) Math.max(0, m.speed) * (m.state == Motion.State.ESTIMATED_REVERSING ? -1 : 1);
    if (car.velocity != v) {
      car.velocity = v;
      car.requestRender();
    }
    atlas.update();
    atlas.invalidateFix();
    if (gpsOk != hadGps) {
      hadGps = gpsOk;
      if(!gpsOk) guidance.reset();
      atlas.invalidate();
    }
    updateLabel(guide,
        atlas.cue.isEmpty()
            ? "OFFLINE    /    "
                + (atlas.roads == null ? (readingMap ? "LOADING" : "NO REGION") : "SEARCH STREETS")
            : atlas.cue);
    long minutes=atlas.path==null ? 0 : Atlas.minutes(atlas.remaining,m.speed);
    updateLabel(details,
        String.format(
            Locale.US,
            "Trip   %.2f %s     ·     %s",
            m.meters / (miles ? 1609.344 : 1000),
            miles ? "mi" : "km",
            minutes>0 ? "~"+minutes+" min at current speed" :
              gpsOk ? String.format(Locale.US, "%.5f, %.5f", m.lat, m.lon) : "No position"));
    if (page == 2 && track != null)
      updateLabel(track,
          player.title
              + (player.ready
                  ? "   ·   "
                      + player.mp.getCurrentPosition() / 1000
                      + " / "
                      + player.mp.getDuration() / 1000
                      + " s"
                  : ""));
  }

  int appliedTheme = -1;

  int themeAt(int hour) {
    return p.getBoolean("night", false) && (hour >= 19 || hour < 6)
        ? 6 : p.getInt("theme", 1);
  }

  void render() {
    int theme = appliedTheme = themeAt(Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
    light = theme == 0;
    bg = backgrounds[theme];
    ink = light ? 0xff122339 : 0xffeff5fc;
    accent = theme == 7 ? p.getInt("accent", accents[7]) : accents[theme];
    panel =
        light
            ? 0xffdfe8f0
            : theme == 6
                ? 0xff080808
                : Color.rgb(Color.red(bg) + 10, Color.green(bg) + 12, Color.blue(bg) + 14);
    car.back = bg;
    car.paint = p.getInt("paint", 0xff91b9d8);
    car.shape = new Shape(p.getString("shape", Shape.types[0]));
    car.spokes = p.getInt("spokes", 6);
    root.removeAllViews();
    root.setBackgroundColor(bg);
    top = box(false);
    TextView logo = txt("A E T H E R   /   DRIVE", 13);
    logo.setTextColor(accent);
    add(top, logo, -2, -1, 0);
    add(top, status = txt("", 12), 0, -1, 1);
    add(
        top,
        btn(
            "GPS",
            () -> {
              if (!fine())
                requestPermissions(
                    new String[] {
                      "android.permission.ACCESS_COARSE_LOCATION",
                      "android.permission.ACCESS_FINE_LOCATION"
                    },
                    7);
              else if (m.speed <= 0 && !m.active)
                launch(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            }),
        -2,
        -1,
        0);
    add(root, top, -1, dp(48), 0);
    LinearLayout center = box(false);
    add(root, center, -1, 0, 1);
    left = box(true);
    right = box(true);
    right.setBackgroundColor(panel);
    add(center, left, 0, -1, 43);
    add(center, right, 0, -1, 57);
    add(left, name = txt("Welcome, " + p.getString("name", "driver"), 18), -1, dp(28), 0);
    add(
        left,
        vehicle =
            txt(p.getString("car", "Choose vehicle") + "   ·   Generic " + car.shape.name, 13),
        -1,
        dp(23),
        0);
    add(left, speed = txt("—", 49), -1, dp(57), 0);
    add(left, label = txt("", 13), -1, dp(22), 0);
    label.setTextColor(accent);
    add(left, car, -1, 0, 1);
    dock = box(false);
    add(root, dock, -1, dp(56), 0);
    key(
        dock,
        "Home",
        () -> {
          page(0);
          if (setup && !m.active && m.speed <= 0) welcome();
        });
    key(dock, "Map", () -> page(1));
    key(dock, "Auto", () -> receiver(false));
    key(dock, "CarPlay", () -> receiver(true));
    key(dock, "Music", () -> page(2));
    key(
        dock,
        "Phone",
        () -> {
          if (parked()) launch(new Intent(Intent.ACTION_DIAL));
        });
    key(
        dock,
        "Garage",
        () -> {
          if (parked()) page(3);
        });
    key(
        dock,
        "Apps",
        () -> {
          if (parked()) apps();
        });
    key(
        dock,
        "Settings",
        () -> {
          if (parked()) page(4);
        });
    guide =
        btn(
            "",
            () -> {
              if (parked()) search();
            });
    details = txt("", 13);
    page(0);
    refresh();
    car.requestRender();
  }

  void page(int n) {
    page = n;
    left.setVisibility(n == 1 ? 8 : 0);
    right.removeAllViews();
    if (n < 2) {
      LinearLayout header = box(false);
      add(right, header, -1, dp(48), 0);
      add(header, guide, 0, -1, 1);
      add(
          header,
          btn(
              "−",
              () -> {
                atlas.zoom = Math.max(.1f, atlas.zoom / 1.7f);
                atlas.invalidate();
              }),
          -2,
          -1,
          0);
      add(
          header,
          btn(
              "+",
              () -> {
                atlas.zoom = Math.min(24, atlas.zoom * 1.7f);
                atlas.invalidate();
              }),
          -2,
          -1,
          0);
      add(right, atlas, -1, 0, 1);
      add(right, details, -1, dp(32), 0);
      return;
    }
    ScrollView scroll = new ScrollView(this);
    LinearLayout b = box(true);
    scroll.addView(b);
    add(right, scroll, -1, -1, 0);
    if (n == 2) {
      add(b, track = txt(player.title, 16), -1, dp(58), 0);
      LinearLayout controls = box(false);
      add(b, controls, -1, dp(56), 0);
      key(controls, "Previous", () -> player.next(-1));
      key(
          controls,
          "Play / pause",
          () -> {
            if (player.ready && player.mp.isPlaying()) player.pause();
            else player.play();
          });
      key(controls, "Next", () -> player.next(1));
      LinearLayout seek = box(false);
      add(b, seek, -1, dp(56), 0);
      key(seek, "−15 s", () -> player.skip(-15000));
      key(seek, "+15 s", () -> player.skip(15000));
      TextView level = txt("Track volume  " + player.level + "%", 15);
      add(b, level, -1, dp(36), 0);
      SeekBar volume = new SeekBar(this);
      volume.setProgress(player.level);
      volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
        public void onProgressChanged(SeekBar slider, int value, boolean user) {
          if (user) player.volume(value);
          level.setText("Track volume  " + player.level + "%");
        }
        public void onStartTrackingTouch(SeekBar slider) {}
        public void onStopTrackingTouch(SeekBar slider) {}
      });
      add(b, volume, -1, dp(54), 0);
      row(
          b,
          "Open audio playlist",
          () -> {
            if (parked()) pick("audio");
          });
      row(b, "Android Auto · shared phone playlist", this::mediaLibrary);
      row(
          b,
          "Shuffle   " + (player.shuffle ? "On" : "Off"),
          () -> {
            player.shuffle = !player.shuffle;
            page(2);
          });
      row(
          b,
          "Repeat track   " + (player.repeat ? "On" : "Off"),
          () -> {
            player.repeat = !player.repeat;
            page(2);
          });
      return;
    }
    if (n == 3) {
      row(b, "Driver & vehicle", this::welcome);
      row(b, "Switch or add profile", this::profiles);
      row(b, "Export driver, vehicle & journal", () -> {
        if (!parked() || setup) return;
        select("Unencrypted file · keep it private", new String[]{"Save a local copy"}, i -> {
          try {
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .setType("application/octet-stream").putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                .putExtra(Intent.EXTRA_TITLE, "AetherDrive.adprofile"), 34);
          } catch (Exception e) { say("File picker unavailable"); }
        });
      });
      row(b, "Restore as a new profile", () -> { if (parked()) pick("profile"); });
      row(
          b,
          "Body style",
          () ->
              select(
                  "Generic body",
                  new String[] {"Hatchback", "Sedan", "SUV"},
                  i -> put("shape", Shape.types[i])));
      row(b, "Paint colour", () -> colors("paint"));
      row(
          b,
          "Wheel spokes",
          () ->
              select(
                  "Wheels",
                  new String[] {"5", "6", "10"},
                  i -> number("spokes", new int[] {5, 6, 10}[i])));
      row(b, "Load static GLB body · local file", () ->
          select("Use a model you own or have permission to use",new String[]{"Choose GLB file"},i->pick("glb")));
      row(b, "Remove GLB and use standard body", () -> {
        if(!parked())return;
        bodyVersion++;
        File f=bodyFile();
        if(f.exists() && !f.delete()){say("Could not remove GLB");return;}
        car.mesh=null;car.requestRender();say("Standard body restored");
      });
      row(b, "Import body dimensions", () -> pick("body"));
      long due=p.getLong("service",0);
      String when=due==0 ? "Set date" : new SimpleDateFormat("dd MMM yyyy",Locale.US).format(new Date(due));
      row(b, "Next service · "+when, () -> select("Maintenance",new String[]{"Choose due date","Mark serviced","Clear reminder"},i-> {
        if(i==0) serviceDate();
        else {
          if(i==1)record("Service completed");
          p.edit().remove("service").apply();
          page(3);
        }
      }));
      row(b, "Add service or fuel entry", () -> input("Maintenance or fuel", s -> record(s)));
      row(
          b,
          "Trips & maintenance",
          () -> info("Local history", p.getString("log", "No records yet")));
      return;
    }
    row(b, "AMOLED 19:00–06:00   /   " + (p.getBoolean("night", false) ? "On" : "Off"),
        () -> {
          if (!parked()) return;
          p.edit().putBoolean("night", !p.getBoolean("night", false)).apply();
          render();
        });
    row(
        b,
        "Theme   /   " + themes[p.getInt("theme", 1)],
        () -> select("Theme", themes, i -> number("theme", i)));
    row(b, "Custom accent", () -> colors("accent"));
    row(
        b,
        "Units   /   " + (p.getBoolean("mph", false) ? "mph" : "km/h"),
        () -> {
          p.edit().putBoolean("mph", !p.getBoolean("mph", false)).apply();
          render();
        });
    row(
        b,
        "Graphics   /   " + new String[] {"Lite", "Balanced", "Ultra"}[quality],
        () ->
            select(
                "Motion frame rate",
                new String[] {"10 fps", "22 fps", "40 fps"},
                i -> {
                  quality = i;
                  number("quality", i);
                }));
    row(
        b,
        "Trip end   /   " + m.endDelay / 60000 + " min",
        () ->
            select(
                "Continuous standstill",
                new String[] {"5 minutes", "10 minutes", "20 minutes"},
                i -> {
                  int mins = 5 << i;
                  m.endDelay = mins * 60000L;
                  number("delay", mins);
                }));
    row(b,"Offline voice cues   /   "+(p.getBoolean("spoken",false) ? "On":"Off"),()->{
      if(!parked())return;
      p.edit().putBoolean("spoken",!p.getBoolean("spoken",false)).apply();
      guidance.stop();guidance.start();page(4);
    });
    row(b, "Import offline map", () -> pick("map"));
    row(
        b,
        "Speed source   /   " + (m.onlyGps ? "GPS only" : "Auto"),
        () ->
            select(
                "Data source",
                new String[] {"Automatic", "GPS only", "OBD enhanced · pair adapter"},
                i -> {
                  link.close();
                  m.onlyGps = i == 1;
                  p.edit().putBoolean("only", m.onlyGps).apply();
                  if (i == 2) obd();
                  else page(4);
                }));
    row(b, "Bluetooth", () -> launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
    row(b, "Wi-Fi", () -> launch(new Intent(Settings.ACTION_WIFI_SETTINGS)));
    row(b, "Default launcher", () -> launch(new Intent(Settings.ACTION_HOME_SETTINGS)));
    if (mount.available())
      row(
          b,
          "Fixed mount direction   /   " + (db.getBoolean("upright", false) ? "On" : "Off"),
          () ->
              select(
                  "Only for vertical panels facing directly backward",
                  new String[] {"Off · direction unknown", "Enable experimental heading estimate"},
                  i -> {
                    db.edit().putBoolean("upright", i == 1).apply();
                    mount.start();
                    page(4);
                  }));
    row(b, "Hardware report", this::report);
    row(
        b,
        "Storage & privacy",
        () ->
            launch(
                new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()))));
    row(b, "Export source and licenses", this::exportSource);
    row(
        b,
        "About",
        () ->
            info(
                "AetherDrive 0.3 · AetherSync Technology",
                "AGPL v3 · Includes Uniplay and Open Headunit. Export source from Auto.\n"
                    + "© OpenStreetMap contributors · ODbL\n"
                    + "openstreetmap.org/copyright\n"
                    + "No traffic or verified gear data. Follow road signs."));
  }

  void put(String k, String v) {
    p.edit().putString(k, v).apply();
    render();
  }

  void number(String k, int v) {
    p.edit().putInt(k, v).apply();
    render();
  }

  void colors(String k) {
    select(
        "Colour",
        new String[] {"Ice", "Coral", "Pearl", "Slate", "Jade", "Gold"},
        i ->
            number(
                k,
                new int[] {0xff8ecfff, 0xfffa6564, 0xffececec, 0xff758296, 0xff52c8aa, 0xffebbf62}
                    [i]));
  }

  AlertDialog.Builder dialog(String s) {
    return new AlertDialog.Builder(this).setTitle(s).setNegativeButton("Cancel", null);
  }

  void info(String s, String text) {
    modal = dialog(s).setMessage(text).show();
  }

  interface Choice {
    void pick(int i);
  }

  interface Value {
    void enter(String s);
  }

  void select(String s, String[] items, Choice c) {
    modal =
        dialog(s)
            .setItems(
                items,
                (a, i) -> {
                  if (allowed()) c.pick(i);
                })
            .show();
  }

  EditText field(String hint, String value) {
    EditText e = new EditText(this);
    e.setSingleLine();
    e.setHint(hint);
    e.setText(value);
    e.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(72)});
    return e;
  }

  void input(String title, Value v) {
    EditText e = field(title, "");
    modal =
        dialog(title)
            .setView(e)
            .setPositiveButton(
                "Continue",
                (a, i) -> {
                  String s = e.getText().toString().trim();
                  if (allowed() && !s.isEmpty()) v.enter(s);
                })
            .show();
  }

  void welcome() {
    if (isFinishing() || m.active || m.speed > 0) return;
    LinearLayout b = box(true);
    b.setPadding(dp(20), 0, dp(20), 0);
    EditText driver = field("Driver name", p.getString("name", ""));
    AutoCompleteTextView model = new AutoCompleteTextView(this);
    model.setSingleLine();
    model.setHint("Search model or type vehicle and year");
    model.setText(p.getString("car", ""));
    model.setThreshold(1);
    model.setAdapter(
        new ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line, cars));
    model.setFilters(
        new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(60)});
    add(b, driver, -1, dp(52), 0);
    add(b, model, -1, dp(52), 0);
    Spinner palette = new Spinner(this);
    palette.setAdapter(
        new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, themes));
    palette.setSelection(p.getInt("theme", 1));
    Spinner style = new Spinner(this);
    style.setAdapter(
        new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {"Hatchback", "Sedan", "SUV", "Keep current body"}));
    style.setSelection(setup ? 0 : 3);
    LinearLayout options = box(false);
    add(options, palette, 0, -1, 1);
    add(options, style, 0, -1, 1);
    add(b, options, -1, dp(48), 0);
    CheckBox confirm = new CheckBox(this);
    confirm.setText("I am safely parked");
    add(b, confirm, -1, dp(48), 0);
    ScrollView sv = new ScrollView(this);
    sv.addView(b);
    modal = dialog("Welcome to AetherDrive").setView(sv).setPositiveButton("Start", null).show();
    modal
        .getButton(-1)
        .setOnClickListener(
            v -> {
              String who = driver.getText().toString().trim(),
                  what = model.getText().toString().trim();
              if (who.isEmpty() || what.isEmpty() || !confirm.isChecked()) {
                say("Enter driver and vehicle and confirm parking");
                return;
              }
              if (m.active || m.speed > 0 || (!setup && !allowed())) return;
              int styleIndex = style.getSelectedItemPosition();
              if (styleIndex >= 0 && styleIndex < 3)
                p.edit().putString("shape", Shape.types[styleIndex]).apply();
              p.edit()
                  .putInt("theme", Math.max(0, palette.getSelectedItemPosition()))
                  .putString("name", who)
                  .putString("car", what)
                  .apply();
              setup = false;
              modal.dismiss();
              render();
            });
  }

  void profiles() {
    int n = db.getInt("count", 1);
    String[] names = new String[n + 1];
    for (int i = 0; i < n; i++)
      names[i] = getSharedPreferences("profile" + i, 0).getString("name", "New driver");
    names[n] = "+ Add driver / vehicle";
    select(
        "Local profiles",
        names,
        i -> {
          saveTrip();
          link.close();
          player.clear();
          player.songs.clear();
          player.title = "Choose audio";
          db.edit().putInt("id", i).putInt("count", Math.max(i + 1, n)).apply();
          atlas.target = null;
          guidance.stop();
          onProfile();
          car.mesh=null;
          readBody(null);
          guidance.start();
          render();
          if (setup) welcome();
        });
  }

  void search() {
    if (atlas.roads == null) {
      pick("map");
      return;
    }
    select(
        "Offline streets · experimental",
        new String[] {"Find street", "Route to saved street", "Clear route", "Import region"},
        i -> {
          if (i == 2) {
            atlas.target = null;
            guidance.reset();
            atlas.update();
            atlas.invalidate();
            return;
          }
          if (i == 3) {
            pick("map");
            return;
          }
          if (i == 1) {
            destination(p.getString("dest", ""));
            return;
          }
          input(
              "Street name",
              s -> {
                ArrayList<String> matches = new ArrayList<>();
                for (String k : atlas.roads.index.keySet())
                  if (k.toLowerCase(Locale.ROOT).contains(s.toLowerCase(Locale.ROOT))
                      && matches.size() < 80) matches.add(k);
                if (matches.isEmpty()) say("No matching street");
                else
                  select(
                      "Choose a street · representative point",
                      matches.toArray(new String[0]),
                      j -> destination(matches.get(j)));
              });
        });
  }

  void destination(String s) {
    if (!atlas.roads.index.containsKey(s)) {
      say("No saved street in this region");
      return;
    }
    guidance.reset();
    atlas.origin = null;
    atlas.target = atlas.roads.index.get(s);
    p.edit().putString("dest", s).apply();
    atlas.update();
    page(1);
  }

  void launch(Intent i) {
    try {
      startActivity(i);
    } catch (Exception e) {
      say("Unavailable on this unit");
    }
  }

  void receiver(boolean apple) {
    if (!parked()) return;
    if (apple) {
      select("CarPlay · licensed equipment required", new String[]{
          "Open manufacturer receiver", "Choose or remove factory shortcut", "Requirements"},
          i -> {
            if (i==0) ReceiverApps.launch(this,true);
            if (i==1) ReceiverApps.choose(this,true);
            if (i==2) info("CarPlay","Only an authorized external receiver can provide CarPlay. A shortcut does not add compatibility.");
          });
      return;
    }
    select("Android Auto", new String[] {
        "Open manufacturer receiver", "Choose or remove factory shortcut", "Connection checklist",
        "Phone music library", "Experimental USB or Wi-Fi · credentials required",
        "Other installed receiver", "Export source and licenses"},
        choice -> {
          if (choice==0) ReceiverApps.launch(this,false);
          if (choice==1) ReceiverApps.choose(this,false);
          if (choice==2) connectionReport();
          if (choice==3) mediaLibrary();
          if (choice==4) { player.pause(); launch(new Intent(this, Projection.class)); }
          if (choice==5) externalReceiver();
          if (choice==6) exportSource();
        });
  }

  void connectionReport() {
    PackageManager pm = getPackageManager();
    android.hardware.usb.UsbManager usb = getSystemService(android.hardware.usb.UsbManager.class);
    String attached = "Unknown";
    try { if (usb != null) attached = String.valueOf(usb.getDeviceList().size()); }
    catch (RuntimeException ignored) {}
    info("Connection checklist", "USB host advertised   " + pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        + "\nAttached USB devices   " + attached
        + "\nBluetooth   " + pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)
        + "\nWi-Fi   " + pm.hasSystemFeature(PackageManager.FEATURE_WIFI)
        + "\nFactory shortcut   " + (ReceiverApps.resolve(this,false)!=null ? "Selected" : "Unset")
        + "\n\nConfirm Android Auto with the unit manufacturer. For USB use a data cable and the designated port. For wireless pair in Bluetooth settings and enable Wi-Fi. Hardware flags alone cannot confirm projection.");
  }

  void mediaLibrary() {
    if (!parked()) return;
    List<Uri> saved = AutoMusic.read(this);
    select("Shared on this device · " + saved.size() + " tracks",
        new String[]{"Select up to 80 local tracks for Android Auto", "Play saved tracks here",
            "Remove shared playlist", "How to connect"}, i -> {
          if (i==0) pick("sharedAudio");
          if (i==1) {
            if (saved.isEmpty()) { say("Select local tracks first"); return; }
            player.clear(); player.songs.clear(); player.songs.addAll(saved);
            player.index=0; player.next(0); page(2);
          }
          if (i==2) {
            AutoMusic.save(this,Collections.emptyList());
            say("Shared playlist removed");
          }
          if (i==3) info("Phone-side media",
              "Install on the phone and select local audio here. Android Auto on the phone handles projection to a compatible car over USB or wireless. A host may restrict sideloaded apps. All local profiles can use this playlist.");
        });
  }

  void exportSource() {
    try {
      startActivityForResult(
          new Intent(Intent.ACTION_CREATE_DOCUMENT)
              .setType("application/zip")
              .putExtra(Intent.EXTRA_TITLE, "AetherDrive-0.3.0-source.zip")
              .putExtra(Intent.EXTRA_LOCAL_ONLY, true),
          33);
    } catch (Exception e) {
      say("Document provider unavailable");
    }
  }

  void externalReceiver() {
    Intent i = getPackageManager().getLaunchIntentForPackage("com.andrerinas.headunitrevived");
    if (i == null) i = getPackageManager().getLaunchIntentForPackage("com.uniplay.receiver");
    if (i == null)
      info("Android Auto", "External handoff only. Open Headunit or Uniplay was not detected.");
    else launch(i);
  }

  static ComponentName component(ResolveInfo item) {
    return new ComponentName(item.activityInfo.packageName, item.activityInfo.name);
  }

  void apps() {
    PackageManager pm = getPackageManager();
    List<ResolveInfo> list =
        new ArrayList<>(
            pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
    list.sort(new ResolveInfo.DisplayNameComparator(pm));
    Set<String> pinned = new HashSet<>(p.getStringSet("favorites", Collections.emptySet()));
    list.sort(Comparator.comparing(a -> !pinned.contains(component(a).flattenToString())));
    String[] names = new String[list.size()];
    for (int i = 0; i < list.size(); i++)
      names[i] = (pinned.contains(component(list.get(i)).flattenToString()) ? "★  " : "")
          + list.get(i).loadLabel(pm).toString();
    select(
        "Applications",
        names,
        i -> {
          ComponentName app = component(list.get(i));
          String id = app.flattenToString();
          select(names[i], new String[]{"Launch", pinned.contains(id) ? "Unpin" : "Pin to top"},
              action -> {
                if (action == 0) launch(Intent.makeMainActivity(app));
                else {
                  if (!pinned.remove(id)) pinned.add(id);
                  p.edit().putStringSet("favorites", pinned).apply();
                  apps();
                }
              });
        });
  }

  void obd() {
    if (!allowed()) return;
    if (Build.VERSION.SDK_INT >= 31
        && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
      requestPermissions(new String[] {"android.permission.BLUETOOTH_CONNECT"}, 9);
      return;
    }
    try {
      BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
      if (a == null || !a.isEnabled()) {
        say("Bluetooth unavailable or off");
        return;
      }
      ArrayList<BluetoothDevice> list = new ArrayList<>(a.getBondedDevices());
      String[] names = new String[list.size()];
      for (int i = 0; i < names.length; i++)
        names[i] = list.get(i).getName() + " · " + list.get(i).getAddress();
      if (names.length == 0) say("Pair an ELM327 in Bluetooth settings first");
      else select("Paired ELM327 only", names, i -> link.start(list.get(i)));
    } catch (Exception e) {
      say("Cannot access Bluetooth");
    }
  }

  void report() {
    ActivityManager am = getSystemService(ActivityManager.class);
    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
    am.getMemoryInfo(mi);
    PackageManager pm = getPackageManager();
    android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
    String s =
        Build.MODEL
            + "  ·  Android "
            + Build.VERSION.RELEASE
            + "  ·  "
            + Arrays.toString(Build.SUPPORTED_ABIS)
            + "\n"
            + mi.totalMem / 1048576
            + " MiB  ·  "
            + dm.widthPixels
            + " × "
            + dm.heightPixels
            + "  ·  GLES "
            + am.getDeviceConfigurationInfo().getGlEsVersion()
            + "\n";
    for (String k :
        new String[] {
          "location.gps",
          "sensor.accelerometer",
          "sensor.gyroscope",
          "usb.host",
          "bluetooth",
          "wifi"
        }) s += k + "   " + pm.hasSystemFeature("android.hardware." + k) + "\n";
    info("Diagnostics", s + m.source + "   " + m.state + "\n" + link.display(time()));
  }

  void pick(String action) {
    fileAction = action;
    boolean audio = action.equals("audio") || action.equals("sharedAudio");
    try {
      startActivityForResult(
          new Intent(Intent.ACTION_OPEN_DOCUMENT)
              .addCategory(Intent.CATEGORY_OPENABLE)
              .setType(audio ? "audio/*" : "*/*")
              .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, audio)
              .putExtra(Intent.EXTRA_LOCAL_ONLY, true),
          18);
    } catch (Exception e) {
      say("File picker unavailable");
    }
  }

  protected void onActivityResult(int code, int result, Intent data) {
    super.onActivityResult(code, result, data);
    if (code == 34 && result == RESULT_OK && data != null && data.getData() != null
        && "content".equals(data.getData().getScheme())) {
      SharedPreferences source = p;
      worker.execute(() -> {
        try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
          out.write(ProfileBackup.encode(source));
        } catch (Exception e) { h.post(() -> say("Profile export failed")); return; }
        h.post(() -> say("Profile saved"));
      });
      return;
    }
    if (code == 33
        && result == RESULT_OK
        && data != null
        && data.getData() != null
        && "content".equals(data.getData().getScheme())) {
      worker.execute(
          () -> {
            try (InputStream in = getAssets().open("source.zip");
                OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
              byte[] chunk = new byte[32768];
              int n;
              while ((n = in.read(chunk)) != -1) out.write(chunk, 0, n);
              h.post(() -> say("Source exported"));
            } catch (Exception e) {
              h.post(() -> say("Export failed"));
            }
          });
      return;
    }
    if (code != 18 || result != RESULT_OK || data == null || m.active || m.speed > 0) return;
    Uri u = data.getData();
    if ("profile".equals(fileAction) && u != null && "content".equals(u.getScheme())) {
      worker.execute(() -> {
        try (InputStream in = getContentResolver().openInputStream(u)) {
          byte[] bytes = ProfileBackup.read(in);
          h.post(() -> {
            if (isDestroyed() || isFinishing() || m.active || m.speed > 0) return;
            try {
              int id = db.getInt("count", 1);
              ProfileBackup.restore(bytes, getSharedPreferences("profile" + id, 0));
              db.edit().putInt("count", id + 1).apply();
              say("Restored · select the new driver in Garage");
            } catch (Exception e) { say("Invalid driver backup"); }
          });
        } catch (Exception e) { h.post(() -> say("Cannot read driver backup")); }
      });
      return;
    }
    if (fileAction == null) return;
    if (fileAction.equals("audio") || fileAction.equals("sharedAudio")) {
      List<Uri> chosen = new ArrayList<>();
      ClipData clips = data.getClipData();
      if (clips != null)
        for (int i = 0; i < Math.min(500, clips.getItemCount()); i++) {
          Uri v = clips.getItemAt(i).getUri();
          if (v != null && "content".equals(v.getScheme())) chosen.add(v);
        }
      else if (u != null && "content".equals(u.getScheme())) chosen.add(u);
      if (chosen.isEmpty()) return;
      if (fileAction.equals("sharedAudio")) {
        int count = AutoMusic.save(this,chosen);
        say(count==0 ? "Provider did not grant persistent access" : count+" of "+chosen.size()+" tracks saved");
        return;
      }
      player.clear();
      player.songs.clear();
      player.songs.addAll(chosen);
      player.index = 0;
      player.next(0);
    } else if (u != null && "content".equals(u.getScheme())) {
      if (fileAction.equals("map")) load(u);
      if (fileAction.equals("glb")) readBody(u);
      if (fileAction.equals("body"))
        worker.execute(
            () -> {
              try {
                String value =
                    new String(
                            Roads.checked(
                                Roads.bytes(getContentResolver().openInputStream(u), 256)),
                            "UTF-8")
                        .trim();
                new Shape(value);
                h.post(
                    () -> {
                      if (!m.active && m.speed <= 0) put("shape", value);
                    });
              } catch (Exception e) {
                h.post(() -> say("Invalid body file"));
              }
            });
    }
  }

  boolean due() {
    long date=p.getLong("service",0);
    return date>0 && System.currentTimeMillis()>=date;
  }

  void serviceDate(){
    Calendar day=Calendar.getInstance();
    DatePickerDialog picker=new DatePickerDialog(this,(view,y,m,d)->{
      if(!allowed())return;
      day.clear();day.set(y,m,d);
      p.edit().putLong("service",day.getTimeInMillis()).apply();
      page(3);
    },day.get(Calendar.YEAR),day.get(Calendar.MONTH),day.get(Calendar.DAY_OF_MONTH));
    modal=picker;
    picker.show();
  }

  File bodyFile(){return new File(getFilesDir(),"driver-"+profile+".glb");}

  void readBody(Uri uri){
    int version=++bodyVersion;
    File file=bodyFile();
    if(uri==null && !file.exists())return;
    worker.execute(()->{
      try{
        byte[] raw=Roads.bytes(uri==null ? new FileInputStream(file)
            :getContentResolver().openInputStream(uri),BodyMesh.LIMIT);
        BodyMesh mesh=new BodyMesh(raw);
        File temp=uri==null?null:File.createTempFile("body",".tmp",getFilesDir());
        if(temp!=null)try(FileOutputStream out=new FileOutputStream(temp)){
          out.write(raw);out.getFD().sync();
        }
        h.post(()->{
          if(isDestroyed() || version!=bodyVersion || (uri!=null && (m.active || m.speed>0))){
            if(temp!=null)temp.delete();
            return;
          }
          if(temp!=null && !temp.renameTo(file)){temp.delete();say("Cannot save model");return;}
          car.mesh=mesh;car.requestRender();
          if(uri!=null)say("Static GLB body loaded");
        });
      }catch(Exception e){h.post(()->say("Unsupported GLB · check geometry and size"));}
    });
  }

  boolean readingMap;

  void load(Uri uri) {
    if (readingMap) return;
    readingMap = true;
    worker.execute(
        () -> {
          try {
            File file = new File(getFilesDir(), "local.map");
            byte[] data = null;
            final Roads roads;
            if (uri == null && !file.exists()) {
              roads = new Roads(getAssets().open("region.bin"));
            } else {
              data =
                  Roads.bytes(
                      uri == null
                          ? new FileInputStream(file)
                          : getContentResolver().openInputStream(uri),
                      4000000);
              roads = new Roads(data);
            }
            if (uri != null) {
              File tmp = new File(getFilesDir(), "import.tmp");
              try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(data);
                out.getFD().sync();
              }
              if (!tmp.renameTo(file)) throw new IOException();
            }
            h.post(
                () -> {
                  atlas.target = null;
                  guidance.reset();
                  readingMap = false;
                  atlas.roads = roads;
                  atlas.update();
                  atlas.invalidate();
                  if (uri != null) say("Loaded " + roads.index.size() + " named streets");
                });
          } catch (Exception e) {
            h.post(
                () -> {
                  readingMap = false;
                  atlas.invalidate();
                  say("Cannot read region · check file and checksum");
                });
          }
        });
  }

  public void onBackPressed() {
    if (page != 0) page(0);
    else super.onBackPressed();
  }
}
