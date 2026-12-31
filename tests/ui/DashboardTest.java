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
   Dash d=c.get();assertEquals(9,d.dock.getChildCount());assertFalse(d.allowed());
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
   d.page(4);d.refresh();assertEquals(0,d.page);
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
 @Test public void drawAndLoseGps() throws Exception {
  try(ActivityController<Dash> c=Robolectric.buildActivity(Dash.class).create();
      java.io.InputStream in=java.nio.file.Files.newInputStream(java.nio.file.Paths.get("build/assets/region.bin"))){
   Dash d=c.get(); Atlas a=d.atlas; Roads r=a.roads=new Roads(in);
   Roads.Node n=r.index.values().iterator().next();
   long t=d.time();assertTrue(d.m.location(t,t,n.x,n.y,4,4,.5,90));d.refresh();
   assertFalse(d.allowed());assertEquals(14.4,d.m.speed,.01);
   for(String name:r.index.keySet()){
    if(r.index.get(name)==n || r.route(n,r.index.get(name))==null)continue;
    d.destination(name);
    d.worker.submit(()->{}).get();
    Shadows.shadowOf(Looper.getMainLooper()).idle();break;
   }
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
   Dash d=c.get();assertNull(ReceiverApps.resolve(d,false));
   d.db.edit().putString("autoApp","os.aether/.Dash").apply();
   assertNull(ReceiverApps.resolve(d,false));assertNull(ReceiverApps.resolve(d,true));
   d.connectionReport();assertTrue(d.modal.isShowing());d.modal.dismiss();
   d.receiver(false);assertFalse(d.modal.isShowing());
  }
 }
}
