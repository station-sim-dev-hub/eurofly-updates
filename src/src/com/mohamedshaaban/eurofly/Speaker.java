package com.mohamedshaaban.eurofly;

import android.app.Activity;
import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.View;

import java.util.Locale;

/**
 * Speaks short lines. With a screen reader on, everything goes through accessibility
 * announcements so TalkBack does the talking. Without one it falls back to the device's
 * own text to speech, so the game is never silent.
 */
public final class Speaker {
    private final AccessibilityManager am;
    private final View anchor;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean forceTts = false;
    private String pending;

    public Speaker(Activity a, View anchor, boolean forceTts) {
        this.am = (AccessibilityManager) a.getSystemService(Context.ACCESSIBILITY_SERVICE);
        this.anchor = anchor;
        this.forceTts = forceTts;
        if (needTts()) initTts(a);
    }

    private boolean needTts() { return forceTts || am == null || !am.isEnabled(); }

    public void setForceTts(Activity a, boolean on) {
        forceTts = on;
        if (on && tts == null) initTts(a);
    }

    public boolean isTtsActive() { return needTts(); }

    private void initTts(Context c) {
        tts = new TextToSpeech(c, status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true;
                int r = tts.setLanguage(new Locale("ar"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.getDefault());
                }
                if (pending != null) { speakTts(pending); pending = null; }
            }
        });
    }

    private void speakTts(String text) {
        if (tts == null) return;
        if (!ttsReady) { pending = text; return; }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "eurofly");
    }

    public void say(String text) {
        if (text == null || text.length() == 0) return;
        boolean readerOn = am != null && am.isEnabled();
        if (readerOn) {
            try {
                AccessibilityEvent e = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT);
                e.getText().add(text);
                e.setClassName(anchor.getClass().getName());
                e.setPackageName(anchor.getContext().getPackageName());
                am.sendAccessibilityEvent(e);
            } catch (Exception ignored) { }
        }
        if (needTts()) speakTts(text);
    }

    public void release() {
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
    }
}
