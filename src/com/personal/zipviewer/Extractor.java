package com.personal.zipviewer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.FileHeader;

final class Extractor {
    interface Progress {
        boolean update(int percent);
    }

    static final class NoSpace extends IOException {
        NoSpace() {
            super("Not enough free storage");
        }
    }

    static int extract(File zip, File out, char[] password, Progress progress) throws IOException {
        ZipFile file = new ZipFile(zip);
        try {
            if (password != null) file.setPassword(password);
            List<FileHeader> headers = file.getFileHeaders();
            long total = 0;
            for (FileHeader h : headers) total += Math.max(0, h.getUncompressedSize());
            if (!out.isDirectory() && !out.mkdirs()) throw new IOException("Cannot create folder");
            long reserve = 50L * 1024 * 1024;
            if (total + reserve > out.getUsableSpace()) throw new NoSpace();
            String root = out.getCanonicalPath() + File.separator;
            byte[] buffer = new byte[65536];
            long done = 0;
            int count = 0;
            int last = -1;
            for (FileHeader h : headers) {
                File target = new File(out, h.getFileName().replace('\\', '/'));
                if (!target.getCanonicalPath().startsWith(root)) continue;
                if (h.isDirectory()) {
                    target.mkdirs();
                    continue;
                }
                File parent = target.getParentFile();
                if (!parent.isDirectory() && !parent.mkdirs()) throw new IOException("Cannot create folder");
                try (InputStream in = file.getInputStream(h); OutputStream os = new FileOutputStream(target)) {
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        os.write(buffer, 0, n);
                        done += n;
                        if (done > total + reserve) throw new IOException("ZIP reports wrong sizes");
                        int percent = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
                        if (percent != last) {
                            last = percent;
                            if (!progress.update(percent)) throw new IOException("Cancelled");
                        }
                    }
                }
                count++;
            }
            return count;
        } finally {
            file.close();
        }
    }
}
