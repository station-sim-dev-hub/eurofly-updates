package com.mohamedshaaban.eurofly;

import android.app.Activity;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** Checks the update feed on GitHub, same pattern as the other games. */
public final class Update {
    private static final String TAG = "EuroflyUpdate";
    public static final String FEED =
            "https://raw.githubusercontent.com/station-sim-dev-hub/eurofly-updates/main/version.json";

    public interface Listener {
        void onUpdate(int versionCode, String versionName, String apkUrl, String sha256, String notes);
        void onNone();
        void onError();
    }

    public static void check(final Activity activity, final Listener listener) {
        new Thread(() -> {
            int code = -1; String name = "", url = "", sha = "", notes = "";
            boolean ok = false;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(FEED).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("Cache-Control", "no-cache");
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                JSONObject o = new JSONObject(sb.toString());
                code = o.optInt("versionCode", -1);
                name = o.optString("versionName", "");
                url = o.optString("apkUrl", "");
                sha = o.optString("sha256", "");
                notes = o.optString("notes", "");
                ok = true;
            } catch (Exception e) {
                Log.w(TAG, "update check failed", e);
            }
            final boolean success = ok;
            final int fCode = code; final String fName = name, fUrl = url, fSha = sha, fNotes = notes;
            activity.runOnUiThread(() -> {
                if (!success) { listener.onError(); return; }
                if (fCode > MainActivity.VERSION_CODE && fUrl.length() > 0) {
                    listener.onUpdate(fCode, fName, fUrl, fSha, fNotes);
                } else {
                    listener.onNone();
                }
            });
        }).start();
    }
}
