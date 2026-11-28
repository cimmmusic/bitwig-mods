package com.cimm.randomkit;

import java.io.File;
import java.util.List;
import java.util.Random;

/** Scans a folder like the mod does and prints how many one-shots each kind got, with random examples. */
public final class ScanReport {
    public static void main(String[] a) {
        long t0 = System.nanoTime();
        Library lib = Library.scan(List.of(new File(a[0])));
        System.out.printf("scanned %d files in %.0f ms; %d one-shots%n", lib.scanned, (System.nanoTime() - t0) / 1e6, lib.all.size());
        Random r = new Random(7);
        for (Library.Kind k : Library.Kind.values()) {
            List<File> l = lib.byKind.get(k);
            System.out.printf("%-10s %5d%n", k, l.size());
            for (int i = 0; i < 4 && !l.isEmpty(); i++) System.out.println("     " + l.get(r.nextInt(l.size())).getPath().replace(a[0], ""));
        }
    }
}
