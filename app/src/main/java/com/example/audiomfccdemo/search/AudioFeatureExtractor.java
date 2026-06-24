package com.example.audiomfccdemo.search;

import com.example.audiomfccdemo.dsp.AudioPreprocessor;
import com.example.audiomfccdemo.dsp.AudioProcessingException;
import com.example.audiomfccdemo.dsp.FeatureMatrix;
import com.example.audiomfccdemo.dsp.MfccExtractor;

public final class AudioFeatureExtractor {
    public static final class ExtractionResult {
        public final FeatureMatrix featureMatrix;
        public final int durationMs;
        public final float peakBeforeNormalize;
        public final int speechStartSample;
        public final int speechEndSample;

        ExtractionResult(FeatureMatrix featureMatrix, int durationMs, float peakBeforeNormalize,
                         int speechStartSample, int speechEndSample) {
            this.featureMatrix = featureMatrix;
            this.durationMs = durationMs;
            this.peakBeforeNormalize = peakBeforeNormalize;
            this.speechStartSample = speechStartSample;
            this.speechEndSample = speechEndSample;
        }
    }

    private final AudioPreprocessor preprocessor = new AudioPreprocessor();
    private final MfccExtractor mfccExtractor = new MfccExtractor();

    public ExtractionResult extract(short[] pcm16) throws AudioProcessingException {
        AudioPreprocessor.Result processed = preprocessor.process(pcm16);
        FeatureMatrix matrix = mfccExtractor.extract(processed.samples);
        return new ExtractionResult(matrix, processed.durationMs, processed.peakBeforeNormalize,
                processed.speechStartSample, processed.speechEndSample);
    }
}
