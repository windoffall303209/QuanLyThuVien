package com.example.audiomfccdemo.dsp;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class FeatureSerializer {
    private FeatureSerializer() {}

    public static byte[] toBytes(FeatureMatrix matrix) {
        ByteBuffer buffer = ByteBuffer.allocate(matrix.data.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : matrix.data) buffer.putFloat(v);
        return buffer.array();
    }

    public static FeatureMatrix fromBytes(byte[] blob, int frames, int dims) {
        if (blob == null) throw new IllegalArgumentException("blob == null");
        if (blob.length != frames * dims * 4) {
            throw new IllegalArgumentException("Invalid blob length: " + blob.length + ", expected " + (frames * dims * 4));
        }
        ByteBuffer buffer = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN);
        float[] data = new float[frames * dims];
        for (int i = 0; i < data.length; i++) data[i] = buffer.getFloat();
        return new FeatureMatrix(frames, dims, data);
    }
}
