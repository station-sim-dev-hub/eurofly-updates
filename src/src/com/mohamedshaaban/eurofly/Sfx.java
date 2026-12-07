package com.mohamedshaaban.eurofly;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.Log;

import java.util.HashMap;

/**
 * All game audio.
 *
 * Sounds are loaded from assets/sounds/<name>.ogg first, so the audio files can be
 * replaced by dropping new files with the same names into that folder, with no code
 * change. If a file is missing from assets, the copy bundled in res/raw is used.
 */
public final class Sfx {
    private static final String TAG = "EuroflySfx";
    private static final String[] EXTENSIONS = {".ogg", ".wav", ".mp3"};

    /** Fixed sound names used by the game. */
    public static final String[] NAMES = {
            "amb_terminal", "amb_cabin", "chime_pa", "printer", "stamp", "beep_scan",
            "gate_ok", "footstep", "door_latch", "conveyor", "luggage_wheels", "flyover",
            "eng_turbofan", "eng_turboprop", "eng_spoolup", "touchdown",
            "ui_click", "ui_ok", "ui_error", "ui_alert"
    };

    private final Context ctx;
    private final SoundPool pool;
    private final HashMap<String, Integer> ids = new HashMap<>();
    private MediaPlayer ambience;
    private MediaPlayer cabin;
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
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build();
        loadAll();
    }

    private int rawFor(String name) {
        switch (name) {
            case "amb_terminal": return R.raw.amb_terminal;
            case "chime_pa": return R.raw.chime_pa;
            case "printer": return R.raw.printer;
            case "stamp": return R.raw.stamp;
            case "beep_scan": return R.raw.beep_scan;
            case "gate_ok": return R.raw.gate_ok;
            case "footstep": return R.raw.footstep;
            case "door_latch": return R.raw.door_latch;
            case "conveyor": return R.raw.conveyor;
            case "eng_turbofan": return R.raw.eng_turbofan;
            case "eng_turboprop": return R.raw.eng_turboprop;
            case "eng_spoolup": return R.raw.eng_spoolup;
            case "ui_click": return R.raw.ui_click;
            case "ui_ok": return R.raw.ui_ok;
            case "ui_error": return R.raw.ui_error;
            case "ui_alert": return R.raw.ui_alert;
            case "amb_cabin": return R.raw.amb_cabin;
            case "luggage_wheels": return R.raw.luggage_wheels;
            case "flyover": return R.raw.flyover;
            case "touchdown": return R.raw.touchdown;
            default: return 0;
        }
    }

    private void loadAll() {
        for (String name : NAMES) {
            int id = 0;
            AssetFileDescriptor afd = openAsset(name);
            if (afd != null) {
                try {
                    id = pool.load(afd, 1);
                } catch (Exception e) {
                    Log.w(TAG, "asset load failed: " + name, e);
                } finally {
                    try { afd.close(); } catch (Exception ignored) { }
                }
            }
            if (id == 0) {
                int res = rawFor(name);
                if (res != 0) id = pool.load(ctx, res, 1);
            }
            if (id != 0) ids.put(name, id);
        }
    }

    private AssetFileDescriptor openAsset(String name) {
        AssetManager am = ctx.getAssets();
        for (String ext : EXTENSIONS) {
            try {
                return am.openFd("sounds/" + name + ext);
            } catch (Exception ignored) { }
        }
        return null;
    }

    private MediaPlayer loopPlayer(String name) {
        AssetFileDescriptor afd = openAsset(name);
        MediaPlayer mp = new MediaPlayer();
        try {
            if (afd != null) {
                mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                afd.close();
                mp.prepare();
            } else {
                int res = rawFor(name);
                if (res == 0) return null;
                mp.release();
                mp = MediaPlayer.create(ctx, res);
                if (mp == null) return null;
            }
            mp.setLooping(true);
            return mp;
        } catch (Exception e) {
            Log.w(TAG, "loop failed: " + name, e);
            try { mp.release(); } catch (Exception ignored) { }
            return null;
        }
    }

    public void setVolumes(int aircraftLevel, int ambienceLevel) {
        aircraftVol = aircraftLevel;
        ambienceVol = ambienceLevel;
        float a = aircraftLevel / 100f;
        float b = ambienceLevel / 100f;
        if (engine != null) engine.setVolume(a, a);
        if (ambience != null) ambience.setVolume(b, b);
        if (cabin != null) cabin.setVolume(b * 0.8f, b * 0.8f);
    }

    public void play(String name) {
        if (name == null) return;
        Integer id = ids.get(name);
        if (id == null) return;
        float v = name.startsWith("eng_") ? aircraftVol / 100f : 1f;
        if (v <= 0f) return;
        pool.play(id, v, v, 1, 0, 1f);
    }

    public void startAmbience(String name) {
        stopAmbience();
        if (ambienceVol <= 0) return;
        ambience = loopPlayer(name);
        if (ambience == null) return;
        ambience.setVolume(ambienceVol / 100f, ambienceVol / 100f);
        ambience.start();
    }

    public void stopAmbience() {
        if (ambience == null) return;
        try { ambience.stop(); ambience.release(); } catch (Exception ignored) { }
        ambience = null;
    }

    public void startCabin() {
        if (cabin != null || ambienceVol <= 0) return;
        cabin = loopPlayer("amb_cabin");
        if (cabin == null) return;
        cabin.setVolume(ambienceVol * 0.8f / 100f, ambienceVol * 0.8f / 100f);
        cabin.start();
    }

    public void stopCabin() {
        if (cabin == null) return;
        try { cabin.stop(); cabin.release(); } catch (Exception ignored) { }
        cabin = null;
    }

    public void startEngine(String name) {
        stopEngine();
        if (aircraftVol <= 0) return;
        engine = loopPlayer("eng_turboprop".equals(name) ? "eng_turboprop" : "eng_turbofan");
        if (engine == null) return;
        engine.setVolume(aircraftVol / 100f, aircraftVol / 100f);
        engine.start();
    }

    public void stopEngine() {
        if (engine == null) return;
        try { engine.stop(); engine.release(); } catch (Exception ignored) { }
        engine = null;
    }

    public void pauseAll() {
        paused = true;
        if (ambience != null) { try { ambience.pause(); } catch (Exception ignored) { } }
        if (cabin != null) { try { cabin.pause(); } catch (Exception ignored) { } }
        if (engine != null) { try { engine.pause(); } catch (Exception ignored) { } }
    }

    public void resumeAll() {
        if (!paused) return;
        paused = false;
        if (ambience != null) { try { ambience.start(); } catch (Exception ignored) { } }
        if (cabin != null) { try { cabin.start(); } catch (Exception ignored) { } }
        if (engine != null) { try { engine.start(); } catch (Exception ignored) { } }
    }

    public void stopAll() {
        stopEngine();
        stopCabin();
        stopAmbience();
    }

    public void release() {
        stopAll();
        pool.release();
    }
}
