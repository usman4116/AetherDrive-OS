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
  boolean hadGps, portrait;
  Location preview;
  String fixNote="";
  long lastListen;
  TextView adapterStatus, gpsText, playButton, elapsed;
  SeekBar progress;
  boolean scrubbing;
  final ArrayList<TextView> buttons=new ArrayList<>();
  int[] destinations={0,1,2,5,6,7,3,8,4};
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
    TextView v=btn(s,fn);
    v.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
    v.setPadding(dp(18),dp(10),dp(14),dp(10));
    v.setSingleLine(false);v.setMaxLines(3);
    v.setBackground(tile(light?0xfff9fbff:Color.rgb(Color.red(panel)+9,Color.green(panel)+9,Color.blue(panel)+10),12));
    add(b,v,-1,-2,0);
    ((LinearLayout.LayoutParams)v.getLayoutParams()).setMargins(dp(12),dp(3),dp(12),dp(3));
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
    IntentFilter power = new IntentFilter(Intent.ACTION_SCREEN_OFF);
    power.addAction(Intent.ACTION_SCREEN_ON);
    power.addAction(Intent.ACTION_POWER_CONNECTED);
    registerReceiver(wake,power);
    render();
    root.postDelayed(
        () -> {
          if (!isDestroyed()) load(null);
        },
        350);
    if(!allowed())beginSetup();
    else if(!p.contains("brand"))Welcome.choose(this,true);
    else Welcome.show(this,true);
  }

  Dialog intro;
  boolean wasAsleep,drivingBefore;
  TextView alternateButton;
  final BroadcastReceiver wake = new BroadcastReceiver(){
    public void onReceive(Context context,Intent event){
      if(Intent.ACTION_SCREEN_OFF.equals(event.getAction()))wasAsleep=true;
      else {
        if(Intent.ACTION_POWER_CONNECTED.equals(event.getAction()) && p.getBoolean("powerWelcome",false))
          wasAsleep=true;
        if(running)welcomeOnWake();
      }
    }
  };
  void welcomeOnWake(){
    if(!wasAsleep)return;
    wasAsleep=false;
    if(allowed() && page==0 && intro==null && (modal==null || !modal.isShowing()))
      Welcome.show(this,false);
  }

  void beginSetup(){
    if (!fine() && !db.getBoolean("asked",false)) {
      db.edit().putBoolean("asked",true).apply();
      requestPermissions(
          new String[] {
            "android.permission.ACCESS_COARSE_LOCATION", "android.permission.ACCESS_FINE_LOCATION"
          },
          7);
    } else if (setup) welcome();
  }

  boolean fine() {
    return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
  }

  public void onRequestPermissionsResult(int code, String[] names, int[] results) {
    super.onRequestPermissionsResult(code, names, results);
    if (code == 7) {
      unlisten();listen();
      if (setup && page==0) welcome();
    }
    if(code==9){
      if(results.length>0 && results[0]==0)obd();
      else say("Allow Nearby devices in Android app settings to list paired adapters.");
    }
  }

  boolean coarse() {return checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION")==0;}
  boolean enabled(String source) {
    try { return gps!=null && gps.isProviderEnabled(source); } catch(RuntimeException e){return false;}
  }
  void unlisten(){
    if(gps!=null && registered)try {gps.removeUpdates(this);} catch(RuntimeException ignored){}
    registered=false;
  }
  void listen() {
    if(registered || gps==null || (!fine()&&!coarse()))return;
    lastListen=time();
    for(String source:new String[]{"gps","fused","network","passive"}){
      if(source.equals("gps")&&!fine())continue;
      try{
        if(!gps.getAllProviders().contains(source))continue;
        gps.requestLocationUpdates(source,1000,0,this);
        registered=true;
        Location recent=gps.getLastKnownLocation(source);
        if(recent!=null && recent.hasAccuracy() && newer(recent))preview=recent;
      }catch(RuntimeException ignored){}
    }
  }
  boolean newer(Location loc){
    long age=time()-loc.getElapsedRealtimeNanos()/1000000;
    return age>=0 && age<=120000 && (preview==null || preview.getElapsedRealtimeNanos()<loc.getElapsedRealtimeNanos());
  }
  String gpsSummary(){
    if(m.fresh(time(),m.fix))return "GPS ±"+Math.round(m.acc)+" m";
    if(!coarse()&&!fine())return "Location permission off";
    if(!enabled("gps")&&!enabled("network")&&!enabled("fused"))return "Location off";
    if(!fine())return "Approximate only";
    if(preview!=null && time()-preview.getElapsedRealtimeNanos()/1000000<=120000)
      return "Recent ±"+Math.round(preview.getAccuracy())+" m";
    return fixNote.isEmpty()?"Acquiring GPS":fixNote;
  }
  void retryGps(){
    unlisten();fixNote="";
    if(!fine())requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},7);
    else {listen();say("Location restarted · take the phone outside for a precise fix");}
  }

  protected void onResume() {
    super.onResume();
    running = true;
    welcomeOnWake();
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
    unlisten();
    super.onPause();
  }

  protected void onDestroy() {
    unregisterReceiver(wake);
    if(intro!=null){Dialog previous=intro;intro=null;previous.dismiss();}
    link.close();
    player.close();
    guidance.stop();
    worker.shutdownNow();
    super.onDestroy();
  }

  void saveTrip() {
    p.edit().putBoolean("trip", m.active).putFloat("meters", (float) m.meters).apply();
  }

  public void onProviderEnabled(String provider) {fixNote="";}

  public void onProviderDisabled(String provider) {
    if (!provider.equals("gps") && enabled("gps")) return;
    m.fix = -1;
    m.gps = -1;
    refresh();
  }

  public void onStatusChanged(String s, int i, Bundle b) {}

  // Some API 30 emulator GPS fixes put Unix time in the elapsed-time field.
  // Translate only current epoch values. Never re-stamp old samples as new.
  static long gpsElapsed(long stamp, long uptime, long wall) {
    if (stamp <= uptime || stamp < 1000000000000L) return stamp;
    long age = wall - stamp;
    return age >= 0 && age <= 3500 && age <= uptime ? uptime - age : -1;
  }

  public void onLocationChanged(Location l) {
    long raw = l.getElapsedRealtimeNanos()/1000000;
    if (raw > time() && "gps".equals(l.getProvider())) {
      long elapsed = gpsElapsed(raw, time(), System.currentTimeMillis());
      if (elapsed < 0 || elapsed > time()) { fixNote="GPS time invalid"; return; }
      l = new Location(l);
      l.setElapsedRealtimeNanos(elapsed*1000000);
    }
    if(!l.hasAccuracy() || !(l.getAccuracy()>0))return;
    if(newer(l)){ preview=l;atlas.invalidate(); }
    if(!fine()||l.getAccuracy()>25 || ("network".equals(l.getProvider())&&!l.hasSpeed())){
      fixNote="Weak location";return;
    }
    if(!"gps".equals(l.getProvider()) && m.fresh(time(),m.fix) && l.getAccuracy()>m.acc)return;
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

  boolean measuredParked() {
    return m.state == Motion.State.ESTIMATED_PARKED
        && m.fresh(time(), m.last)
        && m.speed == 0
        && (m.source.equals("OBD") ? m.fresh(time(), m.vehicle) : m.fresh(time(), m.fix));
  }

  // Browsing is possible before the first trip, even on a Wi-Fi-only tablet.
  // Unknown location never becomes a measured parked or zero-speed reading.
  boolean allowed() {return !m.active && m.speed<=0 && !(m.fresh(time(),m.vehicle) && m.obd>0)
      && !(m.fresh(time(),m.fix) && m.gps>0);}
  boolean parked() {
    if(allowed())return true;
    if(m.active && m.speed<=0 && !movingRecently())endTripDialog();
    else say("Driving lock · keep controls closed while moving");
    return false;
  }
  long lastMotion=-1;
  AlertDialog endDialog;
  boolean movingRecently(){return lastMotion>=0 && time()-lastMotion<15000;}
  void endTripDialog(){
    if(endDialog!=null && endDialog.isShowing())return;
    endDialog=dialog("Trip still active").setMessage("Only end this trip once safely parked. A signal loss or traffic stop does not confirm parking.")
      .setPositiveButton("Parked · end trip",(a,i)->{
        if(m.speed>0||movingRecently())return;
        record("Trip ended manually · "+Math.round(m.meters)+" m");
        m.lastTrip=m.meters;m.meters=0;m.active=false;m.still=-1;saveTrip();refresh();
      }).show();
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
    if(m.speed>0){lastMotion=now;if(endDialog!=null)endDialog.dismiss();}
    if(running && now-lastListen>20000 && !m.fresh(now,m.fix) && (fine()||coarse())){
      unlisten();listen();
    }
    if (was && !m.active) record("Trip · " + Math.round(m.lastTrip) + " m");
    if (was != m.active || now - lastSave > 5000) {
      saveTrip();
      lastSave = now;
    }
    if(!allowed() && intro!=null)intro.dismiss();
    if (!allowed() && (!setup || m.active || m.speed > 0)) {
      if (modal != null) modal.dismiss();
      if (page > 2) page(0);
    }
    boolean gpsOk = m.fresh(now, m.fix);
    String signal=gpsSummary();
    String clock=new SimpleDateFormat("HH:mm",Locale.US).format(new Date());
    updateLabel(status,clock+"   ·   "+signal+(hot?"   ·   Lite":"")+(due()&&allowed()?"   ·   Service due":""));
    if(adapterStatus!=null)updateLabel(adapterStatus,link.connected?link.display(now):link.status.equals("OBD offline")?"No adapter selected · optional":link.status);
    if(gpsText!=null)updateLabel(gpsText,signal+"  ·  "+(fine()?"Precise permission":"Precise access needed"));
    boolean miles = p.getBoolean("mph", false);
    updateLabel(speed, m.speed < 0 ? "—" : String.valueOf(Math.round(m.speed * (miles ? .621371 : 1))));
    updateLabel(label,m.speed<0 ? (m.active?"Trip active · signal lost":"Speed unavailable")
        :m.source+"   ·   "+(m.state==Motion.State.MOVING_DIRECTION_UNKNOWN?"Moving":m.state.toString().replace('_',' ').toLowerCase(Locale.ROOT)));
    updateLabel(vehicle,p.getString("car", "Choose vehicle") + "   ·   "
        + (car.mesh==null ? "Generic "+car.shape.name : "Imported GLB"));
    if(!allowed() && atlas.browsing)atlas.center();
    if(m.speed>=3 && !drivingBefore && atlas.target!=null)atlas.center();
    drivingBefore=m.speed>=3;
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
    if(alternateButton!=null)alternateButton.setVisibility(atlas.alternate==null?View.GONE:View.VISIBLE);
    updateLabel(guide,
        atlas.cue.isEmpty()
            ? "OFFLINE    /    "
                + (atlas.roads == null ? (readingMap ? "LOADING" : "NO REGION") : "SEARCH STREETS")
            : atlas.cue);
    long minutes=atlas.path==null ? 0 : Atlas.minutes(atlas.remaining,m.speed);
    updateLabel(details,atlas.target!=null ? (minutes>0?"~"+minutes+" min   ·   ":"")+atlas.destination : minutes>0 ? "~"+minutes+" min at current speed" :
        gpsOk ? String.format(Locale.US,"%.5f, %.5f   ·   %.1f %s",m.lat,m.lon,m.meters/(miles?1609.344:1000),miles?"mi":"km")
        :atlas.roads==null?"Offline map":atlas.previewing()?"Approximate position · no live speed":atlas.target!=null?"Street preview · waiting for precise location":atlas.region+"  ·  Browse offline");
    if(page==2 && track!=null){
      updateLabel(track,player.title);
      int at=player.ready?player.mp.getCurrentPosition():0,total=player.ready?Math.max(0,player.mp.getDuration()):0;
      if(!scrubbing){progress.setMax(Math.max(1,total));progress.setProgress(at);}
      updateLabel(elapsed,stamp(at)+"   /   "+stamp(total));
      updateLabel(playButton,player.ready&&player.mp.isPlaying()?"Pause":"Play");
    }
  }

  String stamp(int ms){return String.format(Locale.US,"%d:%02d",ms/60000,(ms/1000)%60);}
  GradientDrawable tile(int color,int radius){
    GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
  }

  public void onConfigurationChanged(android.content.res.Configuration config){
    super.onConfigurationChanged(config);
    int current=page;render();if(current<=2||allowed())page(current);
  }

  void themes(){
    select("Dashboard style",themes,i->{
      p.edit().putBoolean("night",false).putInt("theme",i).apply();render();
    });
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
    portrait=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_PORTRAIT;
    TextView logo=btn("AETHER",()->{if(parked())themes();});
    logo.setLetterSpacing(.14f);logo.setTextSize(13);
    add(top,logo,-2,-1,0);
    add(top,status=txt("",12),0,-1,1);
    add(top,btn("GPS",()->{if(parked())page(9);}),-2,-1,0);
    add(root,top,-1,dp(48),0);
    LinearLayout center=box(portrait);
    add(root,center,-1,0,1);
    left=box(true);right=box(true);
    right.setBackground(tile(panel,18));right.setClipToOutline(true);
    add(center,left,portrait?-1:0,portrait?0:-1,portrait?42:41);
    add(center,right,portrait?-1:0,portrait?0:-1,portrait?58:59);
    ((LinearLayout.LayoutParams)right.getLayoutParams()).setMargins(dp(6),0,dp(6),dp(3));
    add(left,name=txt("Welcome, "+p.getString("name","driver"),16),-1,dp(25),0);
    name.setTypeface(Typeface.DEFAULT_BOLD);
    add(left,vehicle=txt("",12),-1,dp(21),0);
    LinearLayout cockpit=box(!portrait);
    add(left,cockpit,-1,0,1);
    speed=new Dial(this);
    add(cockpit,speed,portrait?0:-1,portrait?-1:0,portrait?46:52);
    add(cockpit,car,portrait?0:-1,portrait?-1:0,portrait?54:48);
    add(left,label=txt("",12),-1,dp(25),0);label.setTextColor(accent);
    dock=box(false);buttons.clear();
    LinearLayout second=portrait?box(false):dock;
    String[] items={"Home","Map","Music","Auto","OBD","Phone","Garage","Apps","Settings"};
    for(int i=0;i<items.length;i++){
      int dest=destinations[i];
      TextView item=btn(items[i],()->{
        if(dest>2&&!parked())return;
        if(dest==8)apps();else page(dest);
      });
      item.setTextSize(portrait?12:13);item.setPadding(0,0,0,0);item.setMinWidth(0);
      buttons.add(item);
      add(i<5?dock:second,item,0,-1,1);
    }
    add(root,dock,-1,dp(49),0);
    if(portrait)add(root,second,-1,dp(48),0);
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
    left.setVisibility(n==0?View.VISIBLE:View.GONE);
    for(int i=0;i<buttons.size();i++){
      TextView item=buttons.get(i);
      boolean current=n==destinations[i];
      item.setSelected(current);
      item.setTextColor(current?bg:ink);
      item.setBackground(current?tile(accent,14):null);
    }
    adapterStatus=gpsText=null;
    scrubbing=false;
    alternateButton=null;
    right.removeAllViews();
    if (n < 2) {
      LinearLayout header = box(false);
      add(right, header, -1, dp(48), 0);
      if(atlas.target!=null){
        guide.setSingleLine(false);guide.setMaxLines(2);
        add(right,guide,-1,dp(48),0);
        add(header,btn("Route",()->{atlas.browsing=false;atlas.overview=true;atlas.invalidate();}),0,-1,1);
        alternateButton=btn("Swap",atlas::swapRoute);
        alternateButton.setTextColor(light?0xff6545b5:0xffbcabff);
        alternateButton.setVisibility(atlas.alternate==null?View.GONE:View.VISIBLE);
        add(header,alternateButton,-2,-1,0);
        add(header,btn("End",()->{if(parked()){atlas.target=null;guidance.reset();atlas.update();atlas.center();page(n);}}),-2,-1,0);
      }else{
        guide.setSingleLine();add(header,guide,0,-1,1);
      }
      if(n==1)add(header,btn("Center",atlas::center),-2,-1,0);
      add(
          header,
          btn(
              "−",
              () -> {
                atlas.overview=false;atlas.zoom = Math.max(.1f, atlas.zoom / 1.7f);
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
                atlas.overview=false;atlas.zoom = Math.min(24, atlas.zoom * 1.7f);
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
    if(n==5){autoPage(b);return;}
    if(n==6){obdPage(b);return;}
    if(n==7){phonePage(b);return;}
    if(n==9){gpsPage(b);return;}
    if (n == 2) {
      add(b,track=txt(player.title,18),-1,dp(46),0);
      row(b,"Open audio playlist",()->{if(parked())pick("audio");});
      LinearLayout controls=box(false);
      add(b,controls,-1,dp(54),0);
      key(controls,"Previous",()->player.next(-1));
      key(controls,"−15 s",()->player.skip(-15000));
      playButton=btn("Play",()->{
        if(player.songs.isEmpty()){if(parked())pick("audio");}
        else if(player.ready&&player.mp.isPlaying())player.pause();
        else if(player.ready)player.play();else player.next(0);
      });
      playButton.setBackground(tile(accent,18));playButton.setTextColor(bg);
      add(controls,playButton,0,dp(48),1);
      key(controls,"+15 s",()->player.skip(15000));
      key(controls,"Next",()->player.next(1));
      progress=new SeekBar(this);
      progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
        public void onProgressChanged(SeekBar s,int value,boolean user){}
        public void onStartTrackingTouch(SeekBar s){scrubbing=true;}
        public void onStopTrackingTouch(SeekBar s){scrubbing=false;if(player.ready)player.skip(s.getProgress()-player.mp.getCurrentPosition());}
      });
      add(b,progress,-1,dp(42),0);
      add(b,elapsed=txt("0:00",12),-1,dp(22),0);
      row(b,"Queue  ·  "+player.songs.size()+" tracks",()->{
        if(!parked())return;
        if(player.songs.isEmpty()){pick("audio");return;}
        String[] labels=new String[player.songs.size()];
        for(int j=0;j<labels.length;j++)labels[j]=player.label(player.songs.get(j));
        select("Play track",labels,i->{player.index=i;player.next(0);});
      });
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
      row(b,"Car brand   ·   "+p.getString("brand","Choose"),()->Welcome.choose(this,false));
      row(b,"Startup logo",()->{
        if(!p.contains("brand")){Welcome.choose(this,false);return;}
        select("Logo for "+p.getString("brand",""),new String[]{"Choose a local image","Restore default"},i->{
          if(i==0)pick("badge");
          else {p.edit().remove("badge").apply();Welcome.show(this,false);}
        });
      });
      row(b,"Welcome on charging power   ·   "+(p.getBoolean("powerWelcome",false)?"On":"Off"),()->{
        p.edit().putBoolean("powerWelcome",!p.getBoolean("powerWelcome",false)).apply();
        page(3);
        say("Uses charging power while Home is open. Ignition is not measured.");
      });
      row(b,"Preview startup",()->{if(p.contains("brand"))Welcome.show(this,false);else Welcome.choose(this,false);});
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
    row(b,"Location & GPS",()->page(9));
    row(b,"OBD connection",()->page(6));
    row(b, "AMOLED 19:00–06:00   /   " + (p.getBoolean("night", false) ? "On" : "Off"),
        () -> {
          if (!parked()) return;
          p.edit().putBoolean("night", !p.getBoolean("night", false)).apply();
          render();
        });
    row(
        b,
        "Theme   /   " + themes[p.getInt("theme", 1)],
        this::themes);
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
                "AetherDrive Mobile 0.4 · AetherSync Technology",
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
    model.setText(p.getString("car", p.getString("brand","")));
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
          player.setQueue(Collections.emptyList(),null);
          player.title = "Choose audio";
          db.edit().putInt("id", i).putInt("count", Math.max(i + 1, n)).apply();
          atlas.target = null;
          guidance.stop();
          onProfile();
          car.mesh=null;
          readBody(null);
          guidance.start();
          render();
          if(!p.contains("brand"))Welcome.choose(this,true);else Welcome.show(this,true);
        });
  }

  void search() {
    if (atlas.roads == null) {
      if(readingMap){say("Opening streets…");return;}
      pick("map");
      return;
    }
    select(
        "Destination",
        new String[] {"Find street or place", "Last destination", "Clear route", "Import region", "How to drop a pin"},
        i -> {
          if(i==4){info("Drop a pin","While parked, zoom in and hold a point on the map to route to the nearest mapped road. Use Route for the whole trip or Center to follow your location.");return;}
          if (i == 2) {
            atlas.target = null;
            guidance.reset();
            atlas.update();
            atlas.invalidate();page(1);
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
              "Street or place name",
              s -> {
                ArrayList<String> matches = new ArrayList<>();
                for (String k : atlas.roads.index.keySet())
                  if (k.toLowerCase(Locale.ROOT).contains(s.toLowerCase(Locale.ROOT))
                      && (matches.size() < 80 || k.equalsIgnoreCase(s))) {
                    if(k.equalsIgnoreCase(s))matches.add(0,k);else matches.add(k);
                  }
                if (matches.isEmpty()) say("No match. Hold a point on the map to drop a pin.");
                else
                  select(
                      "Choose destination · nearest mapped road",
                      matches.toArray(new String[0]),
                      j -> destination(matches.get(j)));
              });
        });
  }

  void destination(String s) {
    if (!atlas.roads.index.containsKey(s)) {
      say("No saved destination in this region");
      return;
    }
    atlas.start(atlas.roads.index.get(s),s);
    p.edit().putString("dest", s).apply();
  }

  void launch(Intent i) {
    try {
      startActivity(i);
    } catch (Exception e) {
      say("Unavailable on this unit");
    }
  }

  void headline(LinearLayout box,String title,String copy){
    TextView heading=txt(title,21);heading.setTypeface(Typeface.DEFAULT_BOLD);heading.setTextColor(accent);
    add(box,heading,-1,dp(48),0);
    TextView note=txt(copy,14);note.setSingleLine(false);note.setPadding(dp(18),0,dp(18),dp(10));
    add(box,note,-1,-2,0);
  }

  void autoPage(LinearLayout b){
    boolean installed=false;
    try { installed=getPackageManager().getApplicationInfo(AutoMusic.HOST,0).enabled; }
    catch(Exception ignored){}
    headline(b,"Android Auto",installed?"Android Auto detected on this phone. Connect to a compatible car, then select AetherDrive Mobile in the car’s media apps.":"Phone host not detected. Check Android Auto in Android settings. In a car, use the manufacturer’s receiver.");
    row(b,"Open Android Auto settings",this::autoSettings);
    row(b,"Choose music for Android Auto",this::mediaLibrary);
    row(b,"USB setup",()->info("USB connection","Park first. Connect the phone to the car’s Android Auto USB data port. Unlock the phone and approve the prompts. Choose Android Auto on the vehicle screen. Charging alone does not establish a connection."));
    row(b,"Wireless setup",()->select("Pair with a wireless Android Auto receiver",new String[]{"Open Bluetooth settings","Open Wi-Fi settings","Pairing steps"},i->{
      if(i==2)info("Pairing","Turn on Bluetooth, Wi-Fi and location on the phone. Start pairing on the car, confirm the same code on both screens and accept the Android Auto prompt. The car must support wireless projection.");
      else launch(new Intent(i==0?Settings.ACTION_BLUETOOTH_SETTINGS:Settings.ACTION_WIFI_SETTINGS));
    }));
    row(b,"Open car receiver",()->ReceiverApps.launch(this));
    row(b,"Choose car receiver shortcut",()->ReceiverApps.choose(this));
    row(b,"Check hardware",this::connectionReport);
    row(b,"Experimental receiver · credentials required",()->{
      player.pause();launch(new Intent(this,Projection.class));
    });
    row(b,"Other installed receiver",this::externalReceiver);
    row(b,"Export source and licenses",this::exportSource);
  }

  void autoSettings(){
    Intent preferences=new Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(AutoMusic.HOST);
    try {startActivity(preferences);return;} catch(RuntimeException ignored){}
    try {
      getPackageManager().getApplicationInfo(AutoMusic.HOST,0);
      launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+AutoMusic.HOST)));
    }catch(Exception e){info("Phone setup","Search Android settings for Android Auto. A compatible phone and car receiver are required. This app cannot enable projection on an unsupported stereo.");}
  }

  void obdPage(LinearLayout b){
    headline(b,"OBD connection","Optional Bluetooth Classic ELM327 adapter. You can use the dashboard, maps and music without one.");
    add(b,adapterStatus=txt(link.connected?link.display(time()):"No adapter selected · optional",15),-1,dp(36),0);
    row(b,"1   Pair in Bluetooth settings",()->launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
    row(b,"2   Connect a paired ELM327",this::obd);
    row(b,"3   Check live readings",()->info("Readings",link.display(time())+"\nSpeed source   "+m.source+"\n"+(m.fresh(time(),m.vehicle)?"Adapter speed   "+Math.round(m.obd)+" km/h":"No recent speed from the adapter")));
    row(b,"Disconnect and use GPS only",()->{link.close();m.onlyGps=true;p.edit().putBoolean("only",true).apply();refresh();say("GPS only");});
    row(b,"Where do I start?",()->info("Bluetooth OBD setup","With the car parked, plug your compatible adapter into the diagnostic socket and follow its power instructions. Pair it in Android using the code supplied by its manufacturer. Return here and select the paired adapter. Only read-only speed, RPM and coolant requests are sent. BLE and Wi-Fi adapters are unsupported."));
  }

  void phonePage(LinearLayout b){
    headline(b,"Phone","Use your phone’s dialer or connect the car’s Bluetooth hands-free system.");
    row(b,"Open dialer",()->launch(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"))));
    row(b,"Find a contact",()->launch(new Intent(Intent.ACTION_VIEW,android.provider.ContactsContract.Contacts.CONTENT_URI)));
    row(b,"Bluetooth hands-free setup",()->launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
  }

  void gpsPage(LinearLayout b){
    headline(b,"Location & GPS","Allow precise location while using the app. Turn on Location and try outdoors with a clear view of the sky.");
    add(b,gpsText=txt(gpsSummary(),14),-1,dp(42),0);
    row(b,"Request precise location / retry",this::retryGps);
    row(b,"Turn on device location",()->launch(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
    row(b,"App permissions",()->launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
    row(b,"Browse the offline map",()->page(1));
    row(b,"Location diagnostics",()->info("Location providers","GPS   "+enabled("gps")+"\nFused   "+enabled("fused")+"\nNetwork   "+enabled("network")+"\nListening   "+registered+"\n"+gpsSummary()+"\nA recent or approximate reading only centers the map. Live speed requires a fresh accurate reading."));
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
        + "\nFactory shortcut   " + (ReceiverApps.resolve(this)!=null ? "Selected" : "Unset")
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
            player.setQueue(saved,null); player.next(0); page(2);
          }
          if (i==2) {
            AutoMusic.save(this,Collections.emptyList());
            say("Shared playlist removed");
          }
          if (i==3) info("Phone-side media",
              "Install on the phone and select local audio here. Android Auto on the phone handles projection to a compatible car over USB or wireless. Check Customize launcher in Android Auto settings. Google may hide sideloaded media apps. All local profiles can use this playlist.");
        });
  }

  void exportSource() {
    try {
      startActivityForResult(
          new Intent(Intent.ACTION_CREATE_DOCUMENT)
              .setType("application/zip")
              .putExtra(Intent.EXTRA_TITLE, "AetherDrive-0.4.0-source.zip")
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
      else select("Paired ELM327 only", names, i -> {m.onlyGps=false;p.edit().putBoolean("only",false).apply();link.start(list.get(i));});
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
              .setType(audio ? "audio/*" : action.equals("badge")?"image/*":"*/*")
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
      player.setQueue(chosen,null);
      player.next(0);
      page(2);
    } else if (u != null && "content".equals(u.getScheme())) {
      if(fileAction.equals("badge"))Welcome.importBadge(this,u);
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
              roads.loadPlaces(getAssets().open("places.txt"));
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
                  atlas.region=file.exists()?"Imported region":"Lahore";
                  atlas.center();atlas.lastPreview=-1;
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
