package com.cimm.devicemeters;

import bitwig.obf.OFA;  // a meter Bitwig keeps in the document (here: a device's own output meter, device.luv())
import bitwig.obf.Sxr;  // a fixed-size policy
import bitwig.obf.avo;  // a level meter (one bar per audio channel)
import bitwig.obf.dWb;  // a vertical / horizontal group of widgets
import bitwig.obf.dYc;  // the meter item's layout box (top: Bitwig's readout, middle: the + button, bottom: the meter)
import bitwig.obf.dnF;  // padding around a widget
import bitwig.obf.dve;  // a widget
import bitwig.obf.dyC;  // something a layout box takes (any widget)
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.widget.core.device.sxY; // Bitwig's meter item after a device

/**
 * Devices: Output Meters.
 *
 * Bitwig's device panel already puts a meter after every device: TL adds an item for device.luv(), the device's own
 * engine-fed output_meter, built as sxY. Bitwig's version is tiny and its readout (bound to something that isn't the
 * peak) shows nothing. This mod rebuilds the bottom of that item as in the user's mock: a peak dB readout right above
 * a bigger stereo meter, with padding around both.
 *
 * sxY.MRY(meter, index) builds the item: ENTRY notes the meter; the call that puts the meter at the bottom of the
 * item's box (dYc.Hnt(meter), the 1st) is replaced by a padded [readout, meter] column.
 */
public final class Meters {
    static final Bml.Mod MOD = Bml.mod("device-output-meters");

    static final int BAR = 14;      // width of each channel's bar (Bitwig: 9; dev.2's 25 was too big)
    static final int GAP = 4;       // gap between the bars (Bitwig: 1)
    static final long HEIGHT = 56;  // meter height (Bitwig: 41; dev.2's 127 ran off the panel)
    static final int PAD = 10;      // padding around readout + meter
    static final int READOUT_GAP = 4; // between the readout and the meter

    private static final ThreadLocal<OFA> building = new ThreadLocal<>();
    private static volatile boolean loggedBuilt, loggedPaint, loggedFail;

    private Meters() {}

    @Hook(id = "meter-item-start", target = sxY.class, method = "MRY(LOFA;I)V", at = At.ENTRY)
    public static void start(@This sxY item, @Arg(0) OFA meter) { building.set(meter); }

    /** Bitwig puts its meter at the bottom of the item: put a padded [readout, smaller meter] column there instead. */
    @Hook(id = "meter-column", target = sxY.class, method = "MRY(LOFA;I)V",
          at = At.REPLACE_CALL, callOwner = dYc.class, call = "Hnt(LdyC;)V", occurrence = 1)
    public static void column(dYc box, dyC meterWidget) {
        OFA meter = building.get();
        building.remove();
        try {
            if (meterWidget instanceof avo m) {
                m.FzB(BAR);
                m.hUR(GAP);
                m.MRY(new Sxr(HEIGHT));
                Readout readout = new Readout(meter);
                dWb col = dWb.MRY(READOUT_GAP, readout, m);
                box.Hnt(dnF.cfM(col, PAD, PAD, PAD, PAD));
                if (!loggedBuilt) { loggedBuilt = true; MOD.log("output meter built: bars " + BAR + ", gap " + GAP + ", height " + HEIGHT + ", padding " + PAD); }
                return;
            }
        } catch (Throwable t) { fail("meter column", t); }
        box.Hnt(meterWidget); // as Bitwig had it
    }

    /** Once: the sizes Bitwig actually gave the item and its parts (for matching the mock). */
    @Hook(id = "meter-sizes", target = sxY.class, method = "Hnt(Lcom/bitwig/graphics/SYo;)V", at = At.OVERRIDE_AFTER_SUPER)
    public static void painted(@This sxY item, @Arg(0) com.bitwig.graphics.SYo g) {
        if (loggedPaint) return;
        try {
            if (item.Sxo() <= 0 || item.yiX() <= 0) return;
            loggedPaint = true;
            StringBuilder s = new StringBuilder("output meter painted: item ").append(size(item));
            for (Object o : item.lYc(dve.class).toList()) {
                dve d = (dve) o;
                if (d instanceof Readout || d instanceof avo) s.append(", ").append(d instanceof Readout ? "readout " : "meter ").append(size(d));
            }
            MOD.log(s.toString());
        } catch (Throwable t) { fail("sizes", t); }
    }

    static String size(dve w) {
        com.bitwig.base.geom.OLR r = w.ihs();
        return (long) w.Sxo() + "x" + (long) w.yiX() + (r == null ? "" : " @" + (long) r.FzB() + "," + (long) r.hUR());
    }

    static void fail(String what, Throwable t) {
        if (!loggedFail) { loggedFail = true; MOD.log(what + " failed", t); }
    }
}
