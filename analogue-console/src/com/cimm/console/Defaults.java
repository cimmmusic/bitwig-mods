package com.cimm.console;

import bitwig.obf.hSh; // a settable (knob-like) device parameter
import com.bitwig.flt.document.core.master.device.xlG; // a device

import java.util.List;
import java.util.Locale;

/**
 * A new strip's settings, set inside the undo step that builds it (so plain sets, d_). Values are checked against
 * each parameter's range: where a unit isn't certain (seconds or ms, linear or dB, Hz or pitch) the range decides.
 * Every device's parameters are logged once, to tune the sound against.
 */
final class Defaults {
    private Defaults() {}

    static void apply(xlG fx) {
        List<xlG> d = Strip.devices(fx);
        if (d == null) { Console.MOD.log("defaults: not a whole strip"); return; }
        // 1 Input: Tool, unity gain
        set(d.get(Strip.TRIM), "contents/amplitude", 0);
        // 2 Preamp: soft rounding of the loud part only, level kept by the device's own Normalize
        preamp(d.get(Strip.SAT));
        // 3 Filters: band 1 a low-cut at 20 Hz, band 2 a high-cut at 20 kHz (both effectively off), the rest off
        bandsOff(d.get(Strip.FILTERS), 3);
        band(d.get(Strip.FILTERS), 1, "cut low|low-cut|low cut|high-pass|high pass|lc", 20, 0, 0.71);
        band(d.get(Strip.FILTERS), 2, "cut high|high-cut|high cut|low-pass|low pass|hc", 20000, 0, 0.71);
        // 4 EQ: low shelf 80 Hz, bells 400 Hz and 3 kHz, high shelf 12 kHz, all flat; the rest off
        bandsOff(d.get(Strip.EQ), 5);
        band(d.get(Strip.EQ), 1, "low shelf|low-shelf|lo shelf", 80, 0, 0.71);
        band(d.get(Strip.EQ), 2, "bell|peak", 400, 0, 0.71);
        band(d.get(Strip.EQ), 3, "bell|peak", 3000, 0, 0.71);
        band(d.get(Strip.EQ), 4, "high shelf|high-shelf|hi shelf", 12000, 0, 0.71);
        // 5 Compressor+: 2:1, 30 ms, 100 ms, threshold at the top (no compression at normal levels)
        compressor(d.get(Strip.COMP));
        if (d.get(Strip.LAST_AT) != null) over(d.get(Strip.LAST_AT));
    }

    /** Over: PCM clipping on (user). */
    static void over(xlG over) {
        sw(over, "contents/pcm_clipping", true);
        set(over, "contents/clip", 0); // Clip: 0 dB (user)
    }

    static void preamp(xlG sat) {
        drive(sat);
        set(sat, "contents/low_ratio", 0);        // quiet part untouched
        set(sat, "contents/high_threshold", -12); // dB
        set(sat, "contents/high_ratio", -0.3);    // gentle
        set(sat, "contents/high_knee", -18);      // soft
        set(sat, "contents/ratio_skew", 0);       // Colour: centred
        sw(sat, "contents/normalize", true);      // the device keeps the level as Drive goes up
    }

    static void output(xlG sat) {
        drive(sat);
        set(sat, "contents/low_ratio", 0);
        set(sat, "contents/high_threshold", -3);
        set(sat, "contents/high_ratio", -0.15);
        set(sat, "contents/high_knee", -12);
        set(sat, "contents/ratio_skew", 0.05);    // a touch of asymmetry: low even harmonics
        sw(sat, "contents/normalize", false);
    }

    static final double UNITY_DRIVE = 1.0;

    /** A strip built by 0.1.0-dev.6 to dev.10 got Drive 0 (silence): put back to 0 dB. Inside the caller's undo step. */
    static boolean repairDrive(xlG strip) {
        List<xlG> d = Strip.devices(strip);
        if (d == null) return false;
        Object p = Strip.param(d.get(Strip.SAT), "contents/drive");
        if (p instanceof hSh h && h.iCS() <= 1e-9) { h.d_(UNITY_DRIVE); return true; }
        return false;
    }

    /** Drive at unity: 1.0 on a linear range, 0 dB on a dB range. */
    static void drive(xlG sat) {
        Object p = Strip.param(sat, "contents/drive");
        if (p instanceof hSh h) h.d_(UNITY_DRIVE); // 0 dB. Drive is a gain shown as value³ in dB: 1.44 reads +9.5 dB, 0 is silence
    }

    static void compressor(xlG c) {
        Object thr = Strip.param(c, "contents/threshold");
        if (thr instanceof hSh h) h.d_(h.QNk().qoU()); // the top of the range
        Object ratio = Strip.param(c, "contents/ratio");
        if (ratio instanceof hSh h) h.d_(h.QNk().qoU() <= 1.0001 ? 0.5 : 2.0); // 2:1 (stored as 1 - 1/ratio when 0…1)
        // Attack / Release: Compressor+ stores them on its own curve (0.29 = 24.4 ms, 0.5 = 125 ms), not in seconds;
        // its defaults (24 ms, 125 ms) are kept until the curve is known
    }

    static void time(Object p, double seconds) {
        if (!(p instanceof hSh h)) return;
        double max = h.QNk().qoU();
        h.d_(clamp(max > 20 ? seconds * 1000 : seconds, h)); // ms or seconds, by the range
    }

    // ------------------------------------------------------------------------------------------------ EQ+

    static void bandsOff(xlG eq, int from) {
        for (int n = from; n <= 8; n++) {
            Object type = Strip.param(eq, "contents/type" + n);
            int off = option(type, "off");
            if (off >= 0) choose(type, off);
            else sw(eq, "contents/enable" + n, false);
        }
    }

    /** One EQ+ band: its type (first option matching any of the |-separated texts), frequency, gain and Q. */
    static void band(xlG eq, int n, String types, double hz, double gainDb, double q) {
        Object type = Strip.param(eq, "contents/type" + n);
        int v = -1;
        for (String t : types.split("\\|")) { v = option(type, t.split(" ")); if (v >= 0) break; }
        if (v >= 0) choose(type, v); else Console.MOD.log("defaults: EQ+ band " + n + " has no '" + types + "' type");
        sw(eq, "contents/enable" + n, true);
        Object f = Strip.param(eq, "contents/freq" + n);
        if (f instanceof hSh h) h.d_(clamp(h.QNk().qoU() > 200 ? hz : 69 + 12 * Math.log(hz / 440) / Math.log(2), h)); // Hz, or a pitch (69 = 440 Hz)
        set(eq, "contents/gain" + n, gainDb);
        Object qp = Strip.param(eq, "contents/q" + n);
        if (qp instanceof hSh h) h.d_(clamp(h.QNk().wGc() < 0 ? Math.log10(q) : q, h)); // log10(Q) when the range goes below 0
    }

    // ------------------------------------------------------------------------------------------------ setters

    static void set(xlG device, String id, double v) {
        Object p = Strip.param(device, id);
        if (p instanceof hSh h) { try { h.d_(clamp(v, h)); } catch (Throwable t) { Console.logOnce("set " + id, t); } }
        else Console.logOnce("defaults: no parameter " + id + " on " + Strip.name(device), null);
    }

    static void sw(xlG device, String id, boolean on) {
        Object p = Strip.param(device, id);
        if (p instanceof bitwig.obf.Qe q) { try { q.eLY(on); } catch (Throwable t) { Console.logOnce("switch " + id, t); } }
    }

    static double clamp(double v, hSh h) {
        try { return Math.max(h.QNk().wGc(), Math.min(h.QNk().qoU(), v)); } catch (Throwable t) { return v; }
    }

    /** The stored value of the first option of a choice whose label holds every word, or -1. */
    static int option(Object choice, String... words) {
        if (!(choice instanceof bitwig.obf.Lig l)) return -1;
        try {
            for (Object o : l.DNo().TMF()) {
                bitwig.obf.aQ q = (bitwig.obf.aQ) o; // an option: IwV() label, cfM() stored value
                String label = q.IwV().toLowerCase(Locale.ROOT);
                boolean all = true;
                for (String w : words) if (!label.contains(w)) all = false;
                if (all) return q.cfM();
            }
        } catch (Throwable t) { Console.logOnce("options", t); }
        return -1;
    }

    static void choose(Object choice, int value) {
        if (!(choice instanceof bitwig.obf.zKO z)) return;
        try { for (Object o : z.ODA().TMF()) if (((bitwig.obf.Dew) o).cfM() == value) { z.cfM((bitwig.obf.Dew) o); return; } } // select, as EQ+'s menu does
        catch (Throwable t) { Console.logOnce("choose", t); }
    }
}
