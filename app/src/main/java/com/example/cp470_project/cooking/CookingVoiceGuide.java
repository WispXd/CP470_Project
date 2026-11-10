package com.example.cp470_project.cooking;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** Reads cooking steps aloud with the platform TextToSpeech engine. */
public class CookingVoiceGuide implements TextToSpeech.OnInitListener {

    private final TextToSpeech tts;
    private boolean ready;
    private boolean muted;
    private String pending;

    public CookingVoiceGuide(Context context) {
        tts = new TextToSpeech(context.getApplicationContext(), this);
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) {
            return;
        }
        int result = tts.setLanguage(Locale.getDefault());
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US);
        }
        ready = true;
        if (pending != null) {
            speak(pending);
            pending = null;
        }
    }

    /** Interrupts anything currently being said. Queued until the engine is ready. */
    public void speak(String text) {
        if (muted) {
            return;
        }
        if (!ready) {
            pending = text;
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cooking-step");
    }

    public void stop() {
        pending = null;
        if (ready) {
            tts.stop();
        }
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            stop();
        }
    }

    public void shutdown() {
        tts.stop();
        tts.shutdown();
    }
}
