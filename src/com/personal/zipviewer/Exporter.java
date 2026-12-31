package com.personal.zipviewer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import java.io.File;
import java.io.OutputStream;

final class Exporter {
    static final int REQUEST = 7;
    private static File pending;

    static void start(Activity a, Library.Item item) {
        pending = item.dir;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        String name = item.name.toLowerCase().endsWith(".zip") ? item.name : item.name + ".zip";
        i.putExtra(Intent.EXTRA_TITLE, name);
        Lock.expectReturn();
        a.startActivityForResult(i, REQUEST);
    }

    static void finish(Activity a, final Uri uri) {
        if (pending == null || uri == null) return;
        final File dir = pending;
        pending = null;
        final Context app = a.getApplicationContext();
        final Activity activity = a;
        Toast.makeText(app, "Exporting…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                String message = "Exported";
                try (OutputStream out = app.getContentResolver().openOutputStream(uri)) {
                    Library.export(Library.load(dir), out);
                } catch (Exception e) {
                    message = "Export failed";
                }
                final String result = message;
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(app, result, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }
}
