package com.cimm.minimal;

import bitwig.obf.iok;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Text brightness (user request, 2026-12-01: "the white text can be a bit harsh"): Bitwig's text colours that come out
 * white or near-white are drawn at a percentage of their brightness instead (100 % = as the theme has them), tinted
 * with the theme's hue rather than grey. Only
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
        Tone.refreshAll(); // the toolbar's text colours aren't named as text: everything resolves again
        Tone.repaint();
    }

    /** Bitwig's text colours (by the names they're registered with). */
    private static final Map<Object, Boolean> texts = Collections.synchronizedMap(new IdentityHashMap<>());
    /** Every colour's name (lower case), for the toolbar's text, whose colours aren't named as text. */
    private static final Map<Object, String> names = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final java.util.regex.Pattern NOT_TEXT =
            java.util.regex.Pattern.compile(".*(icon|selection|stroke|line|background|marker|meter|waveform|cursor|progress|led|fill|frame|shadow|knob).*");

    static void register(Object colour, String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        names.put(colour, n);
        if (n.contains("text") && !n.contains("contrast") && !n.contains("ink")) texts.put(colour, Boolean.TRUE);
    }

    /**
     * The colour to draw: dimmed when it is white or near-white text, either one of Bitwig's text colours or, in the
     * top bar (the transport's Bar, Time, tempo...: user, 2026-12-01), any near-white colour that isn't an icon's or
     * a line's. Dimmed toward the theme's hue (user: not grey): the Look's background hue, or the highlight's on a
     * neutral Look, a little more of it the dimmer the text.
     */
    static iok adjust(Object colour, iok value) {
        int p = percent;
        if (p >= 100 || value == null) return value;
        float r = value.FzB(), g = value.IwV(), b = value.UNj();
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (min < 0.7f || max - min > 0.08f) return value; // not near-white (dark or coloured): as it is
        if (!texts.containsKey(colour) && !toolbarText(colour)) return value;
        float k = p / 100f;
        float[] rgb = tinted(k * (r + g + b) / 3f, 1 - k);
        return new iok(rgb[0], rgb[1], rgb[2], value.hUR());
    }

    private static boolean toolbarText(Object colour) {
        String n = names.get(colour);
        if (n == null || NOT_TEXT.matcher(n).matches()) return false;
        try { return Minimal.askingWidget() instanceof bitwig.obf.dve w && Minimal.inToolbar(w); } catch (Throwable t) { return false; }
    }

    /** A light colour of the given lightness with the theme's hue, its saturation growing with how much it's dimmed. */
    static float[] tinted(float lightness, float dimmed) {
        float hue = Tone.sat != 0 ? ((Tone.hue % 360) + 360) % 360 / 360f : Minimal.highlightHue();
        if (hue < 0) return new float[] {lightness, lightness, lightness};
        float s = Math.min(0.32f, dimmed * 0.8f);
        // HSL to RGB
        float q = lightness < 0.5f ? lightness * (1 + s) : lightness + s - lightness * s, pp = 2 * lightness - q;
        return new float[] {channel(pp, q, hue + 1 / 3f), channel(pp, q, hue), channel(pp, q, hue - 1 / 3f)};
    }

    private static float channel(float p, float q, float t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1 / 6f) return p + (q - p) * 6 * t;
        if (t < 1 / 2f) return q;
        if (t < 2 / 3f) return p + (q - p) * (2 / 3f - t) * 6;
        return p;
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
