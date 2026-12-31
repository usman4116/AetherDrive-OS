package os.aether;

import static java.lang.Math.*;

import android.graphics.Color;
import android.opengl.*;
import android.view.*;
import java.nio.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

final class Car extends GLSurfaceView implements GLSurfaceView.Renderer {
  final Dash dash;
  volatile float yaw = -35, zoom = 1, velocity;
  volatile boolean unlocked;
  volatile int paint, back, spokes = 6;
  volatile Shape shape;
  volatile BodyMesh mesh;
  float aspect, phase, angle, x0;
  long frame;
  GL10 gl;
  final FloatBuffer buffer =
      ByteBuffer.allocateDirect(48).order(ByteOrder.nativeOrder()).asFloatBuffer();

  Car(Dash d) {
    super(d);
    dash = d;
    setEGLContextClientVersion(1);
    setRenderer(this);
    setRenderMode(RENDERMODE_WHEN_DIRTY);
    ScaleGestureDetector scale =
        new ScaleGestureDetector(
            d,
            new ScaleGestureDetector.SimpleOnScaleGestureListener() {
              public boolean onScale(ScaleGestureDetector g) {
                zoom = max(.6f, min(1.8f, zoom * g.getScaleFactor()));
                requestRender();
                return true;
              }
            });
    setOnTouchListener(
        (v, e) -> {
          if (!unlocked) return false;
          scale.onTouchEvent(e);
          if (e.getActionMasked() == 2 && e.getPointerCount() == 1) {
            yaw += (e.getX() - x0) * .45f;
            requestRender();
          }
          x0 = e.getX();
          return true;
        });
  }

  public void onSurfaceCreated(GL10 g, EGLConfig c) {
    gl = g;
    g.glEnable(GL10.GL_DEPTH_TEST);
    g.glEnableClientState(GL10.GL_VERTEX_ARRAY);
  }

  public void onSurfaceChanged(GL10 g, int w, int h) {
    aspect = w / (float) max(h, 1);
    g.glViewport(0, 0, w, h);
  }

  void color(int c, float light) {
    gl.glColor4f(
        Color.red(c) * light / 255, Color.green(c) * light / 255, Color.blue(c) * light / 255, 1);
  }

  void quad(int c, float light, float... p) {
    color(c, light);
    buffer.clear();
    buffer.put(p);
    buffer.flip();
    gl.glVertexPointer(3, GL10.GL_FLOAT, 0, buffer);
    gl.glDrawArrays(GL10.GL_TRIANGLE_FAN, 0, 4);
  }

  void slab(int c, float a, float b, float w, float y, float d, float e, float v, float h) {
    quad(c, 1.16f, d, h, -v, e, h, -v, e, h, v, d, h, v);
    quad(c, .53f, a, y, -w, b, y, -w, b, y, w, a, y, w);
    for (int i = -1; i <= 1; i += 2)
      quad(c, i < 0 ? .64f : .87f, a, y, i * w, b, y, i * w, e, h, i * v, d, h, i * v);
    quad(c, .71f, a, y, -w, a, y, w, d, h, v, d, h, -v);
    quad(c, .98f, b, y, -w, b, y, w, e, h, v, e, h, -v);
  }

  void wheel(float x, float z, int side) {
    GL10 g = gl;
    g.glPushMatrix();
    g.glTranslatef(x, .33f, z);
    g.glRotatef(angle, 0, 0, 1);
    for (int i = 0; i < 20; i++) {
      g.glRotatef(18, 0, 0, 1);
      quad(
          0x242833, .85f, -.054f, .326f, -.12f, .054f, .326f, -.12f, .054f, .326f, .12f, -.054f,
          .326f, .12f);
      float f = .121f * side;
      quad(0x11151c, 1, 0, 0, f, -.055f, .327f, f, .055f, .327f, f, 0, 0, f);
      f = .122f * side;
      quad(0x97a3b4, 1, -.039f, .225f, f, -.039f, .248f, f, .039f, .248f, f, .039f, .225f, f);
    }
    for (int k = 0; k < spokes; k++) {
      g.glRotatef(360f / spokes, 0, 0, 1);
      float f = .123f * side;
      quad(0xd1d9e6, 1, -.04f, 0, f, -.02f, .23f, f, .02f, .23f, f, .04f, 0, f);
    }
    g.glPopMatrix();
  }

  public void onDrawFrame(GL10 g) {
    long now = android.os.SystemClock.elapsedRealtime();
    float step = min(100, now - frame) * velocity / 3600f;
    frame = now;
    phase = (phase + step) % 2;
    angle = (angle - step * 174) % 360;
    g.glClearColor(Color.red(back) / 255f, Color.green(back) / 255f, Color.blue(back) / 255f, 1);
    g.glClear(GL10.GL_COLOR_BUFFER_BIT | GL10.GL_DEPTH_BUFFER_BIT);
    Shape s = shape;
    if (s == null) return;
    g.glMatrixMode(GL10.GL_PROJECTION);
    g.glLoadIdentity();
    float scale = max(1.65f, 3f / aspect) / zoom;
    g.glOrthof(-scale * aspect, scale * aspect, -scale, scale, -20, 20);
    g.glMatrixMode(GL10.GL_MODELVIEW);
    g.glLoadIdentity();
    g.glRotatef(17, 1, 0, 0);
    g.glRotatef(velocity == 0 ? yaw : 78, 0, 1, 0);
    g.glTranslatef(0, -.8f, 0);
    float l = s.length / 2, h = s.height, r = -l * .88f, f = r + s.length * s.cabin;
    int c = paint;
    if (velocity != 0)
      for (int i = -5; i <= 5; i++)
        for (int j : new int[] {-1, 1}) {
          float a = i * 2 - phase, b = j * 1.42f;
          quad(0x768597, 1, a, 0, b, a + .92f, 0, b, a + .92f, 0, b + .045f, a, 0, b + .045f);
        }
    quad(0x191d26, .65f, -l, .01f, -.83f, l, .01f, -.83f, l, .01f, .83f, -l, .01f, .83f);
    BodyMesh imported = mesh;
    if (imported != null) { imported.draw(g,c); return; }
    slab(0x303845, -l + .06f, l - .05f, .8f, .19f, -l, l, .84f, .34f);
    slab(c, -l, l, .84f, .34f, -l + .05f, l - .05f, .88f, .74f);
    slab(c, -l + .05f, l - .05f, .88f, .74f, -l + .1f, l - .22f, .82f, .97f);
    slab(0x293e51, r, f, .814f, .971f, r + .31f, f - .51f, .67f, h - .06f);
    slab(c, r + .31f, f - .51f, .68f, h - .06f, r + .42f, f - .60f, .62f, h);
    for (int i : new int[] {-1, 1}) {
      float w = i * .83f, v = i * .69f, b = (r + f) / 2;
      quad(
          0x101923, 1, b, .97f, w, b + .085f, .97f, w, b + .06f, h - .05f, v, b - .025f, h - .05f,
          v);
      quad(
          0xd3eafa, 1, l - .048f, .74f, i * .42f, l - .048f, .74f, i * .81f, l - .13f, .856f,
          i * .79f, l - .13f, .856f, i * .52f);
      quad(
          0xd73945, 1, -l + .049f, .74f, i * .38f, -l + .049f, .74f, i * .81f, -l + .08f, .9f,
          i * .8f, -l + .08f, .9f, i * .4f);
      for (int k : new int[] {-1, 1}) wheel(k * (l - .63f), i * .802f, i);
    }
    quad(
        0x131a23, 1, l + .001f, .35f, -.51f, l + .001f, .35f, .51f, l - .026f, .57f, .44f,
        l - .026f, .57f, -.44f);
  }
}
