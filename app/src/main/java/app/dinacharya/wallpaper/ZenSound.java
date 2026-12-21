package app.dinacharya.wallpaper;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.Map;

/**
 * Plays the ambient sound of Zen Space as a seamless loop of {@link ZenNoise} (made in code, no files). One sound at a time; choosing another
 * replaces it, and silence stops it. All calls come from the main thread; the sound itself is made on another thread the first time.
 */
final class ZenSound {
    private static final Map<Integer, short[]> CACHE = new HashMap<>();

    private final Handler main = new Handler(Looper.getMainLooper());
    private AudioTrack track;
    private int sound = ZenRules.SND_NONE;
    private int volume = 60;
    /** Bumped on every change, so a sound that finishes being made after the person chose another is dropped. */
    private int generation;

    /** Plays {@code which} ({@link ZenRules#SND_NONE} stops) at {@code vol} percent. */
    void play(final int which, int vol) {
        volume = ZenRules.volume(vol);
        if (which == sound && track != null) {
            apply();
            return;
        }
        stopTrack();
        sound = ZenRules.sound(which);
        final int mine = ++generation;
        if (sound == ZenRules.SND_NONE) return;
        final int wanted = sound;
        new Thread(() -> {
            short[] pcm;
            synchronized (CACHE) {
                pcm = CACHE.get(wanted);
                if (pcm == null) {
                    pcm = ZenNoise.loop(wanted);
                    CACHE.put(wanted, pcm);
                }
            }
            final short[] made = pcm;
            main.post(() -> {
                if (mine != generation) return;
                start(made);
            });
        }, "zen-sound").start();
    }

    void setVolume(int vol) {
        volume = ZenRules.volume(vol);
        apply();
    }

    private void start(short[] pcm) {
        try {
            AudioTrack t = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(ZenNoise.RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            t.write(pcm, 0, pcm.length);
            t.setLoopPoints(0, pcm.length, -1);
            track = t;
            apply();
            t.play();
        } catch (RuntimeException e) {
            // no sound on this phone right now: Zen Space goes on in silence
            track = null;
        }
    }

    private void apply() {
        AudioTrack t = track;
        if (t == null) return;
        try {
            float v = volume / 100f;
            t.setVolume(v * v);   // a curve, so the low end of the slider is gentle
        } catch (RuntimeException ignored) {
            // the track was released
        }
    }

    private void stopTrack() {
        AudioTrack t = track;
        track = null;
        if (t == null) return;
        try {
            t.stop();
        } catch (RuntimeException ignored) {
            // it was not playing
        }
        try {
            t.release();
        } catch (RuntimeException ignored) {
            // already gone
        }
    }

    /** Silence, and let go of the sound. */
    void stop() {
        generation++;
        sound = ZenRules.SND_NONE;
        stopTrack();
    }
}
