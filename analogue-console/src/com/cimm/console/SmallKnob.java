package com.cimm.console;

import bitwig.obf.aoA; // Bitwig's knob
import bitwig.obf.iok; // a colour

/**
 * Bitwig's knob (binding, dragging, double-click reset, value entry, right-click menu all Bitwig's), painted as the
 * user's design draws it: a grey disc lighter at the top, a dark gap, a grey track with the orange value arc over
 * 270 degrees, and a white pointer. Painted in place, without moving or scaling the graphics (in the mixer's
 * recorded graphics, save/restore doesn't undo those, so everything drawn after drifted).
 */
final class SmallKnob extends aoA {
    volatile bitwig.obf.hSh param; // the parameter it is bound to (to draw its value)

    SmallKnob() {
        super();
        bitwig.obf.eiH look = bitwig.obf.dpN.TVZ().Pus(); // the look, as aoA.tp2() takes its styles from
        MRY(look.Mph().IwV(), look.FCz().IwV(), false);
        G_();
    }

    // exactly the design's knob size, so rows line up with the painted titles and names
    @Override public com.bitwig.base.geom.SYo mK_() { return new com.bitwig.base.geom.SYo(Ui.scaled(this, Layout.KNOB_W), Ui.scaled(this, Layout.KNOB_H)); }
    @Override public com.bitwig.base.geom.SYo iG_() { return mK_(); }
    @Override public com.bitwig.base.geom.SYo ni_() { return mK_(); }

    static final double START = Math.toRadians(135), SPAN = Math.toRadians(270); // from lower left, clockwise

    double value() {
        bitwig.obf.hSh p = param;
        if (p == null) return 0;
        try {
            double lo = p.QNk().wGc(), hi = p.QNk().qoU(), v = p.iCS(); // range and plain value
            return hi > lo ? Math.max(0, Math.min(1, (v - lo) / (hi - lo))) : 0;
        } catch (Throwable t) { return 0; }
    }

    @Override public void Hnt(com.bitwig.graphics.SYo g) { // paint (instead of Bitwig's knob drawing)
        try {
            // the design's knob (arc radius 25, disc 20 in 50 px) filling the slot
            double cx = Sxo() / 2.0, cy = yiX() / 2.0;
            double s = (Math.min(Sxo(), yiX()) - 2) / 50.0;
            double arcR = 25 * s, arcW = Math.max(1.5, 3.4 * s), bodyR = 19.5 * s;
            double v = value();
            // track and value arc
            g.IwV(arcW);
            g.Hnt(rgb(0x5E5E5E));
            g.cfM(cx, cy, arcR, START, START + SPAN); g.hbP();
            if (param != null && v > 0.001) {
                g.Hnt(MinimalDarkExtension.accent(this)); // the highlight colour (follows Minimal Dark)
                g.cfM(cx, cy, arcR, START, START + SPAN * v); g.hbP();
            }
            // the dark gap, then the disc: lighter at the top
            g.Hnt(rgb(0x262626)); g.MRY(cx, cy, bodyR + 1.2 * s); g.wGc();
            g.Hnt(rgb(0x6A6A6A)); g.MRY(cx, cy, bodyR); g.wGc(); // the disc (the design's grey)
            // pointer
            double a = START + SPAN * v;
            g.IwV(Math.max(1, 3 * s));
            g.Hnt(rgb(0xE8E8E8));
            g.MRY(cx + Math.cos(a) * bodyR * 0.25, cy + Math.sin(a) * bodyR * 0.25);
            g.cfM(cx + Math.cos(a) * bodyR * 0.85, cy + Math.sin(a) * bodyR * 0.85);
            g.hbP();
        } catch (Throwable t) { Console.logOnce("knob paint", t); }
    }

    static int mix(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static iok rgb(int c) { return iok.cfM((c >> 16) & 255, (c >> 8) & 255, c & 255); }
}
