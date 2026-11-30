package com.cimm.console;

/**
 * The channel strip, from the user's HTML spec (an 87 x 529 px strip, drawn at 2x): titles bold, knob names regular
 * (the theme's font, white), knobs 23 x 20 grown 10 %, the Clip square 8 x 8 #FFDC00, a vertical gradient
 * #333333 -> #1D1D1D and faint dividers. Knob rows are centred in the channel; tops come from the spec.
 */
final class Layout {
    private Layout() {}

    /** The HTML spec is 1x; Bitwig shows it at 2x (user, 2026-11-30): every spec number is multiplied by X. */
    static final double X = 2;
    static final long W = (long) (87 * X), H = (long) (529 * X); // Output and Clip: title, knob and name on one line
    static final double BG_X = 2 * X;
    static final int BG_TOP = 0x333333, BG_BOTTOM = 0x1D1D1D;
    /** Knobs and text 10 % bigger than the spec (user, 2026-11-30); knobs grow about their centres. */
    static final double GROW = 1.1;
    static final double LABEL_UP = 1; // knob names one font size bigger than the spec (user, 2026-11-30)
    static final long KNOB_W = Math.round(23 * X * GROW), KNOB_H = Math.round(20 * X * GROW);
    /** Bitwig's fonts come out about twice the size asked for when painted here (measured: 16 px asked, ~30 seen). */
    static final double TEXT_FIX = 0.5;
    static final double TITLE_PX = 8 * X * TEXT_FIX * GROW, LABEL_PX = 6 * X * TEXT_FIX * GROW; // spec: titles 8 px bold, names 6 px
    static final double TITLE_X = 10 * X;
    static final int CLIP_ON = 0xFFDC00, CLIP_OFF = 0x4A4A4A;
    static final double SQUARE = 8 * X;
    /** The Clip square sits just after the "Clip" title, vertically centred on it (its click area: the Clip row's left place). */
    static final double SQUARE_GAP = 4 * X, SQUARE_Y = 500.5 * X;
    /** Knob rows are centred in the channel; two knobs keep this space between them (the design's 20 px, less growth). */
    static final double PAIR_GAP = 20 * X - 23 * X * (GROW - 1);

    /** A divider (1 px, #919191 at 30 %). */
    record Divider(double y, boolean strong) { Divider { y *= X; } }
    static final Divider[] DIVIDERS = {
        new Divider(65, false), new Divider(128, false), new Divider(191, false),
        new Divider(293, false), new Divider(433, false), new Divider(481, false),
    };

    record Title(String text, double top) { Title { top *= X; } }
    static final Title[] TITLES = {
        new Title("Input / Trim", 8), new Title("Filters", 73), new Title("Saturation", 136), new Title("EQ", 199),
        new Title("Compressor", 301), new Title("Output", 451), new Title("Clip", 499),
    };

    /** A knob: its left and top, its name, where the name starts (left, top) and its size, and what it controls. */
    record Knob(double left, double top, String label, double labelLeft, double labelTop, double labelPx, Cell.Role role) {
        Knob {
            left = left * X - 23 * X * (GROW - 1) / 2; top = top * X - 20 * X * (GROW - 1) / 2; // grown about its centre
            labelLeft *= X; labelTop = labelTop * X + 20 * X * (GROW - 1) / 2; // the name stays just under the bigger knob
            labelPx = (labelPx + LABEL_UP) * X * TEXT_FIX * GROW; // names one font size up (user)
        }
    }

    static Cell.Role r(String label, int device, String id) { return new Cell.Role(label, device, id, null); }
    static Cell.Role like(String label, int device, String words) { return new Cell.Role(label, device, null, words); }

    static final Knob[] KNOBS = {
        new Knob(10, 26, "Gain", 14, 47, 7, r("Gain", 0, "contents/amplitude")),
        new Knob(10, 89, "HPF", 16, 111, 6, r("HPF", Strip.FILTERS, "contents/freq1")),
        new Knob(53, 89, "LPF", 59, 111, 6, r("LPF", Strip.FILTERS, "contents/freq2")),
        new Knob(10, 152, "Drive", 14, 174, 6, r("Drive", Strip.SAT, "contents/drive")),
        new Knob(53, 152, "Colour", 57, 174, 6, r("Colour", Strip.SAT, "contents/ratio_skew")),
        new Knob(10, 215, "High", 16, 237, 6, r("High", 3, "contents/gain4")),
        new Knob(53, 215, "High Mid", 52, 237, 6, r("High Mid", 3, "contents/gain3")),
        new Knob(10, 254, "Low Mid", 11, 276, 6, r("Low Mid", 3, "contents/gain2")),
        new Knob(53, 254, "Low", 59, 276, 6, r("Low", 3, "contents/gain1")),
        new Knob(10, 317, "Thrs", 16, 339, 6, r("Thrs", 4, "contents/threshold")),
        new Knob(53, 317, "Ratio", 58, 339, 6, r("Ratio", 4, "contents/ratio")),
        new Knob(10, 356, "Att", 18, 378, 6, like("Att", 4, "attack")),
        new Knob(53, 356, "Rel", 60, 378, 6, like("Rel", 4, "release")),
        new Knob(10, 394, "Make up", 10, 416, 6, r("Make up", 4, "contents/makeup")),
        new Knob(53, 443, "Gain", 58, 465, 6, r("Gain", 5, "contents/amplitude")),
        new Knob(53, 491, "Clip", 59, 513, 6, r("Clip", 6, "contents/clip")),
    };

    /** The Console section's height in the mixer: the strip scrolls inside it (user: don't push everything down). */
    static final long VIEW_H = 600; // its own fixed window, the strip scrolls in it (like the Devices cells)

    /** Channels are widened to the strip while Analogue Mode is on (put back when it goes off). */
    static final int CHANNEL_W = (int) W;
}
