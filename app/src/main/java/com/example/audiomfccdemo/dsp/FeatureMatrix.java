package com.example.audiomfccdemo.dsp;

import java.util.Arrays;

public final class FeatureMatrix {
    public final int frames;
    public final int dims;
    public final float[] data;

    public FeatureMatrix(int frames, int dims, float[] data) {
        if (frames < 0) throw new IllegalArgumentException("frames < 0");
        if (dims <= 0) throw new IllegalArgumentException("dims <= 0");
        if (data == null) throw new IllegalArgumentException("data == null");
        if (data.length != frames * dims) {
            throw new IllegalArgumentException("Invalid data length: " + data.length + ", expected " + frames * dims);
        }
        this.frames = frames;
        this.dims = dims;
        this.data = data;
    }

    public float get(int frame, int dim) {
        return data[frame * dims + dim];
    }

    public boolean isEmpty() {
        return frames == 0;
    }

    public FeatureMatrix copy() {
        return new FeatureMatrix(frames, dims, Arrays.copyOf(data, data.length));
    }
}
