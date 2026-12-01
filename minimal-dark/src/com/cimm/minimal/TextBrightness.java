package com.cimm.minimal;

import bitwig.obf.iok;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Text brightness (user request, 2026-12-01: "the white text can be a bit harsh"): Bitwig's text colours that come out
 * white or near-white are drawn at a percentage of their brightness instead (100 % = as the theme has them). Only
 * text: icons, the highlight colour, meters and coloured text are left alone, and so is dark text (on bright track
 * and clip colours, or on a light background tone). Changes apply straight away.
 */
final class TextBrightness {
    private TextBrightness() {}

    static final String KEY = "text_brightness";
    static final int[] PERCENT = {100, 95, 90, 85, 80, 75, 70, 65, 60};
    static final String[] LABELS = labels();

    private static String[] labels() {
        String[] l = new String[PERCENT.length];
        for (int i = 0; i < l.length; i++) l[i] = PERCENT[i] + " %" + (PERCENT[i] == 100 ? " (white)" : "");
        return l;
    }

    static volatile int percent = valid(Minimal.STORE.getInt(KEY, 100));

    private static int valid(int p) {
        for (int v : PERCENT) if (v == p) return p;
        return 100;
    }

    /** The dropdown's index for the current setting. */
    static int index() {
        for (int i = 0; i < PERCENT.length; i++) if (PERCENT[i] == percent) return i;
        return 0;
    }

    /** The user picked a brightness: store it, and have Bitwig resolve its text colours again. */
    static void choose(int i) {
        percent = PERCENT[Math.max(0, Math.min(PERCENT.length - 1, i))];
        Minimal.STORE.putInt(KEY, percent);
        Minimal.MOD.log("text brightness " + percent + " %");
        Legible.clear();
        refresh();
        Tone.repaint();
    }

    /** Bitwig's text colours (by the names they're registered with). */
    private static final Map<Object, Boolean> texts = Collections.synchronizedMap(new IdentityHashMap<>());

    static void register(Object colour, String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("text") && !n.contains("contrast") && !n.contains("ink")) texts.put(colour, Boolean.TRUE);
    }

    /** The colour to draw: dimmed when it is one of the text colours and white or near-white. */
    static iok adjust(Object colour, iok value) {
        int p = percent;
        if (p >= 100 || value == null || !texts.containsKey(colour)) return value;
        float r = value.FzB(), g = value.IwV(), b = value.UNj();
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (min < 0.7f || max - min > 0.08f) return value; // not near-white (dark or coloured text): as it is
        float k = p / 100f;
        return new iok(r * k, g * k, b * k, value.hUR());
    }

    /**
     * Bitwig keeps the colours it has resolved and resolves them again only when a theme colour changes: each text
     * colour is set to a hair-different value and straight back (as the background tone does), so all text redraws.
     */
    static void refresh() {
        Object[] cs;
        synchronized (texts) { cs = texts.keySet().toArray(); }
        for (Object o : cs) {
            if (!(o instanceof bitwig.obf.efb c)) continue;
            try {
                iok v = c.iHb();
                if (v == null) continue;
                float a = v.hUR();
                c.Hnt(new iok(v.FzB(), v.IwV(), v.UNj(), a > 0.5f ? a - 0.002f : a + 0.002f));
                c.Hnt(v);
            } catch (Throwable ignored) {}
        }
    }
}
