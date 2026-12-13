package com.example.alghadir;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayDeque;

/** کنترل لمسی، منطق بازی، نوشته‌ها و ترس ناگهانی */
public class Hud extends View {
    private final World w;
    private final Sound sound = new Sound();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean[][] used = new boolean[13][13];
    private int state = 0, papers = 0; // 0 شروع، 1 بازی، 2 باخت، 3 برد
    private long last, scareUntil, endAt;
    private float beat;
    private int moveId = -1, lookId = -1, runId = -1;
    private float startX, startY, moveX, moveY, lookX;

    Hud(Context context, World world) {
        super(context);
        w = world;
    }

    private void restart() {
        w.px = w.pz = 1.5f;
        w.yaw = 90;
        w.jinnOn = false;
        w.time = 0;
        for (int i = 0; i < 13; i++) {
            for (int j = 0; j < 13; j++) w.taken[i][j] = used[i][j] = false;
        }
        papers = 0;
        moveX = moveY = 0;
        moveId = lookId = runId = -1;
        state = 1;
    }

    private void scare() {
        scareUntil = SystemClock.uptimeMillis() + 900;
        sound.play(3);
        ((Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE))
                .vibrate(VibrationEffect.createOneShot(600, 255));
    }

    private boolean free(float x, float z) {
        float r = 0.2f;
        return !World.wall((int) (x - r), (int) (z - r)) && !World.wall((int) (x + r), (int) (z - r))
                && !World.wall((int) (x - r), (int) (z + r)) && !World.wall((int) (x + r), (int) (z + r));
    }

    /** جن با جستجوی کوتاه‌ترین مسیر دنبال بازیکن می‌آید */
    private void chase(float dt) {
        int sx = (int) w.jx, sz = (int) w.jz, tx = (int) w.px, tz = (int) w.pz;
        float gx = w.px, gz = w.pz;
        if (sx != tx || sz != tz) {
            int[] next = new int[169];
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            next[tz * 13 + tx] = tz * 13 + tx + 1;
            queue.add(tz * 13 + tx);
            while (!queue.isEmpty()) {
                int c = queue.poll();
                for (int d : new int[]{1, -1, 13, -13}) {
                    int n = c + d;
                    if (next[n] == 0 && !World.wall(n % 13, n / 13)) {
                        next[n] = c + 1;
                        queue.add(n);
                    }
                }
            }
            int step = next[sz * 13 + sx] - 1;
            gx = step % 13 + 0.5f;
            gz = step / 13 + 0.5f;
        }
        float dx = gx - w.jx, dz = gz - w.jz, len = (float) Math.hypot(dx, dz);
        if (len > 0.01f) {
            float m = Math.min(len, (0.8f + papers * 0.1f) * dt);
            w.jx += dx / len * m;
            w.jz += dz / len * m;
        }
    }

    private void update(float dt) {
        w.time += dt;
        double a = Math.toRadians(w.yaw);
        float side = moveX, ahead = -moveY, speed = (runId >= 0 ? 2.4f : 1.5f) * dt;
        float dx = (float) (Math.sin(a) * ahead + Math.cos(a) * side) * speed;
        float dz = (float) (-Math.cos(a) * ahead + Math.sin(a) * side) * speed;
        if (free(w.px + dx, w.pz)) w.px += dx;
        if (free(w.px, w.pz + dz)) w.pz += dz;

        int x = (int) w.px, z = (int) w.pz;
        char m = World.MAP[z].charAt(x);
        if (m == 'p' && !w.taken[z][x]) {
            w.taken[z][x] = true;
            papers++;
            sound.play(1);
        } else if (m == 's' && !used[z][x]) {
            used[z][x] = true;
            sound.play((x + z) % 3);
        } else if (m == 'j' && !used[z][x]) {
            used[z][x] = true;
            scare();
        } else if (m == 'x' && papers == 5) {
            state = 3;
            endAt = SystemClock.uptimeMillis();
        }

        if (!w.jinnOn && (papers > 0 || w.time > 25)) {
            w.jx = 11.5f;
            w.jz = 9.5f;
            if (Math.hypot(w.px - w.jx, w.pz - w.jz) < 4) w.jx = 1.5f;
            w.jinnOn = true;
            sound.play(2);
        }
        if (w.jinnOn) {
            chase(dt);
            float near = (float) Math.hypot(w.px - w.jx, w.pz - w.jz);
            beat -= dt;
            if (near < 4 && beat <= 0) {
                sound.play(4);
                beat = 0.4f + near * 0.2f;
            }
            if (near < 0.5f) {
                state = 2;
                endAt = SystemClock.uptimeMillis();
                scare();
            }
        }
    }

    private void text(Canvas c, String s, float y, float size, int color) {
        p.setColor(color);
        p.setTextSize(getHeight() * size);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, getWidth() / 2f, getHeight() * y, p);
    }

    private void monster(Canvas c) {
        float h = getHeight(), x = getWidth() / 2f + (float) (Math.random() - 0.5) * h * 0.08f;
        c.drawColor(0xFF000000);
        p.setColor(0xFF9CA3AF);
        c.drawOval(x - h * 0.38f, h * 0.02f, x + h * 0.38f, h * 1.1f, p);
        for (int s = -1; s <= 1; s += 2) {
            p.setColor(0xFF000000);
            c.drawCircle(x + s * h * 0.17f, h * 0.36f, h * 0.12f, p);
            p.setColor(0xFFFF0000);
            c.drawCircle(x + s * h * 0.17f, h * 0.36f, h * 0.035f, p);
        }
        p.setColor(0xFF1A0000);
        c.drawOval(x - h * 0.2f, h * 0.55f, x + h * 0.2f, h * 0.95f, p);
        p.setColor(0xFFE5E7EB);
        for (int i = -3; i < 3; i++) {
            Path tooth = new Path();
            tooth.moveTo(x + i * h * 0.055f, h * 0.58f);
            tooth.lineTo(x + (i + 1) * h * 0.055f, h * 0.58f);
            tooth.lineTo(x + (i + 0.5f) * h * 0.055f, h * 0.68f);
            c.drawPath(tooth, p);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        if (state == 1 && hasWindowFocus()) update(Math.min(0.05f, (now - last) / 1000f));
        last = now;
        if (now < scareUntil) {
            monster(c);
        } else if (state == 1) {
            text(c, "برگه‌ها: " + papers + " از ۵" + (papers == 5 ? "  —  در سبز را پیدا کن!" : ""), 0.1f, 0.06f, 0xFFE5E7EB);
            float h = getHeight(), r = h * 0.14f;
            float cx = moveId >= 0 ? startX : h * 0.25f, cy = moveId >= 0 ? startY : h * 0.75f;
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, r, p);
            p.setColor(0x88FFFFFF);
            c.drawCircle(cx + moveX * r, cy + moveY * r, r * 0.42f, p);
            p.setColor(runId >= 0 ? 0xAADC2626 : 0x55DC2626);
            c.drawCircle(getWidth() - h * 0.2f, h * 0.78f, r * 0.8f, p);
            p.setColor(0xFFFFFFFF);
            p.setTextSize(h * 0.055f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText("دویدن", getWidth() - h * 0.2f, h * 0.8f, p);
        } else {
            c.drawColor(0xDD000000);
            String title = state == 0 ? "کلاس آخر" : state == 2 ? "جن تو را گرفت..." : "فرار کردی!";
            text(c, title, 0.35f, 0.15f, state == 3 ? 0xFF4ADE80 : 0xFFDC2626);
            text(c, "دانشگاه ملی مهارت پسران زنجان (الغدیر)", 0.5f, 0.055f, 0xFFE5E7EB);
            text(c, "۵ برگه را جمع کن و از در سبز فرار کن", 0.63f, 0.05f, 0xFF9CA3AF);
            text(c, "چپ: حرکت  |  راست: چرخیدن", 0.72f, 0.05f, 0xFF9CA3AF);
            text(c, "برای شروع لمس کن", 0.87f, 0.065f, 0xFFFFFFFF);
        }
        postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked(), i = e.getActionIndex(), id = e.getPointerId(i);
        if (state != 1) {
            if (a == MotionEvent.ACTION_DOWN && SystemClock.uptimeMillis() - endAt > 1500) restart();
            return true;
        }
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            if (Math.hypot(e.getX(i) - (getWidth() - getHeight() * 0.2f), e.getY(i) - getHeight() * 0.78f)
                    < getHeight() * 0.14f) {
                runId = id;
            } else if (e.getX(i) < getWidth() / 2f) {
                moveId = id;
                startX = e.getX(i);
                startY = e.getY(i);
            } else {
                lookId = id;
                lookX = e.getX(i);
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            for (int n = 0; n < e.getPointerCount(); n++) {
                float max = getHeight() * 0.13f;
                if (e.getPointerId(n) == moveId) {
                    moveX = Math.max(-1, Math.min(1, (e.getX(n) - startX) / max));
                    moveY = Math.max(-1, Math.min(1, (e.getY(n) - startY) / max));
                } else if (e.getPointerId(n) == lookId) {
                    w.yaw += (e.getX(n) - lookX) / getWidth() * 220;
                    lookX = e.getX(n);
                }
            }
        } else if (a == MotionEvent.ACTION_CANCEL) {
            moveId = lookId = runId = -1;
            moveX = moveY = 0;
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
            if (id == moveId) {
                moveId = -1;
                moveX = moveY = 0;
            }
            if (id == lookId) lookId = -1;
            if (id == runId) runId = -1;
        }
        return true;
    }
}
