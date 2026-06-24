package com.example.audiomfccdemo.search;

import com.example.audiomfccdemo.data.AudioSample;

public final class SearchResult implements Comparable<SearchResult> {
    public final AudioSample sample;
    public final double score;

    public SearchResult(AudioSample sample, double score) {
        this.sample = sample;
        this.score = score;
    }

    @Override
    public int compareTo(SearchResult other) {
        return Double.compare(this.score, other.score);
    }
}
