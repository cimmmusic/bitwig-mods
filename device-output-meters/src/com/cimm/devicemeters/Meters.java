package com.cimm.devicemeters;

import bitwig.obf.OFA;  // a meter Bitwig keeps in the document (here: a device's own output meter, device.luv())
import bitwig.obf.Sxr;  // a fixed-size policy (height when given to MRY)
import bitwig.obf.avo;  // a level meter (one bar per audio channel)
import bitwig.obf.dYc;  // the meter item's layout box (top: Bitwig's readout, middle: the + button, bottom: the meter)
import bitwig.obf.dnF;  // padding around a widget
import bitwig.obf.dve;  // a widget
import bitwig.obf.dyC;  // something a layout box takes (any widget)
import bitwig.obf.iok;  // a colour
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.app.CHR; // Bitwig's application: asyncExec runs on the UI thread
import com.bitwig.flt.widget.core.device.sxY; // Bitwig's meter item after a device
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Devices: Output Meters.
 *
 * Bitwig's device panel already puts a meter after every device: TL adds an item for device.luv(), the device's own
 * engine-fed output_meter, built as sxY. Bitwig's version is tiny and its readout (bound to something that isn't the
 * peak) shows nothing. This mod makes the meter the size of the user's mock, pads it, and paints the peak in dB
 * right above it.
 *
 * - sxY.MRY(meter, index) builds the item: ENTRY notes the item; the call that puts the meter at the bottom of the
 *   item's box (dYc.Hnt(meter), the 1st) gets the resized meter wrapped in padding, with a fixed height.
 * - The item paints the dB text above the meter after its children; a ~15 Hz ticker repaints an item when its text
 *   changes.
 */
public final class Meters {
    static final Bml.Mod MOD = Bml.mod("device-output-meters");

    static final int BAR = 16;       // width of each channel's bar (Bitwig: 9; dev.2's 25 was too big)
    static final int GAP = 4;        // gap between the bars (Bitwig: 1)
    static final long HEIGHT = 56;   // meter height (Bitwig: 41; dev.2's 127 ran off the panel)
    static final int PAD = 12;       // padding around the item (Bitwig: 0, 0, 6, 6)

    private static final iok TEXT = iok.cfM(170, 170, 170);
    private static final iok HOT = iok.cfM(235, 80, 60);

    /** Per meter item: its meter widget and readout state. UI thread only. */
    static final class Item {
        avo meter;
        double heldDb = Double.NEGATIVE_INFINITY; long heldAt; String text = "";
    }
    private static final Map<sxY, Item> items = new WeakHashMap<>();
    private static final ThreadLocal<sxY> building = new ThreadLocal<>();
    private static volatile boolean loggedBuilt, loggedPaint, loggedFail;

    private Meters() {}

    @Hook(id = "meter-item-start", target = sxY.class, method = "MRY(LOFA;I)V", at = At.ENTRY)
    public static void start(@This sxY item, @Arg(0) OFA meter) { building.set(item); }

    /** Bitwig puts its meter at the bottom of the item: resized, still straight in that slot (wrapping it hides it). */
    @Hook(id = "meter-bottom", target = sxY.class, method = "MRY(LOFA;I)V",
          at = At.REPLACE_CALL, callOwner = dYc.class, call = "Hnt(LdyC;)V", occurrence = 1)
    public static void bottom(dYc box, dyC meterWidget) {
        sxY item = building.get();
        building.remove();
        try {
            if (meterWidget instanceof avo m && item != null) {
                m.FzB(BAR);
                m.hUR(GAP);
                m.MRY(new Sxr(HEIGHT));
                Item it = new Item(); it.meter = m;
                synchronized (items) { items.put(item, it); }
                Ticker.start();
                if (!loggedBuilt) { loggedBuilt = true; MOD.log("output meter built: bars " + BAR + ", gap " + GAP + ", height " + HEIGHT + ", padding " + PAD); }
            }
        } catch (Throwable t) { fail("meter", t); }
        box.Hnt(meterWidget);
    }

    /** The item's own padding (Bitwig: 0, 0, 6, 6): more of it, on every side. */
    @Hook(id = "meter-padding", target = sxY.class, method = "MRY(LOFA;I)V",
          at = At.REPLACE_CALL, callOwner = dnF.class, call = "cfM(Ldve;IIII)LdnF;", occurrence = 2)
    public static dnF padding(dve content, int a, int b, int c, int d) {
        return dnF.cfM(content, Math.max(a, PAD), Math.max(b, PAD), Math.max(c, PAD), Math.max(d, PAD));
    }

    /** After the item and its children paint: the dB text centred above the meter. */
    @Hook(id = "meter-text", target = sxY.class, method = "Hnt(Lcom/bitwig/graphics/SYo;)V", at = At.OVERRIDE_AFTER_SUPER)
    public static void painted(@This sxY item, @Arg(0) com.bitwig.graphics.SYo g) {
        Item it;
        synchronized (items) { it = items.get(item); }
        if (it == null) return;
        try {
            com.bitwig.base.geom.OLR ir = item.ihs(), mr = it.meter.ihs();
            if (!loggedPaint && item.Sxo() > 0) {
                loggedPaint = true;
                MOD.log("output meter painted: item " + size(item) + ", meter " + size(it.meter));
            }
            if (ir == null || mr == null || it.text.isEmpty() || it.meter.Sxo() <= 0) return;
            com.bitwig.graphics.Hpk f = font(item);
            if (f != null) g.cfM(f);
            double w = g.cfM(it.text).Hnt();
            double x = mr.FzB() - ir.FzB() + (it.meter.Sxo() - w) / 2;
            double y = mr.hUR() - ir.hUR() - 6; // baseline just above the meter
            g.cfM(x, y, it.text, it.heldDb > -0.05 ? HOT : TEXT);
        } catch (Throwable t) { fail("text", t); }
    }

    /** After a settings change: every readout starts again from the current level. */
    static void resetHolds() {
        CHR.Grk().asyncExec(() -> {
            synchronized (items) { for (Item it : items.values()) { it.heldDb = Double.NEGATIVE_INFINITY; it.heldAt = 0; } }
        });
    }

    /** UI thread: each item's held level, repainting the item when its text changes. */
    static void tick() {
        Map.Entry<?, ?>[] all;
        synchronized (items) { all = items.entrySet().toArray(new Map.Entry<?, ?>[0]); }
        long now = System.currentTimeMillis();
        for (Map.Entry<?, ?> e : all) {
            sxY item = (sxY) e.getKey(); Item it = (Item) e.getValue();
            if (item == null || it.meter.Sxo() <= 0) continue;
            double db = levelDb(item.SQN(), MeterSettings.rms());
            if (db >= it.heldDb || now - it.heldAt >= MeterSettings.holdMs()) { it.heldDb = db; it.heldAt = now; }
            String t = Double.isInfinite(it.heldDb) || it.heldDb < -99 ? "-inf" : String.format(Locale.ROOT, "%.1f", it.heldDb);
            if (!t.equals(it.text)) { it.text = t; item.jbi(); }
        }
    }

    /**
     * The loudest channel's level now, dB. Each of the meter's channels (xSo) holds a peak and an RMS value; the peak
     * is always the larger, the RMS the smaller.
     */
    static double levelDb(OFA meter, boolean rms) {
        double a = 0;
        try {
            Object m = meter == null ? null : meter.cfM();
            if (m instanceof bitwig.obf.USG u && u.FzB() != null)
                for (Object o : u.FzB())
                    if (o instanceof bitwig.obf.xSo c) a = Math.max(a, rms ? Math.min(c.IwV(), c.cfM()) : Math.max(c.IwV(), c.cfM()));
        } catch (Throwable ignored) {}
        return a <= 1e-6 ? Double.NEGATIVE_INFINITY : 20 * Math.log10(a);
    }

    private static com.bitwig.graphics.Hpk font(dve w) {
        try { return w.kH_().cfM(w.jk_().Ai().cfM("Default"), w); } catch (Throwable t) { return null; }
    }

    static String size(dve w) {
        if (w == null) return "none";
        com.bitwig.base.geom.OLR r = w.ihs();
        return (long) w.Sxo() + "x" + (long) w.yiX() + (r == null ? "" : " @" + (long) r.FzB() + "," + (long) r.hUR());
    }

    static void fail(String what, Throwable t) {
        if (!loggedFail) { loggedFail = true; MOD.log(what + " failed", t); }
    }

    /** ~15 times a second, on Bitwig's UI thread, while any meter item exists. */
    static final class Ticker {
        private static ScheduledExecutorService timer;
        private static volatile boolean queued;

        static synchronized void start() {
            if (timer != null) return;
            timer = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "cimm-device-meter-readouts"); t.setDaemon(true); return t; });
            timer.scheduleAtFixedRate(Ticker::run, 66, 66, TimeUnit.MILLISECONDS);
        }

        private static void run() {
            if (queued) return;
            queued = true;
            try {
                CHR.Grk().asyncExec(() -> { queued = false; try { tick(); } catch (Throwable t) { fail("tick", t); } });
            } catch (Throwable t) { queued = false; }
        }
    }
}
