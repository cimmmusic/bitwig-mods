package com.cimm.randomkit;

import bitwig.obf.KcS; // a drum pad
import bitwig.obf.LSW; // Bitwig's helper for Drum Machines
import bitwig.obf.dAa; // an icon button
import bitwig.obf.dWb; // a row of widgets
import bitwig.obf.dpN; // the application
import bitwig.obf.jsd; // a device, as the device panel shows it
import bitwig.obf.liP; // a Drum Machine's pads
import bitwig.obf.w3; // standard sizes
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import com.bitwig.base.async.lBQ; // a completion listener
import com.bitwig.base.io.z2y; // a file, as Bitwig names files
import com.bitwig.flt.document.core.master.IOJ; // an undo step
import com.bitwig.flt.document.core.master.device.AxS; // a Bitwig device in the project
import com.bitwig.flt.document.core.master.device.QkI; // makes Samplers
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Drum Machine: Random Kit.
 *
 * A dice button in every Drum Machine's device header. Each click loads a new random kit from the user's sample folders
 * (Settings > Locations): one kick, rim, snare, clap, closed and open hat, three toms, crash, ride, percussion and FX on
 * the General MIDI pads from C1, and a random one-shot of any kind on every other pad (all 128). Each sample goes on its pad in a
 * Sampler, replacing what was there (as dropping a sample on a pad does); other pads are left alone. One click is one
 * undo step.
 *
 * The folders are scanned on a background thread the first time, then every few minutes in the background; clicks
 * always use the last finished scan.
 */
public final class RandomKit {
    static final Bml.Mod MOD = Bml.mod("drum-random-kit");
    static final String UNDO = "Random Kit";
    static final long RESCAN_MS = 5 * 60_000;

    /** Pads from C1 (note 36), in General MIDI order, and what each gets. */
    static final Object[][] KIT = {
            {36, Library.Kind.KICK}, {37, Library.Kind.RIM}, {38, Library.Kind.SNARE}, {39, Library.Kind.CLAP},
            {40, Library.Kind.PERC}, {41, Library.Kind.TOM}, {42, Library.Kind.CLOSED_HAT}, {43, Library.Kind.TOM},
            {44, Library.Kind.PERC}, {45, Library.Kind.TOM}, {46, Library.Kind.OPEN_HAT}, {47, Library.Kind.FX},
            {48, Library.Kind.PERC}, {49, Library.Kind.CRASH}, {50, Library.Kind.FX}, {51, Library.Kind.RIDE},
    };
    static final int PADS = 128; // every pad, C-2 to G8: the ones not in the kit get anything

    private static volatile Library library;
    private static volatile long scannedAt;
    private static volatile List<File> scannedRoots = List.of();
    private static final AtomicBoolean scanning = new AtomicBoolean();
    private static final Random RANDOM = new Random();

    private RandomKit() {}

    // ------------------------------------------------------------------ the button

    /** Bitwig fills a device header's row of buttons: a Drum Machine gets the dice. */
    @Hook(id = "dice-button", target = com.bitwig.flt.widget.core.device.oOM.class,
          method = "cfM(Ljsd;LdWb;Lcom/bitwig/flt/widget/core/device/L1F;)V", at = At.ENTRY)
    public static void headerRow(@bml.api.Arg(0) jsd device, @bml.api.Arg(1) dWb row) {
        try {
            boolean isDrum = device instanceof AxS a && LSW.cfM(a);
            if (!isDrum) return; // only Drum Machines
            AxS drum = (AxS) device;
            dAa dice = dAa.mtS(); // an icon button, as the header's lock button is made
            dice.a_(w3.MRY);
            dice.tp2("Hover Icon button");
            dice.MRY(w3.cfM);
            dice.TMF("device/random.svg");
            dice.Hnt(new Click(drum));
            row.HL(dice);
        } catch (Throwable t) {
            MOD.log("dice button failed", t);
        }
    }

    /** A named class, not a lambda (Patchbay maps names in classes, not in lambdas). */
    static final class Click implements Runnable {
        private final AxS drum;

        Click(AxS drum) { this.drum = drum; }

        @Override
        public void run() {
            try { roll(drum); } catch (Throwable t) { MOD.log("random kit failed", t); }
        }
    }

    // ------------------------------------------------------------------ rolling a kit

    /** On the UI thread: load a kit now if the folders were scanned, else scan first and load when done. */
    static void roll(AxS drum) {
        List<File> roots = locations();
        Library lib = library;
        boolean stale = lib == null || !roots.equals(scannedRoots);
        if (stale) {
            if (roots.isEmpty()) { MOD.log("no sample folders in Settings > Locations"); return; }
            scan(roots, drum);
            return;
        }
        if (System.currentTimeMillis() - scannedAt > RESCAN_MS) scan(roots, null); // refresh in the background
        apply(drum, lib);
    }

    /**
     * The user's sample folders: the content locations of Settings > Locations, read on the UI thread. (Bitwig 6.1.4:
     * live preferences CHR.Grk().hDc() (dWm) -> library preferences tSS() (cEc) -> content_locations BNq() -> entries Czc, folder IwV().)
     */
    static List<File> locations() {
        List<File> out = new ArrayList<>();
        StringBuilder seen = new StringBuilder();
        try {
            for (Object o : com.bitwig.flt.app.CHR.Grk().hDc().tSS().BNq().TtY()) { // the LIVE preferences (dWm.IwV() makes new, empty ones)
                seen.append(' ').append(o == null ? "null" : o.getClass().getName());
                if (!(o instanceof com.bitwig.flt.prefs.Czc loc)) continue;
                File f = loc.IwV(); // its folder
                seen.append('=').append(f);
                if (f != null && f.isDirectory() && !out.contains(f)) out.add(f);
            }
        } catch (Throwable t) {
            if (!loggedFailure) { loggedFailure = true; MOD.log("couldn't read Settings > Locations from Bitwig", t); }
        }
        if (out.isEmpty()) out.addAll(PrefsFile.sampleFolders()); // fallback: the folders as Bitwig saved them
        if (!out.equals(lastLogged)) {
            lastLogged = out;
            MOD.log("sample folders: " + out + " (Bitwig's list:" + (seen.length() == 0 ? " empty" : seen) + ")");
        }
        return out;
    }

    private static List<File> lastLogged = List.of();
    private static boolean loggedFailure;

    private static void scan(List<File> roots, AxS thenApplyTo) {
        if (!scanning.compareAndSet(false, true)) return;
        Thread t = new Thread(() -> {
            try {
                long t0 = System.nanoTime();
                Library lib = Library.scan(roots);
                library = lib;
                scannedRoots = List.copyOf(roots);
                scannedAt = System.currentTimeMillis();
                StringBuilder b = new StringBuilder("scanned " + roots + ": " + lib.all.size() + " one-shots of " + lib.scanned
                        + " files in " + (System.nanoTime() - t0) / 1_000_000 + " ms;");
                for (Library.Kind k : Library.Kind.values()) b.append(' ').append(k).append('=').append(lib.count(k));
                MOD.log(b.toString());
                if (thenApplyTo != null) dpN.TVZ().asyncExec(new Apply(thenApplyTo, lib)); // back on the UI thread
            } catch (Throwable e) {
                MOD.log("scan failed", e);
            } finally {
                scanning.set(false);
            }
        }, "drum-random-kit scan");
        t.setDaemon(true);
        t.start();
    }

    static final class Apply implements Runnable {
        private final AxS drum;
        private final Library lib;

        Apply(AxS drum, Library lib) { this.drum = drum; this.lib = lib; }

        @Override
        public void run() {
            try { apply(drum, lib); } catch (Throwable t) { MOD.log("random kit failed", t); }
        }
    }

    /** Puts a random sample on each kit pad and the random pads, in one undo step. */
    static void apply(AxS drum, Library lib) {
        if (lib.all.isEmpty()) { MOD.log("no one-shot samples found in " + scannedRoots); return; }
        List<int[]> notes = new ArrayList<>();
        List<File> files = new ArrayList<>();
        for (Object[] slot : KIT) {
            File f = pick(lib, (Library.Kind) slot[1]);
            if (f != null) { notes.add(new int[]{(Integer) slot[0]}); files.add(f); }
        }
        java.util.Set<Integer> kitNotes = new java.util.HashSet<>();
        for (Object[] slot : KIT) kitNotes.add((Integer) slot[0]);
        for (int note = 0; note < PADS; note++) { // every other pad: a random one-shot of any kind
            if (kitNotes.contains(note)) continue;
            notes.add(new int[]{note});
            files.add(lib.all.get(RANDOM.nextInt(lib.all.size())));
        }
        long t0 = System.nanoTime();
        liP pads = (liP) LSW.MRY(drum); // the Drum Machine's pads
        IOJ step = new IOJ();
        if (!step.cfM(drum, UNDO)) { MOD.log("Bitwig refused to start the undo step"); return; }
        int done = 0;
        try {
            for (int i = 0; i < files.size(); i++) {
                int note = notes.get(i)[0];
                try {
                    AxS sampler = QkI.cfM(new z2y(files.get(i)), false); // a Sampler holding the sample
                    KcS pad = pads.TtY(note);
                    pad.MRY(sampler, false, new Quiet()); // onto the pad, replacing its instrument
                    done++;
                } catch (Throwable t) {
                    MOD.log("pad " + note + " failed: " + files.get(i), t);
                }
            }
        } finally {
            step.MRY(); // close the undo step
        }
        MOD.log("random kit: " + done + " of " + files.size() + " pads loaded in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
    }

    /** A sample of the kind, falling back to a related kind when the folders have none. */
    static File pick(Library lib, Library.Kind kind) {
        for (Library.Kind k : fallbacks(kind)) {
            List<File> l = lib.byKind.get(k);
            if (!l.isEmpty()) return l.get(RANDOM.nextInt(l.size()));
        }
        return null;
    }

    static Library.Kind[] fallbacks(Library.Kind k) {
        return switch (k) {
            case RIM -> new Library.Kind[]{Library.Kind.RIM, Library.Kind.PERC, Library.Kind.SNARE};
            case CLAP -> new Library.Kind[]{Library.Kind.CLAP, Library.Kind.SNARE};
            case OPEN_HAT -> new Library.Kind[]{Library.Kind.OPEN_HAT, Library.Kind.CLOSED_HAT};
            case CRASH -> new Library.Kind[]{Library.Kind.CRASH, Library.Kind.RIDE, Library.Kind.OPEN_HAT};
            case RIDE -> new Library.Kind[]{Library.Kind.RIDE, Library.Kind.CRASH, Library.Kind.OPEN_HAT};
            case TOM -> new Library.Kind[]{Library.Kind.TOM, Library.Kind.PERC};
            case PERC -> new Library.Kind[]{Library.Kind.PERC, Library.Kind.TOM, Library.Kind.RIM};
            default -> new Library.Kind[]{k};
        };
    }

    /** Pad inserts report back here; only failures are logged. */
    static final class Quiet implements lBQ {
        @Override public void taskCompleted() {}
        @Override public void cfM(Exception failure) { MOD.log("a pad didn't load", failure); }
    }
}
