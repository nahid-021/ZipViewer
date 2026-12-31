package com.personal.zipviewer;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

public class FolderActivity extends LockedActivity {
    private Library.Item item;
    private File folder;
    private GridView grid;

    static final class Square extends FrameLayout {
        Square(Context c) {
            super(c);
        }

        protected void onMeasure(int w, int h) {
            super.onMeasure(w, w);
        }
    }

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String dir = getIntent().getStringExtra("dir");
        File folder = dir == null ? null : new File(Library.root(this), dir);
        if (folder == null || !folder.isDirectory()) {
            setContentView(new View(this));
            finish();
            return;
        }
        this.folder = folder;
    }

    protected void onResume() {
        super.onResume();
        if (folder == null) return;
        int first = grid == null ? 0 : grid.getFirstVisiblePosition();
        show();
        grid.setSelection(first);
    }

    private void show() {
        item = Library.load(folder);
        LinearLayout page = Ui.column(this);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 10));
        TextView back = Ui.text(this, "‹", 32, Ui.TEXT, false);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription("Back");
        back.setBackground(Ui.pressable(this, Ui.BG, 24));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        titles.addView(Ui.line(this, item.name, 19, Ui.TEXT, true));
        titles.addView(Ui.line(this, item.files.size() + " files  •  " + Ui.size(item.size), 13, Ui.MUTED, false));
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView export = Ui.button(this, "Export", false);
        export.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Exporter.start(FolderActivity.this, item);
            }
        });
        header.addView(export);
        page.addView(header);

        grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(this, 112));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(Ui.dp(this, 3));
        grid.setVerticalSpacing(Ui.dp(this, 3));
        grid.setAdapter(new BaseAdapter() {
            public int getCount() {
                return item.files.size();
            }

            public Object getItem(int p) {
                return item.files.get(p);
            }

            public long getItemId(int p) {
                return p;
            }

            public View getView(int p, View old, ViewGroup parent) {
                return cell(item.files.get(p));
            }
        });
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int p, long id) {
                open(item.files.get(p));
            }
        });
        page.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
    }

    private View cell(final File f) {
        Square box = new Square(this);
        box.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        box.setBackgroundColor(Ui.CARD);
        if (Kind.image(f) || Kind.video(f)) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            box.addView(image, new FrameLayout.LayoutParams(-1, -1));
            Thumbs.into(image, f, Ui.dp(this, 120));
            if (Kind.video(f)) {
                TextView play = Ui.text(this, "▶", 16, Ui.TEXT, false);
                play.setGravity(Gravity.CENTER);
                play.setBackground(Ui.round(this, 0x99000000, 20));
                box.addView(play, new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40), Gravity.CENTER));
            }
        } else {
            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setGravity(Gravity.CENTER);
            info.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
            String ext = Kind.extension(f);
            info.addView(Ui.text(this, ext.isEmpty() ? "FILE" : ext.toUpperCase(), 18, Ui.ACCENT, true));
            TextView label = Ui.text(this, f.getName(), 12, Ui.MUTED, false);
            label.setMaxLines(2);
            label.setGravity(Gravity.CENTER);
            info.addView(label);
            box.addView(info, new FrameLayout.LayoutParams(-1, -1));
        }
        ImageView dots = Ui.dots(this);
        dots.setBackground(Ui.pressable(this, 0x99000000, 18));
        dots.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                options(f);
            }
        });
        FrameLayout.LayoutParams corner = new FrameLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36), Gravity.TOP | Gravity.RIGHT);
        corner.topMargin = corner.rightMargin = Ui.dp(this, 4);
        box.addView(dots, corner);
        return box;
    }

    private void open(File f) {
        if (Kind.image(f) || Kind.video(f)) {
            startActivity(new Intent(this, ViewerActivity.class).putExtra("dir", item.dir.getName()).putExtra("path", f.getPath()));
        } else {
            Actions.send(this, f, Intent.ACTION_VIEW);
        }
    }

    private void options(File f) {
        Actions.menu(this, f, new Actions.Changed() {
            public void done(File result) {
                onResume();
            }
        });
    }

    protected void onActivityResult(int request, int result, Intent data) {
        Actions.result(this, request, result, data);
    }
}
