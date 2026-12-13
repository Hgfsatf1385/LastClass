package com.example.alghadir;

import android.opengl.GLSurfaceView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** دنیای سه‌بعدی: ساختمان متروکه روی یک نقشه‌ی شبکه‌ای */
public class World implements GLSurfaceView.Renderer {
    static final String[] MAP = {
            "#############",
            "#...s...#..p#",
            "#.###.#.#.#.#",
            "#.#p..#...#j#",
            "#.#.###.###.#",
            "#j..s.......#",
            "###.#.###.#.#",
            "#p..#..p#.#s#",
            "#.#####.#.#.#",
            "#...j...s...#",
            "#.###.#.###.#",
            "#p..s.#j..#x#",
            "#############"};

    volatile float px = 1.5f, pz = 1.5f, yaw = 90, jx, jz, time;
    volatile boolean jinnOn;
    final boolean[][] taken = new boolean[13][13];

    private FloatBuffer walls, colors, cube;
    private int count;

    private static FloatBuffer buffer(float[] a) {
        FloatBuffer b = ByteBuffer.allocateDirect(a.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(a).position(0);
        return b;
    }

    static boolean wall(int x, int z) {
        return MAP[z].charAt(x) == '#';
    }

    /** یک سطح را به کاشی‌های تیره و روشن تقسیم می‌کند (حس کهنگی و خرابی) */
    private void face(ArrayList<Float> v, ArrayList<Float> c, Random r, float[] o, float[] a, float[] b,
                      float red, float green, float blue) {
        int[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 0}, {1, 1}, {0, 1}};
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                float k = 0.55f + r.nextFloat() * 0.45f;
                if (r.nextInt(14) == 0) k = 0.25f; // لکه و ترک
                for (int[] q : corners) {
                    for (int n = 0; n < 3; n++) v.add(o[n] + a[n] * (i + q[0]) / 3f + b[n] * (j + q[1]) / 3f);
                    c.add(red * k);
                    c.add(green * k);
                    c.add(blue * k);
                    c.add(1f);
                }
            }
        }
    }

    private static FloatBuffer pack(ArrayList<Float> list) {
        float[] a = new float[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i);
        return buffer(a);
    }

    private void build() {
        ArrayList<Float> v = new ArrayList<>(), c = new ArrayList<>();
        Random r = new Random(7);
        float[] up = {0, 2.4f, 0}, x2 = {2, 0, 0}, z2 = {0, 0, 2};
        for (int z = 1; z < 12; z++) {
            for (int x = 1; x < 12; x++) {
                if (wall(x, z)) continue;
                float l = x * 2, t = z * 2;
                face(v, c, r, new float[]{l, 0, t}, x2, z2, 0.35f, 0.3f, 0.25f);
                face(v, c, r, new float[]{l, 2.4f, t}, x2, z2, 0.25f, 0.25f, 0.27f);
                boolean door = (x + z) % 5 == 0;
                float red = door ? 0.45f : 0.55f, green = door ? 0.25f : 0.57f, blue = door ? 0.12f : 0.45f;
                if (wall(x - 1, z)) face(v, c, r, new float[]{l, 0, t}, z2, up, red, green, blue);
                if (wall(x + 1, z)) face(v, c, r, new float[]{l + 2, 0, t}, z2, up, red, green, blue);
                if (wall(x, z - 1)) face(v, c, r, new float[]{l, 0, t}, x2, up, red, green, blue);
                if (wall(x, z + 1)) face(v, c, r, new float[]{l, 0, t + 2}, x2, up, red, green, blue);
            }
        }
        count = v.size() / 3;
        walls = pack(v);
        colors = pack(c);
        // مکعب واحد
        int[][] f = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        float[] q = new float[108];
        int n = 0;
        for (int[] s : f) {
            for (int i : new int[]{0, 1, 2, 0, 2, 3}) {
                int p = s[i];
                q[n++] = (p >> 2 & 1) - 0.5f;
                q[n++] = (p >> 1 & 1) - 0.5f;
                q[n++] = (p & 1) - 0.5f;
            }
        }
        cube = buffer(q);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        build();
        gl.glEnable(GL10.GL_DEPTH_TEST);
        gl.glEnableClientState(GL10.GL_VERTEX_ARRAY);
        gl.glFogf(GL10.GL_FOG_MODE, GL10.GL_LINEAR);
        gl.glFogfv(GL10.GL_FOG_COLOR, new float[]{0, 0, 0, 1}, 0);
        gl.glFogf(GL10.GL_FOG_START, 1f);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int w, int h) {
        gl.glViewport(0, 0, w, h);
        gl.glMatrixMode(GL10.GL_PROJECTION);
        gl.glLoadIdentity();
        float t = 0.07f, r = t * w / h;
        gl.glFrustumf(-r, r, -t, t, 0.1f, 40);
        gl.glMatrixMode(GL10.GL_MODELVIEW);
    }

    private void box(GL10 gl, float x, float y, float z, float w, float h, float d) {
        gl.glPushMatrix();
        gl.glTranslatef(x, y, z);
        gl.glScalef(w, h, d);
        gl.glVertexPointer(3, GL10.GL_FLOAT, 0, cube);
        gl.glDrawArrays(GL10.GL_TRIANGLES, 0, 36);
        gl.glPopMatrix();
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        gl.glClearColor(0, 0, 0, 1);
        gl.glClear(GL10.GL_COLOR_BUFFER_BIT | GL10.GL_DEPTH_BUFFER_BIT);
        gl.glLoadIdentity();
        gl.glRotatef(yaw, 0, 1, 0);
        gl.glTranslatef(-px * 2, -1.5f, -pz * 2);
        // چراغ‌قوه‌ی لرزان
        gl.glEnable(GL10.GL_FOG);
        float flicker = Math.random() < 0.03 ? 3f : 8f + (float) Math.sin(time * 9) * 0.3f;
        gl.glFogf(GL10.GL_FOG_END, flicker);
        gl.glEnableClientState(GL10.GL_COLOR_ARRAY);
        gl.glVertexPointer(3, GL10.GL_FLOAT, 0, walls);
        gl.glColorPointer(4, GL10.GL_FLOAT, 0, colors);
        gl.glDrawArrays(GL10.GL_TRIANGLES, 0, count);
        gl.glDisableClientState(GL10.GL_COLOR_ARRAY);

        for (int z = 0; z < 13; z++) {
            for (int x = 0; x < 13; x++) {
                char m = MAP[z].charAt(x);
                if (m == 'p' && !taken[z][x]) {
                    gl.glColor4f(1, 0.95f, 0.6f, 1);
                    box(gl, x * 2 + 1, 1 + (float) Math.sin(time * 3) * 0.1f, z * 2 + 1, 0.3f, 0.4f, 0.04f);
                } else if (m == 'x') {
                    gl.glColor4f(0.1f, 0.8f, 0.3f, 1);
                    box(gl, x * 2 + 1, 1, z * 2 + 1.9f, 1.2f, 2, 0.1f);
                }
            }
        }
        if (jinnOn) {
            gl.glPushMatrix();
            gl.glTranslatef(jx * 2, (float) Math.sin(time * 4) * 0.08f, jz * 2);
            gl.glRotatef((float) Math.toDegrees(Math.atan2(px - jx, pz - jz)), 0, 1, 0);
            gl.glColor4f(0.16f, 0.12f, 0.14f, 1);
            box(gl, 0, 0.8f, 0, 0.55f, 1.4f, 0.3f);
            box(gl, 0, 1.72f, 0, 0.42f, 0.45f, 0.35f);
            box(gl, -0.42f, 0.9f, 0.15f, 0.12f, 1.1f, 0.12f);
            box(gl, 0.42f, 0.9f, 0.15f, 0.12f, 1.1f, 0.12f);
            box(gl, -0.17f, 2.05f, 0, 0.08f, 0.3f, 0.08f);
            box(gl, 0.17f, 2.05f, 0, 0.08f, 0.3f, 0.08f);
            gl.glDisable(GL10.GL_FOG); // چشم‌ها در تاریکی می‌درخشند
            gl.glColor4f(1, 0.05f, 0.05f, 1);
            box(gl, -0.1f, 1.78f, 0.19f, 0.09f, 0.05f, 0.02f);
            box(gl, 0.1f, 1.78f, 0.19f, 0.09f, 0.05f, 0.02f);
            gl.glPopMatrix();
        }
    }
}
