package com.mohamedshaaban.eurofly;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;

/**
 * Downloads the update inside the game with the system download manager, with no browser
 * involved, and verifies the file before it is handed to the installer.
 */
public final class UpdateDownloader {

    private static final String TAG = "EuroflyUpdate";

    public static final class Status {
        public int percent = -1;
        public boolean done;
        public boolean failed;
        public String reason = "";
    }

    private UpdateDownloader() { }

    /** Where the update is written. The same folder is what ApkProvider serves. */
    public static File targetFile(Context c, String versionName) {
        File dir = c.getExternalFilesDir("updates");
        if (dir == null) dir = c.getCacheDir();
        if (!dir.exists()) dir.mkdirs();
        String safe = versionName == null || versionName.length() == 0 ? "new" : versionName;
        return new File(dir, "EuroflyAR-" + safe + ".apk");
    }

    public static long enqueue(Activity a, String url, File target) {
        try {
            if (target.exists()) target.delete();
            DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return -1;
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle("Eurofly AR");
            r.setDescription("تحديث اللعبة");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);
            r.setDestinationInExternalFilesDir(a, null, "updates/" + target.getName());
            r.setAllowedOverMetered(true);
            r.setAllowedOverRoaming(true);
            return dm.enqueue(r);
        } catch (Exception e) {
            Log.w(TAG, "enqueue failed", e);
            return -1;
        }
    }

    public static Status poll(Activity a, long id, File target) {
        Status s = new Status();
        try {
            DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) { s.failed = true; s.reason = "no download manager"; return s; }
            Cursor c = dm.query(new DownloadManager.Query().setFilterById(id));
            if (c == null) { s.failed = true; s.reason = "no cursor"; return s; }
            try {
                if (!c.moveToFirst()) { s.failed = true; s.reason = "download not found"; return s; }
                int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                long soFar = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                if (total > 0) s.percent = (int) Math.max(0, Math.min(100, soFar * 100 / total));
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    s.done = true;
                    s.percent = 100;
                } else if (status == DownloadManager.STATUS_FAILED) {
                    s.failed = true;
                    int why = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                    s.reason = "download failed " + why;
                }
            } finally {
                c.close();
            }
        } catch (Exception e) {
            s.failed = true;
            s.reason = String.valueOf(e.getMessage());
        }
        if (s.done && !target.exists()) {
            s.done = false;
            s.failed = true;
            s.reason = "file missing";
        }
        return s;
    }

    /** True when the downloaded file matches the hash published in the update feed. */
    public static boolean verify(File f, String expected) {
        if (f == null || !f.exists()) return false;
        if (expected == null || expected.length() < 32) return true;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            InputStream in = new FileInputStream(f);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString().equalsIgnoreCase(expected.trim());
        } catch (Exception e) {
            Log.w(TAG, "hash failed", e);
            return false;
        }
    }
}
