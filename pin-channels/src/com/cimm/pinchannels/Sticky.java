package com.cimm.pinchannels;

import bitwig.obf.buQ; // a per-track row widget (arranger header row, clip launcher row, lane row…): ELS() = its track
import bitwig.obf.dTA; // a vertically scrolling view (each arranger column has one: headers, launcher, timeline)
import bitwig.obf.dve; // a widget
import bitwig.obf.iok; // a colour
import com.bitwig.flt.document.core.master.zwV; // a channel as the arranger lists it: a track or a group
import com.bitwig.flt.document.core.master.ruS; // a group track
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Frozen rows, like Excel's Freeze Panes: a pinned track's row stays in its place in the list, and once you scroll
 * past it, it sticks to the top edge (or, while it is still further down, to the bottom edge).
 *
 * Every arranger column scrolls in its own dTA view, and every track is one row widget (buQ, ELS() = its track) at the
 * same height in each column. After a dTA view paints, the rows of pinned tracks that have scrolled above its top edge
 * are painted again at the top, stacked in list order, with a thin shadow line under them (and the same, mirrored,
 * at the bottom for rows still further down).
 */
public final class Sticky {
    private Sticky() {}

    static final iok BG = iok.cfM(42, 42, 44);
    static final iok SHADOW = iok.cfM(14, 14, 15);
    /** Bitwig's rows: 86 tall, 2 apart (every 88), with a dark separator in the gap. Frozen rows keep that spacing so
     *  a row doesn't jump when it freezes, and keep the separator between them. */
    static final double GAP = 2;

    /** Per view: its pinned-track rows (refreshed every 300 ms, so painting stays cheap). */
    private static final Map<dTA, Rows> cache = new WeakHashMap<>();
    private static final class Rows { long at; int version = -1; List<dve> rows = List.of(); double lastTop = Double.NaN; boolean frozen; long layout; Map<dve, Object> owners = new java.util.HashMap<>(); }
    private static boolean logged, loggedFail;
    private static final java.util.Set<String> seen = new java.util.HashSet<>();

    /** Every column view painted so far: a pin or unpin repaints them all. */
    private static final Map<dTA, Boolean> views = new WeakHashMap<>();

    /** A column that nothing else redraws (the timeline) would keep the old frozen copy, and take clicks for it. */
    static void repaintAll() {
        for (dTA view : new ArrayList<>(views.keySet())) {
            try { view.jbi(); } catch (Throwable ignored) {} // a view that has gone
        }
    }

    @Hook(id = "frozen-rows", target = dTA.class, method = "Hnt(Lcom/bitwig/graphics/SYo;)V", at = At.OVERRIDE_AFTER_SUPER)
    public static void paint(@This dTA view, @Arg(0) com.bitwig.graphics.SYo g) {
        views.put(view, true);
        // Only the view that really scrolls freezes rows. Views nest (the timeline's scroller sits under its ruler
        // inside another dTA), and a second copy at the outer view's top would be higher than the header's.
        if (!Pins.any() || view.Wby() == 0 || view.n_(0).yiX() <= view.yiX()) { clear(view); return; }
        painting++;
        try {
            List<dve> rows = rows(view);
            if (rows.isEmpty()) { clear(view); return; }
            com.bitwig.base.geom.OLR v = view.ihs();
            if (v == null) return;
            double vx = v.FzB(), vy = v.hUR(), vw = view.Sxo();
            // Scrolling only redraws the newly shown strip and shifts the rest (frozen rows included), so when the rows
            // have moved since the last paint, ask for one full repaint of the view.
            Rows c = cache.get(view);
            double firstTop = rows.get(0).ihs() == null ? Double.NaN : rows.get(0).ihs().hUR() - vy;
            boolean moved = c != null && firstTop != c.lastTop;
            if (c != null) c.lastTop = firstTop;
            // A track's row can be several pieces side by side (the clip launcher: a 50-wide strip, the slots, another
            // strip), so pieces of the same track share one frozen slot; the next track goes under the tallest piece.
            java.util.LinkedHashMap<Object, List<dve>> byTrack = new java.util.LinkedHashMap<>();
            for (dve row : rows) {
                Object t;
                try { t = c.owners.get(row); } catch (Throwable e) { t = row; }
                byTrack.computeIfAbsent(t, k -> new ArrayList<>()).add(row);
            }
            double stack = 0;
            List<Slot> slots = new ArrayList<>();
            List<List<dve>> notAbove = new ArrayList<>();
            // Top edge: in list order, each row that has scrolled above the stack so far.
            for (List<dve> pieces : byTrack.values()) {
                double top = topOf(pieces, vy), h = heightOf(pieces);
                if (h <= 0) continue;
                if (top >= stack) { notAbove.add(pieces); continue; } // still in view where it is, or below
                draw(g, pieces, stack, top, h, vx, vy, vw, slots, view.n_(0));
                g.Hnt(SHADOW); g.MRY(0, stack + h, vw, GAP); g.wGc(); // the separator under it, as between Bitwig's rows
                stack += h + GAP;
            }
            // Bottom edge: the mirror image, lowest row first, each one that has dropped below the stack so far.
            double viewH = view.yiX(), bottom = 0;
            for (int i = notAbove.size() - 1; i >= 0; i--) {
                List<dve> pieces = notAbove.get(i);
                double top = topOf(pieces, vy), h = heightOf(pieces), at = viewH - bottom - h;
                if (top <= at) continue;                 // fits where it is
                if (h > viewH / 2 || at < stack) continue; // too tall to hold, or no room left under the top rows
                draw(g, pieces, at, top, h, vx, vy, vw, slots, view.n_(0));
                g.Hnt(SHADOW); g.MRY(0, at - GAP, vw, GAP); g.wGc(); // the separator above it
                bottom += h + GAP;
            }
            boolean frozenNow = !slots.isEmpty();
            clear(view);
            if (!slots.isEmpty()) frozenSlots.put(view, slots);
            for (Slot sl : slots) frozenRows.put(sl.row, view);
            if (c != null && (moved && (frozenNow || c.frozen))) view.jbi(); // full repaint next frame
            if (c != null) c.frozen = frozenNow;
            // Lanes can change height inside a pinned row (selecting one, row zoom) without the row changing size, and
            // Bitwig then repaints only the columns it sees change: the others would keep the old copy.
            long layout = 0;
            for (Slot sl : slots) layout = layout(sl.row, 4, 31 * layout + Math.round(sl.slotTop));
            if (c != null && layout != c.layout) { c.layout = layout; repaintAll(); }
            if (frozenNow && seen.add(view.getClass().getSimpleName() + ":" + rows.get(0).getClass().getSimpleName() + ":" + (long) vw))
                Pins.MOD.log("frozen in " + (long) vw + "-wide view: rows " + rows.stream().map(r -> r.getClass().getSimpleName() + " " + (long) r.Sxo() + "x" + (long) r.yiX()).toList());
            if (!logged && frozenNow) { logged = true; Pins.MOD.log("frozen rows: " + rows.size() + " pinned row(s) in a " + view.getClass().getSimpleName() + " " + (long) vw + "x" + (long) view.yiX()); }
        } catch (Throwable t) {
            if (!loggedFail) { loggedFail = true; Pins.MOD.log("frozen rows failed", t); }
        } finally { painting--; }
    }

    /** A hash of where a widget's parts sit vertically, a few levels down. */
    private static long layout(dve w, int depth, long h) {
        h = 31 * (31 * h + w.qTC()) + Math.round(w.yiX());
        if (depth > 0) for (int i = 0; i < w.Wby(); i++) h = layout(w.n_(i), depth - 1, h);
        return h;
    }

    private static int painting; // UI thread only

    private static double topOf(List<dve> pieces, double vy) {
        double top = Double.MAX_VALUE;
        for (dve p : pieces) { com.bitwig.base.geom.OLR r = p.ihs(); if (r != null) top = Math.min(top, r.hUR() - vy); }
        return top;
    }

    private static double heightOf(List<dve> pieces) {
        double h = 0;
        for (dve p : pieces) if (p.ihs() != null) h = Math.max(h, p.yiX());
        return h;
    }

    /** Paints a track's row pieces into the slot at y = at (their real top is rowTop) and records them for clicks. */
    private static void draw(com.bitwig.graphics.SYo g, List<dve> pieces, double at, double rowTop, double h,
                             double vx, double vy, double vw, List<Slot> slots, dve content) {
        g.qoU();
        try {
            g.MRY(0, at, vw, h); g.lYc();            // clip to the slot
            g.Hnt(BG); g.MRY(0, at, vw, h); g.wGc(); // cover what scrolled under it
        } finally { g.ucQ(); }
        for (dve p : pieces) {
            com.bitwig.base.geom.OLR r = p.ihs();
            if (r == null) continue;
            double x = r.FzB() - vx, dy = (r.hUR() - vy) - rowTop; // keep each piece's place within the row
            slots.add(new Slot(p, x, at + dy, p.Sxo(), p.yiX(), at, h));
        }
        // The whole scrolled content again, shifted so this row lands in the slot: the row, and over it whatever Bitwig
        // draws across rows (time selection, cursors, drop markers), in its usual order.
        g.qoU();
        try {
            g.MRY(0, at, vw, h); g.lYc();
            g.FzB(content.zab(), content.qTC() + at - rowTop);
            content.Hnt(g);
        } finally { g.ucQ(); }
    }

    /** A piece of a frozen row as drawn: where (view coordinates) and the slot it sits in. */
    private record Slot(dve row, double x, double y, double w, double h, double slotTop, double slotH) {}
    /** Per view: what is frozen at its top or bottom right now (from its last paint). UI thread only. */
    private static final Map<dTA, List<Slot>> frozenSlots = new WeakHashMap<>();
    /** Frozen row → its view, for repaints. */
    private static final Map<dve, dTA> frozenRows = new WeakHashMap<>();

    private static void clear(dTA view) {
        List<Slot> old = frozenSlots.remove(view);
        if (old != null) for (Slot sl : old) frozenRows.remove(sl.row);
    }

    // ---- pointer: for hit testing only, a frozen row sits where its copy is painted ----
    // Bitwig finds what is under the pointer by walking down: parent.a_(x, y) names the child, then the point is
    // moved by that child's position (qTC). Both calls are replaced in those loops, so clicks, hover and drags starting
    // on the copy reach the real widgets, in their own coordinates. No widget is moved.
    @Hook(id = "frozen-pick-main", target = bitwig.obf.enQ.class, method = "MRY(Ldve;DDLenU;LenU;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_main(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-main", target = bitwig.obf.enQ.class, method = "MRY(Ldve;DDLenU;LenU;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_main(dve child) { return pickedTop(child); }

    @Hook(id = "frozen-pick-upb", target = bitwig.obf.enQ.class, method = "FzB(Ldve;DDLpCi;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_upb(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-upb", target = bitwig.obf.enQ.class, method = "FzB(Ldve;DDLpCi;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_upb(dve child) { return pickedTop(child); }

    @Hook(id = "frozen-pick-fuu", target = bitwig.obf.enQ.class, method = "IwV(Ldve;DDLpCi;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_fuu(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-fuu", target = bitwig.obf.enQ.class, method = "IwV(Ldve;DDLpCi;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_fuu(dve child) { return pickedTop(child); }

    @Hook(id = "frozen-pick-cym", target = bitwig.obf.enQ.class, method = "UNj(Ldve;DDLpCi;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_cym(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-cym", target = bitwig.obf.enQ.class, method = "UNj(Ldve;DDLpCi;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_cym(dve child) { return pickedTop(child); }

    @Hook(id = "frozen-pick-cwy", target = dve.class, method = "eLY(DD)Ldve;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_cwy(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-cwy", target = dve.class, method = "eLY(DD)Ldve;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_cwy(dve child) { return pickedTop(child); }

    @Hook(id = "frozen-pick-bytime", target = dve.class, method = "cfM(JJLjava/lang/Class;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_bytime(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-bytime", target = dve.class, method = "cfM(JJLjava/lang/Class;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_bytime(dve child) { return pickedTop(child); }

    @Hook(id = "frozen-pick-byclass", target = dve.class, method = "cfM(DDLjava/lang/Class;)Ldve;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "a_(DDI)I", occurrence = 1)
    public static int pick_byclass(dve parent, double x, double y, int start) { return pick(parent, x, y, start); }

    @Hook(id = "frozen-top-byclass", target = dve.class, method = "cfM(DDLjava/lang/Class;)Ldve;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long top_byclass(dve child) { return pickedTop(child); }

    // The second finder searches a rectangle around the pointer (automation points and other small targets) and reads
    // each child's box.
    @Hook(id = "frozen-box-1", target = bitwig.obf.enQ.class, method = "cfM(Ldve;Lcom/bitwig/base/geom/tfK;DDLcom/bitwig/base/geom/DoubleRectangle;LiNX;LenN;LenN;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "NGT()Lcom/bitwig/base/geom/tfK;", occurrence = 1)
    public static com.bitwig.base.geom.tfK box1(dve child) { return box(child); }

    @Hook(id = "frozen-box-2", target = bitwig.obf.enQ.class, method = "cfM(Ldve;Lcom/bitwig/base/geom/tfK;DDLcom/bitwig/base/geom/DoubleRectangle;LiNX;LenN;LenN;LpCi;)Ljava/lang/Object;",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "NGT()Lcom/bitwig/base/geom/tfK;", occurrence = 2)
    public static com.bitwig.base.geom.tfK box2(dve child) { return box(child); }

    // The third: every widget meeting a rectangle (which lanes a drag selection covers).
    @Hook(id = "frozen-within-box-1", target = dve.class, method = "cfM(Lcom/bitwig/base/geom/tfK;Ljava/lang/Class;ZZZLjava/util/List;)V",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "NGT()Lcom/bitwig/base/geom/tfK;", occurrence = 1)
    public static com.bitwig.base.geom.tfK withinBox1(dve child) { return box(child); }

    @Hook(id = "frozen-within-top-1", target = dve.class, method = "cfM(Lcom/bitwig/base/geom/tfK;Ljava/lang/Class;ZZZLjava/util/List;)V",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 1)
    public static long withinTop1(dve child) { return top(child); }

    @Hook(id = "frozen-within-box-2", target = dve.class, method = "cfM(Lcom/bitwig/base/geom/tfK;Ljava/lang/Class;ZZZLjava/util/List;)V",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "NGT()Lcom/bitwig/base/geom/tfK;", occurrence = 2)
    public static com.bitwig.base.geom.tfK withinBox2(dve child) { return box(child); }

    @Hook(id = "frozen-within-top-2", target = dve.class, method = "cfM(Lcom/bitwig/base/geom/tfK;Ljava/lang/Class;ZZZLjava/util/List;)V",
          at = At.REPLACE_CALL, callOwner = dve.class, call = "qTC()J", occurrence = 2)
    public static long withinTop2(dve child) { return top(child); }

    /** A widget's box for the rectangle search: a frozen row where it is painted, its containers stretched to reach
     *  it, and whatever else lies under it with that band cut away. */
    private static com.bitwig.base.geom.tfK box(dve child) {
        com.bitwig.base.geom.tfK b = child.NGT();
        if (frozenRows.isEmpty()) return b;
        try {
            if (frozenRows.containsKey(child)) return new com.bitwig.base.geom.tfK(b.FzB(), b.IwV() + delta(child), b.UNj(), b.hUR());
            for (dve p = child.RbC(); p != null; p = p.RbC()) if (frozenRows.containsKey(p)) return b; // inside one
            for (Map.Entry<dTA, List<Slot>> e : frozenSlots.entrySet()) {
                dTA view = e.getKey();
                double px = 0, py = 0;                       // the parent's place in this view
                dve p = child.RbC();
                for (; p != null && p != view; p = p.RbC()) { px += p.zab(); py += p.qTC(); }
                if (p == null) continue;
                long x = b.FzB(), y = b.IwV(), x2 = x + b.UNj(), y2 = y + b.hUR();
                boolean holds = false;
                for (Slot sl : e.getValue()) {
                    dve q = sl.row;
                    while (q != null && q != child) q = q.RbC();
                    if (q == null) continue;
                    holds = true;
                    long sx = Math.round(sl.x - px), sy = Math.round(sl.y - py);
                    x = Math.min(x, sx); y = Math.min(y, sy);
                    x2 = Math.max(x2, sx + Math.round(sl.w)); y2 = Math.max(y2, sy + Math.round(sl.h));
                }
                if (!holds) for (Slot sl : e.getValue()) {
                    long top = Math.round(sl.slotTop - py), end = Math.round(sl.slotTop + sl.slotH - py);
                    if (y2 <= top || y >= end) continue;
                    if (y >= top) y = Math.min(end, y2); else y2 = top;
                }
                return new com.bitwig.base.geom.tfK(x, y, x2 - x, y2 - y);
            }
        } catch (Throwable t) { if (!loggedFail) { loggedFail = true; Pins.MOD.log("frozen row box failed", t); } }
        return b;
    }

    // Window bounds: what Bitwig converts coordinates with (presses, drags, popups). A frozen row and everything in it
    // report where the copy is painted.
    // ihs() reuses the local holding the widget, so it is noted on the way in (UI thread; ihs doesn't call itself).
    private static dve asked;

    @Hook(id = "frozen-window-bounds-of", target = dve.class, method = "ihs()Lcom/bitwig/base/geom/OLR;", at = At.ENTRY)
    public static void boundsOf(@This dve w) { asked = w; }

    @Hook(id = "frozen-window-bounds", target = dve.class, method = "ihs()Lcom/bitwig/base/geom/OLR;", at = At.WRAP_RETURN)
    public static com.bitwig.base.geom.OLR windowBounds(@Return com.bitwig.base.geom.OLR r) {
        dve w = asked;
        if (painting > 0 || r == null || frozenRows.isEmpty()) return r;
        try {
            for (dve p = w; p != null; p = p.RbC()) if (frozenRows.containsKey(p)) { r.cfM(0L, delta(p)); return r; }
            // The containers between the row and the scroll view take drops on headers and work out the row from the
            // pointer's position in them, so while the pointer is over the copy they are reported moved with it.
            if (pointerRow != null && frozenRows.containsKey(pointerRow))
                for (dve p = pointerRow.RbC(); p != null && !(p instanceof dTA); p = p.RbC())
                    if (p == w) { r.cfM(0L, delta(pointerRow)); break; }
        } catch (Throwable t) { if (!loggedFail) { loggedFail = true; Pins.MOD.log("frozen row bounds failed", t); } }
        return r;
    }

    /** How far a frozen row's copy is from where the row really is (0 if it isn't frozen). */
    private static long delta(dve row) {
        dTA view = frozenRows.get(row);
        if (view == null) return 0;
        for (Slot sl : frozenSlots.getOrDefault(view, List.of())) {
            if (sl.row != row) continue;
            long real = 0;
            for (dve p = row; p != null && p != view; p = p.RbC()) real += p.qTC();
            return Math.round(sl.y) - real;
        }
        return 0;
    }

    /** The child pick() just chose through a frozen slot, and how far to move the pointer for it. UI thread only. */
    private static dve shifted;
    private static long shift;
    /** The pinned row whose copy the pointer is over, if any (from the latest hit test). */
    private static dve pointerRow;

    /**
     * Which child is under the pointer. The one place the pointer is moved is where it enters a column's scrolled
     * content: over a frozen slot the content is handed the point where the pinned row really is. Everything inside,
     * the row's own widgets and the list's handlers (device drops on a header), then sees it over that row.
     */
    private static int pick(dve parent, double x, double y, int start) {
        shifted = null;
        if (parent.RbC() == null || parent instanceof dTA) pointerRow = null; // a new hit test
        if (!frozenRows.isEmpty()) try {
            List<Slot> slots = parent instanceof dTA view ? frozenSlots.get(view) : null;
            if (slots != null) for (Slot sl : slots) {
                if (y < sl.y || y >= sl.y + sl.h || x < sl.x || x >= sl.x + sl.w) continue;
                dve content = sl.row;
                while (content.RbC() != null && content.RbC() != parent) content = content.RbC();
                for (int i = Math.min(start, parent.Wby() - 1); i >= 0; i--) if (parent.n_(i) == content) {
                    shifted = content;
                    shift = delta(sl.row);
                    pointerRow = sl.row;
                    return i;
                }
            }
        } catch (Throwable t) { if (!loggedFail) { loggedFail = true; Pins.MOD.log("frozen row hit failed", t); } }
        return parent.a_(x, y, start);
    }

    private static long pickedTop(dve child) { return child == shifted ? child.qTC() + shift : child.qTC(); }

    private static long top(dve child) {
        dTA view = frozenRows.isEmpty() ? null : frozenRows.get(child);
        if (view != null) try {
            for (Slot sl : frozenSlots.getOrDefault(view, List.of())) {
                if (sl.row != child) continue;
                double py = 0;
                for (dve p = child.RbC(); p != null && p != view; p = p.RbC()) py += p.qTC();
                return Math.round(sl.y - py);
            }
        } catch (Throwable t) { if (!loggedFail) { loggedFail = true; Pins.MOD.log("frozen row top failed", t); } }
        return child.qTC();
    }

    // ---- repaints: a widget inside a frozen row redrawing itself would paint over the copy at the top ----
    @Hook(id = "frozen-repaint", target = dve.class, method = "jbi()V", at = At.ENTRY)
    public static void repaint(@This dve w) {
        if (frozenRows.isEmpty()) return;
        int depth = 0;
        for (dve p = w; p != null && depth < 16; p = p.RbC(), depth++) {
            dTA view = frozenRows.get(p);
            if (view != null) { if (view != w) view.jbi(); return; }
        }
    }

    /** A group's internal master channel → the group: part of the group's row (the launcher) belongs to that. */
    private static final Map<Object, zwV> groupMasters = new WeakHashMap<>();

    /** The track a row belongs to, as the track list knows it (null if it isn't a track's row). */
    private static zwV owner(buQ row) {
        Object o = row.ELS();
        if (o instanceof ruS group && group.JJY() != null) groupMasters.put(group.JJY(), group);
        zwV group = o == null ? null : groupMasters.get(o);
        return group != null ? group : o instanceof zwV t ? t : null;
    }

    /** The top part of a group's row widget: the first of the two stacked parts inside its full-size wrappers. */
    private static dve header(dve row) {
        for (dve w = row; w.Wby() > 0; ) {
            dve first = w.n_(0);
            if (first.yiX() < w.yiX() && first.qTC() == 0 && w.Wby() > 1) return first;
            if (first.yiX() != w.yiX()) break;
            w = first;
        }
        return row; // folded: the row is only its own line
    }

    /** The view's rows of pinned tracks, outermost row per track (rows nest: a header row holds a header), top first. */
    private static List<dve> rows(dTA view) {
        Rows c = cache.computeIfAbsent(view, k -> new Rows());
        long now = System.currentTimeMillis();
        if (c.version == Pins.version && now - c.at < 300) return c.rows;
        c.at = now; c.version = Pins.version;
        List<dve> out = new ArrayList<>();
        c.owners = new java.util.HashMap<>();
        List<?> all = view.lYc(buQ.class).toList();
        for (Object o : all) try { owner((buQ) o); } catch (Throwable ignored) {}
        for (Object o : all) {
            buQ row = (buQ) o;
            zwV t;
            try { t = owner(row); } catch (Throwable e) { t = null; }
            if (t == null || !Pins.isPinned(t)) continue;
            boolean nested = false;
            zwV own = t;
            for (dve p = row.RbC(); p != null && p != view; p = p.RbC()) if (p instanceof buQ outer && owner(outer) == own) { nested = true; break; }
            if (nested) continue;
            // A group's row widget holds its tracks too; only its own line is pinned (pin the tracks to hold them).
            dve piece = row.ELS() instanceof ruS ? header(row) : row;
            c.owners.put(piece, t);
            out.add(piece);
        }
        out.sort((a, b) -> {
            try { return Long.compare(a.ihs().hUR(), b.ihs().hUR()); } catch (Throwable e) { return 0; }
        });
        c.rows = out;
        return out;
    }
}
