package os.aether;

import android.speech.tts.*;
import android.media.AudioAttributes;
import java.util.*;

final class Guidance {
  final Dash dash;
  TextToSpeech tts;
  String previous="";
  int generation;
  boolean ready;
  Guidance(Dash d) { dash=d; }

  void start() {
    if (tts!=null || !dash.p.getBoolean("spoken",false)) return;
    int version=++generation;
    try {
      tts=new TextToSpeech(dash,status -> dash.h.post(()->{
        if (generation!=version || tts==null) return;
        try {
          if(status==TextToSpeech.SUCCESS && tts.getVoices()!=null)
            for(Voice voice:tts.getVoices()) {
              if ("en".equals(voice.getLocale().getLanguage()) && !voice.isNetworkConnectionRequired()
                  && !voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                  && tts.setVoice(voice)==TextToSpeech.SUCCESS) {
                tts.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE).build());
                ready=true;
                announce(dash.atlas.path);
                return;
              }
            }
        } catch (RuntimeException ignored) {}
        unavailable();
      }));
    } catch(RuntimeException e) { unavailable(); }
  }

  void unavailable(){
    stop();
    dash.p.edit().putBoolean("spoken",false).apply();
    dash.say("No offline English voice available");
  }

  static String instruction(List<Roads.Edge> path) {
    if(path==null)return "";
    if(path.isEmpty())return "Near destination";
    String cue=Roads.guide(path);
    String text=cue.substring(cue.indexOf("·")+1).trim();
    int marker=text.indexOf(" m  ");
    if(marker<1 || !text.substring(0,marker).matches("[0-9]{1,8}"))return "";
    int distance=Integer.parseInt(text.substring(0,marker));
    if(distance>300)return "";
    return (distance>65?"Ahead, ":"Soon, ")+text.substring(marker+4);
  }

  void announce(List<Roads.Edge> path) {
    if (!ready || !dash.running || !dash.m.fresh(dash.time(),dash.m.fix)) return;
    String text=instruction(path);
    if (!text.isEmpty() && !text.equals(previous)) {
      previous=text;
      tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"maneuver");
    }
  }

  void reset() {
    previous="";
    if(tts!=null) tts.stop();
  }

  void stop() {
    generation++;
    ready=false;
    reset();
    if(tts!=null)tts.shutdown();
    tts=null;
  }
}
