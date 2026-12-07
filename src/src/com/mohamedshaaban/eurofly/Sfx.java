package com.mohamedshaaban.eurofly;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.Log;

import java.util.HashMap;

/** All game audio. Short effects through SoundPool, loops through MediaPlayer. */
public final class Sfx {
    private static final String TAG = "EuroflySfx";
    private final Context ctx;
    private SoundPool pool;
    private final HashMap<String, Integer> ids = new HashMap<>();
    private MediaPlayer ambience;
    private MediaPlayer engine;
    private int aircraftVol = 70;
    private int ambienceVol = 35;
    private boolean paused = false;

    public Sfx(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build();
        load("ui_click", R.raw.ui_click);
        load("ui_ok", R.raw.ui_ok);
        load("ui_error", R.raw.ui_error);
        load("ui_alert", R.raw.ui_alert);
        load("chime_pa", R.raw.chime_pa);
        load("printer", R.raw.printer);
        load("stamp", R.raw.stamp);
        load("beep_scan", R.raw.beep_scan);
        load("gate_ok", R.raw.gate_ok);
        load("footstep", R.raw.footstep);
        load("door_latch", R.raw.door_latch);
        load("conveyor", R.raw.conveyor);
        load("eng_spoolup", R.raw.eng_spoolup);
        load("eng_turbofan", R.raw.eng_turbofan);
        load("eng_turboprop", R.raw.eng_turboprop);
    }

    private void load(String name, int res) { ids.put(name, pool.load(ctx, res, 1)); }

    public void setVolumes(int aircraftLevel, int ambienceLevel) {
        aircraftVol = aircraftLevel;
        ambienceVol = ambienceLevel;
        if (engine != null) engine.setVolume(aircraftLevel / 100f, aircraftLevel / 100f);
        if (ambience != null) ambience.setVolume(ambienceLevel / 100f, ambienceLevel / 100f);
    }

    public void play(String name) {
        if (name == null) return;
        Integer id = ids.get(name);
        if (id == null) return;
        float v = name.startsWith("eng_") ? aircraftVol / 100f : 1f;
        if (v <= 0f) return;
        pool.play(id, v, v, 1, 0, 1f);
    }

    public void startAmbience() {
        if (ambience != null) { try { ambience.start(); } catch (Exception ignored) { } return; }
        try {
            ambience = MediaPlayer.create(ctx, R.raw.amb_terminal);
            if (ambience == null) return;
            ambience.setLooping(true);
            ambience.setVolume(ambienceVol / 100f, ambienceVol / 100f);
            ambience.start();
        } catch (Exception e) { Log.w(TAG, "ambience failed", e); }
    }

    public void stopAmbience() {
        if (ambience == null) return;
        try { ambience.pause(); } catch (Exception ignored) { }
    }

    public void startEngine(String res) {
        stopEngine();
        int id = "eng_turboprop".equals(res) ? R.raw.eng_turboprop : R.raw.eng_turbofan;
        try {
            engine = MediaPlayer.create(ctx, id);
            if (engine == null) return;
            engine.setLooping(true);
            engine.setVolume(aircraftVol / 100f, aircraftVol / 100f);
            engine.start();
        } catch (Exception e) { Log.w(TAG, "engine failed", e); }
    }

    public void stopEngine() {
        if (engine == null) return;
        try { engine.stop(); engine.release(); } catch (Exception ignored) { }
        engine = null;
    }

    public void pauseAll() {
        paused = true;
        if (ambience != null) { try { ambience.pause(); } catch (Exception ignored) { } }
        if (engine != null) { try { engine.pause(); } catch (Exception ignored) { } }
    }

    public void resumeAll(boolean withAmbience, boolean withEngine) {
        if (!paused) return;
        paused = false;
        if (withAmbience && ambience != null) { try { ambience.start(); } catch (Exception ignored) { } }
        if (withEngine && engine != null) { try { engine.start(); } catch (Exception ignored) { } }
    }

    public void release() {
        stopEngine();
        if (ambience != null) { try { ambience.release(); } catch (Exception ignored) { } ambience = null; }
        pool.release();
    }
}
