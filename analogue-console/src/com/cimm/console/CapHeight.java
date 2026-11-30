package com.cimm.console;

import bitwig.obf.aYO; // the mixer panel

/**
 * The Console section's height rule: its own fixed window (like the Devices cells), separate from the other
 * sections; the strip scrolls inside the cell's own scroll pane (bvV's dXk, as the Devices cells scroll).
 * svm, measured from Bitwig's own rules (yiW, kn, BAM): MRY = minimum, cfM = preferred, Hnt = maximum;
 * ruA: cfM() = content minimum, MRY() = content preferred, Hnt() = content maximum, cfM(long) = scaled length.
 * The minimum stays small, so Bitwig can shrink it and keep the faders and buttons on screen.
 */
final class CapHeight implements bitwig.obf.svm {
    static final long MIN = 40;
    CapHeight(aYO mixer) {}

    private static long window(bitwig.obf.ruA r) { return r.cfM(Layout.VIEW_H); }

    @Override public long MRY(bitwig.obf.ruA r) { return Math.min(r.cfM(), r.cfM(MIN)); }                     // minimum
    @Override public long cfM(bitwig.obf.ruA r) { return Math.max(MRY(r), Math.min(r.MRY(), window(r))); }   // preferred
    @Override public long Hnt(bitwig.obf.ruA r) { return Math.max(cfM(r), Math.min(r.Hnt(), window(r))); }   // maximum
}
