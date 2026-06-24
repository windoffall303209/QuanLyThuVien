package com.example.audiomfccdemo.search;

import com.example.audiomfccdemo.data.AudioSample;
import com.example.audiomfccdemo.dsp.DtwMatcher;
import com.example.audiomfccdemo.dsp.FeatureMatrix;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SearchEngine {
    private final DtwMatcher dtwMatcher = new DtwMatcher();

    public List<SearchResult> search(FeatureMatrix query, List<AudioSample> samples, int limit) {
        ArrayList<SearchResult> results = new ArrayList<>();
        for (AudioSample sample : samples) {
            if (sample.featureMatrix == null) continue;
            double score = dtwMatcher.distance(query, sample.featureMatrix);
            results.add(new SearchResult(sample, score));
        }
        Collections.sort(results);
        if (limit > 0 && results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }
        return results;
    }

    public List<SearchResult> searchExcluding(FeatureMatrix query, List<AudioSample> samples, long excludedId, int limit) {
        ArrayList<AudioSample> filtered = new ArrayList<>();
        for (AudioSample s : samples) {
            if (s.id != excludedId) filtered.add(s);
        }
        return search(query, filtered, limit);
    }
}
