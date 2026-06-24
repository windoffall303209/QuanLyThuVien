package com.example.audiomfccdemo.metrics;

public final class EvaluationResult {
    public final int totalSamples;
    public final int evaluatedQueries;
    public final int skippedQueries;
    public final double precisionAt5;
    public final double recallAt5;
    public final double f1At5;
    public final double mapAt5;
    public final double top1Accuracy;
    public final String detailText;

    public EvaluationResult(int totalSamples, int evaluatedQueries, int skippedQueries,
                            double precisionAt5, double recallAt5, double f1At5,
                            double mapAt5, double top1Accuracy, String detailText) {
        this.totalSamples = totalSamples;
        this.evaluatedQueries = evaluatedQueries;
        this.skippedQueries = skippedQueries;
        this.precisionAt5 = precisionAt5;
        this.recallAt5 = recallAt5;
        this.f1At5 = f1At5;
        this.mapAt5 = mapAt5;
        this.top1Accuracy = top1Accuracy;
        this.detailText = detailText;
    }
}
