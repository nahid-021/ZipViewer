package com.personal.zipviewer;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import net.lingala.zip4j.ZipFile;

public class ImportActivity extends LockedActivity {
    private static final int PICK = 2;
    private Uri source;
    private String name = "ZIP";
    private long size = -1;
    private File work;
    private File zip;
    private String imported;
    private volatile boolean cancelled;
    private TextView status;
    private ProgressBar bar;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = Ui.column(this);
        page.setGravity(Gravity.CENTER);
        int pad = Ui.dp(this, 32);
        page.setPadding(pad, pad, pad, pad);
        status = Ui.text(this, "Reading ZIP…", 17, Ui.TEXT, true);
        status.setGravity(Gravity.CENTER);
        page.addView(status);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setIndeterminate(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 20);
        page.addView(bar, lp);
        setContentView(page);

        Intent intent = getIntent();
        source = intent.getData();
        if (source == null) source = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (source == null || !"content".equals(source.getScheme())) {
            finish();
            return;
        }
        String[] meta = describe(source);
        if (meta[0] != null) name = meta[0];
        if (meta[1] != null) size = Long.parseLong(meta[1]);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        work = new File(getCacheDir(), "import-" + System.nanoTime());
        work.mkdirs();
        zip = new File(work, "source.zip");
        copy();
    }

    private String[] describe(Uri uri) {
        String[] out = new String[2];
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int s = c.getColumnIndex(OpenableColumns.SIZE);
                if (n >= 0) out[0] = c.getString(n);
                if (s >= 0 && !c.isNull(s)) out[1] = String.valueOf(c.getLong(s));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void copy() {
        new Thread(new Runnable() {
            public void run() {
                try {
                    try (InputStream in = getContentResolver().openInputStream(source); OutputStream out = new FileOutputStream(zip)) {
                        byte[] buffer = new byte[65536];
                        int n;
                        while ((n = in.read(buffer)) != -1) {
                            if (cancelled) throw new IOException("Cancelled");
                            out.write(buffer, 0, n);
                        }
                    }
                    ZipFile file = new ZipFile(zip);
                    if (!file.isValidZipFile()) throw new IOException("This is not a valid ZIP file");
                    final boolean locked = file.isEncrypted();
                    file.close();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (cancelled) return;
                            if (locked) askPassword(false);
                            else extract(null);
                        }
                    });
                } catch (Exception e) {
                    fail(e.getMessage());
                }
            }
        }).start();
    }

    private void askPassword(boolean wrong) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new AlertDialog.Builder(this)
                .setTitle(wrong ? "Wrong password or damaged file" : "Password required")
                .setView(input)
                .setCancelable(false)
                .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        finish();
                    }
                })
                .setPositiveButton("Extract", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        extract(input.getText().toString().toCharArray());
                    }
                }).show();
    }

    private void extract(final char[] password) {
        status.setText("Extracting\n" + name);
        bar.setIndeterminate(false);
        new Thread(new Runnable() {
            public void run() {
                File staging = new File(work, "item");
                Library.delete(staging);
                try {
                    int count = Extractor.extract(zip, new File(staging, "files"), password, new Extractor.Progress() {
                        public boolean update(final int percent) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    bar.setProgress(percent);
                                }
                            });
                            return !cancelled;
                        }
                    });
                    if (count == 0) throw new IOException("The ZIP has no files");
                    Library.writeName(staging, name);
                    File target = new File(Library.root(ImportActivity.this), String.valueOf(System.currentTimeMillis()));
                    if (cancelled || !staging.renameTo(target)) throw new IOException("Could not save the folder");
                    imported = target.getName();
                    zip.delete();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (!cancelled) askDelete();
                        }
                    });
                } catch (final Exception e) {
                    if (password != null && !cancelled && !(e instanceof Extractor.NoSpace)) {
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (!cancelled) askPassword(true);
                            }
                        });
                    } else {
                        fail(e.getMessage());
                    }
                }
            }
        }).start();
    }

    private void fail(final String message) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (cancelled) return;
                bar.setIndeterminate(false);
                new AlertDialog.Builder(ImportActivity.this)
                        .setTitle("Import failed")
                        .setMessage((message == null ? "Unknown error" : message) + "\n\nThe original ZIP was not changed.")
                        .setCancelable(false)
                        .setPositiveButton("Close", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                finish();
                            }
                        }).show();
            }
        });
    }

    private void askDelete() {
        status.setText("Imported\n" + name);
        bar.setProgress(100);
        new AlertDialog.Builder(this)
                .setTitle("Delete original ZIP?")
                .setMessage(name + " has been extracted into the app.")
                .setCancelable(false)
                .setNegativeButton("Keep", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        open();
                    }
                })
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (remove(source)) done();
                        else askLocate();
                    }
                }).show();
    }

    private boolean remove(Uri uri) {
        try {
            return DocumentsContract.isDocumentUri(this, uri)
                    && DocumentsContract.deleteDocument(getContentResolver(), uri);
        } catch (Exception e) {
            return false;
        }
    }

    private void askLocate() {
        new AlertDialog.Builder(this)
                .setTitle("Select the ZIP to delete it")
                .setMessage("Android does not allow deleting it from here. Pick " + name + " in Download.")
                .setCancelable(false)
                .setNegativeButton("Keep", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        open();
                    }
                })
                .setPositiveButton("Choose file", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        Lock.expectReturn();
                        startActivityForResult(i, PICK);
                    }
                }).show();
    }

    protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK) return;
        if (result != RESULT_OK || data == null) {
            askLocate();
            return;
        }
        Uri picked = data.getData();
        String[] meta = describe(picked);
        boolean same = name.equals(meta[0]) && (size < 0 || meta[1] == null || size == Long.parseLong(meta[1]));
        if (!same) {
            Toast.makeText(this, "That is a different file. Nothing was deleted.", Toast.LENGTH_LONG).show();
            askLocate();
        } else if (remove(picked)) {
            done();
        } else {
            Toast.makeText(this, "Could not delete it. Remove it in your Files app.", Toast.LENGTH_LONG).show();
            open();
        }
    }

    private void done() {
        Toast.makeText(this, "Original ZIP deleted", Toast.LENGTH_SHORT).show();
        open();
    }

    private void open() {
        startActivity(new Intent(this, FolderActivity.class).putExtra("dir", imported));
        finish();
    }

    protected void onDestroy() {
        super.onDestroy();
        cancelled = true;
        if (work != null) Library.delete(work);
    }
}
