package com.cimm.console;

/** A width rule (svm: MRY = minimum, cfM = preferred, Hnt = maximum): the design's width, stretching to the channel. */
final class FlexWidth implements bitwig.obf.svm {
    final long min, pref;
    FlexWidth(long pref) { this(0, pref); }
    FlexWidth(long min, long pref) { this.min = min; this.pref = pref; }
    @Override public long MRY(bitwig.obf.ruA r) { return min; }      // minimum
    @Override public long cfM(bitwig.obf.ruA r) { return pref; }     // preferred
    @Override public long Hnt(bitwig.obf.ruA r) { return 1L << 30; } // maximum
}
