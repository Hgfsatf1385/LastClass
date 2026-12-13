package com.example.alghadir;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import java.util.Random;

/** صداها با کد ساخته می‌شوند: 0 زمزمه، 1 ضربه در، 2 خنده، 3 جیغ، 4 ضربان قلب */
public class Sound {
    private static final int RATE = 22050;
    private final AudioTrack[] tracks = new AudioTrack[5];

    Sound() {
        float[] length = {2f, 0.8f, 1.8f, 1.3f, 0.5f};
        Random r = new Random();
        for (int k = 0; k < 5; k++) {
            short[] d = new short[(int) (RATE * length[k])];
            double low = 0, phase = 0;
            for (int i = 0; i < d.length; i++) {
                double t = (double) i / RATE, n = r.nextDouble() * 2 - 1, s;
                low += (n - low) * 0.15;
                if (k == 0) s = (n - low) * 0.25 * Math.max(0, Math.sin(t * 11)) * Math.sin(Math.PI * t / 2);
                else if (k == 1) s = (Math.sin(t * 2 * Math.PI * 55) + low) * Math.exp(-t * 7);
                else if (k == 2) {
                    phase += 2 * Math.PI * (170 - t * 40) / RATE;
                    s = Math.signum(Math.sin(phase)) * 0.4 * Math.max(0, Math.sin(t * 24)) * (1 - t / 1.8);
                } else if (k == 3) {
                    phase += 2 * Math.PI * (900 + 500 * Math.sin(t * 37) - t * 200) / RATE;
                    s = (Math.sin(phase) * 0.7 + n * 0.5) * (1 - t / 1.3);
                } else s = Math.sin(t * 2 * Math.PI * 50) * (Math.exp(-t * 18) + (t > 0.2 ? Math.exp(-(t - 0.2) * 18) : 0));
                d[i] = (short) (Math.max(-1, Math.min(1, s)) * 32000);
            }
            tracks[k] = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, d.length * 2, AudioTrack.MODE_STATIC);
            tracks[k].write(d, 0, d.length);
        }
    }

    void play(int k) {
        AudioTrack t = tracks[k];
        t.stop();
        t.reloadStaticData();
        t.play();
    }
}
