package com.mohamedshaaban.eurofly;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.media.SoundPool;
import android.os.Build;
import android.util.Log;

import java.util.HashMap;

/**
 * All game audio.
 *
 * Sounds are loaded from assets/sounds/<name>.ogg first, so the audio files can be
 * replaced by dropping new files with the same names into that folder, with no code
 * change. If a file is missing from assets, the copy bundled in res/raw is used.
 *
 * 0.4 sound rules:
 *  - every sound means exactly one event, and machine noises (printer, conveyor,
 *    scanner beep, button clicks, electronic success/error tones) are not played at all;
 *  - success and error feedback is spoken, not a tone;
 *  - the cabin bed plays far quieter than before, and the engine and the air rush
 *    follow the aircraft speed.
 */
public final class Sfx {
    private static final String TAG = "EuroflySfx";
    private static final String[] EXTENSIONS = {".ogg", ".wav", ".mp3"};

    /** Fixed sound names used by the game. */
    public static final String[] NAMES = {
            "amb_terminal", "amb_cabin", "chime_pa", "stamp", "printer", "gate_ok", "footstep",
            "door_latch", "luggage_wheels", "flyover", "eng_turbofan", "eng_turboprop",
            "eng_spoolup", "touchdown", "tower_radio", "ui_alert", "wind",
            "seatbelt", "crew_trolley", "water_pour", "cabin_clean",
            "aisle_run", "first_aid_bag", "oxygen_mask", "interphone",
            "wrench", "impact_wrench", "screwdriver", "panel_open",
            "air_compressor", "hammer_tap", "hammer_metal", "ratchet", "cough", "hangar"
    };

    /** Long files are only ever played as loops through MediaPlayer, never loaded into SoundPool. */
    private static final String[] LOOP_ONLY = {"amb_terminal", "amb_cabin", "hangar", "wind",
            "eng_turbofan", "eng_turboprop", "flyover"};

    /** Cabin bed: a third of the airport level, and never louder than this in absolute terms. */
    private static final float CABIN_FACTOR = 0.35f;
    private static final float CABIN_CAP = 0.20f;

    private final Context ctx;
    private final SoundPool pool;
    private final HashMap<String, Integer> ids = new HashMap<>();
    private MediaPlayer ambience;
    private MediaPlayer cabin;
    private MediaPlayer engine;
    private MediaPlayer wind;
    private int aircraftVol = 70;
    private int ambienceVol = 35;
    private boolean paused = false;
    private float windLevel = 0f;
    private float enginePitch = 1f;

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
            case "footstep": return R.raw.footstep;
            default: return 0;
        }
    }

    private void loadAll() {
        for (String name : NAMES) {
            boolean loopOnly = false;
            for (String l : LOOP_ONLY) if (l.equals(name)) loopOnly = true;
            if (loopOnly) continue;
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
        if (cabin != null) {
            float cv = Math.min(CABIN_CAP, b * CABIN_FACTOR);
            cabin.setVolume(cv, cv);
        }
        if (wind != null) {
            float wv = windLevel * Math.max(a, 0.15f);
            wind.setVolume(wv, wv);
        }
    }

    /** One-shot effect. Only real, single-meaning sounds are played from the game. */
    public void play(String name) {
        if (name == null) return;
        Integer id = ids.get(name);
        if (id == null) return;
        float v = name.startsWith("eng_") ? aircraftVol / 100f : 1f;
        if (v <= 0f) return;
        pool.play(id, v, v, 1, 0, 1f);
    }

    /** Plays a sound, or the fallback when that recording is not in assets yet. */
    public void playOr(String name, String fallback) {
        if (name != null && ids.containsKey(name)) { play(name); return; }
        if (fallback != null) play(fallback);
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
        float cv = Math.min(CABIN_CAP, ambienceVol / 100f * CABIN_FACTOR);
        cabin.setVolume(cv, cv);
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
        setEnginePitch(enginePitch);
    }

    public void stopEngine() {
        if (engine == null) return;
        try { engine.stop(); engine.release(); } catch (Exception ignored) { }
        engine = null;
    }

    /** Engine note follows speed: about 0.7 at standstill up to about 1.6 at full speed. */
    public void setEnginePitch(float pitch) {
        float wanted = Math.max(0.6f, Math.min(1.7f, pitch));
        if (Math.abs(wanted - enginePitch) < 0.02f) return;
        enginePitch = wanted;
        if (engine == null || Build.VERSION.SDK_INT < 23) return;
        try {
            PlaybackParams p = new PlaybackParams();
            p.setPitch(enginePitch);
            engine.setPlaybackParams(p);
        } catch (Exception e) {
            Log.w(TAG, "pitch not supported", e);
        }
    }

    /** Air rush that rises with speed, so speed is felt rather than read. */
    public void setWind(float level) {
        windLevel = Math.max(0f, Math.min(1f, level));
        if (windLevel <= 0.03f) { stopWind(); return; }
        if (wind == null) {
            wind = loopPlayer("wind");
            if (wind == null) return;
        }
        float v = windLevel * 0.75f * (Math.max(aircraftVol, 30) / 100f);
        try {
            wind.setVolume(v, v);
            if (!wind.isPlaying()) wind.start();
        } catch (Exception ignored) { }
    }

    public void stopWind() {
        windLevel = 0f;
        if (wind == null) return;
        try { wind.stop(); wind.release(); } catch (Exception ignored) { }
        wind = null;
    }

    public void pauseAll() {
        paused = true;
        if (ambience != null) { try { ambience.pause(); } catch (Exception ignored) { } }
        if (cabin != null) { try { cabin.pause(); } catch (Exception ignored) { } }
        if (engine != null) { try { engine.pause(); } catch (Exception ignored) { } }
        if (wind != null) { try { wind.pause(); } catch (Exception ignored) { } }
    }

    public void resumeAll() {
        if (!paused) return;
        paused = false;
        if (ambience != null) { try { ambience.start(); } catch (Exception ignored) { } }
        if (cabin != null) { try { cabin.start(); } catch (Exception ignored) { } }
        if (engine != null) { try { engine.start(); } catch (Exception ignored) { } }
        if (wind != null) { try { wind.start(); } catch (Exception ignored) { } }
    }

    public void stopAll() {
        stopEngine();
        stopCabin();
        stopAmbience();
        stopWind();
    }

    public void release() {
        stopAll();
        pool.release();
    }
}
