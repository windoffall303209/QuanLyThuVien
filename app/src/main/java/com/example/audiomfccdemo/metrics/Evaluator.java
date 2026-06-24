package com.example.audiomfccdemo.metrics;

import com.example.audiomfccdemo.data.AudioSample;
import com.example.audiomfccdemo.search.SearchEngine;
import com.example.audiomfccdemo.search.SearchResult;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Evaluator {
    private static final int K = 5;
    private final SearchEngine searchEngine = new SearchEngine();

    public EvaluationResult evaluate(List<AudioSample> samples) {
        Map<String, Integer> groupCounts = new HashMap<>();
        for (AudioSample sample : samples) {
            Integer count = groupCounts.get(sample.groupName);
            groupCounts.put(sample.groupName, count == null ? 1 : count + 1);
        }

        int evaluated = 0;
        int skipped = 0;
        int top1Correct = 0;
        double sumPrecision = 0.0;
        double sumRecall = 0.0;
        double sumAp = 0.0;
        StringBuilder detail = new StringBuilder();

        for (AudioSample query : samples) {
            int totalRelevant = groupCounts.containsKey(query.groupName) ? groupCounts.get(query.groupName) - 1 : 0;
            if (totalRelevant <= 0) {
                skipped++;
                detail.append("SKIP ").append(query.name)
                        .append(" — group '").append(query.groupName)
                        .append("' chỉ có 1 mẫu, không đủ positive pair.\n");
                continue;
            }

            List<SearchResult> ranked = searchEngine.searchExcluding(query.featureMatrix, samples, query.id, K);
            evaluated++;

            int relevantFound = 0;
            double precisionAccumulatorForAp = 0.0;
            boolean top1Hit = false;

            detail.append("Query ").append(query.name)
                    .append(" | expected group=").append(query.groupName)
                    .append("\n");

            for (int i = 0; i < ranked.size(); i++) {
                SearchResult r = ranked.get(i);
                boolean relevant = r.sample.groupName.equals(query.groupName);
                if (i == 0 && relevant) top1Hit = true;
                if (relevant) {
                    relevantFound++;
                    precisionAccumulatorForAp += relevantFound / (double) (i + 1);
                }
                detail.append("  ").append(i + 1).append(". ")
                        .append(r.sample.name)
                        .append(" | group=").append(r.sample.groupName)
                        .append(" | score=").append(format(r.score))
                        .append(relevant ? " ✓" : "")
                        .append("\n");
            }

            double pAtK = ranked.isEmpty() ? 0.0 : relevantFound / (double) Math.min(K, ranked.size());
            double rAtK = relevantFound / (double) totalRelevant;
            double apAtK = precisionAccumulatorForAp / Math.min(K, totalRelevant);
            sumPrecision += pAtK;
            sumRecall += rAtK;
            sumAp += apAtK;
            if (top1Hit) top1Correct++;

            detail.append("  P@5=").append(format(pAtK))
                    .append(" R@5=").append(format(rAtK))
                    .append(" AP@5=").append(format(apAtK))
                    .append("\n\n");
        }

        double precision = evaluated == 0 ? 0.0 : sumPrecision / evaluated;
        double recall = evaluated == 0 ? 0.0 : sumRecall / evaluated;
        double f1 = (precision + recall) <= 0 ? 0.0 : 2.0 * precision * recall / (precision + recall);
        double map = evaluated == 0 ? 0.0 : sumAp / evaluated;
        double top1 = evaluated == 0 ? 0.0 : top1Correct / (double) evaluated;

        return new EvaluationResult(samples.size(), evaluated, skipped, precision, recall, f1, map, top1, detail.toString());
    }

    public static String format(double value) {
        return String.format(Locale.US, "%.4f", value);
    }
}
