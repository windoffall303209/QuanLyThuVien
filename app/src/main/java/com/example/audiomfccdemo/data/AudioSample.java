package com.example.audiomfccdemo.data;

import com.example.audiomfccdemo.dsp.FeatureMatrix;

public final class AudioSample {
    public final long id;
    public final String name;
    public final String groupName;
    public final long createdAt;
    public final int durationMs;
    public final int frames;
    public final int dims;
    public final int featureVersion;
    public final FeatureMatrix featureMatrix;

    public AudioSample(long id, String name, String groupName, long createdAt, int durationMs,
                       int frames, int dims, int featureVersion, FeatureMatrix featureMatrix) {
        this.id = id;
        this.name = name;
        this.groupName = groupName;
        this.createdAt = createdAt;
        this.durationMs = durationMs;
        this.frames = frames;
        this.dims = dims;
        this.featureVersion = featureVersion;
        this.featureMatrix = featureMatrix;
    }
}
