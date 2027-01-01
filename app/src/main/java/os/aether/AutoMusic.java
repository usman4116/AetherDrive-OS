package os.aether;

import android.content.*;
import android.content.pm.*;
import android.media.MediaDescription;
import android.media.browse.MediaBrowser.MediaItem;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Bundle;
import android.service.media.MediaBrowserService;
import java.util.*;
import org.json.JSONArray;

/** Phone-side, bound playback. The car host owns transport and the projected UI. */
public final class AutoMusic extends MediaBrowserService
    implements SharedPreferences.OnSharedPreferenceChangeListener {
  static final String HOST = "com.google.android.projection.gearhead", ROOT = "playlist";
  static final int LIMIT = 80;
  Player player;
  private boolean destroyed;
  SharedPreferences prefs;

  static SharedPreferences library(Context c) {
    return c.getSharedPreferences("selected_audio", MODE_PRIVATE);
  }

  static List<Uri> read(Context c) {
    LinkedHashSet<Uri> items = new LinkedHashSet<>();
    try {
      JSONArray array = new JSONArray(library(c).getString(ROOT, "[]"));
      for (int i = 0; i < Math.min(LIMIT, array.length()); i++) {
        Uri u = Uri.parse(array.optString(i));
        if ("content".equals(u.getScheme()) && u.getAuthority() != null) items.add(u);
      }
    } catch (Exception ignored) {}
    return new ArrayList<>(items);
  }

  // Only retain explicit document-picker grants. Failed replacement preserves the old list.
  static int save(Context c, List<Uri> requested) {
    ContentResolver resolver = c.getContentResolver();
    List<Uri> previous = read(c);
    LinkedHashSet<Uri> next = new LinkedHashSet<>();
    for (Uri uri : requested) {
      if (next.size() == LIMIT) break;
      if (!"content".equals(uri.getScheme()) || uri.getAuthority() == null) continue;
      try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        next.add(uri);
      } catch (RuntimeException ignored) {}
    }
    if (!requested.isEmpty() && next.isEmpty()) return 0;
    JSONArray array = new JSONArray();
    for (Uri u : next) array.put(u.toString());
    library(c).edit().putString(ROOT, array.toString()).apply();
    for (Uri u : previous) if (!next.contains(u)) {
      try {
        resolver.releasePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
      } catch (RuntimeException ignored) {}
    }
    return next.size();
  }

  public void onCreate() {
    super.onCreate();
    player = new Player(this);
    prefs = library(this);
    prefs.registerOnSharedPreferenceChangeListener(this);
    reload();
    setSessionToken(player.session.getSessionToken());
  }

  void reload() {
    player.setQueue(read(this), () -> notifyChildrenChanged(ROOT));
    player.session.setMetadata(null);
    player.state(PlaybackState.STATE_STOPPED);
  }

  public void onSharedPreferenceChanged(SharedPreferences source, String key) {
    // SharedPreferences may have queued a callback before unregistration.
    if (!destroyed && ROOT.equals(key)) {
      reload();
      notifyChildrenChanged(ROOT);
    }
  }

  public BrowserRoot onGetRoot(String pkg, int uid, Bundle extras) {
    if (getPackageName().equals(pkg) && uid == getApplicationInfo().uid)
      return new BrowserRoot(ROOT, null);
    if (!HOST.equals(pkg)) return null;
    try {
      ApplicationInfo app = getPackageManager().getApplicationInfo(pkg, 0);
      int trusted = ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP;
      if (app.uid == uid && (app.flags & trusted) != 0) return new BrowserRoot(ROOT, null);
    } catch (PackageManager.NameNotFoundException ignored) {}
    return null;
  }

  List<MediaItem> children(String parent) {
    List<MediaItem> items = new ArrayList<>();
    if (ROOT.equals(parent)) {
      for (int i = 0; i < player.songs.size(); i++) {
        MediaDescription desc = new MediaDescription.Builder()
            .setMediaId(Player.id(player.songs.get(i)))
            .setTitle(player.label(player.songs.get(i))).build();
        items.add(new MediaItem(desc, MediaItem.FLAG_PLAYABLE));
      }
    }
    return items;
  }

  public void onLoadChildren(String parent, Result<List<MediaItem>> result) {
    result.sendResult(children(parent));
  }

  public void onDestroy() {
    destroyed = true;
    prefs.unregisterOnSharedPreferenceChangeListener(this);
    player.close();
    super.onDestroy();
  }
}
