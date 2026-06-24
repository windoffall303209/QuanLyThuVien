package com.example.audiomfccdemo.dsp;

import java.util.Arrays;

public final class MfccExtractor {
    private final int sampleRate;
    private final int frameSize;
    private final int hopSize;
    private final int nFft;
    private final int nMels;
    private final int nMfcc;
    private final double[] hammingWindow;
    private final double[][] melFilterBank;
    private final double[][] dctMatrix;

    public MfccExtractor() {
        this(AudioConfig.SAMPLE_RATE, AudioConfig.FRAME_SIZE, AudioConfig.HOP_SIZE,
                AudioConfig.N_FFT, AudioConfig.N_MELS, AudioConfig.N_MFCC);
    }

    public MfccExtractor(int sampleRate, int frameSize, int hopSize, int nFft, int nMels, int nMfcc) {
        if (nFft < frameSize) throw new IllegalArgumentException("nFft must be >= frameSize");
        if (Integer.bitCount(nFft) != 1) throw new IllegalArgumentException("nFft must be power of 2");
        this.sampleRate = sampleRate;
        this.frameSize = frameSize;
        this.hopSize = hopSize;
        this.nFft = nFft;
        this.nMels = nMels;
        this.nMfcc = nMfcc;
        this.hammingWindow = createHammingWindow(frameSize);
        this.melFilterBank = createMelFilterBank(sampleRate, nFft, nMels);
        this.dctMatrix = createDctMatrix(nMfcc, nMels);
    }

    public FeatureMatrix extract(float[] signal) throws AudioProcessingException {
        if (signal == null || signal.length == 0) {
            throw new AudioProcessingException("Không có signal để trích MFCC.");
        }
        if (signal.length < frameSize) {
            signal = Arrays.copyOf(signal, frameSize);
        }

        int frames = 1 + Math.max(0, (signal.length - frameSize) / hopSize);
        if (frames <= 0) {
            throw new AudioProcessingException("Không đủ frame để trích MFCC.");
        }

        float[] mfcc = new float[frames * nMfcc];
        double[] real = new double[nFft];
        double[] imag = new double[nFft];
        double[] powerSpectrum = new double[nFft / 2 + 1];
        double[] logMel = new double[nMels];

        for (int frame = 0; frame < frames; frame++) {
            int offset = frame * hopSize;
            Arrays.fill(real, 0.0);
            Arrays.fill(imag, 0.0);
            for (int i = 0; i < frameSize; i++) {
                real[i] = signal[offset + i] * hammingWindow[i];
            }

            FastFourierTransform.fft(real, imag);

            for (int k = 0; k < powerSpectrum.length; k++) {
                powerSpectrum[k] = (real[k] * real[k] + imag[k] * imag[k]) / nFft;
            }

            for (int m = 0; m < nMels; m++) {
                double energy = 0.0;
                double[] filter = melFilterBank[m];
                for (int k = 0; k < powerSpectrum.length; k++) {
                    energy += powerSpectrum[k] * filter[k];
                }
                logMel[m] = Math.log(Math.max(energy, 1e-12));
            }

            for (int c = 0; c < nMfcc; c++) {
                double value = 0.0;
                double[] row = dctMatrix[c];
                for (int m = 0; m < nMels; m++) {
                    value += row[m] * logMel[m];
                }
                mfcc[frame * nMfcc + c] = (float) value;
            }
        }

        cepstralMeanVarianceNormalize(mfcc, frames, nMfcc);
        float[] delta = computeDelta(mfcc, frames, nMfcc, AudioConfig.DELTA_WINDOW);
        float[] deltaDelta = computeDelta(delta, frames, nMfcc, AudioConfig.DELTA_WINDOW);
        float[] joined = concatenateFeatures(mfcc, delta, deltaDelta, frames, nMfcc);
        return new FeatureMatrix(frames, nMfcc * 3, joined);
    }

    private static double[] createHammingWindow(int length) {
        double[] out = new double[length];
        if (length == 1) {
            out[0] = 1.0;
            return out;
        }
        for (int i = 0; i < length; i++) {
            out[i] = 0.54 - 0.46 * Math.cos(2.0 * Math.PI * i / (length - 1));
        }
        return out;
    }

    private static double[][] createMelFilterBank(int sampleRate, int nFft, int nMels) {
        int bins = nFft / 2 + 1;
        double minMel = hzToMel(0.0);
        double maxMel = hzToMel(sampleRate / 2.0);
        double[] melPoints = new double[nMels + 2];
        double[] hzPoints = new double[nMels + 2];
        int[] binPoints = new int[nMels + 2];

        for (int i = 0; i < melPoints.length; i++) {
            melPoints[i] = minMel + (maxMel - minMel) * i / (nMels + 1);
            hzPoints[i] = melToHz(melPoints[i]);
            binPoints[i] = Math.min(bins - 1, (int) Math.floor((nFft + 1) * hzPoints[i] / sampleRate));
        }

        double[][] filters = new double[nMels][bins];
        for (int m = 1; m <= nMels; m++) {
            int left = binPoints[m - 1];
            int center = binPoints[m];
            int right = binPoints[m + 1];
            if (center == left) center = Math.min(center + 1, bins - 1);
            if (right == center) right = Math.min(right + 1, bins - 1);

            for (int k = left; k < center && k < bins; k++) {
                filters[m - 1][k] = (k - left) / Math.max(1.0, center - left);
            }
            for (int k = center; k < right && k < bins; k++) {
                filters[m - 1][k] = (right - k) / Math.max(1.0, right - center);
            }
        }
        return filters;
    }

    private static double[][] createDctMatrix(int nMfcc, int nMels) {
        double[][] matrix = new double[nMfcc][nMels];
        double scale0 = Math.sqrt(1.0 / nMels);
        double scale = Math.sqrt(2.0 / nMels);
        for (int c = 0; c < nMfcc; c++) {
            double s = c == 0 ? scale0 : scale;
            for (int m = 0; m < nMels; m++) {
                matrix[c][m] = s * Math.cos(Math.PI * c * (m + 0.5) / nMels);
            }
        }
        return matrix;
    }

    private static double hzToMel(double hz) {
        return 2595.0 * Math.log10(1.0 + hz / 700.0);
    }

    private static double melToHz(double mel) {
        return 700.0 * (Math.pow(10.0, mel / 2595.0) - 1.0);
    }

    private static void cepstralMeanVarianceNormalize(float[] data, int frames, int dims) {
        if (frames <= 1) return;
        for (int d = 0; d < dims; d++) {
            double mean = 0.0;
            for (int f = 0; f < frames; f++) mean += data[f * dims + d];
            mean /= frames;
            double variance = 0.0;
            for (int f = 0; f < frames; f++) {
                double diff = data[f * dims + d] - mean;
                variance += diff * diff;
            }
            double std = Math.sqrt(variance / frames + 1e-8);
            for (int f = 0; f < frames; f++) {
                data[f * dims + d] = (float) ((data[f * dims + d] - mean) / std);
            }
        }
    }

    private static float[] computeDelta(float[] data, int frames, int dims, int window) {
        float[] out = new float[data.length];
        double denom = 0.0;
        for (int n = 1; n <= window; n++) denom += n * n;
        denom *= 2.0;

        for (int f = 0; f < frames; f++) {
            for (int d = 0; d < dims; d++) {
                double sum = 0.0;
                for (int n = 1; n <= window; n++) {
                    int prev = clamp(f - n, 0, frames - 1);
                    int next = clamp(f + n, 0, frames - 1);
                    sum += n * (data[next * dims + d] - data[prev * dims + d]);
                }
                out[f * dims + d] = (float) (sum / denom);
            }
        }
        return out;
    }

    private static float[] concatenateFeatures(float[] mfcc, float[] delta, float[] deltaDelta, int frames, int nMfcc) {
        int dims = nMfcc * 3;
        float[] out = new float[frames * dims];
        for (int f = 0; f < frames; f++) {
            int baseOut = f * dims;
            int baseIn = f * nMfcc;
            System.arraycopy(mfcc, baseIn, out, baseOut, nMfcc);
            System.arraycopy(delta, baseIn, out, baseOut + nMfcc, nMfcc);
            System.arraycopy(deltaDelta, baseIn, out, baseOut + nMfcc * 2, nMfcc);
        }
        return out;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
