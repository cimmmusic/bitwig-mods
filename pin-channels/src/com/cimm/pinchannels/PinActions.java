package com.cimm.pinchannels;

import bitwig.obf.ICh; // a selection of document objects
import bitwig.obf.aYp; // an arranger panel
import bitwig.obf.big; // the view's selection object a selection menu opens on
import bitwig.obf.dve; // a widget
import com.bitwig.flt.document.core.master.zwV; // a channel as the arranger lists it: a track or a group
import com.bitwig.flt.document.core.master.ruS; // a group track
import bml.actions.ActionContext;
import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import java.util.ArrayList;
import java.util.List;

/** Track right-click menu: Pin / Unpin Channel or Group (for every selected track). */
public final class PinActions implements ActionProvider {
    public PinActions() {}

    @Override
    public void declare(Actions actions) {
        declare(actions, "cimm_pin_channel", "Pin Channel", false, true);
        declare(actions, "cimm_unpin_channel", "Unpin Channel", false, false);
        declare(actions, "cimm_pin_group", "Pin Group", true, true);
        declare(actions, "cimm_unpin_group", "Unpin Group", true, false);
    }

    /** One menu item. The Group wording shows when every selected track is a group, the Channel wording otherwise. */
    private static void declare(Actions actions, String id, String title, boolean groups, boolean pin) {
        actions.action(id, title)
               .in(Menu.selection("track"))
               .category("mixer")
               .visibleWhen(c -> {
                   List<zwV> selected = tracks(c);
                   return selected.stream().allMatch(t -> t instanceof ruS) == groups
                       && selected.stream().anyMatch(t -> Pins.isPinned(t) != pin);
               })
               .onRun(c -> { for (zwV t : tracks(c)) Pins.pin(t, pin); });
    }

    private static dve rootOf(dve w) { dve r = w; for (dve p = w.RbC(); p != null; p = p.RbC()) r = p; return r; }

    /** The selected tracks (as the VCA mod finds them: the menu's selection, else the arranger's). */
    static List<zwV> tracks(ActionContext context) {
        List<zwV> out = new ArrayList<>();
        ICh selection = null;
        if (context.selection() instanceof big view) selection = view.UNj();
        else if (context.widget() instanceof dve window) {
            Object panel = window.lYc(aYp.class).findFirst().orElse(null);
            if (panel instanceof aYp arranger) selection = arranger.BBT();
        }
        if (selection == null) return out;
        for (Object item : selection.FzB()) if (item instanceof zwV t) out.add(t); // groups included
        return out;
    }
}
