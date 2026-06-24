import com.example.audiomfccdemo.dsp.AudioConfig;
import com.example.audiomfccdemo.dsp.DtwMatcher;
import com.example.audiomfccdemo.dsp.FeatureMatrix;
import com.example.audiomfccdemo.dsp.FeatureSerializer;
import com.example.audiomfccdemo.search.AudioFeatureExtractor;

public final class AlgorithmSelfTest {
    public static void main(String[] args) throws Exception {
        AudioFeatureExtractor extractor = new AudioFeatureExtractor();
        DtwMatcher dtw = new DtwMatcher();

        short[] message1 = synthetic(new double[]{350, 520, 780}, new double[]{0.42, 0.42, 0.42});
        short[] message2 = synthetic(new double[]{350, 520, 780}, new double[]{0.48, 0.40, 0.44});
        short[] facebook1 = synthetic(new double[]{780, 500, 330}, new double[]{0.42, 0.42, 0.42});

        FeatureMatrix f1 = extractor.extract(message1).featureMatrix;
        FeatureMatrix f2 = extractor.extract(message2).featureMatrix;
        FeatureMatrix f3 = extractor.extract(facebook1).featureMatrix;

        double sameGroup = dtw.distance(f1, f2);
        double differentGroup = dtw.distance(f1, f3);

        byte[] bytes = FeatureSerializer.toBytes(f1);
        FeatureMatrix roundTrip = FeatureSerializer.fromBytes(bytes, f1.frames, f1.dims);
        double roundTripScore = dtw.distance(f1, roundTrip);

        System.out.println("AudioConfig: " + AudioConfig.FEATURE_DESCRIPTION);
        System.out.println("message1 frames=" + f1.frames + " dims=" + f1.dims);
        System.out.println("message2 frames=" + f2.frames + " dims=" + f2.dims);
        System.out.println("facebook1 frames=" + f3.frames + " dims=" + f3.dims);
        System.out.printf(java.util.Locale.US, "DTW same-group score: %.6f%n", sameGroup);
        System.out.printf(java.util.Locale.US, "DTW different-group score: %.6f%n", differentGroup);
        System.out.printf(java.util.Locale.US, "DTW serializer round-trip score: %.6f%n", roundTripScore);

        if (!(sameGroup < differentGroup)) {
            throw new IllegalStateException("Expected same-group score < different-group score");
        }
        if (!(roundTripScore < 1e-6)) {
            throw new IllegalStateException("Expected serializer round-trip score ~= 0");
        }
        System.out.println("SELF_TEST_PASS");
    }

    private static short[] synthetic(double[] freqs, double[] durationsSec) {
        int silence = (int) (0.12 * AudioConfig.SAMPLE_RATE);
        int total = silence * 2;
        for (double d : durationsSec) total += (int) Math.round(d * AudioConfig.SAMPLE_RATE);
        short[] out = new short[total];
        int index = silence;
        double phase = 0.0;
        for (int s = 0; s < freqs.length; s++) {
            int len = (int) Math.round(durationsSec[s] * AudioConfig.SAMPLE_RATE);
            double freq = freqs[s];
            for (int i = 0; i < len && index < out.length - silence; i++) {
                double t = i / (double) AudioConfig.SAMPLE_RATE;
                double envelope = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / Math.max(1, len - 1));
                double v = 0.55 * envelope * Math.sin(phase + 2.0 * Math.PI * freq * t);
                v += 0.12 * envelope * Math.sin(phase + 2.0 * Math.PI * (freq * 2.0) * t);
                out[index++] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(v * Short.MAX_VALUE)));
            }
            phase += 0.37;
        }
        return out;
    }
}
