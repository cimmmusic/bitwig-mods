package com.cimm.console;

import bitwig.obf.AQw; // a boolean value a native button shows and sets (plainly named methods)
import bitwig.obf.Sxr; // size policy: a fixed size
import bitwig.obf.dWb; // a vertical or horizontal group of widgets
import bitwig.obf.dut; // Bitwig's text label
import bitwig.obf.dve; // a widget
import bitwig.obf.foz; // a change listener
import bitwig.obf.iok; // a colour
import com.bitwig.base.geom.SYo; // a size

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/** Small native-widget helpers: a boolean value for buttons and section visibility, spacers, the divider line. */
final class Ui {
    private Ui() {}

    /** On/off a native button shows (lit while get() is true); pressing runs press. Also drives section visibility. */
    static final class Bool implements AQw {
        private final List<foz> listeners = new CopyOnWriteArrayList<>();
        final BooleanSupplier get; final Runnable press;
        private Object last;
        Bool(BooleanSupplier get, Runnable press) { this.get = get; this.press = press; }
        public boolean isObservable() { return true; }
        public boolean isSettable() { return press != null; }
        public void addListener(foz l) { listeners.add(l); }
        public void removeListener(foz l) { listeners.remove(l); }
        @Override public Object getValue() { return get.getAsBoolean(); }
        @Override public boolean getBoolValue() { return get.getAsBoolean(); }
        @Override public void setBoolValue(boolean b) { act(); }
        @Override public void setValue(Object v) { act(); }
        private void act() {
            if (press == null) return;
            try { press.run(); } catch (Throwable t) { Console.MOD.log("button failed", t); }
            fire();
        }
        /** Tells the bound widgets the value may have changed. */
        void fire() {
            Object v = get.getAsBoolean(), old = last;
            last = v;
            bitwig.obf.VGL e = new bitwig.obf.VGL((bitwig.obf.rMe) this, old, v); // Bitwig's change event (source, old, new)
            for (foz l : listeners) try { l.eventOccurred(e); } catch (Throwable t) { Console.MOD.log("widget update failed", t); }
        }
    }

    /**
     * The strip's scale for a widget: design units times this. Bitwig scales lengths by its window's scale (dve.eLY),
     * which is 2 on the Retina Mac the design was made on (measured: 0.1.1-dev doubled everything there) and 1 on a
     * 100 % Windows screen, where the unscaled strip came out twice the size (2026-11-30). So: Bitwig's scale / 2.
     * 1 until the widget is in a window.
     */
    static double scale(dve w) {
        try { long v = w.eLY(4000); return v > 0 ? v / 8000.0 : 1; } catch (Throwable t) { return 1; }
    }
    static long scaled(dve w, double length) { return Math.round(length * scale(w)); }

    /** Empty space of a fixed size (in design units, scaled to the display); a width of -1 stretches. */
    static class Gap extends dve {
        final long w, h;
        Gap(long w, long h) { this.w = w; this.h = h; }
        @Override public SYo mK_() { return new SYo(w < 0 ? 0 : scaled(this, w), scaled(this, h)); }      // minimum
        @Override public SYo iG_() { return mK_(); }                                                      // preferred
        @Override public SYo ni_() { return new SYo(w < 0 ? 100000 : scaled(this, w), scaled(this, h)); } // maximum
        @Override public dve MJ() { return this; }
    }

    /** A fixed length in design units, scaled with the strip (svm: minimum, preferred and maximum all the same). */
    static final class Fixed implements bitwig.obf.svm {
        final dve w; final long length;
        Fixed(dve w, long length) { this.w = w; this.length = length; }
        @Override public long MRY(bitwig.obf.ruA r) { return scaled(w, length); }
        @Override public long cfM(bitwig.obf.ruA r) { return scaled(w, length); }
        @Override public long Hnt(bitwig.obf.ruA r) { return scaled(w, length); }
    }

    /** Fixed width and height for a native widget. */
    static <T extends dve> T size(T w, long width, long height) {
        try { if (width >= 0) w.a_(new Fixed(w, width)); if (height >= 0) w.MRY(new Fixed(w, height)); } catch (Throwable t) { Console.logOnce("size", t); }
        return w;
    }

    /** A horizontal row of the given height with the items centred (stretching space either side). */
    static dWb centred(long height, dve... items) {
        dWb row = dWb.IwV(0); // horizontal, no gaps
        row.HL(new Gap(-1, height));
        for (dve d : items) row.HL(d);
        row.HL(new Gap(-1, height));
        size(row, -1, height);
        return row;
    }

    /** A vertical scroll view of a fixed height around content, set up as Bitwig sets up the mixer's Devices cells. */
    static dve scroll(dve content, long height) {
        try {
            bitwig.obf.dXk v = bitwig.obf.dXk.cfM(bitwig.obf.dXe.Hnt); // a scroll pane (as bvV.cfM makes one)
            v.hbP(true);
            v.fJR(false);
            v.cfM(5f);
            v.cfM(content); // its content
            v.Z1C(true);
            v.TtY(true);
            return size(v, -1, height);
        } catch (Throwable t) { Console.logOnce("scroll view", t); return content; }
    }

}
