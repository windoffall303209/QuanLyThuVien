package com.example.audiomfccdemo.dsp;

import java.util.Arrays;

public final class DtwMatcher {
    private static final double INF = 1e100;

    public double distance(FeatureMatrix a, FeatureMatrix b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) return INF;
        if (a.dims != b.dims) throw new IllegalArgumentException("Feature dims mismatch");

        int n = a.frames;
        int m = b.frames;
        int band = Math.max(Math.abs(n - m), (int) Math.ceil(Math.max(n, m) * AudioConfig.DTW_BAND_RATIO));

        double[] prevCost = new double[m + 1];
        double[] currCost = new double[m + 1];
        int[] prevLen = new int[m + 1];
        int[] currLen = new int[m + 1];
        Arrays.fill(prevCost, INF);
        Arrays.fill(currCost, INF);
        prevCost[0] = 0.0;
        prevLen[0] = 0;

        for (int i = 1; i <= n; i++) {
            Arrays.fill(currCost, INF);
            Arrays.fill(currLen, 0);
            int jStart = Math.max(1, i - band);
            int jEnd = Math.min(m, i + band);
            for (int j = jStart; j <= jEnd; j++) {
                double bestCost = prevCost[j];
                int bestLen = prevLen[j];

                if (currCost[j - 1] < bestCost) {
                    bestCost = currCost[j - 1];
                    bestLen = currLen[j - 1];
                }
                if (prevCost[j - 1] < bestCost) {
                    bestCost = prevCost[j - 1];
                    bestLen = prevLen[j - 1];
                }
                if (bestCost >= INF / 2) continue;

                double frameDist = frameDistance(a, i - 1, b, j - 1);
                currCost[j] = bestCost + frameDist;
                currLen[j] = bestLen + 1;
            }

            double[] tmpCost = prevCost; prevCost = currCost; currCost = tmpCost;
            int[] tmpLen = prevLen; prevLen = currLen; currLen = tmpLen;
        }

        int pathLength = Math.max(1, prevLen[m]);
        return prevCost[m] / pathLength;
    }

    private double frameDistance(FeatureMatrix a, int frameA, FeatureMatrix b, int frameB) {
        int dims = a.dims;
        int nMfcc = dims / 3;
        double sum = 0.0;
        int baseA = frameA * dims;
        int baseB = frameB * dims;
        for (int d = 0; d < dims; d++) {
            double diff = a.data[baseA + d] - b.data[baseB + d];
            double weight;
            if (d < nMfcc) weight = 1.0;
            else if (d < nMfcc * 2) weight = 0.5;
            else weight = 0.25;
            sum += weight * diff * diff;
        }
        return Math.sqrt(sum / dims);
    }
}
