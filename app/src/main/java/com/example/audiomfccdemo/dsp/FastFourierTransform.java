package com.example.audiomfccdemo.dsp;

final class FastFourierTransform {
    private FastFourierTransform() {}

    static void fft(double[] real, double[] imag) {
        int n = real.length;
        if (n != imag.length) throw new IllegalArgumentException("real/imag length mismatch");
        if (Integer.bitCount(n) != 1) throw new IllegalArgumentException("FFT length must be power of 2");

        int j = 0;
        for (int i = 1; i < n; i++) {
            int bit = n >> 1;
            while ((j & bit) != 0) {
                j ^= bit;
                bit >>= 1;
            }
            j ^= bit;
            if (i < j) {
                double tr = real[i]; real[i] = real[j]; real[j] = tr;
                double ti = imag[i]; imag[i] = imag[j]; imag[j] = ti;
            }
        }

        for (int len = 2; len <= n; len <<= 1) {
            double angle = -2.0 * Math.PI / len;
            double wLenR = Math.cos(angle);
            double wLenI = Math.sin(angle);
            for (int i = 0; i < n; i += len) {
                double wR = 1.0;
                double wI = 0.0;
                int half = len >> 1;
                for (int k = 0; k < half; k++) {
                    int u = i + k;
                    int v = i + k + half;
                    double vr = real[v] * wR - imag[v] * wI;
                    double vi = real[v] * wI + imag[v] * wR;
                    real[v] = real[u] - vr;
                    imag[v] = imag[u] - vi;
                    real[u] += vr;
                    imag[u] += vi;

                    double nextWR = wR * wLenR - wI * wLenI;
                    double nextWI = wR * wLenI + wI * wLenR;
                    wR = nextWR;
                    wI = nextWI;
                }
            }
        }
    }
}
