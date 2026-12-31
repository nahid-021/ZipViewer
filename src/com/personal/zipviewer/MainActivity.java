package com.personal.zipviewer;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends LockedActivity {
    private static final int PICK = 1;
    private List<Library.Item> items = new ArrayList<>();
    private BaseAdapter adapter;
    private TextView subtitle;
    private View empty;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = Ui.column(this);

        LinearLayout header = Ui.column(this);
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 12));
        header.addView(Ui.text(this, "ZIP Viewer", 30, Ui.TEXT, true));
        subtitle = Ui.text(this, "", 14, Ui.MUTED, false);
        header.addView(subtitle);
        page.addView(header);

        FrameLayout body = new FrameLayout(this);
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setClipToPadding(false);
        list.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 96));
        list.setSelector(android.R.color.transparent);
        adapter = new BaseAdapter() {
            public int getCount() {
                return items.size();
            }

            public Object getItem(int p) {
                return items.get(p);
            }

            public long getItemId(int p) {
                return p;
            }

            public View getView(int p, View old, ViewGroup parent) {
                return card(items.get(p));
            }
        };
        list.setAdapter(adapter);
        body.addView(list);

        TextView hint = Ui.text(this, "No ZIPs yet\n\nOpen a ZIP from your browser with this app,\nor tap Import ZIP.", 15, Ui.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        empty = hint;
        body.addView(hint, new FrameLayout.LayoutParams(-1, -1));

        TextView add = Ui.button(this, "+  Import ZIP", true);
        add.setElevation(Ui.dp(this, 6));
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
                Lock.expectReturn();
                startActivityForResult(i, PICK);
            }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = Ui.dp(this, 24);
        body.addView(add, lp);

        page.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
    }

    private View card(final Library.Item item) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(this, 12);
        row.setPadding(pad, pad, pad, pad);
        row.setBackground(Ui.pressable(this, Ui.CARD, 20));

        FrameLayout thumb = new FrameLayout(this);
        thumb.setBackground(Ui.round(this, 0xFF262B36, 14));
        thumb.setClipToOutline(true);
        TextView tag = Ui.text(this, "ZIP", 14, Ui.ACCENT, true);
        tag.setGravity(Gravity.CENTER);
        thumb.addView(tag, new FrameLayout.LayoutParams(-1, -1));
        row.addView(thumb, new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(this, 14), 0, 0, 0);
        info.addView(Ui.line(this, item.name, 17, Ui.TEXT, true));
        info.addView(Ui.line(this, item.files.size() + " files  •  " + Ui.size(item.size), 13, Ui.MUTED, false));
        info.addView(Ui.line(this, DateFormat.getMediumDateFormat(this).format(item.date) + "  " + DateFormat.getTimeFormat(this).format(item.date), 13, Ui.MUTED, false));
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView dots = Ui.dots(this);
        dots.setBackground(Ui.pressable(this, Ui.CARD, 20));
        dots.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                menu(item);
            }
        });
        row.addView(dots, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, FolderActivity.class).putExtra("dir", item.dir.getName()));
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                menu(item);
                return true;
            }
        });

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
        wrap.addView(row);
        return wrap;
    }

    private void menu(final Library.Item item) {
        new Sheet(this, item.name, item.files.size() + " files  •  " + Ui.size(item.size))
                .add(R.drawable.ic_rename, "Rename", Ui.TEXT, new Runnable() {
                    public void run() {
                        rename(item);
                    }
                })
                .add(R.drawable.ic_save, "Export as ZIP", Ui.TEXT, new Runnable() {
                    public void run() {
                        Exporter.start(MainActivity.this, item);
                    }
                })
                .add(R.drawable.ic_info, "Details", Ui.TEXT, new Runnable() {
                    public void run() {
                        Actions.info(MainActivity.this, item.name, "Files: " + item.files.size() + "\nSize: " + Ui.size(item.size)
                                + "\nImported: " + DateFormat.getMediumDateFormat(MainActivity.this).format(item.date));
                    }
                })
                .add(R.drawable.ic_delete, "Delete", Sheet.DANGER, new Runnable() {
                    public void run() {
                        confirm(item);
                    }
                })
                .show();
    }

    private void rename(final Library.Item item) {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(item.name);
        input.selectAll();
        new AlertDialog.Builder(this).setTitle("Rename")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String name = input.getText().toString().replace('\n', ' ').trim();
                        if (name.isEmpty()) return;
                        try {
                            Library.writeName(item.dir, name);
                        } catch (IOException e) {
                            Toast.makeText(MainActivity.this, "Rename failed", Toast.LENGTH_SHORT).show();
                        }
                        refresh();
                    }
                }).show();
    }

    private void confirm(final Library.Item item) {
        new AlertDialog.Builder(this).setTitle("Delete this folder?")
                .setMessage(item.files.size() + " files will be permanently removed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Library.delete(item.dir);
                        refresh();
                    }
                }).show();
    }

    private void refresh() {
        items = Library.all(this);
        long total = 0;
        for (Library.Item i : items) total += i.size;
        subtitle.setText(items.isEmpty() ? "Private storage" : items.size() + " imports  •  " + Ui.size(total) + "  •  Newest first");
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    protected void onResume() {
        super.onResume();
        refresh();
    }

    protected void onActivityResult(int request, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        if (request == PICK) {
            startActivity(new Intent(this, ImportActivity.class).setData(data.getData())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
        } else {
            Actions.result(this, request, result, data);
        }
    }
}
