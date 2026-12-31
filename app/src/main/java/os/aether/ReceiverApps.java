package os.aether;

import android.content.*;
import android.content.pm.*;
import java.util.*;

/** User-selected factory shortcuts only. No claims about supported protocols or licensing. */
final class ReceiverApps {
  static String key(boolean apple) { return apple ? "carplayApp" : "autoApp"; }

  static List<ResolveInfo> available(Context c) {
    PackageManager pm = c.getPackageManager();
    List<ResolveInfo> result = new ArrayList<>();
    for (ResolveInfo item : pm.queryIntentActivities(
        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
      ActivityInfo a = item.activityInfo;
      if (a != null && a.exported && a.enabled && !c.getPackageName().equals(a.packageName)
          && (a.applicationInfo.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0)
        result.add(item);
    }
    result.sort(new ResolveInfo.DisplayNameComparator(pm));
    return result;
  }

  static Intent resolve(Context c, boolean apple) {
    String id = c.getSharedPreferences("drive", 0).getString(key(apple), "");
    for (ResolveInfo app : available(c)) {
      ComponentName candidate = Dash.component(app);
      if (candidate.flattenToString().equals(id)) return Intent.makeMainActivity(candidate);
    }
    return null;
  }

  static void choose(Dash d, boolean apple) {
    List<ResolveInfo> apps = available(d);
    String[] labels = new String[apps.size()+1];
    labels[0] = "Remove shortcut";
    for (int i=0; i<apps.size(); i++) {
      ResolveInfo app = apps.get(i);
      labels[i+1] = app.loadLabel(d.getPackageManager()) + "  ·  " + app.activityInfo.packageName;
    }
    d.select("Select only a receiver confirmed by your manufacturer", labels, i -> {
      d.db.edit().putString(key(apple), i==0 ? "" : Dash.component(apps.get(i-1)).flattenToString()).apply();
      d.say(i==0 ? "Shortcut cleared" : "Shortcut saved · compatibility unverified");
    });
  }

  static void launch(Dash d, boolean apple) {
    Intent i = resolve(d,apple);
    if (i == null) choose(d,apple);
    else { d.player.pause(); d.launch(i); }
  }
}
