package com.cimm.console;

import bitwig.obf.dWb; // a vertical or horizontal group of widgets
import bitwig.obf.dve; // a widget
import bitwig.obf.iok; // a colour
import bitwig.obf.xJo; // a track
import com.bitwig.flt.document.core.master.device.xlG; // a device

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * One track's channel strip in the mixer, as the user's HTML spec ({@link Layout}): a panel painting the background,
 * dividers, titles, knob names and the Clip square at their exact positions, holding Bitwig's knobs (bound straight to
 * the strip's device parameters) at theirs.
 */
final class Cell {
    /** A knob: its name, which device of the strip (Strip.devices index) and which parameter (by id, or by words). */
    record Role(String label, int device, String id, String like) {}

    final xJo track;
    final dve widget;
    private final List<SmallKnob> knobs = new ArrayList<>();
    private final List<Role> roles = new ArrayList<>();
    private Object bound;   // the strip the knobs are bound to
    private int boundCount; // how many of its devices there were
    volatile xlG over;      // the strip's Over (the Clip square switches it)
    /** Each knob's widget, and the Clip square's: the names and the square are painted where they actually are. */
    final java.util.Map<Layout.Knob, dve> placed = new java.util.IdentityHashMap<>();
    dve clipWidget;

    Cell(xJo track) {
        this.track = track;
        Panel panel = new Panel(this);
        // the knobs, row by row (a row = the knobs sharing a top)
        TreeMap<Double, List<Layout.Knob>> rows = new TreeMap<>();
        for (Layout.Knob k : Layout.KNOBS) rows.computeIfAbsent(k.top(), t -> new ArrayList<>()).add(k);
        long y = 0;
        for (var e : rows.entrySet()) {
            long top = Math.round(e.getKey());
            if (top > y) panel.HL(new Ui.Gap(-1, top - y));
            panel.HL(row(e.getValue(), top));
            y = top + Layout.KNOB_H;
        }
        if (Layout.H > y) panel.HL(new Ui.Gap(-1, Layout.H - y));
        panel.HL(new Watch(this));
        Ui.size(panel, -1, Layout.H + 1);
        try { panel.a_(new FlexWidth(0, Layout.W)); } catch (Throwable t) { Console.logOnce("panel width", t); } // fills the channel
        widget = panel;
    }

    /** Whether a row's only knob sits in the right-hand column, its title on the left (Output, Clip). */
    static boolean rightColumn(List<Layout.Knob> ks) { return ks.size() == 1 && ks.get(0).left() > Layout.W / 4.0; }

    /**
     * A row of knobs centred in the channel (user: 100 % centred): one knob in the middle, two with PAIR_GAP between
     * them, the margins either side equal at any width. Output and Clip keep their title on the same line: their knob
     * takes the right-hand place of a pair (the left-hand place is empty, or the Clip square's click area).
     */
    private dve row(List<Layout.Knob> ks, long top) {
        dWb r = dWb.IwV(0); // horizontal, no gaps
        r.cfM(new Ui.Gap(-1, Layout.KNOB_H), 1f); // left margin
        if (rightColumn(ks)) {
            boolean clip = ks.get(0).role().device() == Strip.LAST_AT;
            dve left;
            if (clip) { ClipButton b = new ClipButton(this, top); clipWidget = b; left = b; }
            else left = new Ui.Gap(Layout.KNOB_W, Layout.KNOB_H);
            r.HL(left);
            r.HL(new Ui.Gap(Math.round(Layout.PAIR_GAP), Layout.KNOB_H));
        }
        for (int i = 0; i < ks.size(); i++) {
            if (i > 0) r.HL(new Ui.Gap(Math.round(Layout.PAIR_GAP), Layout.KNOB_H));
            Layout.Knob k = ks.get(i);
            dve w = knob(k.role());
            placed.put(k, w);
            r.HL(w);
        }
        r.cfM(new Ui.Gap(-1, Layout.KNOB_H), 1f); // right margin (the same: centred)
        Ui.size(r, -1, Layout.KNOB_H);
        try { r.a_(new FlexWidth(Layout.W)); } catch (Throwable t) { Console.logOnce("row width", t); }
        return r;
    }

    /** The left edge of a centred pair at a width (where the titles' block starts). */
    static double pairLeft(double width) { return (width - 2 * Layout.KNOB_W - Layout.PAIR_GAP) / 2; }

    /** Where a knob starts before Bitwig has laid it out: its row centred in the width. */
    static double rowLeft(Layout.Knob knob, double width) {
        List<Layout.Knob> row = new ArrayList<>();
        for (Layout.Knob k : Layout.KNOBS) if (Math.round(k.top()) == Math.round(knob.top())) row.add(k);
        if (rightColumn(row)) return pairLeft(width) + Layout.KNOB_W + Layout.PAIR_GAP;
        double total = row.size() * Layout.KNOB_W + (row.size() - 1) * Layout.PAIR_GAP;
        return (width - total) / 2 + row.indexOf(knob) * (Layout.KNOB_W + Layout.PAIR_GAP);
    }

    /** The titles' left: the design's place, moved with the knobs in a wider channel (the margins grow). */
    static double titleX(double width) { return Layout.TITLE_X + Math.max(0, pairLeft(width) - pairLeft(Layout.W)); }

    private dve knob(Role role) {
        SmallKnob k = new SmallKnob(); // Bitwig's knob, drawn as the design
        try { k.E1b().MRY("small"); k.MYI(true); k.E3(0.5f); } catch (Throwable t) { Console.logOnce("knob style", t); }
        knobs.add(k); roles.add(role);
        return k;
    }

    /** Binds the knobs to the track's strip (or unbinds them when it has none). UI thread. */
    void bind() {
        xlG strip = Strip.find(track);
        List<xlG> d = strip == null ? null : Strip.devices(strip);
        int count = 0;
        if (d != null) for (xlG x : d) if (x != null) count++;
        if (strip == bound && count == boundCount) return; // same strip, same devices
        bound = strip;
        boundCount = count;
        over = d == null ? null : d.get(Strip.LAST_AT);
        int ok = 0;
        for (int i = 0; i < knobs.size(); i++) {
            Role r = roles.get(i);
            Object p = null;
            xlG dev = d == null || r.device() >= d.size() ? null : d.get(r.device());
            if (dev != null) p = r.id() != null ? Strip.param(dev, r.id()) : Strip.paramLike(dev, r.like());
            try {
                knobs.get(i).Hnt((bitwig.obf.uN3) p); // bind (null: unbound)
                knobs.get(i).param = p instanceof bitwig.obf.hSh h ? h : null;
                if (p != null) ok++;
            } catch (Throwable t) { Console.logOnce("binding " + r.label(), t); }
        }
        try { widget.jbi(); } catch (Throwable ignored) {} // repaint
        if (strip != null) Console.logOnce("bound " + ok + "/" + knobs.size() + " knobs (first strip)", null);
    }

    /** Checks the binding whenever the strip is drawn (the strip may have been undone, deleted or duplicated). */
    static final class Watch extends Ui.Gap {
        final Cell cell;
        Watch(Cell cell) { super(-1, 1); this.cell = cell; } // 1 px: an empty widget isn't drawn
        @Override public void Hnt(com.bitwig.graphics.SYo g) { // paint
            super.Hnt(g);
            try {
                if (cell.bound == null ? Strip.find(cell.track) != null : !Strip.alive(cell.bound) || Strip.devices(cell.bound) == null) cell.bind();
            } catch (Throwable t) { Console.logOnce("watch", t); }
        }
    }

    boolean clipOn() { xlG o = over; return o != null && Strip.on(o); }

    // ------------------------------------------------------------------------------------------------ painting

    /** The strip's panel: background, dividers, titles, knob names and the Clip square, then the knobs on top. */
    static final class Panel extends dWb {
        final Cell cell;
        Panel(Cell cell) {
            super();
            this.cell = cell;
            FzB(com.bitwig.base.geom.LWw.MRY); // vertical, as dWb.UNj(gap) makes one
            G_();
            TMF(0);
        }

        @Override public void Hnt(com.bitwig.graphics.SYo g) { // paint: ours first, then the knobs over it
            // painted in design units: scaled to the display, then scaled back by hand (restore doesn't undo it here)
            double s = Ui.scale(this);
            sc = s;
            g.Hnt(s, s);
            try { paintPanel(g); } catch (Throwable t) { Console.logOnce("panel paint", t); }
            finally { g.Hnt(1 / s, 1 / s); }
            super.Hnt(g);
        }

        /** A widget's x in the panel (its x in its row plus the row's), or the fallback before it has been laid out. */
        private double x(dve wd, double fallback) {
            try {
                if (wd == null || wd.Sxo() <= 0) return fallback;
                double x = wd.zab();
                for (dve p = wd.RbC(); p != null && p != this; p = p.RbC()) x += p.zab();
                return x / sc; // in design units
            } catch (Throwable t) { Console.logOnce("widget x", t); return fallback; }
        }

        private double sc = 1; // the display scale this paint uses

        private void paintPanel(com.bitwig.graphics.SYo g) {
            double w = Sxo() / sc, h = Layout.H;
            // background: x 2 to 87, vertical gradient
            for (int i = 0; i < h; i++) {
                g.Hnt(rgb(mix(Layout.BG_TOP, Layout.BG_BOTTOM, i / (h - 1))));
                g.MRY(Layout.BG_X, i, w - Layout.BG_X, 1); g.wGc();
            }
            // dividers: #919191, the first three at 30 %
            for (Layout.Divider d : Layout.DIVIDERS) {
                int under = mix(Layout.BG_TOP, Layout.BG_BOTTOM, d.y() / (h - 1));
                g.Hnt(rgb(d.strong() ? 0x919191 : mix(under, 0x919191, 0.3)));
                g.MRY(Layout.BG_X, d.y(), w - Layout.BG_X, Layout.X); g.wGc(); // 1 px at 1x
            }
            double clipEnd = titleX(w) + 20;
            for (Layout.Title t : Layout.TITLES) { // titles keep to the left
                double end = text(g, t.text(), true, Layout.TITLE_PX, titleX(w), t.top(), false);
                if ("Clip".equals(t.text())) clipEnd = end;
            }
            for (Layout.Knob k : Layout.KNOBS) // each name centred under its knob (user)
                text(g, k.label(), false, k.labelPx(), x(cell.placed.get(k), rowLeft(k, w)) + Layout.KNOB_W / 2.0, k.labelTop(), true);
            // the Clip square
            g.Hnt(rgb(cell.clipOn() ? Layout.CLIP_ON : Layout.CLIP_OFF));
            g.MRY(clipEnd + Layout.SQUARE_GAP, Layout.SQUARE_Y, Layout.SQUARE, Layout.SQUARE); g.wGc(); // just after "Clip"
        }

        /**
         * Text in Bitwig's theme Default font (Lato in Minimal Dark) at a size in px, its top at "top" as in CSS (the
         * baseline one ascent below). The size is reached by scaling the graphics, then scaling back by hand: in the
         * mixer's recorded graphics, restore doesn't undo it.
         */
        private double text(com.bitwig.graphics.SYo g, String s, boolean bold, double px, double x, double top, boolean centred) {
            com.bitwig.graphics.Hpk font = Fonts.font(this, bold);
            double base = Fonts.size(this, bold);
            if (font != null) g.cfM(font);
            double k = px / sc / base; // fonts already grow with the display scale: the text's size in design units
            double left = x, width = 0;
            try { // the text's width as drawn: its extents in this font, times the scale
                com.bitwig.graphics.TextExtents te = g.cfM(s);
                width = te.Hnt() * k;
                if (centred) left = x - width / 2 - te.cfM() * k; // less the first glyph's left bearing
            } catch (Throwable t) { Console.logOnce("text width", t); }
            double baseline = top + 0.987 * px / Layout.TEXT_FIX; // Lato's ascent, in the size as seen
            g.FzB(left, baseline); // translate
            g.Hnt(k, k);           // scale
            g.cfM(0, 0, s, rgb(0xFFFFFF));
            g.Hnt(1 / k, 1 / k);   // and back, by hand
            g.FzB(-left, -baseline);
            return left + width; // where the text ends
        }

        static int mix(int a, int b, double t) { return SmallKnob.mix(a, b, Math.max(0, Math.min(1, t))); }
        static iok rgb(int c) { return iok.cfM((c >> 16) & 255, (c >> 8) & 255, c & 255); }
    }

    /** The theme's Default font for painting, as Bitwig's labels get it (the widget's painter kH_().cfM(font, widget)). */
    static final class Fonts {
        /** The theme's Bold (titles, spec weight 700) or Default font (names, weight 400). */
        static bitwig.obf.efu def(dve on, boolean bold) { return bold ? on.jk_().Ai().wGc() : on.jk_().Ai().cfM("Default"); }
        static com.bitwig.graphics.Hpk font(dve on, boolean bold) {
            try { return on.kH_().cfM(def(on, bold), on); } catch (Throwable t) { Console.logOnce("fonts", t); return null; }
        }
        static double size(dve on, boolean bold) {
            try { double s = def(on, bold).ODA(); if (s > 2) return s; } // its size in px
            catch (Throwable t) { Console.logOnce("font size", t); }
            return 10.5;
        }
    }

    // ------------------------------------------------------------------------------------------------ Clip square

    /** The Clip square's click area: switches the strip's Over on or off, as one undo step (the panel paints it). */
    static final class ClipButton extends dve {
        final Cell cell;
        ClipButton(Cell cell, long rowTop) { this.cell = cell; }
        @Override public com.bitwig.base.geom.SYo mK_() { return new com.bitwig.base.geom.SYo(Ui.scaled(this, Layout.KNOB_W), Ui.scaled(this, Layout.KNOB_H)); }
        @Override public com.bitwig.base.geom.SYo iG_() { return mK_(); }
        @Override public com.bitwig.base.geom.SYo ni_() { return mK_(); }
        @Override public dve MJ() { return this; }

        // Bitwig also asks this while the mouse only hovers (for the hints in the bottom bar), so nothing happens
        // here: the switch flips only when a click really starts (the returned action's start).
        @Override public bitwig.obf.drX cfM(bitwig.obf.eoX button, double x, double y, bitwig.obf.eoW mods, int clicks) { // press
            if (button != bitwig.obf.eoX.cfM) return null; // left button only
            return new Toggle();
        }

        final class Toggle extends bitwig.obf.drX {
            @Override public void cfM(bitwig.obf.dJH e) { // the click really starts
                super.cfM(e);
                toggle();
            }
            @Override public boolean jB_() { return false; } // no dragging
        }

        void toggle() {
            try {
                xlG o = cell.over;
                com.bitwig.flt.document.core.master.g2L p = Tracks.project(cell.track);
                if (o != null && p != null) {
                    boolean to = !Strip.on(o);
                    p.cfM(to ? "Clip On" : "Clip Off", false);
                    try { Strip.switchTo(o, to); } finally { p.cfM(false); }
                    cell.widget.jbi(); // repaint
                }
            } catch (Throwable t) { Console.MOD.log("clip on/off failed", t); }
        }
    }
}
