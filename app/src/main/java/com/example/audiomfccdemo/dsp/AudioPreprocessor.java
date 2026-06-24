package com.example.audiomfccdemo.dsp;

import java.util.Arrays;

public final class AudioPreprocessor {
    public static final class Result {
        public final float[] samples;
        public final int durationMs;
        public final float peakBeforeNormalize;
        public final int speechStartSample;
        public final int speechEndSample;

        Result(float[] samples, int durationMs, float peakBeforeNormalize, int speechStartSample, int speechEndSample) {
            this.samples = samples;
            this.durationMs = durationMs;
            this.peakBeforeNormalize = peakBeforeNormalize;
            this.speechStartSample = speechStartSample;
            this.speechEndSample = speechEndSample;
        }
    }

    public Result process(short[] pcm16) throws AudioProcessingException {
        if (pcm16 == null || pcm16.length == 0) {
            throw new AudioProcessingException("Không có dữ liệu âm thanh.");
        }

        float[] input = shortToFloat(pcm16);
        TrimInfo trimInfo = trimSilence(input);
        int speechSamples = trimInfo.endExclusive - trimInfo.startInclusive;
        int durationMs = Math.round(speechSamples * 1000f / AudioConfig.SAMPLE_RATE);

        if (speechSamples <= 0) {
            throw new AudioProcessingException("Không phát hiện được tiếng nói/âm thanh hữu ích. Hãy nói gần mic hơn.");
        }
        if (durationMs < AudioConfig.MIN_SPEECH_MS) {
            throw new AudioProcessingException("Âm thanh sau khi cắt im lặng quá ngắn: " + durationMs + "ms.");
        }
        if (durationMs > AudioConfig.MAX_SPEECH_MS) {
            throw new AudioProcessingException("Âm thanh sau khi cắt im lặng quá dài: " + durationMs + "ms.");
        }

        float[] speech = Arrays.copyOfRange(input, trimInfo.startInclusive, trimInfo.endExclusive);
        float peak = peakAbs(speech);
        if (peak < AudioConfig.MIN_PEAK) {
            throw new AudioProcessingException("Âm thanh quá nhỏ. Peak=" + format(peak) + ". Hãy nói gần mic hơn.");
        }

        peakNormalizeInPlace(speech, peak);
        preEmphasisInPlace(speech, AudioConfig.PRE_EMPHASIS_ALPHA);

        return new Result(speech, durationMs, peak, trimInfo.startInclusive, trimInfo.endExclusive);
    }

    public static float[] shortToFloat(short[] pcm16) {
        float[] out = new float[pcm16.length];
        for (int i = 0; i < pcm16.length; i++) {
            out[i] = Math.max(-1f, Math.min(1f, pcm16[i] / 32768f));
        }
        return out;
    }

    private TrimInfo trimSilence(float[] samples) {
        int frameSize = Math.max(1, AudioConfig.SAMPLE_RATE * AudioConfig.TRIM_FRAME_MS / 1000);
        int hopSize = Math.max(1, AudioConfig.SAMPLE_RATE * AudioConfig.TRIM_HOP_MS / 1000);
        if (samples.length <= frameSize) {
            return new TrimInfo(0, samples.length);
        }

        int frameCount = 1 + (samples.length - frameSize) / hopSize;
        double[] rms = new double[frameCount];
        double maxRms = 0.0;
        for (int f = 0; f < frameCount; f++) {
            int start = f * hopSize;
            double sumSq = 0.0;
            for (int i = 0; i < frameSize; i++) {
                float v = samples[start + i];
                sumSq += v * v;
            }
            double value = Math.sqrt(sumSq / frameSize);
            rms[f] = value;
            if (value > maxRms) maxRms = value;
        }

        double threshold = Math.max(0.01, maxRms * 0.08);
        int first = -1;
        int last = -1;
        for (int f = 0; f < frameCount; f++) {
            if (rms[f] >= threshold) {
                if (first < 0) first = f;
                last = f;
            }
        }

        if (first < 0) {
            return new TrimInfo(0, 0);
        }

        int margin = AudioConfig.SAMPLE_RATE * AudioConfig.TRIM_MARGIN_MS / 1000;
        int start = Math.max(0, first * hopSize - margin);
        int end = Math.min(samples.length, last * hopSize + frameSize + margin);
        return new TrimInfo(start, Math.max(start, end));
    }

    private static float peakAbs(float[] samples) {
        float peak = 0f;
        for (float v : samples) {
            float a = Math.abs(v);
            if (a > peak) peak = a;
        }
        return peak;
    }

    private static void peakNormalizeInPlace(float[] samples, float peak) {
        if (peak <= 0f) return;
        float inv = 1f / peak;
        for (int i = 0; i < samples.length; i++) {
            samples[i] = Math.max(-1f, Math.min(1f, samples[i] * inv));
        }
    }

    private static void preEmphasisInPlace(float[] samples, float alpha) {
        if (samples.length < 2) return;
        float prev = samples[0];
        for (int i = 1; i < samples.length; i++) {
            float current = samples[i];
            samples[i] = current - alpha * prev;
            prev = current;
        }
    }

    private static String format(float value) {
        return String.format(java.util.Locale.US, "%.4f", value);
    }

    private static final class TrimInfo {
        final int startInclusive;
        final int endExclusive;

        TrimInfo(int startInclusive, int endExclusive) {
            this.startInclusive = startInclusive;
            this.endExclusive = endExclusive;
        }
    }
}
