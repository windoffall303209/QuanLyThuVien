package com.example.audiomfccdemo.dsp;

public final class AudioProcessingException extends Exception {
    public AudioProcessingException(String message) {
        super(message);
    }

    public AudioProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
