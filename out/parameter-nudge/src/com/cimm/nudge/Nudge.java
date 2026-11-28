package com.cimm.nudge;

import bitwig.obf.aot; // the base of every parameter control (knob, slider, value field, button)
import bitwig.obf.dpl; // Bitwig's input dispatcher (mouse and keyboard events of a window)
import bitwig.obf.drX; // what a mouse press is handled by
import bitwig.obf.dve; // a widget
import bitwig.obf.eoT; // a key-pressed event
import bitwig.obf.eoV; // key codes
import bitwig.obf.eoW; // modifier keys held
import bitwig.obf.hSh; // a numeric parameter (plain value, range, undoable set)
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import java.lang.ref.WeakReference;

/**
 * Parameters: Arrow Key Nudge.
 *
 * Click any parameter control (device knob, mixer fader, modulator amount, value field...) to select it; Up and Down
 * then move its value a step at a time, Shift+Up/Down the smallest step. Clicking anything that isn't a parameter (or pressing Escape) lets go of
 * it, and the arrow keys do what Bitwig normally does again. Arrows with Cmd, Ctrl or Alt always go to Bitwig.
 *
 * Two hooks, both in Bitwig's input dispatcher (dpl):
 * - on a real mouse-button press Bitwig asks the press handler for its widget (drX.jP_()); that widget, or the
 *   nearest parameter control above it, becomes the selection;
 * - every key-pressed event passes through dpl.cfM(eoy); Up/Down are taken there while a parameter is selected,
 *   everything else is passed on untouched.
 */
public final class Nudge {
    static final Bml.Mod MOD = Bml.mod("parameter-nudge");

    /** The selected parameter's model and the control it was clicked on (weak: a closed device lets go of them). */
    private static WeakReference<Object> model = new WeakReference<>(null);
    private static WeakReference<dve> control = new WeakReference<>(null);
    private static int logs;

    private Nudge() {}

    // ------------------------------------------------------------------ hooks

    /** A mouse button went down on a widget: select the parameter under it, or let go of the selection. */
    @Hook(id = "mouse-press", target = dpl.class, method = "cfM(LeoZ;)V", at = At.REPLACE_CALL,
          callOwner = drX.class, call = "jP_()Ldve;", occurrence = 2) // the 1st is inside an assert: never runs
    public static dve pressed(drX handler) {
        dve widget = handler.jP_();
        try { select(widget); } catch (Throwable t) { MOD.log("selecting failed", t); }
        return widget;
    }

    /** A key went down: Up/Down nudge the selected parameter; anything else goes on to Bitwig. */
    @Hook(id = "key-press", target = dpl.class, method = "cfM(Leoy;)V", at = At.REPLACE_CALL,
          callOwner = dpl.class, call = "cfM(LeoT;)V", occurrence = 1)
    public static void keyPressed(dpl input, eoT e) {
        boolean used = false;
        try { used = key(e); } catch (Throwable t) { MOD.log("nudging failed", t); }
        if (!used) input.cfM(e);
    }

    // ------------------------------------------------------------------ selection

    static void select(dve widget) {
        Object found = null;
        dve at = null;
        int depth = 0;
        for (dve w = widget; w != null && depth < 6; w = w.RbC(), depth++) { // the widget or one of its parents
            if (w instanceof aot c && supported(c.BDm())) { found = c.BDm(); at = w; break; } // BDm: the control's model
        }
        Object before = model.get();
        model = new WeakReference<>(found);
        control = new WeakReference<>(at);
        if (found != null && found != before && logs++ < 20) MOD.log("selected '" + name(found) + "' (" + found.getClass().getName() + ")");
    }

    static boolean supported(Object m) {
        return m instanceof hSh || m instanceof bitwig.obf.zKO || m instanceof bitwig.obf.Qe;
    }

    // ------------------------------------------------------------------ keys

    static boolean key(eoT e) {
        Object m = model.get();
        if (m == null) return false;
        Object key = e.IwV(), plain = e.wGc(); // the key, and the key without layout modifiers
        if (key == eoV.ZCF || plain == eoV.ZCF) { clear(); return false; } // Escape: let go, Bitwig still gets it
        int dir = isKey(key, plain, eoV.MLK, eoV.pYg) ? 1 : isKey(key, plain, eoV.urM, eoV.JJY) ? -1 : 0; // Up / Down (also numpad)
        if (dir == 0) return false;
        eoW mods = e.TMF(); // modifiers held
        if (mods != null && (mods.Hnt() || mods.FzB() || mods.IwV())) return false; // Ctrl, Cmd or Alt: Bitwig's shortcut
        dve c = control.get();
        if (c != null && !c.Pfd()) { clear(); return false; } // the control isn't showing any more
        boolean fine = mods != null && mods.cfM(); // Shift: the smallest step
        return Steps.nudge(m, dir, fine);
    }

    private static boolean isKey(Object key, Object plain, Object a, Object b) {
        return key == a || key == b || plain == a || plain == b;
    }

    static void clear() {
        model = new WeakReference<>(null);
        control = new WeakReference<>(null);
    }

    static String name(Object m) {
        try { if (m instanceof bitwig.obf.uN3 u) return u.fFs(); } catch (Throwable ignored) {} // the parameter's name
        return "parameter";
    }
}
