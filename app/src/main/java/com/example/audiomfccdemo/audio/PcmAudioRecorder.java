package com.example.audiomfccdemo.audio;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import com.example.audiomfccdemo.dsp.AudioConfig;

import java.util.Arrays;

public final class PcmAudioRecorder {
    public short[] recordBlocking(int durationMs) throws Exception {
        int sampleRate = AudioConfig.SAMPLE_RATE;
        int channelConfig = AudioFormat.CHANNEL_IN_MONO;
        int audioFormat = AudioFormat.ENCODING_PCM_16BIT;
        int minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat);
        if (minBuffer <= 0) {
            throw new IllegalStateException("AudioRecord.getMinBufferSize lỗi: " + minBuffer);
        }

        int totalSamples = sampleRate * durationMs / 1000;
        int bufferSamples = Math.max(minBuffer / 2, AudioConfig.HOP_SIZE * 4);
        short[] readBuffer = new short[bufferSamples];
        short[] output = new short[totalSamples];

        AudioRecord recorder = new AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                channelConfig,
                audioFormat,
                Math.max(minBuffer, bufferSamples * 2)
        );

        if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            recorder.release();
            throw new IllegalStateException("Không khởi tạo được AudioRecord. Kiểm tra quyền RECORD_AUDIO.");
        }

        int written = 0;
        try {
            recorder.startRecording();
            while (written < totalSamples) {
                int need = Math.min(readBuffer.length, totalSamples - written);
                int read = recorder.read(readBuffer, 0, need);
                if (read > 0) {
                    System.arraycopy(readBuffer, 0, output, written, read);
                    written += read;
                } else if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_BAD_VALUE) {
                    throw new IllegalStateException("AudioRecord.read lỗi: " + read);
                }
            }
        } finally {
            try {
                recorder.stop();
            } catch (Exception ignored) {
            }
            recorder.release();
        }

        return written == output.length ? output : Arrays.copyOf(output, written);
    }
}
