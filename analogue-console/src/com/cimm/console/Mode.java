package com.cimm.console;

import bitwig.obf.aYO; // the mixer panel
import bitwig.obf.dXs; // a mixer section's shared size and visibility (across the mixer's columns)
import bitwig.obf.xJo; // a track
import com.bitwig.flt.document.core.master.device.xlG; // a device
import com.bitwig.flt.document.core.master.g2L; // a project

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Analogue Mode, per project. It isn't stored anywhere of its own: it is on when the project's strips are on. So it
 * is saved with the project, follows Undo, and a project opened without the mod simply plays through its strips.
 *  - On: every track gets a strip (never a second one) and all strips are switched on; the Console section shows.
 *  - Off: every strip is switched off (bypassed, settings kept) and the Console section hides.
 */
final class Mode {
    private Mode() {}

    /** Each mixer's project (noted as its strips are built) and its section group and button value. */
    private static final Map<aYO, g2L> projects = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<aYO, dXs> groups = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<aYO, Ui.Bool> values = Collections.synchronizedMap(new WeakHashMap<>());
    /** Projects whose mode is known this session, and the mode. */
    private static final Map<g2L, Boolean> modes = Collections.synchronizedMap(new WeakHashMap<>());
    /** Tracks already given a strip automatically this session (an undone strip isn't added straight back). */
    private static final Set<xJo> autoAdded = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static volatile g2L lastProject;

    static void noteProject(aYO mixer, g2L p) {
        if (mixer == null || p == null) return;
        g2L was = projects.put(mixer, p);
        lastProject = p;
        if (was != p) refresh(mixer);
    }

    static g2L project(aYO mixer) { g2L p = projects.get(mixer); return p != null ? p : lastProject; }

    /** Whether the project is in Analogue Mode: off until the mixer button is pressed (user: never on by default). */
    static boolean on(g2L p) {
        if (p == null) return false;
        Boolean m = modes.get(p);
        return m != null && m;
    }

    static boolean on(aYO mixer) { return on(project(mixer)); }

    /** The toolbar button's value for a mixer. */
    static Ui.Bool value(aYO mixer) {
        return values.computeIfAbsent(mixer, m -> new Ui.Bool(() -> on(m), () -> toggle(m)));
    }

    /** The Console section's shared size and visibility in a mixer: shown while the mixer's project is in Analogue Mode. */
    static dXs group(aYO mixer) {
        return groups.computeIfAbsent(mixer, m -> {
            dXs g = dXs.cfM(com.bitwig.base.geom.Jkg.FzB, bitwig.obf.kn.cfM(), false); // as the mixer makes its section groups
            try { aYO.cfM(g.tp2(), visible(m)); } // its visibility follows our value
            catch (Throwable t) { Console.MOD.log("console section: visibility binding failed", t); }
            return g;
        });
    }

    private static final Map<aYO, Ui.Bool> visibles = Collections.synchronizedMap(new WeakHashMap<>());
    static Ui.Bool visible(aYO mixer) { return visibles.computeIfAbsent(mixer, m -> new Ui.Bool(() -> on(m), null)); }

    static void refresh(aYO mixer) {
        Ui.Bool v = values.get(mixer); if (v != null) v.fire();
        Ui.Bool s = visibles.get(mixer); if (s != null) s.fire();
    }

    static void refreshAll() { synchronized (projects) { for (aYO m : new ArrayList<>(projects.keySet())) refresh(m); } }

    /** The toolbar button: turns the mixer's project's Analogue Mode on or off. UI thread. */
    static void toggle(aYO mixer) {
        g2L p = project(mixer);
        if (p == null) { Console.MOD.log("Analogue Mode: no project known for this mixer yet"); return; }
        boolean to = !on(p);
        List<xJo> tracks = Tracks.all(p);
        List<xlG> strips = new ArrayList<>();
        int added = 0;
        if (to) {
            p.cfM("Analogue Mode On", false); // one undo step: new strips and switching on
            try {
                removeIneligible(p, tracks);
                for (xJo t : tracks) { xlG s = Strip.find(t); if (s != null && Tracks.eligible(t)) { Defaults.repairDrive(s); Strip.upgrade(p, s); } }
                for (xJo t : tracks) {
                    if (!Tracks.eligible(t) || Tracks.chain(t) == null) continue;
                    xlG s = Strip.find(t);
                    if (s == null) { s = Strip.build(t); if (s != null) { added++; autoAdded.add(t); } }
                    if (s != null) strips.add(s);
                }
                for (xlG s : strips) Strip.switchTo(s, true);
                for (xJo t : tracks) if (Tracks.eligible(t)) narrow(t); // channels stay at the default width (user)
            } catch (Throwable t) { Console.MOD.log("Analogue Mode On failed", t); }
            finally { p.cfM(false); }
        } else {
            for (xJo t : tracks) { if (!Tracks.eligible(t)) continue; xlG s = Strip.find(t); if (s != null) strips.add(s); }
            p.cfM("Analogue Mode Off", false);
            try {
                removeIneligible(p, tracks);
                for (xlG s : strips) Strip.switchTo(s, false);
                for (xJo t : tracks) if (Tracks.eligible(t)) narrow(t);
            }
            catch (Throwable t) { Console.MOD.log("Analogue Mode Off failed", t); }
            finally { p.cfM(false); }
        }
        modes.put(p, to);
        Console.MOD.log("Analogue Mode " + (to ? "on" : "off") + ": " + tracks.size() + " track(s), " + strips.size() + " strip(s), " + added + " added");
        refreshAll();
        Cells.rebindAll();
    }

    /** Channel widths before Analogue Mode widened them (this session), to put them back. */
    static final int WIDE = 145; // what 0.1.0-dev.18 widened channels to
    private static final Map<xJo, Integer> widths = Collections.synchronizedMap(new WeakHashMap<>());

    /** Widens a channel to the strip's width (the track's view settings: mixer_width). Inside the caller's undo step. */
    static void widen(xJo t) {
        try {
            bitwig.obf.RBc v = t.oQj();
            int w = v.LEd();
            if (w >= Layout.CHANNEL_W) return;
            widths.putIfAbsent(t, w);
            v.Hnt(Layout.CHANNEL_W);
        } catch (Throwable e) { Console.logOnce("widening a channel", e); }
    }

    /** Puts a widened channel back (to its width before, or Bitwig's default 85). Inside the caller's undo step. */
    static void narrow(xJo t) {
        try {
            bitwig.obf.RBc v = t.oQj();
            int now = v.LEd();
            if (now != Layout.CHANNEL_W && now != WIDE) return; // only widths earlier builds set: anything else is the user's
            Integer was = widths.remove(t);
            v.Hnt(was != null ? was : 85); // Bitwig's default
        } catch (Throwable e) { Console.logOnce("narrowing a channel", e); }
    }

    /** Strips on the master and FX tracks (which don't get one) are deleted, inside the caller's undo step. */
    static void removeIneligible(g2L p, List<xJo> tracks) {
        List<xlG> gone = new ArrayList<>();
        for (xJo t : tracks) if (!Tracks.eligible(t) && Tracks.real(t)) { Object c = Tracks.chain(t);
            if (c instanceof com.bitwig.flt.document.core.master.device.ISf chain) for (Object d : chain.HL()) if (Strip.devices(d) != null) gone.add((xlG) d); }
        int strips = gone.size();
        if (gone.isEmpty()) return;
        try { Strip.delete(p, gone); Console.MOD.log("removed " + strips + " strip(s) from master / FX tracks, " + (gone.size() - strips) + " old Output Saturator(s)"); }
        catch (Throwable t) { Console.MOD.log("removing strips from master / FX tracks failed", t); }
    }

    static boolean silent(xlG strip) {
        try {
            java.util.List<xlG> d = Strip.devices(strip);
            Object p = d == null ? null : Strip.param(d.get(Strip.SAT), "contents/drive");
            return p instanceof bitwig.obf.hSh h && h.iCS() <= 1e-9;
        } catch (Throwable t) { return false; }
    }

    private static final Set<g2L> cleaned = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    /** Once per project per session: strips left on master / FX tracks (from earlier versions) are removed. */
    static void cleanOnce(g2L p) {
        if (p == null || !cleaned.add(p)) return;
        com.bitwig.flt.app.CHR.Grk().asyncExec(() -> {
            try {
                List<xJo> tracks = Tracks.all(p);
                boolean any = false;
                for (xJo t : tracks) {
                    xlG s = Strip.find(t);
                    if (s != null && ((!Tracks.eligible(t) && Tracks.real(t)) || !Strip.legacyOutput(s).isEmpty() || silent(s))) any = true;
                }
                if (!any) return;
                p.cfM("Remove Analogue Channel Strips", false);
                try {
                    removeIneligible(p, tracks);
                    int fixed = 0;
                    for (xJo t : tracks) { xlG s = Strip.find(t); if (s != null && Tracks.eligible(t) && Defaults.repairDrive(s)) fixed++; }
                    if (fixed > 0) Console.MOD.log("Preamp Drive put back to 0 dB on " + fixed + " strip(s) (was 0 = silent)");
                } finally { p.cfM(false); }
                Cells.rebindAll();
            } catch (Throwable t) { Console.MOD.log("cleaning master / FX strips failed", t); }
        });
    }

    /** A track shown in the mixer: in Analogue Mode it gets its strip (once per session, never a second one). */
    private static final Set<xJo> widthChecked = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    /** Channels widened by 0.1.0-dev.18 / dev.20-22 go back to the default width, once, as their own undo step. */
    static void restoreWidth(xJo track) {
        if (!widthChecked.add(track)) return;
        com.bitwig.flt.app.CHR.Grk().asyncExec(() -> {
            try {
                int w = track.oQj().LEd(); // the channel's mixer width
                if (w != Layout.CHANNEL_W && w != WIDE) return;
                g2L p = Tracks.project(track);
                if (p == null) return;
                p.cfM("Analogue Console: default channel width", false);
                try { narrow(track); } finally { p.cfM(false); }
                Console.logOnce("channel widths put back to the default", null);
            } catch (Throwable t) { Console.logOnce("restoring a channel width", t); }
        });
    }

    static void trackShown(aYO mixer, xJo track) {
        restoreWidth(track);
        g2L p = Tracks.project(track);
        noteProject(mixer, p);
        if (p == null || !Tracks.eligible(track) || !on(p) || autoAdded.contains(track)) return;
        autoAdded.add(track);
        com.bitwig.flt.app.CHR.Grk().asyncExec(() -> { // after the mixer has finished building
            try {
                if (Strip.find(track) != null || Tracks.chain(track) == null || !on(p)) return;
                xlG s = Strip.create(track);
                if (s != null) Cells.rebind(track);
            } catch (Throwable t) { Console.MOD.log("adding a strip to a new track failed", t); }
        });
    }
}
