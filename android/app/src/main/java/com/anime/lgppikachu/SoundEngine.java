package com.anime.lgppikachu;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SoundEngine {
    private static final int SAMPLE_RATE = 22050;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final Random rng = new Random();
    private volatile boolean muted = false;
    private volatile boolean bgmRunning = false;
    private volatile String bgmMode = "title";
    private Thread bgmThread;

    public boolean isMuted() { return muted; }

    public void setMuted(boolean m) {
        this.muted = m;
        if (m) stopBgm();
        else startBgm(bgmMode);
    }

    public boolean toggleMute() {
        setMuted(!muted);
        return muted;
    }

    public void click() { playTone(760, 1020, 0.06f, 0.25f, 1); }
    public void step() { playTone(185, 105, 0.045f, 0.07f, 1); }
    public void pikaJoy() {
        pool.execute(() -> {
            writeToneSeq(new double[]{880, 1175}, new double[]{1260, 1568}, new float[]{0.09f, 0.14f}, 0.25f, 0);
        });
    }
    public void itemGet() {
        pool.execute(() -> writeNotes(new double[]{659, 784, 988, 1318}, 0.11f, 0.22f, 1));
    }
    public void heal() {
        pool.execute(() -> writeNotes(new double[]{523.25, 659.25, 783.99, 1046.5, 1318.5}, 0.15f, 0.25f, 1));
    }
    public void encounter() {
        pool.execute(() -> {
            writeNoise(0.14f, 0.22f);
            writeNotes(new double[]{523, 659, 784, 1046, 988, 1046}, 0.075f, 0.18f, 2);
        });
    }
    public void levelUp() {
        pool.execute(() -> writeNotes(new double[]{523, 659, 784, 659, 1046, 1318}, 0.10f, 0.24f, 1));
    }
    public void victory() {
        pool.execute(() -> writeNotes(new double[]{523, 659, 784, 1046, 784, 1046, 1318, 1568}, 0.13f, 0.25f, 1));
    }
    public void ballThrow() { playTone(320, 760, 0.18f, 0.22f, 0); }
    public void ballWobble() {
        pool.execute(() -> writeNotes(new double[]{260, 310}, 0.08f, 0.20f, 1));
    }
    public void catchSuccess() {
        pool.execute(() -> writeNotes(new double[]{523, 659, 784, 1046, 988, 1046, 1318}, 0.11f, 0.25f, 1));
    }
    public void hit(boolean superEff) {
        pool.execute(() -> {
            writeNoise(0.10f, 0.28f);
            writeToneSeq(new double[]{superEff ? 240 : 160}, new double[]{55}, new float[]{0.14f}, 0.26f, 2);
        });
    }

    public void attack(String type) {
        pool.execute(() -> {
            if ("electric".equals(type)) {
                writeNoise(0.32f, 0.24f);
                writeToneSeq(new double[]{1350, 920, 1650, 620, 1180}, new double[]{320, 240, 280, 190, 220},
                    new float[]{0.06f, 0.06f, 0.06f, 0.06f, 0.10f}, 0.22f, 2);
            } else if ("fire".equals(type)) {
                writeNoise(0.45f, 0.28f);
                writeToneSeq(new double[]{190}, new double[]{95}, new float[]{0.28f}, 0.16f, 2);
            } else if ("water".equals(type)) {
                writeNoise(0.30f, 0.18f);
                writeToneSeq(new double[]{360, 480, 620}, new double[]{760, 880, 1040}, new float[]{0.08f, 0.08f, 0.10f}, 0.20f, 0);
            } else if ("grass".equals(type)) {
                writeNotes(new double[]{760, 690, 820, 740, 920}, 0.075f, 0.18f, 1);
            } else if ("ghost".equals(type)) {
                writeToneSeq(new double[]{330, 495}, new double[]{115, 160}, new float[]{0.22f, 0.22f}, 0.22f, 0);
            } else if ("flying".equals(type)) {
                writeNoise(0.28f, 0.22f);
                writeToneSeq(new double[]{680}, new double[]{1450}, new float[]{0.20f}, 0.16f, 1);
            } else {
                writeNoise(0.14f, 0.26f);
                writeToneSeq(new double[]{260}, new double[]{72}, new float[]{0.14f}, 0.25f, 1);
            }
        });
    }

    public synchronized void startBgm(String mode) {
        this.bgmMode = mode;
        if (muted) return;
        stopBgm();
        bgmRunning = true;
        final double[] notes;
        final int stepMs;
        final int wave;
        final float vol;
        switch (mode) {
            case "battle":
                notes = new double[]{330, 392, 440, 392, 330, 294, 330, 440, 494, 440, 392, 330, 392, 440, 523, 494};
                stepMs = 155; wave = 1; vol = 0.055f;
                break;
            case "stadium":
                notes = new double[]{294, 349, 440, 523, 440, 392, 440, 587, 523, 440, 392, 349, 392, 440, 523, 659};
                stepMs = 140; wave = 2; vol = 0.042f;
                break;
            case "title":
                notes = new double[]{523, 659, 784, 1046, 880, 784, 659, 587, 523, 659, 784, 988, 1046, 0, 784, 0};
                stepMs = 240; wave = 1; vol = 0.052f;
                break;
            default:
                notes = new double[]{523, 587, 659, 784, 659, 587, 523, 440, 494, 523, 587, 659, 587, 0, 523, 0};
                stepMs = 235; wave = 0; vol = 0.048f;
                break;
        }
        bgmThread = new Thread(() -> {
            int step = 0;
            while (bgmRunning && !muted) {
                double n = notes[step % notes.length];
                if (n > 0) {
                    short[] pcm = renderTone(n, n, stepMs * 0.85f / 1000f, vol, wave);
                    playPcm(pcm);
                } else {
                    try { Thread.sleep(stepMs); } catch (InterruptedException ignored) { break; }
                }
                if (n > 0) {
                    try { Thread.sleep(25); } catch (InterruptedException ignored) { break; }
                }
                step++;
            }
        }, "BGM-Thread");
        bgmThread.setDaemon(true);
        bgmThread.start();
    }

    public synchronized void stopBgm() {
        bgmRunning = false;
        if (bgmThread != null) {
            bgmThread.interrupt();
            bgmThread = null;
        }
    }

    public void release() {
        stopBgm();
        pool.shutdownNow();
    }

    private void playTone(double f0, double f1, float dur, float vol, int wave) {
        if (muted) return;
        pool.execute(() -> playPcm(renderTone(f0, f1, dur, vol, wave)));
    }

    private void writeNotes(double[] freqs, float noteDur, float vol, int wave) {
        if (muted) return;
        for (double f : freqs) {
            if (muted) return;
            playPcm(renderTone(f, f, noteDur, vol, wave));
        }
    }

    private void writeToneSeq(double[] f0, double[] f1, float[] dur, float vol, int wave) {
        if (muted) return;
        for (int i = 0; i < f0.length; i++) {
            if (muted) return;
            playPcm(renderTone(f0[i], f1[i], dur[i], vol, wave));
        }
    }

    private void writeNoise(float dur, float vol) {
        if (muted) return;
        int n = Math.max(1, (int) (SAMPLE_RATE * dur));
        short[] pcm = new short[n];
        double lp = 0;
        for (int i = 0; i < n; i++) {
            float env = 1f - (float) i / n;
            double raw = rng.nextDouble() * 2.0 - 1.0;
            lp = lp * 0.65 + raw * 0.35;
            pcm[i] = (short) (lp * vol * env * 32767);
        }
        playPcm(pcm);
    }

    private short[] renderTone(double f0, double f1, float dur, float vol, int wave) {
        int n = Math.max(1, (int) (SAMPLE_RATE * dur));
        short[] pcm = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            double freq = f0 + (f1 - f0) * t;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double s;
            if (wave == 1) s = (2.0 / Math.PI) * Math.asin(Math.sin(phase)); // triangle
            else if (wave == 2) s = (phase / Math.PI % 2.0) - 1.0; // sawtooth
            else s = Math.sin(phase); // sine
            float env = Math.min(1f, t / 0.08f) * (float) Math.pow(1f - t, 1.35);
            pcm[i] = (short) (s * vol * env * 32767);
        }
        return pcm;
    }

    private void playPcm(short[] pcm) {
        if (muted || pcm.length == 0) return;
        AudioTrack track = null;
        try {
            track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                .setAudioFormat(new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build())
                .setBufferSizeInBytes(Math.max(pcm.length * 2, AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
            track.write(pcm, 0, pcm.length);
            track.play();
            Thread.sleep(Math.max(15, (long) (pcm.length * 1000.0 / SAMPLE_RATE)));
        } catch (Throwable ignored) {
        } finally {
            if (track != null) {
                try { track.stop(); track.release(); } catch (Throwable ignored) {}
            }
        }
    }
}
