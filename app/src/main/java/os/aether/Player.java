package os.aether;

import android.content.Context;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import java.util.*;

class Player {
  final Context d;
  final AudioManager audio;
  final AudioFocusRequest focus;
  final MediaSession session;
  final ArrayList<Uri> songs = new ArrayList<>();
  MediaPlayer mp;
  int index;
  boolean ready, shuffle, repeat;
  String title = "Select audio from this device or USB";

  Player(Context dash) {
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
            if (ready) play();
            else if (mp == null) next(0);
          }

          public void onPause() {
            pause();
          }

          public void onPlayFromMediaId(String key, android.os.Bundle extras) {
            select(key, false);
          }

          public void onPlayFromSearch(String query, android.os.Bundle extras) {
            select(query == null ? "" : query, true);
          }

          public void onStop() {
            clear();
            state(PlaybackState.STATE_STOPPED);
          }

          public void onSeekTo(long position) {
            if (!ready) return;
            mp.seekTo(Math.max(0, Math.min(position, mp.getDuration())), MediaPlayer.SEEK_CLOSEST);
            state(mp.isPlaying() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED);
          }

          public void onSkipToNext() {
            next(1);
          }

          public void onSkipToPrevious() {
            next(-1);
          }
        });
  }

  private final Map<Uri,String> names = new HashMap<>();
  private final java.util.concurrent.ExecutorService lookup =
      java.util.concurrent.Executors.newSingleThreadExecutor();
  private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
  private volatile int generation;

  void close() {
    generation++;
    lookup.shutdownNow();
    clear();
    session.release();
  }

  void setQueue(List<Uri> items, Runnable updated) {
    if (lookup.isShutdown()) return;
    clear();
    int current = ++generation;
    names.clear();
    songs.clear();
    songs.addAll(items);
    index = 0;
    List<Uri> snapshot = new ArrayList<>(songs);
    // A document provider can block. Keep playback and the UI independent of its metadata.
    lookup.execute(() -> {
      Map<Uri,String> batch = new HashMap<>();
      for (int i=0; i<snapshot.size(); i++) {
        if (generation != current) return;
        Uri uri = snapshot.get(i);
        try (android.database.Cursor cursor = d.getContentResolver().query(uri,
            new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
          if (cursor != null && cursor.moveToFirst()) {
            String value = cursor.getString(0);
            if (value != null && !value.trim().isEmpty())
              batch.put(uri, value.substring(0, Math.min(value.length(), 180)));
          }
        } catch (RuntimeException ignored) {}
        if (i == 0 || i % 20 == 0 || i == snapshot.size()-1) {
          Map<Uri,String> result = new HashMap<>(batch);
          batch.clear();
          if (!result.isEmpty()) main.post(() -> {
            if (generation != current) return;
            names.putAll(result);
            if (mp != null && index < songs.size() && result.containsKey(songs.get(index))) {
              Uri playing = songs.get(index);
              title = label(playing);
              MediaMetadata.Builder meta = new MediaMetadata.Builder()
                  .putString(MediaMetadata.METADATA_KEY_MEDIA_ID,id(playing))
                  .putString(MediaMetadata.METADATA_KEY_TITLE,title);
              if (ready) meta.putLong(MediaMetadata.METADATA_KEY_DURATION,mp.getDuration());
              session.setMetadata(meta.build());
            }
            if (updated != null) updated.run();
          });
        }
      }
    });
  }

  String label(Uri uri) {
    if (names.containsKey(uri)) return names.get(uri);
    String name = uri.getLastPathSegment();
    if (name == null || name.isEmpty()) return "Audio";
    return name.substring(name.lastIndexOf('/') + 1);
  }

  static String id(Uri uri) {
    return UUID.nameUUIDFromBytes(uri.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
  }

  int find(String query, boolean search) {
    if (query == null) return -1;
    for (int i = 0; i < songs.size(); i++) {
      Uri song = songs.get(i);
      if (search ? label(song).toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT))
          : id(song).equals(query)) return i;
    }
    return -1;
  }

  void select(String query, boolean search) {
    int match = find(query, search);
    if (match < 0) return;
    index = match;
    next(0);
  }

  void state(int n) {
    session.setPlaybackState(
        new PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY
                    | PlaybackState.ACTION_PLAY_FROM_MEDIA_ID
                    | PlaybackState.ACTION_PLAY_FROM_SEARCH
                    | PlaybackState.ACTION_STOP
                    | PlaybackState.ACTION_SEEK_TO
                    | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(n, ready ? mp.getCurrentPosition() : 0, n == PlaybackState.STATE_PLAYING ? 1 : 0)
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
    title = label(u);
    session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_MEDIA_ID, id(u))
        .putString(MediaMetadata.METADATA_KEY_TITLE, title).build());
    state(PlaybackState.STATE_BUFFERING);
    try {
      mp = new MediaPlayer();
      mp.setOnPreparedListener(
          p -> {
            if (mp == p) {
              ready = true;
              session.setMetadata(new MediaMetadata.Builder()
                  .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, id(u))
                  .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                  .putLong(MediaMetadata.METADATA_KEY_DURATION, p.getDuration()).build());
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
              state(PlaybackState.STATE_ERROR);
            }
            return true;
          });
      mp.setDataSource(d, u);
      mp.prepareAsync();
    } catch (Exception e) {
      clear();
      title = "Cannot open track";
      state(PlaybackState.STATE_ERROR);
    }
  }
}
