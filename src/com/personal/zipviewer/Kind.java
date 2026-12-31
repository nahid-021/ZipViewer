package com.personal.zipviewer;

import java.io.File;
import java.util.Locale;

final class Kind {
    static String extension(File f) {
        String n = f.getName();
        int dot = n.lastIndexOf('.');
        return dot < 0 ? "" : n.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    static boolean image(File f) {
        return extension(f).matches("jpg|jpeg|png|gif|webp|bmp|heic|heif|avif");
    }

    static boolean video(File f) {
        return extension(f).matches("mp4|m4v|mkv|webm|3gp|mov|ts|avi");
    }
}
