package com.cimm.console;

// Minimal Dark Extension 0.1.0 - https://github.com/cimmmusic/bitwig-mod-extensions/tree/main/minimal-dark-extension
//
// Drop this one file into your mod's source and your mod's own drawing follows Minimal Dark: its Look, background
// tone and highlight colour (live, as the user changes them), its font, and its pill buttons. When Minimal Dark isn't
// on, the same calls give you stock Bitwig's (or any other theme's) colours and fonts, so your mod looks right
// either way. Written against Bitwig 6.1.4's names, like every BML mod; needs BML's bml-api.jar to compile.
//
// Keep it in your own package (the line above): two mods with different versions of the file can't clash.

import bitwig.obf.dve;                  // a widget
import bitwig.obf.iok;                  // a colour
import com.bitwig.graphics.SYo;         // the graphics you paint with

/**
 * Minimal Dark's look for your own widgets. Every call takes the widget you're painting ({@code this} in your
 * paint method) and never throws: if something can't be had, you get a sensible fallback.
 *
 * <pre>
 * &#64;Override public void Hnt(SYo g) {                          // your widget's paint
 *     MinimalDarkExtension.panel(g, this, 0, 0, Sxo(), yiX());   // the theme's panel background
 *     MinimalDarkExtension.pill(g, this, 8, 8, 60, 20, on);      // a button: pill-shaped, the highlight when on
 *     MinimalDarkExtension.text(g, this, "Drive", 14, 22, false); // white Lato text
 * }
 * </pre>
 */
final class MinimalDarkExtension {
    private MinimalDarkExtension() {}

    static final String VERSION = "0.1.0";

    // ------------------------------------------------------------------------------------------- is it on

    private static final bml.api.Bml.Mod MINIMAL = bml.api.Bml.mod("minimal-dark");

    /** Whether Minimal Dark is on in this Bitwig session (with its theme part on). */
    static boolean active() {
        try { MINIMAL.name(); } catch (Throwable notOn) { return false; } // throws when the mod isn't enabled
        try { return MINIMAL.settings().getBoolean("theme_on", true); } catch (Throwable t) { return true; }
    }

    /** Whether Minimal Dark's pill buttons are on (Settings > Mods > Minimal Dark: Buttons). */
    static boolean pills() {
        if (!active()) return false;
        try { return MINIMAL.settings().getBoolean("enabled", true); } catch (Throwable t) { return true; }
    }

    // ------------------------------------------------------------------------------------------- colours

    // Bitwig's names for its theme colours. Minimal Dark recolours these (and follows the user's Look, background
    // tone and highlight colour), so asking for them by name is all it takes. Any name in Bitwig's theme works:
    // see minimal-dark.bte in Minimal Dark for the full list and what each looks like there.
    static final String WINDOW = "Window background";
    static final String PANEL = "Grey 3";
    static final String RAISED = "Grey 6";
    static final String FIELD = "Field background";
    static final String TEXT = "Default text";
    static final String SUBTLE_TEXT = "Subtle Light Text";
    static final String SEPARATOR = "Light Separator Line";
    static final String ACCENT = "Accent (default)";       // the highlight colour
    static final String ACCENT_SUBTLE = "Implicit On (subtle)";
    static final String ON = "Led On";
    static final String OFF = "Led Off";
    static final String KNOB_BODY = "Knob Body";
    static final String KNOB_VALUE = "Knob Value Color";
    static final String WARNING = "Warning";

    /**
     * A theme colour by name, as Bitwig resolves it for this widget (so with Minimal Dark's Look, tone and highlight
     * applied), or {@code fallback} (0xRRGGBB) if the name isn't one of Bitwig's.
     */
    static iok colour(dve widget, String name, int fallback) {
        try {
            bitwig.obf.eeY c = widget.SQN(name); // Bitwig's named colour
            if (c != null) { iok v = c.cfM(widget); if (v != null) return v; }
        } catch (Throwable ignored) {}
        return rgb(fallback);
    }

    static iok window(dve w)     { return colour(w, WINDOW, 0x101010); }
    static iok panel(dve w)      { return colour(w, PANEL, 0x171717); }
    static iok raised(dve w)     { return colour(w, RAISED, 0x242424); }
    static iok field(dve w)      { return colour(w, FIELD, 0x121212); }
    static iok text(dve w)       { return colour(w, TEXT, 0xFFFFFF); }
    static iok subtleText(dve w) { return colour(w, SUBTLE_TEXT, 0x8A8A8A); }
    static iok separator(dve w)  { return colour(w, SEPARATOR, 0x222222); }
    static iok accent(dve w)     { return colour(w, ACCENT, 0xFF5F1F); }
    static iok on(dve w)         { return colour(w, ON, 0xFF5F1F); }
    static iok off(dve w)        { return colour(w, OFF, 0x242424); }

    static iok rgb(int c) { return iok.cfM((c >> 16) & 255, (c >> 8) & 255, c & 255); }

    // ------------------------------------------------------------------------------------------- fonts

    /** The theme's font for this widget: Minimal Dark's Lato (or the font the user picked), else Bitwig's. */
    static com.bitwig.graphics.Hpk font(dve widget, boolean bold) {
        try { return widget.kH_().cfM(face(widget, bold), widget); } catch (Throwable t) { return null; }
    }

    /** The theme font's size in px (what Bitwig's own labels use). */
    static double fontSize(dve widget, boolean bold) {
        try { return face(widget, bold).ODA(); } catch (Throwable t) { return 11; }
    }

    private static bitwig.obf.efu face(dve widget, boolean bold) {
        return bold ? widget.jk_().Ai().wGc() : widget.jk_().Ai().cfM("Default");
    }

    /** How wide a text is in the theme's font. */
    static double textWidth(SYo g, dve widget, String s, boolean bold) {
        try {
            com.bitwig.graphics.Hpk f = font(widget, bold);
            if (f != null) g.cfM(f);
            return g.cfM(s).Hnt();
        } catch (Throwable t) { return s.length() * fontSize(widget, bold) * 0.5; }
    }

    /** Text in the theme's font and text colour, its baseline at y. */
    static void text(SYo g, dve widget, String s, double x, double y, boolean bold) {
        text(g, widget, s, x, y, bold, text(widget));
    }

    static void text(SYo g, dve widget, String s, double x, double y, boolean bold, iok colour) {
        try {
            com.bitwig.graphics.Hpk f = font(widget, bold);
            if (f != null) g.cfM(f);
            g.cfM(x, y, s, colour);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------------------------------- shapes

    /** A flat panel in the theme's panel colour (Minimal Dark has no gradients or outlines). */
    static void panel(SYo g, dve widget, double x, double y, double w, double h) {
        fill(g, x, y, w, h, 0, panel(widget));
    }

    /** A 1 px separator line in the theme's separator colour, from x1 to x2 at y. */
    static void hairline(SYo g, dve widget, double x1, double x2, double y) {
        fill(g, x1, y, x2 - x1, 1, 0, separator(widget));
    }

    /** A button's background: a pill with Minimal Dark's roundness, in the highlight colour when on. */
    static void pill(SYo g, dve widget, double x, double y, double w, double h, boolean on) {
        fill(g, x, y, w, h, radius(g, w, h), on ? on(widget) : raised(widget));
    }

    /**
     * The corner radius Minimal Dark gives a frame of this size: a pill (half the height, times its Roundness) for
     * frames up to its "Up to height", nearly square for anything bigger; Bitwig's small corners when it's off.
     */
    static double radius(SYo g, double w, double h) {
        double scale = 1;
        try { scale = Math.max(1, g.Hnt()); } catch (Throwable ignored) {}
        if (!pills()) return Math.min(3 * scale, Math.min(w, h) / 2);
        int roundness = 80, maxHeight = 32;
        try { roundness = MINIMAL.settings().getInt("roundness", 80); maxHeight = MINIMAL.settings().getInt("max_height", 32); }
        catch (Throwable ignored) {}
        if (h > maxHeight * scale + 0.5) return 0;
        return Math.min(w, h) / 2 * Math.max(0, Math.min(100, roundness)) / 100.0;
    }

    /** A filled rectangle with rounded corners (radius 0 = square). */
    static void fill(SYo g, double x, double y, double w, double h, double r, iok colour) {
        try {
            g.Hnt(colour);
            r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
            if (r <= 0) { g.MRY(x, y, w, h); g.wGc(); return; }
            double q = Math.PI / 2;
            g.MRY(x + r, y);
            g.cfM(x + w - r, y);         g.cfM(x + w - r, y + r, r, -q, 0);
            g.cfM(x + w, y + h - r);     g.cfM(x + w - r, y + h - r, r, 0, q);
            g.cfM(x + r, y + h);         g.cfM(x + r, y + h - r, r, q, 2 * q);
            g.cfM(x, y + r);             g.cfM(x + r, y + r, r, 2 * q, 3 * q);
            g.wGc();
        } catch (Throwable ignored) {}
    }
}
