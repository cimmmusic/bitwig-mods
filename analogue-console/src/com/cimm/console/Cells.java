package com.cimm.console;

import bitwig.obf.Sas; // a nested chain shown in the mixer (a group's or layer's)
import bitwig.obf.aYO; // the mixer panel
import bitwig.obf.bsu; // the mixer's per-track cell factory (Devices and Sends use one each)
import bitwig.obf.bvV; // a track's cell in a mixer section, with its nested chains
import bitwig.obf.bwB; // the mixer's Devices section row
import bitwig.obf.dve; // a widget
import bitwig.obf.iKU; // a track, as the mixer gets it
import bitwig.obf.xJo; // a track

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Console section: a mixer row built as Bitwig builds its Devices row (bwB), so it scrolls with the other rows
 * and gets one cell per track in the same places; each cell is a {@link Cell}.
 */
final class Cells {
    private Cells() {}

    /** The live cells per track (several mixers can show one track). */
    private static final Map<Cell, xJo> cells = Collections.synchronizedMap(new WeakHashMap<>());

    static void rebind(xJo track) {
        synchronized (cells) { for (Cell c : cells.keySet()) if (c.track == track) try { c.bind(); } catch (Throwable t) { Console.logOnce("rebind", t); } }
    }

    static void rebindAll() {
        synchronized (cells) { for (Cell c : cells.keySet()) try { c.bind(); } catch (Throwable t) { Console.logOnce("rebind", t); } }
    }

    /**
     * A cell's strip in Bitwig's arrow-scrolling view (dTA, as the Sends section and the Devices lists scroll: the
     * mouse wheel, and up / down chevrons when there is more above or below), no taller than the window.
     */
    static dve scroll(dve content, xJo track, aYO mixer) {
        try {
            // made as Bitwig makes its vertical scroll views: FzB(content), then vertical only, then a height rule
            // (dTA.FzB(content, axis) only FINDS a scroll view above a widget: it returned null in dev.32 / 33)
            bitwig.obf.dTA view = bitwig.obf.dTA.FzB(content);
            view.eLY(false);
            view.iHb(true);
            view.E3(false);
            view.MRY(new CapHeight(mixer)); // shrinks to the space the section gets (min 40), at most VIEW_H; the strip scrolls inside
            try { view.a_(new FlexWidth(0, Layout.W)); } catch (Throwable t) { Console.logOnce("strip view width", t); }
            return view;
        } catch (Throwable t) {
            Console.logOnce("strip scroll view", t);
            return Ui.scroll(content, Layout.VIEW_H);
        }
    }

    /** The row: Bitwig's Devices row with our cells instead of device lists. */
    static final class Row extends bwB {
        aYO mixer;

        static Row create(com.bitwig.flt.document.core.iface.kWY context, aYO mixer) {
            Row r = new Row();
            r.mixer = mixer;
            r.MRY(context, mixer); // as bwB.cfM does: initialise, then finish
            r.G_();
            return r;
        }

        // one per kind of track the row shows; each is a track's cell
        @Override public dve UNj(iKU track) { return cell(track); }
        @Override public dve IwV(iKU track) { return cell(track); }
        @Override public dve FzB(iKU track) { return cell(track); }

        private dve cell(iKU track) {
            return bvV.cfM((com.bitwig.flt.document.core.iface.RYd) (Object) track, new Factory(mixer), mixer);
        }
    }

    /** Makes a track's cell; nested chains (open groups, layers) get an empty one. */
    static final class Factory extends bsu {
        final aYO mixer;
        Factory(aYO mixer) { this.mixer = mixer; }

        @Override public dve cfM(iKU t) {
            try {
                if (!(t instanceof xJo track)) return new Ui.Gap(-1, 1);
                if (!Tracks.eligible(track)) { Mode.trackShown(mixer, track); return new Ui.Gap(-1, 1); } // master, FX: no strip
                Cell c = new Cell(track);
                cells.put(c, track);
                Mode.trackShown(mixer, track);
                c.bind();
                return scroll(c.widget, track, mixer);
            } catch (Throwable e) {
                Console.MOD.log("console cell failed", e);
                return new Ui.Gap(-1, 1);
            }
        }
        @Override public dve cfM(Sas s) { return new Ui.Gap(-1, 1); }
        @Override public dve MRY(Sas s) { return new Ui.Gap(-1, 1); }
    }
}
