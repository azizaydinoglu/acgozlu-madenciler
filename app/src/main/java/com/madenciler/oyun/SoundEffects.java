package com.madenciler.oyun;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Harici ses dosyasi gerektirmeyen hafif arcade ses efektleri.
 * Android 5.0+ Lollipop cihazlarda sifir bellek yuku ile calisir.
 */
public class SoundEffects {
    private static final int SAMPLE_RATE = 22050;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile boolean muted = false;

    public boolean isMuted() {
        return muted;
    }

    public void toggleMute() {
        muted = !muted;
    }

    public void playClick() {
        playSequence(new double[]{660}, new int[]{55});
    }

    public void playGem() {
        playSequence(new double[]{523.25, 659.25, 783.99}, new int[]{80, 80, 140});
    }

    public void playChest() {
        playSequence(new double[]{523.25, 659.25, 783.99, 1046.5}, new int[]{90, 90, 90, 220});
    }

    public void playTrapWarning() {
        playSequence(new double[]{310, 260}, new int[]{130, 180});
    }

    public void playCollapse() {
        playSequence(new double[]{240, 190, 140, 95}, new int[]{120, 130, 150, 260});
    }

    public void playVictory() {
        playSequence(new double[]{523.25, 659.25, 783.99, 659.25, 1046.5}, new int[]{100, 100, 100, 90, 280});
    }

    private void playSequence(final double[] freqs, final int[] durationsMs) {
        if (muted) return;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    int totalSamples = 0;
                    for (int ms : durationsMs) {
                        totalSamples += (SAMPLE_RATE * ms) / 1000;
                    }
                    short[] pcm = new short[totalSamples];
                    int offset = 0;
                    for (int n = 0; n < freqs.length; n++) {
                        int count = (SAMPLE_RATE * durationsMs[n]) / 1000;
                        double freq = freqs[n];
                        for (int i = 0; i < count; i++) {
                            double env = 1.0;
                            if (i < 150) env = i / 150.0;
                            else if (i > count - 250) env = Math.max(0, (count - i) / 250.0);
                            double angle = 2.0 * Math.PI * i * freq / SAMPLE_RATE;
                            pcm[offset + i] = (short) (Math.sin(angle) * 14000.0 * env);
                        }
                        offset += count;
                    }

                    int bufferBytes = pcm.length * 2;
                    @SuppressWarnings("deprecation")
                    AudioTrack track = new AudioTrack(
                            AudioManager.STREAM_MUSIC,
                            SAMPLE_RATE,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,
                            bufferBytes,
                            AudioTrack.MODE_STATIC
                    );
                    track.write(pcm, 0, pcm.length);
                    track.play();
                    Thread.sleep(Math.max(120, (totalSamples * 1000L) / SAMPLE_RATE + 60));
                    track.stop();
                    track.release();
                } catch (Throwable ignored) {
                    // Ses donanimi mesgulse oyunu etkileme
                }
            }
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
