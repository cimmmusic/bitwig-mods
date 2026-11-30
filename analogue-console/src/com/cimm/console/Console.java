package com.cimm.console;

import bitwig.obf.aYO; // the mixer panel
import bitwig.obf.bDB; // what a mixer column's sections are built from
import bitwig.obf.bDq; // the mixer's left column (the section names)
import bitwig.obf.bDy; // one column of the mixer: its sections, top to bottom
import bitwig.obf.dAd; // Bitwig's button
import bitwig.obf.dWb; // a vertical or horizontal group of widgets
import bitwig.obf.dXs; // a mixer section's shared size and visibility
import bitwig.obf.dXx; // a mixer section wrapped in its dXs
import bitwig.obf.dve; // a widget
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mixer: Analogue Console. An Analogue Mode button in the mixer's toolbar gives every track an Analogue Channel Strip
 * (an FX Layer of Bitwig's own devices) and shows its controls in a Console section of the mixer, above Sends.
 * All of the mod's hooks are here (BML puts them in one class).
 */
public final class Console {
    static final Bml.Mod MOD = Bml.mod("analogue-console");
    private Console() {}

    private static final Set<String> once = ConcurrentHashMap.newKeySet();
    static void logOnce(String what, Throwable t) { if (once.add(what)) { if (t == null) MOD.log(what); else MOD.log(what + " failed", t); } }

    // ------------------------------------------------------------------------------------------------ toolbar button

    private static final ThreadLocal<aYO> toolbarMixer = new ThreadLocal<>();

    /** The mixer whose toolbar is being built. */
    @Hook(id = "toolbar-mixer", target = aYO.class, method = "lHt()Ldve;", at = At.ENTRY)
    public static void toolbarMixer(@bml.api.This aYO mixer) { toolbarMixer.set(mixer); }

    /** The mixer toolbar (a column of button pairs): Analogue Mode is added at the end, as Bitwig makes its buttons. */
    @Hook(id = "toolbar-button", target = aYO.class, method = "lHt()Ldve;", at = At.WRAP_RETURN)
    public static dve toolbarButton(@bml.api.Return dve bar) {
        aYO mixer = toolbarMixer.get();
        toolbarMixer.remove();
        try {
            if (mixer != null && bar instanceof dWb column) {
                dAd b = mixer.cfM("mixer.svg", (bitwig.obf.AQw) Mode.value(mixer), (bitwig.obf.AQw) null); // icon, value, (no enabled state)
                // a row of its own at the top of the column: the rows are only two buttons wide (a third was cut off)
                column.a_(dWb.cfM(3, new dve[] {b}), 0);
                String rows = "";
                try { rows = column.jl_().size() + " rows"; } catch (Throwable ignored) {}
                logOnce("Analogue Mode button added to the mixer toolbar (" + rows + ")", null);
            }
        } catch (Throwable t) { MOD.log("toolbar button failed", t); }
        return bar;
    }

    // ------------------------------------------------------------------------------------------------ console section

    /** The column being built: [column, context, mixer, sections]. */
    private static final ThreadLocal<Object[]> column = new ThreadLocal<>();

    @Hook(id = "column-start", target = bDy.class, method = "cfM(Lcom/bitwig/flt/document/core/iface/kWY;LaYO;LbDB;Z)V", at = At.ENTRY)
    public static void columnStart(@bml.api.This bDy col, @bml.api.Arg(0) Object context, @bml.api.Arg(1) aYO mixer, @bml.api.Arg(2) bDB sections) {
        column.set(new Object[] {col, context, mixer, sections});
    }

    /**
     * Bitwig wraps each section in its group and adds it to the column; at the Sends section (the 7th) the Console
     * section is added first, so it sits just above Sends. Only when the group really is the Sends group.
     */
    @Hook(id = "console-section", target = bDy.class, method = "cfM(Lcom/bitwig/flt/document/core/iface/kWY;LaYO;LbDB;Z)V",
          at = At.REPLACE_CALL, callOwner = dXx.class, call = "cfM(Ldve;LdXs;)LdXx;", occurrence = 7)
    public static dXx consoleSection(dve sends, dXs group) {
        Object[] c = column.get();
        try {
            if (c != null) {
                bDy col = (bDy) c[0];
                aYO mixer = (aYO) c[2];
                if (group != mixer.tB1()) { logOnce("console section: the 7th section isn't Sends; not added", null); }
                else {
                    dve row;
                    if (c[3] instanceof bDq names) row = names.cfM("Console"); // the left column: the section's name, as Bitwig's
                    else row = Cells.Row.create((com.bitwig.flt.document.core.iface.kWY) c[1], mixer);
                    // capped height: the strip scrolls in its pane, the mixer below isn't pushed down, other sections keep theirs
                    try { row.MRY(new CapHeight(mixer)); } catch (Throwable t) { logOnce("console height", t); }
                    col.HL(dXx.cfM(row, Mode.group(mixer)));
                    logOnce("console section added", null);
                }
            }
        } catch (Throwable t) { MOD.log("console section failed", t); }
        return dXx.cfM(sends, group);
    }
}
