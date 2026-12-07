package com.mohamedshaaban.eurofly;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Hands the downloaded update to the system installer as a content:// file, which is
 * what Android requires since version 7. Nothing else is served and nothing is writable.
 */
public final class ApkProvider extends ContentProvider {

    public static final String AUTHORITY = "com.mohamedshaaban.eurofly.apk";
    public static final String MIME = "application/vnd.android.package-archive";

    public static Uri uriFor(Context c, File apk) {
        return Uri.parse("content://" + AUTHORITY + "/" + apk.getName());
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        File dir = getContext() == null ? null : getContext().getExternalFilesDir("updates");
        if (dir == null || name == null || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException("not an update file");
        }
        File f = new File(dir, name);
        if (!f.exists()) throw new FileNotFoundException(name);
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return MIME;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
