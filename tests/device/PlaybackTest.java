package os.aether.tests;

import android.app.*;
import android.content.*;
import android.media.browse.MediaBrowser;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.nio.*;
import java.util.List;
import java.util.concurrent.*;
import org.json.JSONArray;

/** Standalone test APK for a disposable API 30 emulator. Tests Android's binder and decoder. */
public final class PlaybackTest extends Instrumentation {
  MediaBrowser browser;
  MediaController controller;
  volatile String id;
  final CountDownLatch loaded = new CountDownLatch(1);

  public void onCreate(Bundle args) { super.onCreate(args); start(); }

  public void onStart() {
    Context c=getTargetContext();
    ContentResolver resolver=c.getContentResolver();
    SharedPreferences prefs=c.getSharedPreferences("selected_audio",0);
    String prior=prefs.getString("playlist","[]");
    Uri audio=null;
    Bundle output=new Bundle();
    int result=Activity.RESULT_CANCELED;
    try {
      ContentValues values=new ContentValues();
      values.put(MediaStore.Audio.Media.DISPLAY_NAME,"aether-test-silence.wav");
      values.put(MediaStore.Audio.Media.MIME_TYPE,"audio/wav");
      values.put(MediaStore.Audio.Media.IS_PENDING,1);
      audio=resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,values);
      int size=16000*15;
      ByteBuffer bytes=ByteBuffer.allocate(44+size).order(ByteOrder.LITTLE_ENDIAN);
      bytes.put("RIFF".getBytes()).putInt(size+36).put("WAVEfmt ".getBytes()).putInt(16)
          .putShort((short)1).putShort((short)1).putInt(8000).putInt(16000)
          .putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(size);
      try(OutputStream out=resolver.openOutputStream(audio)) { out.write(bytes.array()); }
      values.clear();
      values.put(MediaStore.Audio.Media.IS_PENDING,0);
      resolver.update(audio,values,null,null);
      prefs.edit().putString("playlist",new JSONArray().put(audio.toString()).toString()).commit();
      runOnMainSync(()->{
        browser=new MediaBrowser(c,new ComponentName(c,"os.aether.AutoMusic"),
            new MediaBrowser.ConnectionCallback(){
              public void onConnected(){
                controller=new MediaController(c,browser.getSessionToken());
                browser.subscribe(browser.getRoot(),new MediaBrowser.SubscriptionCallback(){
                  public void onChildrenLoaded(String root,List<MediaBrowser.MediaItem> items){
                    if(items.size()==1 && items.get(0).isPlayable() &&
                        "aether-test-silence.wav".contentEquals(items.get(0).getDescription().getTitle())){
                      id=items.get(0).getMediaId();
                      loaded.countDown();
                    }
                  }
                });
              }
              public void onConnectionFailed(){loaded.countDown();}
            },null);
        browser.connect();
      });
      if(!loaded.await(12,TimeUnit.SECONDS)||id==null||id.contains("content:"))throw new AssertionError("browse");
      MediaController.TransportControls controls=controller.getTransportControls();
      controls.playFromMediaId(id,null);
      expect(PlaybackState.STATE_PLAYING);
      controls.pause();
      expect(PlaybackState.STATE_PAUSED);
      controls.seekTo(3000);
      controls.play();
      expect(PlaybackState.STATE_PLAYING);
      controls.stop();
      expect(PlaybackState.STATE_STOPPED);
      controls.playFromSearch("test-silence",null);
      expect(PlaybackState.STATE_PLAYING);
      controls.stop();
      expect(PlaybackState.STATE_STOPPED);
      output.putString("verification","MEDIA_PASS");
      result=Activity.RESULT_OK;
    } catch(Throwable e) {
      output.putString("error",android.util.Log.getStackTraceString(e));
    } finally {
      if(browser!=null)runOnMainSync(()->browser.disconnect());
      prefs.edit().putString("playlist",prior).commit();
      if(audio!=null)resolver.delete(audio,null,null);
      finish(result,output);
    }
  }

  void expect(int expected) throws Exception {
    for(int i=0;i<80;i++){
      PlaybackState state=controller.getPlaybackState();
      if(state!=null && state.getState()==expected)return;
      Thread.sleep(100);
    }
    throw new AssertionError("Expected "+expected+" received "+controller.getPlaybackState());
  }
}
