package com.mohamedshaaban.eurofly;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("eurofly", Context.MODE_PRIVATE);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(100, v)); }

    public int aircraftVolume() { return sp.getInt("aircraft_vol", 70); }
    public void setAircraftVolume(int v) { sp.edit().putInt("aircraft_vol", clamp(v)).apply(); }

    public int ambienceVolume() { return sp.getInt("amb_vol", 35); }
    public void setAmbienceVolume(int v) { sp.edit().putInt("amb_vol", clamp(v)).apply(); }

    public boolean internalSpeech() { return sp.getBoolean("tts", false); }
    public void setInternalSpeech(boolean b) { sp.edit().putBoolean("tts", b).apply(); }

    public int bestScore() { return sp.getInt("best", 0); }
    public void setBestScore(int v) { if (v > bestScore()) sp.edit().putInt("best", v).apply(); }
}
