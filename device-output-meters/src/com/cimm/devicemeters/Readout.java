package com.cimm.devicemeters;

import bitwig.obf.OFA;
import bitwig.obf.dve;
import bitwig.obf.iok;
import com.bitwig.base.geom.SYo;
import com.bitwig.flt.app.CHR; // Bitwig's application: asyncExec runs on the UI thread
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The peak level of one device's output, in dB, centred above its meter ("-10.1", "-inf").
 * Read from the device's own meter (OFA → ljb → one xSo per audio channel; the larger of its two values is the peak),
 * held for a second so it can be read, then following the level again.
 */
final class Readout extends dve {
    private static final iok TEXT = iok.cfM(170, 170, 170);
    private static final iok HOT = iok.cfM(235, 80, 60);
    private static final long HOLD_MS = 1000;

    private final OFA meter;
    private double heldDb = Double.NEGATIVE_INFINITY;
    private long heldAt;
    private String shown = "";

    Readout(OFA meter) { this.meter = meter; }

    private long h() { return (long) Math.ceil(fontSize() + 6); }
    @Override public SYo mK_() { return new SYo(10, h()); }
    @Override public SYo iG_() { return new SYo(30, h()); }
    @Override public SYo ni_() { return new SYo(100000, h()); }
    @Override public dve MJ() { return this; }

    @Override public void iA_() { super.iA_(); Ticker.add(this); }
    @Override public void iz_() { Ticker.remove(this); super.iz_(); }

    /** The loudest channel's peak now, dB. */
    private double peakDb() {
        double a = 0;
        try {
            Object m = meter == null ? null : meter.cfM();
            if (m instanceof bitwig.obf.USG u && u.FzB() != null)
                for (Object o : u.FzB())
                    if (o instanceof bitwig.obf.xSo c) a = Math.max(a, Math.max(c.IwV(), c.cfM()));
        } catch (Throwable ignored) {}
        return a <= 1e-6 ? Double.NEGATIVE_INFINITY : 20 * Math.log10(a);
    }

    /** UI thread, ~15×/s: hold the peak, repaint only when the text changes. */
    void tick() {
        long now = System.currentTimeMillis();
        double db = peakDb();
        if (db >= heldDb || now - heldAt > HOLD_MS) { heldDb = db; heldAt = now; }
        String t = Double.isInfinite(heldDb) || heldDb < -99 ? "-inf" : String.format(Locale.ROOT, "%.1f", heldDb);
        if (!t.equals(shown)) { shown = t; jbi(); }
    }

    @Override public void Hnt(com.bitwig.graphics.SYo g) {
        try {
            if (shown.isEmpty()) return;
            com.bitwig.graphics.Hpk f = font();
            if (f != null) g.cfM(f);
            double w = g.cfM(shown).Hnt();
            double x = Math.max(0, (Sxo() - w) / 2);
            double y = yiX() - 4; // baseline near the bottom, right above the meter
            g.cfM(x, y, shown, heldDb > -0.05 ? HOT : TEXT);
        } catch (Throwable t) { Meters.fail("readout paint", t); }
    }

    private com.bitwig.graphics.Hpk font() {
        try { return kH_().cfM(jk_().Ai().cfM("Default"), this); } catch (Throwable t) { return null; }
    }

    private double fontSize() {
        try { return jk_().Ai().cfM("Default").ODA(); } catch (Throwable t) { return 11; }
    }

    /** Ticks the readouts on screen ~15 times a second, on Bitwig's UI thread. */
    static final class Ticker {
        private static final Set<Readout> shownSet = Collections.newSetFromMap(new WeakHashMap<>());
        private static volatile Readout[] snapshot = new Readout[0];
        private static ScheduledExecutorService timer;
        private static volatile boolean queued;

        static synchronized void add(Readout r) { if (shownSet.add(r)) snapshot = shownSet.toArray(new Readout[0]); start(); }
        static synchronized void remove(Readout r) { if (shownSet.remove(r)) snapshot = shownSet.toArray(new Readout[0]); }

        private static synchronized void start() {
            if (timer != null) return;
            timer = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "cimm-device-meter-readouts"); t.setDaemon(true); return t; });
            timer.scheduleAtFixedRate(Ticker::tick, 66, 66, TimeUnit.MILLISECONDS);
        }

        private static void tick() {
            if (queued || snapshot.length == 0) return;
            queued = true;
            try {
                CHR.Grk().asyncExec(() -> {
                    queued = false;
                    for (Readout r : snapshot) { try { r.tick(); } catch (Throwable ignored) {} }
                });
            } catch (Throwable t) { queued = false; }
        }
    }
}
