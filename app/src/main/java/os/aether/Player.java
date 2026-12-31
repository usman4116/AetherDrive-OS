package os.aether;

import android.media.*;
import android.media.session.*;
import android.net.Uri;
import java.util.*;

class Player {
  final Dash d;
  final AudioManager audio;
  final AudioFocusRequest focus;
  final MediaSession session;
  final ArrayList<Uri> songs = new ArrayList<>();
  MediaPlayer mp;
  int index;
  boolean ready, shuffle, repeat;
  String title = "Select audio from this device or USB";

  Player(Dash dash) {
    d = dash;
    audio = d.getSystemService(AudioManager.class);
    focus =
        new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setOnAudioFocusChangeListener(
                v -> {
                  if (v < 0) pause();
                })
            .build();
    session = new MediaSession(d, "Drive");
    session.setCallback(
        new MediaSession.Callback() {
          public void onPlay() {
            play();
          }

          public void onPause() {
            pause();
          }

          public void onSkipToNext() {
            next(1);
          }

          public void onSkipToPrevious() {
            next(-1);
          }
        });
  }

  void state(int n) {
    session.setPlaybackState(
        new PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY
                    | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(n, ready ? mp.getCurrentPosition() : 0, 1)
            .build());
  }

  int level = 100;

  void volume(int value) {
    level = Math.max(0, Math.min(100, value));
    if (ready) mp.setVolume(level / 100f, level / 100f);
  }

  void skip(int delta) {
    if (!ready || mp.getDuration() <= 0) return;
    long target = Math.max(0L, Math.min(mp.getDuration(), (long) mp.getCurrentPosition() + delta));
    mp.seekTo(target, MediaPlayer.SEEK_CLOSEST);
  }

  void play() {
    if (ready && audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
      session.setActive(true);
      mp.start();
      state(PlaybackState.STATE_PLAYING);
    }
  }

  void pause() {
    if (ready) {
      mp.pause();
      state(PlaybackState.STATE_PAUSED);
      audio.abandonAudioFocusRequest(focus);
    }
  }

  void clear() {
    ready = false;
    if (mp != null) mp.release();
    mp = null;
    audio.abandonAudioFocusRequest(focus);
    session.setActive(false);
  }

  void next(int step) {
    if (songs.isEmpty()) return;
    clear();
    index =
        shuffle && step != 0
            ? new Random().nextInt(songs.size())
            : Math.floorMod(index + step, songs.size());
    Uri u = songs.get(index);
    title = u.getLastPathSegment();
    try {
      mp = new MediaPlayer();
      mp.setOnPreparedListener(
          p -> {
            if (mp == p) {
              ready = true;
              volume(level);
              play();
            }
          });
      mp.setOnCompletionListener(
          p -> {
            if (mp == p) next(repeat ? 0 : 1);
          });
      mp.setOnErrorListener(
          (p, a, b) -> {
            if (mp == p) {
              clear();
              title = "Audio unavailable";
            }
            return true;
          });
      mp.setDataSource(d, u);
      mp.prepareAsync();
    } catch (Exception e) {
      clear();
      title = "Cannot open track";
    }
  }
}
