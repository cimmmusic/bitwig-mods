package com.cimm.randomkit;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The folders of Settings > Locations, read from the preferences file Bitwig saves them in
 * (~/Library/Application Support/Bitwig/Bitwig Studio/prefs/<version>.prefs on macOS). The file is binary, but each
 * location is a small record holding its name and folder (see foldersIn). Plain Java, tested offline.
 */
final class PrefsFile {
    private PrefsFile() {}

    static List<File> sampleFolders() {
        File prefs = newestPrefs();
        if (prefs == null) return List.of();
        try {
            return foldersIn(Files.readAllBytes(prefs.toPath()));
        } catch (Exception e) {
            return List.of();
        }
    }

    static File newestPrefs() {
        String home = System.getProperty("user.home");
        File[] dirs = {
                new File(home, "Library/Application Support/Bitwig/Bitwig Studio/prefs"), // macOS
                new File(home, "AppData/Local/Bitwig Studio/prefs"), // Windows
                new File(home, ".BitwigStudio/prefs"), // Linux
        };
        File best = null;
        for (File d : dirs) {
            File[] fs = d.listFiles((dir, n) -> n.endsWith(".prefs"));
            if (fs == null) continue;
            for (File f : fs) if (best == null || f.lastModified() > best.lastModified()) best = f;
        }
        return best;
    }

    /**
     * The folders of the location records in the file's bytes. Bitwig (6.1.x) stores each location of Settings >
     * Locations as a record (0x02D0) with its name in field 0x0D72 and its folder in field 0x0D73, each a string:
     * field id (2 bytes), type 0x08, a 4-byte big-endian length, then the text. Plug-in folders are stored the same
     * way and are left out by name; so are folders that no longer exist.
     */
    static List<File> foldersIn(byte[] d) {
        List<File> out = new ArrayList<>();
        for (int i = 0; i + 7 < d.length; i++) {
            if (d[i] != 0x0d || d[i + 1] != 0x73 || d[i + 2] != 0x08) continue; // field 0x0D73, a string
            int len = ((d[i + 3] & 0xff) << 24) | ((d[i + 4] & 0xff) << 16) | ((d[i + 5] & 0xff) << 8) | (d[i + 6] & 0xff);
            if (len <= 0 || len > 4096 || i + 7 + len > d.length) continue;
            String path = new String(d, i + 7, len, StandardCharsets.UTF_8);
            File f = new File(path);
            if (keep(path) && f.isDirectory() && !out.contains(f)) out.add(f);
            i += 6 + len;
        }
        return out;
    }

    static boolean keep(String path) {
        String p = path.toLowerCase(Locale.ROOT).replace('\\', '/');
        return !(p.contains("/plug-ins") || p.contains("/plugins") || p.contains("/vst") || p.contains("/clap")
                || p.contains("/presets") || p.contains("/application support/bitwig") || p.contains("installed-packages")
                || p.contains("/appdata/") || p.contains("/bitwig studio/") && !p.contains("/samples")
                || p.equals("/") || p.equals("/library") || p.equals("/users"));
    }
}
