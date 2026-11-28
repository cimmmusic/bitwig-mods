package com.cimm.randomkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The one-shot samples in the user's sample folders (Settings > Locations), sorted into drum kinds by their file and
 * folder names. Plain Java, no Bitwig: scanned on a background thread, tested offline.
 *
 * A sample's kind comes from its file name first; if the name says nothing, from its folders, nearest first. Loops,
 * construction kits and long files are left out: a kit wants one-shots.
 */
final class Library {
    enum Kind { KICK, RIM, SNARE, CLAP, CLOSED_HAT, OPEN_HAT, CRASH, RIDE, TOM, PERC, FX }

    static final long MAX_BYTES = 2_500_000; // about 14 s of 16-bit stereo: longer is no one-shot
    static final int MAX_FILES = 200_000;
    private static final Set<String> AUDIO = Set.of("wav", "aif", "aiff", "flac");
    private static final Pattern LOOPS = Pattern.compile(
            "(^|[^a-z])(loops?|looped|construction|kits?\\s*construction|sequences?|bpm|full\\s*mix|song\\s*starters?|stems?|midi)([^a-z]|$)");
    private static final Pattern BPM = Pattern.compile("(^|[^0-9])(6[0-9]|[7-9][0-9]|1[0-9]{2})\\s*bpm");

    final Map<Kind, List<File>> byKind = new EnumMap<>(Kind.class);
    final List<File> all = new ArrayList<>(); // every one-shot, for the random pads
    int scanned;

    Library() {
        for (Kind k : Kind.values()) byKind.put(k, new ArrayList<>());
    }

    /** Scans the folders (missing ones are skipped). */
    static Library scan(List<File> roots) {
        Library lib = new Library();
        for (File root : roots) {
            if (root == null || !root.isDirectory()) continue;
            try {
                Files.walkFileTree(root.toPath(), EnumSet.noneOf(FileVisitOption.class), 16, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) {
                        String n = dir.getFileName() == null ? "" : dir.getFileName().toString();
                        if (n.startsWith(".") && !dir.equals(root.toPath())) return FileVisitResult.SKIP_SUBTREE;
                        return lib.scanned >= MAX_FILES ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes a) {
                        lib.scanned++;
                        lib.add(root.toPath(), file, a.size());
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException e) {
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (IOException ignored) {
            }
        }
        return lib;
    }

    void add(Path root, Path file, long bytes) {
        String name = file.getFileName().toString();
        if (name.startsWith(".")) return;
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !AUDIO.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT))) return;
        if (bytes > MAX_BYTES || bytes < 1000) return;
        String rel = root.relativize(file).toString().toLowerCase(Locale.ROOT);
        if (LOOPS.matcher(rel).find() || BPM.matcher(rel).find()) return;
        File f = file.toFile();
        all.add(f);
        Kind k = kindOf(rel);
        if (k != null) byKind.get(k).add(f);
    }

    /** The drum kind of a sample from its path (relative to its location, lower case), or null. */
    static Kind kindOf(String relPath) {
        String[] parts = relPath.split("[/\\\\]");
        for (int i = parts.length - 1; i >= 0; i--) { // file name first, then folders, nearest first
            String p = parts[i];
            if (i == parts.length - 1) {
                int dot = p.lastIndexOf('.');
                if (dot > 0) p = p.substring(0, dot);
            }
            Kind k = kindOfName(p);
            if (k != null) return k;
        }
        return null;
    }

    static Kind kindOfName(String name) {
        String n = " " + name.replaceAll("[^a-z0-9]+", " ").trim() + " "; // words, spaced
        String squashed = name.replaceAll("[^a-z0-9]+", "");
        if (word(n, "ohh", "ophat", "openhat", "openhh") || (has(n, "open") && hatWord(n, squashed))) return Kind.OPEN_HAT;
        if (word(n, "chh", "cl hat", "closedhat") || hatWord(n, squashed)) return Kind.CLOSED_HAT;
        if (word(n, "kick", "kicks", "kik", "kck", "bd", "bassdrum", "bass drum")) return Kind.KICK;
        if (word(n, "rim", "rims", "rimshot", "rimshots", "sidestick", "side stick", "stick", "sticks")) return Kind.RIM;
        if (word(n, "clap", "claps", "clp", "snap", "snaps")) return Kind.CLAP;
        if (word(n, "snare", "snares", "snr", "sd")) return Kind.SNARE;
        if (word(n, "ride", "rides")) return Kind.RIDE;
        if (word(n, "crash", "crashes", "splash", "china", "cymbal", "cymbals", "cym")) return Kind.CRASH;
        if (word(n, "tom", "toms", "floortom", "floor tom")) return Kind.TOM;
        if (word(n, "perc", "percs", "percussion", "shaker", "shakers", "shk", "tamb", "tambourine", "conga", "congas",
                "bongo", "bongos", "cowbell", "clave", "claves", "block", "woodblock", "triangle", "guiro", "cabasa",
                "timbale", "timbales", "agogo")) return Kind.PERC;
        if (word(n, "fx", "sfx", "riser", "risers", "impact", "impacts", "noise", "sweep", "sweeps", "whoosh", "uplifter",
                "downlifter", "glitch", "glitches", "zap", "zaps", "foley")) return Kind.FX;
        if (squashed.startsWith("kick") || squashed.endsWith("kick")) return Kind.KICK;
        if (squashed.startsWith("snare") || squashed.endsWith("snare")) return Kind.SNARE;
        if (squashed.startsWith("clap") || squashed.endsWith("clap")) return Kind.CLAP;
        if (squashed.startsWith("perc")) return Kind.PERC;
        return null;
    }

    private static boolean hatWord(String spaced, String squashed) {
        return word(spaced, "hat", "hats", "hh", "hihat", "hihats", "hi hat", "hi hats", "hat closed", "closed")
                || squashed.contains("hihat");
    }

    private static boolean has(String spaced, String w) { return spaced.contains(" " + w + " "); }

    private static boolean word(String spaced, String... words) {
        for (String w : words) if (spaced.contains(" " + w + " ")) return true;
        return false;
    }

    int count(Kind k) { return byKind.get(k).size(); }
}
