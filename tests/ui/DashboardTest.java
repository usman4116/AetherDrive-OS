package os.aether;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;
import android.widget.*;
import android.view.View;
import android.os.Looper;
import java.time.Duration;
@RunWith(RobolectricTestRunner.class)
@Config(sdk={27,35},manifest=Config.NONE,qualifiers="w800dp-h480dp-land")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@LooperMode(LooperMode.Mode.PAUSED)
public class DashboardTest {
 @Test public void onboardingAndUnknownSpeed(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();assertEquals(9,d.dock.getChildCount());assertTrue(d.allowed());assertFalse(d.measuredParked());
   assertTrue(d.setup); d.welcome(); assertTrue(d.modal.isShowing());d.modal.dismiss();
   assertEquals("—",d.speed.getText().toString());
  }
 }
 @Test public void modesAndProfiles(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();d.p.edit().putString("name","Driver").putString("car","Hatchback").apply();
   d.onProfile();
   for(int i=0;i<8;i++){d.p.edit().putInt("theme",i).apply();d.render();assertEquals(d.backgrounds[i],d.bg);}
   d.page(1);assertEquals(View.GONE,d.left.getVisibility());
   d.page(2);assertNotNull(d.track);
   d.player.skip(15000);d.player.volume(-1);assertEquals(0,d.player.level);
   d.player.volume(110);assertEquals(100,d.player.level);
   d.p.edit().putBoolean("night",true).apply();
   for(int h=0;h<24;h++)assertEquals(h>=19||h<6?6:7,d.themeAt(h));
   d.p.edit().putBoolean("night",false).apply();
   d.page(4);d.refresh();assertEquals(4,d.page);
   d.page(3);d.m.vehicle(d.time(),24);d.refresh();assertTrue(d.m.active);assertEquals(0,d.page);
   d.m.vehicle(d.time(),0);d.refresh();assertFalse(d.allowed());assertEquals(Motion.State.TEMPORARILY_STOPPED,d.m.state);
   d.saveTrip();d.onProfile();assertTrue(d.m.active);
  }
 }
 @Test public void receiverRequiresCredentials(){
  try(ActivityController<Projection> c=Robolectric.buildActivity(Projection.class).create()){
   Projection a=c.get();assertFalse(a.ready());assertNull(a.engine);assertFalse(a.voice.isChecked());
   a.wired();a.wireless();assertFalse(a.session);assertNull(a.listener);
   a.stopLink();assertTrue(a.ended);
  }
 }
 @Test public void brandChoiceAndWake(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();
   assertTrue(d.modal.isShowing());
   d.modal.dismiss();
   Welcome.save(d,"Toyota",false);
   assertEquals("Toyota",d.p.getString("brand",""));
   assertTrue(d.intro.isShowing());
   d.intro.dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();
   d.wasAsleep=true;d.welcomeOnWake();assertTrue(d.intro.isShowing());
   d.intro.dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();
   d.running=true;
   android.content.Intent power=new android.content.Intent(android.content.Intent.ACTION_POWER_CONNECTED);
   d.wake.onReceive(d,power);assertNull(d.intro);
   d.p.edit().putBoolean("powerWelcome",true).apply();
   d.wake.onReceive(d,power);assertTrue(d.intro.isShowing());
   d.intro.dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();
   d.running=false;
   d.m.active=true;d.wasAsleep=true;d.welcomeOnWake();assertNull(d.intro);
  }
 }
 @Test public void previewAndAdvanceRoute() throws Exception {
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();Atlas a=d.atlas;
   Roads r=a.roads=new Roads(java.nio.file.Files.newInputStream(java.nio.file.Paths.get("build/assets/region.bin")));
   r.loadPlaces(java.nio.file.Files.newInputStream(java.nio.file.Paths.get("build/assets/places.txt")));
   assertTrue(r.index.containsKey("Emporium Mall"));
   d.destination("Emporium Mall");assertEquals("Waiting for GPS",a.cue);
   long t=d.time();assertTrue(d.m.location(t,t,31.451,74.294,5,0,.4,0));d.refresh();
   d.worker.submit(()->{}).get();Shadows.shadowOf(Looper.getMainLooper()).idle();
   assertNotNull(a.path);assertTrue(a.path.size()>4);assertTrue(a.overview);
   a.layout(0,0,640,450);a.draw(new android.graphics.Canvas(android.graphics.Bitmap.createBitmap(640,450,android.graphics.Bitmap.Config.ARGB_8888)));
   for(Roads.Edge e:a.path){
    assertTrue(Math.abs(e.a.x-a.cameraX)*a.unitsY<225);
    assertTrue(Math.abs(e.a.y-a.cameraY)*a.unitsX<320);
   }
   assertNotNull(a.alternate);
   java.util.List<Roads.Edge> original=a.path;
   a.swapRoute();assertNotEquals(original,a.path);assertEquals(original,a.alternate);
   a.swapRoute();assertEquals(original,a.path);
   Roads.Node next=a.path.get(0).b;double before=a.remaining;
   org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofSeconds(3));
   t=d.time();assertTrue(d.m.location(t,t,next.x,next.y,4,8,.4,15));d.refresh();
   assertTrue(a.remaining<before);assertFalse(a.overview);assertFalse(d.allowed());
   assertNotNull(a.path);
  }
 }
 @Test public void drawAndLoseGps() throws Exception {
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create();
      java.io.InputStream in=java.nio.file.Files.newInputStream(java.nio.file.Paths.get("build/assets/region.bin"))){
   Dash d=c.get(); Atlas a=d.atlas; Roads r=a.roads=new Roads(in);
   Roads.Node n=r.nearest(31.451,74.294);
   // Restored local streets now connect this previously isolated component.
   assertNotNull(r.route(r.index.get("#mapathonpk24"),r.index.get("Canal Bank Road")));
   long t=d.time();assertTrue(d.m.location(t,t,n.x,n.y,4,4,.5,90));d.refresh();
   assertFalse(d.allowed());assertEquals(14.4,d.m.speed,.01);
   d.destination("Canal Bank Road");
   d.worker.submit(()->{}).get();
   Shadows.shadowOf(Looper.getMainLooper()).idle();
   assertNotNull(a.path);assertFalse(a.path.isEmpty());
   a.layout(0,0,600,400);a.draw(new android.graphics.Canvas(android.graphics.Bitmap.createBitmap(600,400,android.graphics.Bitmap.Config.ARGB_8888)));
   org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofSeconds(5));
   d.refresh();assertEquals("Waiting for GPS",a.cue);assertNull(a.path);assertFalse(d.allowed());
  }
 }
 @Test public void setupRelocksOnMotion(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();d.setup=false;
   for(int i=0;i<15;i++){
    org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
    d.m.vehicle(d.time(),0);d.refresh();
   }
   assertTrue(d.allowed());d.page(4);assertEquals(4,d.page);
   d.m.vehicle(d.time(),32);d.refresh();assertFalse(d.allowed());assertEquals(0,d.page);
  }
 }

 @Test public void backupIsBoundedAndNonDestructive() throws Exception {
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();
   d.p.edit().putString("name","Driver").putString("car","Passo").putString("log","Fuel · 12 L")
       .putString("dest","Private").putBoolean("trip",true).putBoolean("night",true).apply();
   byte[] bytes=ProfileBackup.encode(d.p);
   android.content.SharedPreferences restored=d.getSharedPreferences("restore",0);
   byte[] broken=bytes.clone(); broken[4]^=1;
   assertThrows(java.io.IOException.class,()->ProfileBackup.restore(broken,restored));
   assertTrue(restored.getAll().isEmpty());
   assertThrows(java.io.IOException.class,()->ProfileBackup.read(new java.io.ByteArrayInputStream(new byte[40961])));
   ProfileBackup.restore(ProfileBackup.read(new java.io.ByteArrayInputStream(bytes)),restored);
   assertEquals("Fuel · 12 L",restored.getString("log",""));assertTrue(restored.getBoolean("night",false));
   assertFalse(restored.contains("dest"));assertFalse(restored.contains("trip"));
   restored.edit().putString("name","Protected").apply();
   assertThrows(java.io.IOException.class,()->ProfileBackup.restore(bytes,restored));
   assertEquals("Protected",restored.getString("name",""));
  }
 }
 @Test public void terminalErrorRemainsVisible(){
  try(ActivityController<Projection> c=Robolectric.buildActivity(Projection.class).create()){
   Projection a=c.get();a.fail("Timeout");a.message("Stale connection callback");
   Shadows.shadowOf(Looper.getMainLooper()).idle();
   assertTrue(a.ended);assertFalse(a.ready());assertEquals("Timeout",a.status.getText().toString());
  }
 }

 @Test public void idleRefreshDoesNotRewriteLabels(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();d.refresh();
   int[] changes={0};
   android.text.TextWatcher counter=new android.text.TextWatcher(){
    public void beforeTextChanged(CharSequence s,int start,int count,int after){}
    public void onTextChanged(CharSequence s,int start,int before,int count){changes[0]++;}
    public void afterTextChanged(android.text.Editable e){}
   };
   for(TextView v:new TextView[]{d.speed,d.label,d.guide,d.details})v.addTextChangedListener(counter);
   for(int i=0;i<8;i++)d.refresh();
   assertEquals(0,changes[0]);d.m.vehicle(d.time(),32);d.refresh();assertTrue(changes[0]>0);
  }
 }
 @Test public void phoneServiceAndCallerIsolation() {
  org.robolectric.android.controller.ServiceController<AutoMusic> c=Robolectric.buildService(AutoMusic.class).create(); try {
   AutoMusic service=c.get();
   assertNotNull(service.getSessionToken());
   assertNull(service.onGetRoot("malicious.app",service.getApplicationInfo().uid,null));
   assertNull(service.onGetRoot(AutoMusic.HOST,12345,null));
   assertNotNull(service.onGetRoot(service.getPackageName(),service.getApplicationInfo().uid,null));
   assertTrue(service.children(AutoMusic.ROOT).isEmpty());
   service.prefs.edit().putString(AutoMusic.ROOT,"[\"file:///local\",\"content://audio/Folk.mp3\",\"content://audio/Folk.mp3\",\"content://audio/Music%2FRoad.wav\"]").apply();
   service.reload();
   assertEquals(2,service.children(AutoMusic.ROOT).size());
   assertTrue(service.children("invalid").isEmpty());
   String id=service.children(AutoMusic.ROOT).get(1).getMediaId();
   assertFalse(id.contains("content"));
   assertEquals(1,service.player.find(id,false));
   assertEquals(1,service.player.find("roAD",true));
   assertEquals(-1,service.player.find("content://audio/Folk.mp3",false));
   assertEquals("Road.wav",service.children(AutoMusic.ROOT).get(1).getDescription().getTitle());
   AutoMusic.save(service,java.util.Collections.emptyList());service.reload();
   assertTrue(service.children(AutoMusic.ROOT).isEmpty());
  } finally { c.destroy(); }
 }

 @Test public void factoryLauncherRequiresSelection(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();assertNull(ReceiverApps.resolve(d));
   d.db.edit().putString("autoApp","os.aether/.Dash").apply();
   assertNull(ReceiverApps.resolve(d));
   d.connectionReport();assertTrue(d.modal.isShowing());d.modal.dismiss();
   d.page(5);assertEquals(5,d.page);
  }
 }
 @Test public void retryRequiresEstablishedOptInSession() throws Exception {
  try(ActivityController<Projection> c=Robolectric.buildActivity(Projection.class).create()){
    Projection a=c.get();
    a.session=true;a.activeUsb="fixture";a.tls=javax.net.ssl.SSLContext.getDefault();
    assertFalse(a.canRetry());a.recover.setChecked(true);assertFalse(a.canRetry());
    a.projected=true;assertTrue(a.canRetry());
    a.lost();assertTrue(a.retried);assertFalse(a.projected);assertFalse(a.voice.isChecked());
    a.projected=true;assertFalse(a.canRetry());a.stopLink();assertNull(a.tls);
  }
 }
 @Test public void reminderAndRouteCues(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
    Dash d=c.get();assertFalse(d.due());d.p.edit().putLong("service",1).apply();assertTrue(d.due());
    d.p.edit().putLong("service",Long.MAX_VALUE).apply();assertFalse(d.due());
    assertEquals(0,Atlas.minutes(800,0));assertEquals(0,Atlas.minutes(1000,-1));
    assertEquals(3,Atlas.minutes(1400,30));
    assertEquals("",Guidance.instruction(null));
    assertEquals("Near destination",Guidance.instruction(java.util.Collections.emptyList()));
    Roads.Node a=new Roads.Node(0,0,0),b=new Roads.Node(1,0.01,0),e=new Roads.Node(2,.01,.01);
    Roads.Edge straight=new Roads.Edge(a,b,"First",450),right=new Roads.Edge(b,e,"Second",50);
    java.util.List<Roads.Edge> path=java.util.Arrays.asList(straight,right);
    assertEquals("",Guidance.instruction(path));
    straight.length=270;assertEquals("Ahead, Right onto Second",Guidance.instruction(path));
    straight.length=40;assertEquals("Soon, Right onto Second",Guidance.instruction(path));
  }
 }
 @Test public void staticMeshValidation() throws Exception {
   String doc="{asset:{version:'2.0'},buffers:[{byteLength:36}],nodes:[{mesh:0}],meshes:[{primitives:[{attributes:{POSITION:0}}]}],bufferViews:[{buffer:0,byteLength:36}],accessors:[{bufferView:0,type:'VEC3',count:3,componentType:5126}]}";
   doc=doc.replaceAll("([a-zA-Z0-9]+):","\\\"$1\\\":").replace((char)39,(char)34);
   while(doc.length()%4!=0)doc+=" ";
   java.nio.ByteBuffer b=java.nio.ByteBuffer.allocate(doc.length()+64).order(java.nio.ByteOrder.LITTLE_ENDIAN);
   b.putInt(0x46546c67).putInt(2).putInt(b.capacity()).putInt(doc.length()).putInt(0x4e4f534a);
   b.put(doc.getBytes("UTF-8")).putInt(36).putInt(0x004e4942);
   for(float v:new float[]{0,0,0,3,0,0,1,1,1})b.putFloat(v);
   BodyMesh mesh=new BodyMesh(b.array());assertEquals(9,mesh.positions.limit());assertEquals(1,mesh.brightness.length);
   b.putFloat(b.capacity()-4,Float.NaN);
   assertThrows(IllegalArgumentException.class,()->new BodyMesh(b.array()));
   b.putInt(8,Integer.MAX_VALUE);
   assertThrows(IllegalArgumentException.class,()->new BodyMesh(b.array()));
   assertThrows(IllegalArgumentException.class,()->new BodyMesh(new byte[BodyMesh.LIMIT+1]));
 }

 @Test public void obdReadingsExpireSeparately() {
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
    Link link=c.get().link;
    link.sample(12,2000,1);link.sample(5,85,1500);link.sample(13,45,2000);
    assertEquals("OBD · 2000 rpm  85 °C",link.display(2500));
    assertEquals("OBD · — rpm  85 °C",link.display(4000));
    assertEquals("OBD · — rpm  — °C",link.display(6000));
    link.close();assertEquals("OBD offline",link.display(6500));assertEquals(-1,c.get().m.vehicle);
  }
 }
 @Test public void zeroSensorsAllPagesAndPicker(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();d.setup=false;d.refresh();assertTrue(d.allowed());assertFalse(d.measuredParked());
   for(int i=0;i<9;i++){
    d.buttons.get(i).performClick();d.refresh();
    if(i==7){assertTrue(d.modal.isShowing());d.modal.dismiss();}
    else assertEquals(d.destinations[i],d.page);
   }
   d.page(2);
   d.pick("audio");
   android.content.Intent request=Shadows.shadowOf(d).getNextStartedActivity();
   assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT,request.getAction());
   assertEquals("audio/*",request.getType());
   d.page(9);d.refresh();assertNotNull(d.gpsText);assertTrue(d.allowed());
   d.page(6);d.refresh();assertNotNull(d.adapterStatus);
   d.m.vehicle(d.time(),30);d.refresh();assertFalse(d.allowed());assertEquals(0,d.page);
  }
 }

 @Test public void playlistCallbackAfterShutdownIsIgnored(){
  org.robolectric.android.controller.ServiceController<AutoMusic> c=Robolectric.buildService(AutoMusic.class).create();
  AutoMusic service=c.get();
  c.destroy();
  service.prefs.edit().putString(AutoMusic.ROOT,"[\"content://audio/late.mp3\"]").apply();
  service.onSharedPreferenceChanged(service.prefs,AutoMusic.ROOT);
  assertFalse(service.player.songs.contains(android.net.Uri.parse("content://audio/late.mp3")));
  service.prefs.edit().remove(AutoMusic.ROOT).apply();
 }

 @Test public void elapsedTimeCorrectionIsBounded(){
  long epoch=1798823425000L;
  assertEquals(6800,Dash.gpsElapsed(6800,7000,epoch));
  assertEquals(6600,Dash.gpsElapsed(epoch-400,7000,epoch));
  assertEquals(-1,Dash.gpsElapsed(epoch-3600,7000,epoch));
  assertEquals(-1,Dash.gpsElapsed(epoch+1,7000,epoch));
  assertEquals(-1,Dash.gpsElapsed(epoch-500,200,epoch));
  assertFalse(new Motion().fresh(7000,Dash.gpsElapsed(7100,7000,epoch)));
 }

 @Test public void preciseLocationUpdatesAndExpires(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();org.robolectric.Shadows.shadowOf(d.getApplication()).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION);
   android.location.Location fix=new android.location.Location("gps");
   fix.setLatitude(31.451);fix.setLongitude(74.294);fix.setAccuracy(4);fix.setSpeed(10);
   fix.setSpeedAccuracyMetersPerSecond(.3f);fix.setElapsedRealtimeNanos(d.time()*1000000);
   d.onLocationChanged(fix);assertEquals("36",d.speed.getText().toString());assertFalse(d.allowed());
   org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofSeconds(6));d.refresh();
   assertEquals("—",d.speed.getText().toString());assertTrue(d.atlas.previewing());assertFalse(d.allowed());
  }
 }

 @Test @Config(sdk={27,35},manifest=Config.NONE,qualifiers="w360dp-h740dp-port")
 public void portraitAllThemes(){
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create()){
   Dash d=c.get();assertTrue(d.portrait);assertEquals(9,d.buttons.size());
   for(int i=0;i<8;i++){
    d.p.edit().putInt("theme",i).apply();d.render();
    d.speed.layout(0,0,152,145);
    d.speed.draw(new android.graphics.Canvas(android.graphics.Bitmap.createBitmap(152,145,android.graphics.Bitmap.Config.ARGB_8888)));
    assertEquals(i,d.appliedTheme);
   }
  }
 }
}
