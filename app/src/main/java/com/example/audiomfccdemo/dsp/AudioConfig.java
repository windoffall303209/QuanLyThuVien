package com.example.audiomfccdemo.dsp;

public final class AudioConfig {
    private AudioConfig() {}

    public static final int SAMPLE_RATE = 16_000;
    public static final int RECORD_DURATION_MS = 3_000;
    public static final int MIN_SPEECH_MS = 400;
    public static final int MAX_SPEECH_MS = 3_200;
    public static final int TRIM_FRAME_MS = 20;
    public static final int TRIM_HOP_MS = 10;
    public static final int TRIM_MARGIN_MS = 80;

    public static final float MIN_PEAK = 0.012f;
    public static final float PRE_EMPHASIS_ALPHA = 0.97f;

    public static final int FRAME_MS = 25;
    public static final int HOP_MS = 10;
    public static final int FRAME_SIZE = SAMPLE_RATE * FRAME_MS / 1000;
    public static final int HOP_SIZE = SAMPLE_RATE * HOP_MS / 1000;
    public static final int N_FFT = 512;
    public static final int N_MELS = 40;
    public static final int N_MFCC = 20;
    public static final int DELTA_WINDOW = 2;
    public static final int FEATURE_VERSION = 1;

    public static final double DTW_BAND_RATIO = 0.15;

    public static final String FEATURE_DESCRIPTION =
            "16kHz mono + VAD trim + peak normalize + pre-emphasis 0.97 + " +
            "MFCC20 + delta + delta-delta + exact DTW normalized";
}
