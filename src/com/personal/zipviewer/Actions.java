package com.personal.zipviewer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateFormat;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

final class Actions {
    static final int SAVE = 8;
    private static File pending;

    interface Changed {
        void done(File result);
    }

    static void menu(final Activity a, final File f, final Changed changed) {
        new Sheet(a, f.getName(), Ui.size(f.length()))
                .add(R.drawable.ic_share, "Share", Ui.TEXT, new Runnable() {
                    public void run() {
                        send(a, f, Intent.ACTION_SEND);
                    }
                })
                .add(R.drawable.ic_save, "Save to phone", Ui.TEXT, new Runnable() {
                    public void run() {
                        save(a, f);
                    }
                })
                .add(R.drawable.ic_open, "Open with", Ui.TEXT, new Runnable() {
                    public void run() {
                        send(a, f, Intent.ACTION_VIEW);
                    }
                })
                .add(R.drawable.ic_rename, "Rename", Ui.TEXT, new Runnable() {
                    public void run() {
                        rename(a, f, changed);
                    }
                })
                .add(R.drawable.ic_info, "Details", Ui.TEXT, new Runnable() {
                    public void run() {
                        info(a, f.getName(), "Size: " + Ui.size(f.length()) + "\nDate: "
                                + DateFormat.getMediumDateFormat(a).format(f.lastModified()));
                    }
                })
                .add(R.drawable.ic_delete, "Delete", Sheet.DANGER, new Runnable() {
                    public void run() {
                        new AlertDialog.Builder(a).setTitle("Delete this file?")
                                .setMessage(f.getName() + " will be permanently removed.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int w) {
                                        if (f.delete()) changed.done(null);
                                    }
                                }).show();
                    }
                })
                .show();
    }

    static void info(Context c, String title, String message) {
        new AlertDialog.Builder(c).setTitle(title).setMessage(message).setPositiveButton("Close", null).show();
    }

    static void send(Activity a, File f, String action) {
        String path = f.getPath().substring(Library.root(a).getPath().length() + 1);
        Uri uri = new Uri.Builder().scheme("content").authority("com.personal.zipviewer.files").path(path).build();
        String type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(Kind.extension(f));
        if (type == null) type = "*/*";
        Intent i = new Intent(action);
        if (Intent.ACTION_SEND.equals(action)) {
            i.setType(type).putExtra(Intent.EXTRA_STREAM, uri);
            i.setClipData(ClipData.newRawUri(f.getName(), uri));
        } else {
            i.setDataAndType(uri, type);
        }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            Lock.expectReturn();
            a.startActivity(Intent.createChooser(i, f.getName()));
        } catch (Exception e) {
            Toast.makeText(a, "No app can open this file", Toast.LENGTH_SHORT).show();
        }
    }

    private static void save(Activity a, File f) {
        pending = f;
        String type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(Kind.extension(f));
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type == null ? "application/octet-stream" : type);
        i.putExtra(Intent.EXTRA_TITLE, f.getName());
        Lock.expectReturn();
        a.startActivityForResult(i, SAVE);
    }

    static void result(Activity a, int request, int result, Intent data) {
        if (result != Activity.RESULT_OK || data == null) return;
        if (request == Exporter.REQUEST) Exporter.finish(a, data.getData());
        if (request != SAVE || pending == null) return;
        final File file = pending;
        final Uri uri = data.getData();
        final Context app = a.getApplicationContext();
        final Activity activity = a;
        pending = null;
        new Thread(new Runnable() {
            public void run() {
                String message = "Saved";
                try (InputStream in = new FileInputStream(file); OutputStream out = app.getContentResolver().openOutputStream(uri)) {
                    byte[] buffer = new byte[65536];
                    int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                } catch (IOException e) {
                    message = "Save failed";
                }
                final String text = message;
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(app, text, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    private static void rename(final Activity a, final File f, final Changed changed) {
        final String name = f.getName();
        int dot = name.lastIndexOf('.');
        final String ext = dot > 0 ? name.substring(dot) : "";
        final EditText input = new EditText(a);
        input.setSingleLine(true);
        input.setText(name.substring(0, name.length() - ext.length()));
        input.selectAll();
        new AlertDialog.Builder(a).setTitle("Rename")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String base = input.getText().toString().trim();
                        if (base.equals(name.substring(0, name.length() - ext.length()))) return;
                        File target = new File(f.getParentFile(), base + ext);
                        if (base.isEmpty() || base.contains("/") || base.startsWith("._") || target.exists() || !f.renameTo(target)) {
                            Toast.makeText(a, "That name cannot be used", Toast.LENGTH_SHORT).show();
                        } else {
                            changed.done(target);
                        }
                    }
                }).show();
    }
}
