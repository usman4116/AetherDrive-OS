package os.aether;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.graphics.Color;
import android.hardware.usb.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.security.KeyChain;
import android.view.*;
import android.widget.*;
import com.uniplay.androidauto.*;
import com.uniplay.app.*;
import com.uniplay.core.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.SSLContext;
import kotlin.Unit;

/** Internal, foreground-only receiver. Transport availability never means a projection session. */
@SuppressWarnings("deprecation")
public final class Projection extends Activity {
  final Handler main = new Handler(Looper.getMainLooper());
  final ExecutorService io = Executors.newFixedThreadPool(2);
  LinearLayout choices;
  TextView status, mic;
  CheckBox voice;
  SurfaceView screen;
  UsbManager usb;
  LocalHotspot hotspot;
  ProjectionMediaRenderer renderer;
  volatile AndroidAutoWirelessManager wireless;
  volatile AndroidAutoEngine engine;
  volatile ServerSocket listener;
  volatile boolean ended;
  volatile boolean session;
  boolean projected;
  SSLContext tls;
  String alias;
  Uri authority;
  AudioManager audio;
  AudioFocusRequest focus;
  String expected;
  final String permission = "os.aether.USB_GRANT";
  final BroadcastReceiver events =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          UsbDevice d = i.getParcelableExtra(UsbManager.EXTRA_DEVICE);
          if (d == null || ended) return;
          if (permission.equals(i.getAction()) && d.getDeviceName().equals(expected)) {
            expected = null;
            if (usb.hasPermission(d)) open(d);
            else {
              session = false;
              voice.setEnabled(true);
              recover.setEnabled(true);
              message("USB access declined. Select the phone to retry.");
            }
          } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(i.getAction())
              && d.getDeviceName().equals(activeUsb)) {
            finish();
          }
        }
      };
  String activeUsb;

  void fail(String reason) {
    main.post(() -> {
      if (ended) return;
      status.setText(reason);
      projected = false;
      choices.setVisibility(View.VISIBLE);
      overlay.setVisibility(View.VISIBLE);
      stopLink();
    });
  }

  void message(String s) {
    main.post(
        () -> {
          if (!ended) status.setText(s);
        });
  }

  BluetoothDevice selectedPhone;
  int generation;
  boolean retried;
  CheckBox recover;

  void installRenderer() {
    int current = ++generation;
    renderer = new ProjectionMediaRenderer((width, height) -> {
      main.post(() -> {
        if (ended || generation != current) return;
        projected = true;
        choices.setVisibility(View.GONE);
        overlay.setVisibility(View.GONE);
      });
      return Unit.INSTANCE;
    }, reason -> {
      main.post(() -> {
        if (!ended && generation == current) lost();
      });
      return Unit.INSTANCE;
    });
    renderer.setKeyframeRequester(() -> {
      AndroidAutoEngine e = engine;
      if (e != null && generation == current) e.requestKeyframe();
      return Unit.INSTANCE;
    });
    screen.getHolder().addCallback(renderer);
  }

  boolean canRetry() {
    return !ended && !isFinishing() && session && projected && !retried && recover.isChecked()
        && tls != null && (activeUsb != null || selectedPhone != null);
  }

  void lost() {
    if (!canRetry()) {
      fail("Connection ended. Check the phone and credentials. Return to Auto to retry.");
      return;
    }
    retried = true;
    projected = false;
    generation++;
    choices.setVisibility(View.VISIBLE);
    overlay.setVisibility(View.VISIBLE);
    message("Connection interrupted · retrying once with the same device");
    screen.getHolder().removeCallback(renderer);
    renderer.stop();
    AndroidAutoEngine old = engine;
    engine = null;
    if (old != null) old.stop();
    mic.setVisibility(View.GONE);
    voice.setChecked(false);
    main.postDelayed(() -> {
      if (ended || isFinishing()) return;
      try {
        installRenderer();
        SurfaceHolder holder = screen.getHolder();
        if (holder.getSurface().isValid()) renderer.surfaceCreated(holder);
        if (activeUsb != null) {
          UsbDevice phone = usb.getDeviceList().get(activeUsb);
          if (phone != null && usb.hasPermission(phone) && UsbAoa.INSTANCE.isAccessoryMode(phone)) {
            open(phone);
            return;
          }
        } else if (selectedPhone != null && selectedPhone.getBondState() == BluetoothDevice.BOND_BONDED) {
          startHotspot(selectedPhone);
          return;
        }
      } catch (RuntimeException ignored) {}
      fail("Device unavailable. Return to Auto to reconnect.");
    }, 1800);
  }

  void action(String label, Runnable work) {
    Button b = new Button(this);
    b.setAllCaps(false);
    b.setText(label);
    b.setMinHeight((int) (48 * getResources().getDisplayMetrics().density));
    b.setOnClickListener(
        v -> {
          if (label.startsWith("Return") || (!ended && !session && expected == null)) work.run();
        });
    choices.addView(b, -1, -2);
  }

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow()
        .addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
    usb = getSystemService(UsbManager.class);
    hotspot = new LocalHotspot(this);
    audio = getSystemService(AudioManager.class);
    focus =
        new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setOnAudioFocusChangeListener(
                x -> {
                  if (x < 0) finish();
                })
            .build();
    FrameLayout root = new FrameLayout(this);
    root.setBackgroundColor(Color.BLACK);
    screen = new SurfaceView(this);
    root.addView(screen, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
    root.addOnLayoutChangeListener(
        (v, l, t, r, b, ol, ot, or, ob) -> {
          if (r <= l || b <= t) return;
          kotlin.Pair<Integer, Integer> size =
              VideoLayout.INSTANCE.surfaceSize(r - l, b - t, new VideoLayout.Margins(0, 0), true);
          if (screen.getLayoutParams().width != size.getFirst()
              || screen.getLayoutParams().height != size.getSecond())
            screen.setLayoutParams(
                new FrameLayout.LayoutParams(size.getFirst(), size.getSecond(), Gravity.CENTER));
        });
    VideoLayout.INSTANCE.setFitScreen(this, false);
    installRenderer();
    screen.setOnTouchListener(
        (v, e) -> {
          if (!projected || engine == null || v.getWidth() == 0 || v.getHeight() == 0) return false;
          engine.sendTouchEvent(
              e.getActionMasked(),
              Math.max(0, Math.min(1279, e.getX() * 1280 / v.getWidth())),
              Math.max(0, Math.min(719, e.getY() * 720 / v.getHeight())));
          return true;
        });
    overlay = new ScrollView(this);
    overlay.setBackgroundColor(0xff0b1019);
    root.addView(overlay, -1, -1);
    choices = new LinearLayout(this);
    choices.setOrientation(1);
    choices.setPadding(36, 16, 36, 24);
    overlay.addView(choices);
    status = new TextView(this);
    status.setTextSize(18);
    status.setTextColor(0xff91cfff);
    choices.addView(status, -1, -2);
    voice = new CheckBox(this);
    voice.setText("Allow voice input during this session");
    choices.addView(voice);
    recover = new CheckBox(this);
    recover.setText("Retry once after video loss · microphone resets to off");
    choices.addView(recover);
    voice.setOnCheckedChangeListener(
        (v, on) -> {
          if (on && checkSelfPermission("android.permission.RECORD_AUDIO") != 0)
            requestPermissions(new String[] {"android.permission.RECORD_AUDIO"}, 6);
        });
    action(
        "1   Choose authorized receiver identity",
        () -> {
          try {
            KeyChain.choosePrivateKeyAlias(
                this,
                a ->
                    main.post(
                        () -> {
                          if (!ended) {
                            alias = a;
                            tls = null;
                            message(
                                a == null
                                    ? "No identity selected"
                                    : "Identity selected. Choose the phone trust authority.");
                          }
                        }),
                null,
                null,
                (Uri) null,
                null);
          } catch (Exception e) {
            message("Android KeyChain unavailable");
          }
        });
    action(
        "2   Open trusted projection CA certificate",
        () -> {
          try {
            startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .setType("*/*")
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_LOCAL_ONLY, true),
                3);
          } catch (Exception e) {
            message("Local document picker unavailable");
          }
        });
    action("USB   /   Select connected Android phone", this::wired);
    action("Wireless   /   Choose paired phone", this::wireless);
    action("Return to AetherDrive", this::finish);
    mic = new TextView(this);
    mic.setText("  ● MIC ACTIVE  ");
    mic.setBackgroundColor(0xff9c2222);
    mic.setVisibility(8);
    root.addView(mic, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END));
    setContentView(root);
    IntentFilter filter = new IntentFilter(permission);
    filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
    if (Build.VERSION.SDK_INT >= 33)
      registerReceiver(events, filter, Context.RECEIVER_NOT_EXPORTED);
    else registerReceiver(events, filter);
    message(
        "Android Auto · experimental    /    Use only while parked. Select the receiver identity"
            + " and the issuing CA for the phone. Back ends projection.");
  }

  ScrollView overlay;

  public void onRequestPermissionsResult(int code, String[] names, int[] result) {
    super.onRequestPermissionsResult(code, names, result);
    if (code == 6) {
      voice.setChecked(checkSelfPermission("android.permission.RECORD_AUDIO") == 0);
      return;
    }
    for (int value : result)
      if (value != 0) {
        message("Nearby device or location access denied.");
        return;
      }
    if (code == 8 && result.length > 0) wireless();
  }

  protected void onActivityResult(int code, int result, Intent data) {
    super.onActivityResult(code, result, data);
    if (code != 3 || result != RESULT_OK || data == null || data.getData() == null) return;
    Uri uri = data.getData();
    if (!"content".equals(uri.getScheme())) return;
    authority = uri;
    tls = null;
    if (alias == null) {
      message("Select an authorized identity first, then choose the CA.");
      return;
    }
    String selected = alias;
    io.execute(
        () -> {
          try {
            byte[] cert = Roads.bytes(getContentResolver().openInputStream(uri), 65536);
            SSLContext candidate = new Identity(this, selected).create(cert);
            main.post(
                () -> {
                  if (!ended && selected.equals(alias) && uri.equals(authority)) {
                    tls = candidate;
                    message(
                        "Credentials loaded. Select USB or wireless. The phone has not yet"
                            + " authenticated.");
                  }
                });
          } catch (Exception e) {
            message(
                "Cannot load credentials. Use a valid receiver identity and X.509 CA certificate.");
          }
        });
  }

  boolean ready() {
    if (ended) return false;
    if (session || expected != null) {
      message("A connection is pending. Press Back to end it.");
      return false;
    }
    if (tls == null) {
      message("Authorized credentials required before connecting.");
      return false;
    }
    return true;
  }

  void wired() {
    if (usb == null || usb.getDeviceList().isEmpty()) {
      message("No USB phone detected. Check USB host mode and the data cable.");
      return;
    }
    if (!ready()) return;
    List<UsbDevice> devices = new ArrayList<>(usb.getDeviceList().values());
    String[] names = new String[devices.size()];
    for (int i = 0; i < devices.size(); i++) {
      UsbDevice d = devices.get(i);
      names[i] =
          String.format(
              Locale.ROOT,
              "USB %04x:%04x   %s",
              d.getVendorId(),
              d.getProductId(),
              UsbAoa.INSTANCE.isAccessoryMode(d) ? "Android accessory" : "");
    }
    new AlertDialog.Builder(this)
        .setTitle("Choose only an Android phone")
        .setItems(names, (a, i) -> grant(devices.get(i)))
        .show();
  }

  void grant(UsbDevice phone) {
    if (ended) return;
    if (usb.hasPermission(phone)) {
      open(phone);
      return;
    }
    expected = phone.getDeviceName();
    try {
      Intent intent = new Intent(permission).setPackage(getPackageName());
      usb.requestPermission(
          phone,
          PendingIntent.getBroadcast(
              this,
              42,
              intent,
              PendingIntent.FLAG_ONE_SHOT
                  | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)));
    } catch (Exception e) {
      expected = null;
      fail("USB permission unavailable. Return to Auto to retry.");
    }
  }

  void open(UsbDevice phone) {
    if (ended || tls == null || engine != null) return;
    session = true;
    voice.setEnabled(false);
    recover.setEnabled(false);
    boolean accessory = UsbAoa.INSTANCE.isAccessoryMode(phone);
    if (accessory) activeUsb = phone.getDeviceName();
    message(accessory ? "Opening USB accessory…" : "Requesting Android accessory mode…");
    io.execute(
        () -> {
          try {
            if (accessory) {
              attach(Objects.requireNonNull(UsbAoa.INSTANCE.openTransport(usb, phone)));
              return;
            }
            Set<String> before = new HashSet<>(usb.getDeviceList().keySet());
            if (!UsbAoa.INSTANCE.requestAccessoryMode(usb, phone)) throw new Exception();
            for (int i = 0; i < 40 && !ended; i++) {
              Thread.sleep(400);
              for (UsbDevice d : usb.getDeviceList().values())
                if (!before.contains(d.getDeviceName()) && UsbAoa.INSTANCE.isAccessoryMode(d)) {
                  main.post(() -> grant(d));
                  return;
                }
            }
            throw new Exception();
          } catch (Exception e) {
            fail("USB negotiation failed. Reconnect the phone and reopen Auto.");
          }
        });
  }

  void wireless() {
    BluetoothManager manager = getSystemService(BluetoothManager.class);
    if (manager == null || manager.getAdapter() == null || !hotspot.isSupported()) {
      message("This unit needs Bluetooth and local hotspot support.");
      return;
    }
    if (!ready()) return;
    List<String> permissions = new ArrayList<>();
    if (Build.VERSION.SDK_INT >= 31) permissions.add("android.permission.BLUETOOTH_CONNECT");
    permissions.add(
        Build.VERSION.SDK_INT >= 33
            ? "android.permission.NEARBY_WIFI_DEVICES"
            : "android.permission.ACCESS_FINE_LOCATION");
    permissions.removeIf(x -> checkSelfPermission(x) == 0);
    if (!permissions.isEmpty()) {
      requestPermissions(permissions.toArray(new String[0]), 8);
      return;
    }
    try {
      List<BluetoothDevice> paired = new ArrayList<>(manager.getAdapter().getBondedDevices());
      if (paired.isEmpty()) {
        message("Pair the phone in Android Bluetooth settings first.");
        return;
      }
      String[] labels = new String[paired.size()];
      for (int i = 0; i < labels.length; i++)
        labels[i] = paired.get(i).getName() + "  " + paired.get(i).getAddress();
      new AlertDialog.Builder(this)
          .setTitle("Share a temporary hotspot with")
          .setItems(labels, (a, i) -> startHotspot(paired.get(i)))
          .show();
    } catch (Exception e) {
      message("Cannot access paired phones.");
    }
  }

  void startHotspot(BluetoothDevice phone) {
    selectedPhone = phone;
    session = true;
    voice.setEnabled(false);
    recover.setEnabled(false);
    message("Opening temporary hotspot…");
    hotspot.start(
        c -> {
          if (!ended) io.execute(() -> listen(phone, c));
          return Unit.INSTANCE;
        },
        reason -> {
          fail(reason);
          return Unit.INSTANCE;
        });
  }

  void listen(BluetoothDevice phone, LocalHotspot.Credentials c) {
    try (ServerSocket server = new ServerSocket()) {
      listener = server;
      if (ended || c.getIp().isEmpty()) throw new Exception();
      InetAddress local = InetAddress.getByName(c.getIp());
      if (!(local instanceof Inet4Address)
          || !local.isSiteLocalAddress()
          || NetworkInterface.getByInetAddress(local) == null) throw new Exception();
      server.bind(new InetSocketAddress(local, 5000), 1);
      server.setSoTimeout(60000);
      wireless =
          new AndroidAutoWirelessManager(
              this,
              phone,
              n -> {
                message("Pairing via Bluetooth · waiting for Wi-Fi");
                return Unit.INSTANCE;
              });
      if (ended) return;
      wireless.start(c.getSsid(), c.getPsk(), c.getIp(), 5000);
      message("Waiting for the selected phone · 60 s");
      Socket peer = server.accept();
      if (ended || !peer.getInetAddress().isSiteLocalAddress()) {
        peer.close();
        return;
      }
      peer.setSoTimeout(5000);
      attach(new SocketTransportChannel(peer, TransportType.WIRELESS_WIFI));
    } catch (Exception e) {
      fail("Hotspot or phone unavailable. Reopen Auto to retry.");
    } finally {
      if (wireless != null) wireless.stop();
    }
  }

  void attach(TransportChannel link) {
    main.post(
        () -> {
          if (ended || engine != null || tls == null) {
            link.close();
            return;
          }
          if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            link.close();
            fail("Audio focus unavailable. Return to Auto to retry.");
            return;
          }
          message("Transport open · authenticating phone…");
          engine =
              new AndroidAutoEngine(
                  this,
                  tls,
                  voice.isChecked(),
                  on -> {
                    main.post(() -> mic.setVisibility(on && !ended ? 0 : 8));
                    return Unit.INSTANCE;
                  });
          int current = generation;
          engine.start(link, renderer);
          main.postDelayed(
              () -> {
                if (!ended && !projected && current == generation) {
                  fail("No authenticated video within 35 s. Retry from Auto.");
                }
              },
              35000);
        });
  }

  public boolean dispatchKeyEvent(KeyEvent e) {
    if (projected
        && engine != null
        && (e.getKeyCode() >= 85 && e.getKeyCode() <= 90
            || e.getKeyCode() == 126
            || e.getKeyCode() == 127)) {
      engine.sendKeyEvent(e.getKeyCode(), e.getAction() == 0);
      return true;
    }
    return super.dispatchKeyEvent(e);
  }

  void stopLink() {
    if (ended) return;
    ended = true;
    generation++;
    tls = null;
    selectedPhone = null;
    if (listener != null)
      try {
        listener.close();
      } catch (Exception ignored) {
      }
    if (wireless != null) wireless.stop();
    hotspot.stop();
    if (engine != null) engine.stop();
    renderer.stop();
    audio.abandonAudioFocusRequest(focus);
    io.shutdownNow();
    mic.setVisibility(8);
  }

  protected void onStop() {
    if (session && expected == null) {
      stopLink();
      finish();
    }
    super.onStop();
  }

  protected void onDestroy() {
    stopLink();
    unregisterReceiver(events);
    super.onDestroy();
  }
}
