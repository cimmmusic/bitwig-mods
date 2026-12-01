package com.cimm.minimal;

import bitwig.obf.iok;

/**
 * Loop colour (user, 2026-12-01): the colour of the transport's loop icon while the loop is on, and of the loop range
 * in the timeline. Mint as before, the highlight colour, or one of the highlight presets. Changes apply straight away.
 */
final class LoopColour {
    private LoopColour() {}

    static final String KEY = "loop_colour";
    static final int MINT = 0, HIGHLIGHT = 1;
    static final String[] LABELS;
    private static final int[] RGB;

    static {
        java.util.List<String> l = new java.util.ArrayList<>(java.util.List.of("Mint (default)", "Highlight colour"));
        java.util.List<Integer> c = new java.util.ArrayList<>(java.util.List.of(0x3BE8B0, 0));
        for (int i = 1; i < Minimal.CUSTOM; i++) {
            if (Minimal.LABELS[i].equals("Mint")) continue;
            l.add(Minimal.LABELS[i]);
            c.add(Minimal.RGB[i]);
        }
        LABELS = l.toArray(new String[0]);
        RGB = c.stream().mapToInt(Integer::intValue).toArray();
    }

    static int index() { return Math.max(0, Math.min(LABELS.length - 1, Minimal.STORE.getInt(KEY, MINT))); }

    /** The loop's colour now. */
    static iok colour() {
        int i = index();
        if (i == HIGHLIGHT) {
            iok h = Minimal.highlightColour();
            if (h != null) return h;
            i = MINT;
        }
        int rgb = RGB[i];
        return new iok((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
    }

    static void choose(int i) {
        Minimal.STORE.putInt(KEY, Math.max(0, Math.min(LABELS.length - 1, i)));
        Minimal.MOD.log("loop colour " + LABELS[index()]);
        refresh();
        Tone.repaint();
    }

    /** The loop range's painter colour takes the current loop colour (it notifies the timeline). */
    static void refresh() {
        try { Minimal.loopRangeColour(colour()); } catch (Throwable t) { Minimal.MOD.log("loop colour refresh failed", t); }
    }
}
