package backend;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Audio engine: Neru's talking beeps (sounds/neru_*.wav) and verdict voice (sounds/safe.wav, unsafe.wav). */
public final class SoundEngine {

    public static final int RATE = 22050;

    private SoundEngine() {}

    /** sounds/safe.wav or sounds/unsafe.wav; null if missing. */
    public static File findFile(String kind) {
        return AssetLocator.findIn("sounds", kind + ".wav");
    }

    private static short[] decodeFirstChannel(AudioInputStream in, AudioFormat fmt) throws Exception {
        byte[] raw = in.readAllBytes();
        int ch = fmt.getChannels();
        int frames = raw.length / (2 * ch);
        short[] src = new short[frames];
        for (int i = 0; i < frames; i++) {
            src[i] = (short) ((raw[i * 2 * ch] & 0xFF) | (raw[i * 2 * ch + 1] << 8));
        }
        return src;
    }

    /** Reads a WAV as mono samples in [-1, 1] at RATE Hz (linear resampling); null if unreadable. */
    public static double[] loadSample(File f) {
        if (f == null) return null;
        try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
            AudioFormat sf = in.getFormat();
            AudioFormat pf = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, sf.getSampleRate(), 16,
                    sf.getChannels(), sf.getChannels() * 2, sf.getSampleRate(), false);
            short[] src = decodeFirstChannel(AudioSystem.getAudioInputStream(pf, in), sf);
            if (src.length < 2) return null;
            int n = (int) (src.length * (double) RATE / sf.getSampleRate());
            double[] out = new double[n];
            for (int i = 0; i < n; i++) {
                double p = i * sf.getSampleRate() / RATE;
                int a = (int) p, b = Math.min(a + 1, src.length - 1);
                out[i] = (src[Math.min(a, src.length - 1)] * (1 - (p - a)) + src[b] * (p - a)) / 32768.0;
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    /** Builds a narration voice track matching tl.total seconds using Neru's phone beeps. */
    public static byte[] neruTrack(ExplanationEngine.Timeline tl) {
        int totalSamples = (int) Math.round(tl.total * RATE);
        double[] sig = new double[totalSamples];
        double[] full = loadSample(AssetLocator.findIn("sounds", "neru_full.wav"));
        List<double[]> beeps = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            double[] b = loadSample(AssetLocator.findIn("sounds", "neru_beep_" + i + ".wav"));
            if (b != null) beeps.add(b);
        }
        Random pick = new Random(7);
        int blip = 0, last = -1, free = 0;
        boolean opening = true;
        for (ExplanationEngine.Seg s : tl.segs) {
            if (!s.say) continue;
            int end = Math.min(totalSamples, (int) Math.round(s.end * RATE));
            if (opening && full != null) {
                int a = (int) Math.round(s.start * RATE);
                mix(sig, full, a, end);
                free = Math.min(end, a + full.length) + (int) (RATE * 0.08);
            }
            opening = false;
            if (beeps.isEmpty()) continue;
            for (int k = 0; k < s.text.length(); k++) {
                if (!Character.isLetterOrDigit(s.text.charAt(k))) continue;
                if (blip++ % 2 != 0) continue;
                int a = (int) Math.round((s.start + s.t[k]) * RATE);
                if (a < free || a >= end) continue;
                int n = pick.nextInt(beeps.size());
                if (n == last) n = (n + 1) % beeps.size();
                last = n;
                mix(sig, beeps.get(n), a, totalSamples);
                free = a + beeps.get(n).length + (int) (RATE * 0.025);
            }
        }
        double peak = 1e-9;
        for (double v : sig) peak = Math.max(peak, Math.abs(v));
        byte[] pcm = new byte[totalSamples * 2];
        for (int i = 0; i < totalSamples; i++) {
            short v = (short) (30000 * sig[i] / peak);
            pcm[2 * i] = (byte) (v & 0xFF);
            pcm[2 * i + 1] = (byte) ((v >> 8) & 0xFF);
        }
        return pcm;
    }

    private static void mix(double[] sig, double[] clip, int a, int end) {
        int len = Math.min(clip.length, Math.min(end, sig.length) - a);
        int fade = (int) (RATE * 0.003);
        for (int i = 0; i < len; i++) {
            sig[a + i] += clip[i] * Math.min(1.0, Math.min(i, len - 1 - i) / (double) fade);
        }
    }

    /** Starts playing raw 16-bit mono PCM (RATE Hz); returns the clip or null if no audio device is available. */
    public static Clip startPcm(byte[] pcm) {
        try {
            Clip c = AudioSystem.getClip();
            c.open(new AudioInputStream(new ByteArrayInputStream(pcm), new AudioFormat(RATE, 16, 1, true, false), pcm.length / 2));
            c.start();
            return c;
        } catch (Throwable t) {
            return null;
        }
    }

    public static void stopClip(Clip c) {
        if (c == null) return;
        try { c.stop(); c.close(); } catch (Throwable ignored) { }
    }

    /** Plays the voice for "safe" or "unsafe" asynchronously (silent if missing or no audio device). */
    public static void play(String kind) {
        File file = findFile(kind);
        if (file == null) return;
        Thread t = new Thread(() -> {
            try {
                try {
                    playStream(AudioSystem.getAudioInputStream(file));
                } catch (Exception direct) {
                    playStream(resample(AudioSystem.getAudioInputStream(file), 44100));
                }
            } catch (Throwable ignored) { }
        }, "voice");
        t.setDaemon(true);
        t.start();
    }

    private static void playStream(AudioInputStream ais) throws Exception {
        Clip clip = AudioSystem.getClip();
        clip.open(ais);
        clip.start();
        Thread.sleep(clip.getMicrosecondLength() / 1000 + 250);
        clip.close();
    }

    private static AudioInputStream resample(AudioInputStream in, int newRate) throws Exception {
        AudioFormat f = in.getFormat();
        short[] src = decodeFirstChannel(in, f);
        int n = (int) ((long) src.length * newRate / f.getSampleRate());
        byte[] out = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            double p = i * (double) f.getSampleRate() / newRate;
            int a = (int) p, b = Math.min(a + 1, src.length - 1);
            short s = (short) (src[Math.min(a, src.length - 1)] * (1 - (p - a)) + src[b] * (p - a));
            out[2 * i] = (byte) (s & 0xFF);
            out[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return new AudioInputStream(new ByteArrayInputStream(out), new AudioFormat(newRate, 16, 1, true, false), n);
    }
}
