package com.personal.zipviewer;

import android.content.Context;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class Library {
    static final class Item {
        File dir;
        File content;
        String name;
        long date;
        long size;
        List<File> files;
    }

    static File root(Context c) {
        File f = new File(c.getFilesDir(), "library");
        f.mkdirs();
        return f;
    }

    static Item load(File dir) {
        Item item = new Item();
        item.dir = dir;
        item.content = new File(dir, "files");
        item.name = readName(new File(dir, "name.txt"));
        try {
            item.date = Long.parseLong(dir.getName());
        } catch (NumberFormatException e) {
            item.date = dir.lastModified();
        }
        item.files = new ArrayList<>();
        collect(item.content, item.files);
        for (File f : item.files) item.size += f.length();
        return item;
    }

    static List<Item> all(Context c) {
        List<Item> items = new ArrayList<>();
        File[] dirs = root(c).listFiles();
        if (dirs != null) {
            for (File d : dirs) if (d.isDirectory()) items.add(load(d));
        }
        Collections.sort(items, new Comparator<Item>() {
            public int compare(Item a, Item b) {
                return Long.compare(b.date, a.date);
            }
        });
        return items;
    }

    private static void collect(File dir, List<File> into) {
        File[] children = dir.listFiles();
        if (children == null) return;
        Arrays.sort(children, new Comparator<File>() {
            public int compare(File a, File b) {
                return natural(a.getName(), b.getName());
            }
        });
        for (File f : children) {
            if (f.isDirectory()) {
                if (!f.getName().equals("__MACOSX")) collect(f, into);
            } else if (!f.getName().startsWith("._")) {
                into.add(f);
            }
        }
    }

    static int natural(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            char x = a.charAt(i), y = b.charAt(j);
            if (Character.isDigit(x) && Character.isDigit(y)) {
                int si = i, sj = j;
                while (i < a.length() && Character.isDigit(a.charAt(i))) i++;
                while (j < b.length() && Character.isDigit(b.charAt(j))) j++;
                int r = new java.math.BigInteger(a.substring(si, i)).compareTo(new java.math.BigInteger(b.substring(sj, j)));
                if (r != 0) return r;
            } else {
                int r = Character.compare(Character.toLowerCase(x), Character.toLowerCase(y));
                if (r != 0) return r;
                i++;
                j++;
            }
        }
        return (a.length() - i) - (b.length() - j);
    }

    static void writeName(File dir, String name) throws IOException {
        try (OutputStream os = new FileOutputStream(new File(dir, "name.txt"))) {
            os.write(name.getBytes("UTF-8"));
        }
    }

    private static String readName(File f) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String line = r.readLine();
            return line == null ? "ZIP" : line;
        } catch (IOException e) {
            return "ZIP";
        }
    }

    static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File child : children) delete(child);
        f.delete();
    }

    static void export(Item item, OutputStream out) throws IOException {
        byte[] buffer = new byte[65536];
        int prefix = item.content.getPath().length() + 1;
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (File f : item.files) {
                zip.putNextEntry(new ZipEntry(f.getPath().substring(prefix)));
                try (InputStream in = new FileInputStream(f)) {
                    int n;
                    while ((n = in.read(buffer)) != -1) zip.write(buffer, 0, n);
                }
                zip.closeEntry();
            }
        }
    }
}
