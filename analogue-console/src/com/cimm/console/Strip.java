package com.cimm.console;

import bitwig.obf.hSh; // a settable (knob-like) device parameter: iCS() value, QNk() range, d_(v) set
import bitwig.obf.v3U; // a device parameter as the device lists it
import bitwig.obf.xJo; // a track
import com.bitwig.flt.document.core.master.device.xlG; // a device in the project
import com.bitwig.flt.document.core.master.g2L; // a project
import com.bitwig.ramona.core.oDc; // a project object (path, parent)

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Analogue Channel Strip: an FX Layer at the end of a track's device chain, holding one layer with Bitwig's
 * Tool, Saturator, EQ+, EQ+, Compressor+ and Saturator, in series. Built in the project from Bitwig's own device
 * files, as one undo step. A strip is recognised by its name AND its shape (an FX Layer whose layer holds exactly
 * that chain), so a renamed or edited one isn't taken over, and the project works without the mod (it's just an FX
 * Layer with native devices).
 */
final class Strip {
    private Strip() {}

    static final String NAME = "Analogue Channel Strip"; // the device's own (hidden) name: how a strip is recognised
    /** The name Bitwig shows for the strip (its user-defined name, user_device_name), instead of "FX Layer". */
    static final String SHOWN = "Analogue Console";
    static final String[] CHAIN = {"Tool", "EQ+", "Saturator", "EQ+", "Compressor+"}; // filters before the drive (user, 2026-11-30)
    /** The order strips were built in before 2026-11-30 (Saturator before the filters): still recognised, reordered by upgrade(). */
    static final String[] OLD_CHAIN = {"Tool", "Saturator", "EQ+", "EQ+", "Compressor+"};
    static final int TRIM = 0, FILTERS = 1, SAT = 2, EQ = 3, COMP = 4; // places in devices()
    static final String OUTPUT = "Tool"; // the Output gain stage after the compressor (user's design, 2026-11-30)
    static final String LAST = "Over";  // the clipper at the end (user, 2026-11-30)
    static final int OUTPUT_AT = 5, LAST_AT = 6, SIZE = 7;

    /**
     * A strip's devices, always SIZE long: the five, then the Output Tool (5) and Over (6), either null when the strip
     * predates them; or null when the device isn't a strip. Older strips may also end in the old Output Saturator
     * (still recognised; upgrade() fixes them when Analogue Mode is turned on).
     */
    static List<xlG> devices(Object device) {
        if (!(device instanceof com.bitwig.flt.document.core.master.device.AxS fx)) return null; // a native device
        String n = name(device);
        if (!NAME.equals(n) && !SHOWN.equals(n)) return null;
        try {
            for (Object part : fx.puu().E3()) { // the device's contents: its layer list among them
                if (!(part instanceof com.bitwig.flt.document.core.master.device.Dys layers)) continue;
                List<?> ls = layers.MIO(); // the layers
                if (ls.size() != 1 || !(ls.get(0) instanceof com.bitwig.flt.document.core.master.device.zTz layer)) return null;
                List<?> ds = layer.KAS().HL(); // the layer's devices
                if (ds.size() < CHAIN.length) return null;
                List<xlG> out = new ArrayList<>();
                boolean oldOrder = matches(ds, OLD_CHAIN) && !matches(ds, CHAIN);
                if (!oldOrder && !matches(ds, CHAIN)) return null;
                for (int i = 0; i < CHAIN.length; i++) out.add((xlG) ds.get(i));
                if (oldOrder) { xlG sat = out.get(1); out.set(1, out.get(2)); out.set(2, sat); } // always in the new places
                out.add(null); out.add(null);
                int i = CHAIN.length;
                if (i < ds.size() && ds.get(i) instanceof xlG d && OUTPUT.equals(kind(d))) { out.set(OUTPUT_AT, d); i++; }
                if (i < ds.size() && ds.get(i) instanceof xlG d && LAST.equals(kind(d))) { out.set(LAST_AT, d); i++; }
                if (i < ds.size() && ds.get(i) instanceof xlG d && "Saturator".equals(kind(d))) i++; // the old Output Saturator
                return i == ds.size() ? out : null;
            }
        } catch (Throwable t) { Console.logOnce("reading a strip", t); }
        return null;
    }

    private static boolean matches(List<?> ds, String[] chain) {
        for (int i = 0; i < chain.length; i++) if (!(ds.get(i) instanceof xlG d) || !chain[i].equals(kind(d))) return false;
        return true;
    }

    /** A track's strip (the FX Layer), or null. */
    static xlG find(xJo track) {
        Object chain = Tracks.chain(track);
        if (!(chain instanceof com.bitwig.flt.document.core.master.device.ISf c)) return null;
        try { for (Object d : c.HL()) if (devices(d) != null) return (xlG) d; } catch (Throwable t) { Console.logOnce("finding a strip", t); }
        return null;
    }

    /** Every strip in a track's chain (to spot duplicates). */
    static int count(xJo track) {
        Object chain = Tracks.chain(track);
        int n = 0;
        if (chain instanceof com.bitwig.flt.document.core.master.device.ISf c) for (Object d : c.HL()) if (devices(d) != null) n++;
        return n;
    }

    // ------------------------------------------------------------------------------------------------ building

    static File deviceFile(String name) {
        String root = System.getProperty("installationRoot", "/Applications/Bitwig Studio.app");
        File f = new File(root, "Contents/Resources/Library/devices/" + name + ".bwdevice");
        if (!f.isFile()) f = new File("/Applications/Bitwig Studio.app/Contents/Resources/Library/devices/" + name + ".bwdevice");
        return f;
    }

    /**
     * One of Bitwig's own devices by name ("Tool", "EQ+"...), on any system: Bitwig's registry of its devices (name and
     * id), then the definition by id, as Bitwig adds a device by id (AxS.TMF). The device file is only a fallback:
     * its place is macOS-only (a Windows user's strips were never built, 2026-11-30).
     */
    static xlG device(String name) throws Exception {
        try {
            for (Object o : com.bitwig.flt.packaging.core.Wkj.cfM()) {
                if (!(o instanceof com.bitwig.flt.packaging.core.CuM e) || !name.equals(e.MRY())) continue;
                com.bitwig.flt.document.core.master.device.SaG def = bitwig.obf.iJW.wGc().cfM(e.cfM());
                if (def != null) return com.bitwig.flt.document.core.master.device.AxS.cfM(def);
            }
            Console.logOnce("device " + name + " not in Bitwig's registry", null);
        } catch (Throwable t) { Console.logOnce("device by id: " + name, t); }
        return load(deviceFile(name));
    }

    /** A device made from one of Bitwig's device files, with Bitwig's own loader. */
    static xlG load(File file) throws Exception {
        // Bitwig's device definitions, by file (as AxS.TMF does by UUID), then a device from the definition
        com.bitwig.flt.document.core.master.device.SaG def = bitwig.obf.iJW.wGc().cfM(new com.bitwig.base.io.z2y(file));
        if (def == null) throw new java.io.IOException("no device definition for " + file);
        return com.bitwig.flt.document.core.master.device.AxS.cfM(def);
    }

    /** Adds a strip at the end of the track's chain, in its own undo step. UI thread. */
    static xlG create(xJo track) {
        g2L project = Tracks.project(track);
        if (project == null) return null;
        project.cfM("Add Analogue Channel Strip", false); // one undo step
        try { return build(track); } finally { project.cfM(false); } // close the undo step
    }

    /** Adds a strip at the end of the track's chain, inside an undo step the caller has opened. UI thread. */
    static xlG build(xJo track) {
        Object chainObj = Tracks.chain(track);
        if (!(chainObj instanceof com.bitwig.flt.document.core.master.device.ISf chain)) {
            Console.MOD.log("strip: no device chain for " + Tracks.name(track));
            return null;
        }
        long t0 = System.nanoTime();
        try {
            xlG fx = device("FX Layer");
            chain.cfM(fx, chain.HL().size()); // last in the track's chain: after instruments and effects, before the mixer
            com.bitwig.flt.document.core.master.device.Dys layers = layerList(fx);
            if (layers == null) { Console.MOD.log("strip: the FX Layer has no layer list"); return fx; }
            com.bitwig.flt.document.core.master.device.zTz layer = com.bitwig.flt.document.core.master.device.zTz.ugU(); // a new layer
            layers.cfM(layer, 0);
            com.bitwig.flt.document.core.master.device.ISf lc = layer.KAS(); // the layer's device chain
            for (int i = 0; i < CHAIN.length; i++) lc.cfM(device(CHAIN[i]), i);
            lc.cfM(device(OUTPUT), CHAIN.length);
            lc.cfM(device(LAST), CHAIN.length + 1);
            rename(fx, NAME);
            show(fx);
            Defaults.apply(fx);
            Console.MOD.log("strip: added to " + Tracks.path(track) + " in " + (System.nanoTime() - t0) / 1000000 + " ms");
            return fx;
        } catch (Throwable t) {
            Console.MOD.log("strip: building failed on " + Tracks.name(track), t);
            return null;
        }
    }

    /** Switches one strip on or off, inside an undo step the caller has opened. */
    static void switchTo(xlG strip, boolean on) {
        bitwig.obf.Qe q = enabledSwitch(strip);
        if (q != null) try { q.eLY(on); } catch (Throwable t) { Console.logOnce("switching a strip", t); }
    }

    static com.bitwig.flt.document.core.master.device.Dys layerList(Object fx) {
        try {
            for (Object part : ((com.bitwig.flt.document.core.master.device.AxS) fx).puu().E3())
                if (part instanceof com.bitwig.flt.document.core.master.device.Dys l) return l;
        } catch (Throwable t) { Console.logOnce("layer list", t); }
        return null;
    }

    /** Sets the name Bitwig shows (the device's user-defined name), inside the caller's undo step. */
    static void show(Object device) {
        try {
            com.bitwig.flt.document.core.master.device.Dgc d = (com.bitwig.flt.document.core.master.device.Dgc) device;
            Object now = null;
            try { now = d.z3I().getValue(); } catch (Throwable ignored) {}
            if (!SHOWN.equals(now)) d.ucQ(SHOWN); // user_device_name
        } catch (Throwable t) { Console.MOD.log("strip: naming failed", t); }
    }

    static void rename(Object device, String name) {
        try { ((com.bitwig.flt.document.core.master.device.Dgc) device).Grk(name); } // the device's name
        catch (Throwable t) { Console.MOD.log("strip: renaming failed", t); }
    }

    /** The Output Saturator of a strip built before it was removed (the last device, after Tool/Over), as a list. */
    static List<xlG> legacyOutput(Object fx) {
        List<xlG> out = new ArrayList<>();
        if (devices(fx) == null) return out;
        try {
            List<?> ds = ((com.bitwig.flt.document.core.master.device.zTz) layerList(fx).MIO().get(0)).KAS().HL();
            Object last = ds.get(ds.size() - 1);
            if (ds.size() > CHAIN.length && last instanceof xlG x && "Saturator".equals(kind(x))) out.add(x);
        } catch (Throwable t) { Console.logOnce("legacy output", t); }
        return out;
    }

    /** A strip from an earlier version: its old Output Saturator removed, the Output Tool and Over added. Inside the caller's undo step. */
    static void upgrade(g2L project, xlG fx) {
        try {
            List<xlG> old = legacyOutput(fx);
            if (!old.isEmpty()) delete(project, old);
            List<xlG> d = devices(fx);
            if (d == null) return;
            show(fx); // strips made before they were named "Analogue Console"
            com.bitwig.flt.document.core.master.device.ISf lc = ((com.bitwig.flt.document.core.master.device.zTz) layerList(fx).MIO().get(0)).KAS();
            if (matches(lc.HL(), OLD_CHAIN)) { // Saturator before the filters: move the filters' EQ+ in front (keeps every setting)
                lc.cfM(d.get(FILTERS), 1);
                Console.MOD.log("strip upgraded: filters moved before the saturation" + (matches(lc.HL(), CHAIN) ? "" : " FAILED"));
            }
            boolean added = false;
            if (d.get(OUTPUT_AT) == null) { lc.cfM(device(OUTPUT), CHAIN.length); added = true; }
            if (d.get(LAST_AT) == null) { lc.cfM(device(LAST), lc.HL().size()); added = true; }
            List<xlG> now = devices(fx);
            if (added && now != null && now.get(LAST_AT) != null && d.get(LAST_AT) == null) Defaults.over(now.get(LAST_AT));
            if (added || !old.isEmpty()) Console.MOD.log("strip upgraded: Output and Over in place" + (old.isEmpty() ? "" : ", old Output Saturator removed"));
        } catch (Throwable t) { Console.MOD.log("upgrading a strip failed", t); }
    }

    /** Deletes devices with Bitwig's own "delete_devices" operation, inside an undo step the caller has opened. */
    static void delete(g2L project, List<?> devices) {
        if (devices.isEmpty()) return;
        Object found = ((bitwig.obf.der) (Object) com.bitwig.flt.document.core.master.Ljp.cfM).cfM("delete_devices"); // the project operation
        if (!(found instanceof bitwig.obf.deV op)) { Console.MOD.log("strip: delete_devices not found"); return; }
        List<Object> one = new ArrayList<>(devices);
        op.cfM(project, new ArrayList<>(List.of(one)));
    }

    // ------------------------------------------------------------------------------------------------ on / off

    /** The device's on/off switch (Bitwig's device "enabled"). */
    static bitwig.obf.Qe enabledSwitch(Object device) {
        try { return (bitwig.obf.Qe) (Object) ((bitwig.obf.jsd) device).wZs(); } catch (Throwable t) { Console.logOnce("on/off switch", t); return null; }
    }

    /** Whether the strip is on (the device's on/off switch). */
    static boolean on(Object device) {
        bitwig.obf.Qe q = enabledSwitch(device);
        if (q == null) return false;
        return q.hUR();
    }

    /** Turns strips on or off, all in one undo step. */
    static void setOn(g2L project, List<xlG> strips, boolean on) {
        if (strips.isEmpty()) return;
        project.cfM(on ? "Analogue Mode On" : "Analogue Mode Off", false);
        try { for (xlG s : strips) { bitwig.obf.Qe q = enabledSwitch(s); if (q != null) q.eLY(on); } }
        catch (Throwable t) { Console.MOD.log("strip: switching failed", t); }
        finally { project.cfM(false); }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    static String name(Object device) {
        try { String n = ((bitwig.obf.jsd) device).aF_(); return n == null ? "" : n; } catch (Throwable t) { return ""; }
    }

    /** The kind of device ("Tool", "EQ+"...): its name as Bitwig shows it, before any renaming the user did. */
    static String kind(xlG d) { return name(d); }

    /** A device parameter by ID (case-insensitive), or null. */
    static v3U param(Object device, String id) {
        try {
            bitwig.obf.jsd d = (bitwig.obf.jsd) device;
            for (String s : d.qm()) if (s.equalsIgnoreCase(id)) return d.MRY(s);
        } catch (Throwable t) { Console.logOnce("param " + id, t); }
        return null;
    }

    /** The first parameter whose ID or name contains every word (lower case), or null. */
    static v3U paramLike(Object device, String... words) {
        try {
            bitwig.obf.jsd d = (bitwig.obf.jsd) device;
            outer:
            for (String s : d.qm()) {
                v3U p = d.MRY(s);
                String k = (s + " " + label(p)).toLowerCase(Locale.ROOT);
                for (String w : words) if (!k.contains(w)) continue outer;
                return p;
            }
        } catch (Throwable t) { Console.logOnce("param like", t); }
        return null;
    }

    static String label(Object p) {
        try { String s = ((bitwig.obf.z2X) p).qFI(); return s == null ? "" : s; } catch (Throwable t) { return ""; } // the parameter's name
    }

    /** Every parameter of a device with its range, for the log. */
    static String describe(Object device) {
        StringBuilder b = new StringBuilder("PARAMS of " + name(device) + ":");
        try {
            bitwig.obf.jsd d = (bitwig.obf.jsd) device;
            for (String id : d.qm()) {
                v3U p = d.MRY(id);
                b.append("\n  ").append(id).append(" | ").append(label(p)).append(" | ").append(p == null ? "null" : p.getClass().getSimpleName());
                if (p instanceof hSh h) b.append(" | v=").append(h.iCS()).append(" [").append(h.QNk().wGc()).append(", ").append(h.QNk().qoU()).append("]");
                if (p instanceof bitwig.obf.Lig l) {
                    b.append(" | options:");
                    try { for (Object o : l.DNo().TMF()) { bitwig.obf.aQ q = (bitwig.obf.aQ) o; b.append(' ').append(q.cfM()).append('=').append(q.IwV()); } } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable t) { b.append("\n  ! ").append(t); }
        return b.toString();
    }

    static boolean alive(Object o) {
        try { return o instanceof oDc d && d.J_() != null; } catch (Throwable t) { return false; }
    }
}
