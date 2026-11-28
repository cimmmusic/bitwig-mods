package com.cimm.nudge;

import bitwig.obf.Dew; // one option of a choice parameter
import bitwig.obf.Qe; // an on/off parameter
import bitwig.obf.gDs; // a numeric parameter's range
import bitwig.obf.hSh; // a numeric parameter
import bitwig.obf.zKO; // a choice parameter
import com.bitwig.ramona.core.FDA; // groups undoable changes made close together into one undo step
import java.util.ArrayList;
import java.util.List;

/**
 * One step of a parameter, up (+1) or down (-1).
 *
 * - Numeric parameters move by 1% of their range (0.1% with Shift), measured along the parameter's own curve
 *   (its normalised 0..1 value), so a frequency knob moves as evenly as the knob itself turns. The value is clamped
 *   to the range.
 * - Choice parameters move to the next or previous option (hidden options skipped), stopping at the ends.
 * - On/off parameters: Up turns on, Down turns off.
 *
 * Every change is an undoable Bitwig change (the setters Device Mini Panels uses, verified live). Presses within
 * 1.5 s of each other on the same parameter join one undo step, so holding a key down is one undo.
 */
final class Steps {
    static final double STEP = 0.01, FINE = 0.001; // 1% of the range; with Shift 0.1%
    private static int unsupported;

    private Steps() {}

    static boolean nudge(Object m, int dir, boolean fine) {
        if (m instanceof hSh h) return number(h, dir, fine);
        if (m instanceof zKO z) return choice(z, dir);
        if (m instanceof Qe q) { q.eLY(dir > 0); return true; }
        if (unsupported++ < 5) Nudge.MOD.log("can't nudge " + m.getClass().getName());
        return false;
    }

    private static boolean number(hSh h, int dir, boolean fine) {
        gDs range = h.QNk(); // the range, in plain units
        double min = range.wGc(), max = range.qoU(), v = h.iCS(); // min, max, current plain value
        if (!(max > min)) return false;
        double step = (fine ? FINE : STEP) * dir;
        double norm = range.cfM(v); // plain -> 0..1 along the parameter's curve
        double back = range.MRY(norm); // and back
        double next;
        if (Double.isFinite(norm) && Math.abs(back - v) <= 1e-6 * (max - min) + 1e-9) {
            next = range.MRY(Math.max(0, Math.min(1, norm + step)));
        } else { // the curve can't be read: linear in plain units
            next = v + step * (max - min);
        }
        next = Math.max(min, Math.min(max, next));
        if (next == v) return true; // at the end: still ours, so Bitwig doesn't move the selection instead
        h.cfM(next, "Change " + Nudge.name(h), new FDA(h, 1500)); // changes to this parameter within 1.5 s: one undo step
        return true;
    }

    private static boolean choice(zKO z, int dir) {
        List<Dew> options = new ArrayList<>();
        for (Object o : z.ODA().TMF()) { // the options
            Dew d = (Dew) o;
            if (!d.wGc()) options.add(d); // not hidden
        }
        if (options.isEmpty()) return false;
        int at = options.indexOf(z.vpw()); // the selected option
        int next = Math.max(0, Math.min(options.size() - 1, (at < 0 ? 0 : at + dir)));
        if (next != at) z.cfM(options.get(next)); // select, as Bitwig's own menus do
        return true;
    }
}
