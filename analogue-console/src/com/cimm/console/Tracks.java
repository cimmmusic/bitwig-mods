package com.cimm.console;

import bitwig.obf.xJo; // a track (instrument, audio, hybrid, group, effect, master)
import com.bitwig.flt.document.core.master.g2L; // a project
import com.bitwig.ramona.core.oDc; // a project object (path, parent)
import com.bitwig.ramona.core.zjj; // walks a project's objects of one class

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Tracks: their device chain, their project, every track of a project. */
final class Tracks {
    private Tracks() {}

    private static final Map<Object, Object> chains = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * The track's own device chain: the object among the track's getters whose path in the project ends in
     * "/device_chain" (as Clip FX found: the plainly named getter gives a detached copy), else the parent of its first
     * device. Cached per track.
     */
    static Object chain(xJo track) {
        if (track == null) return null;
        Object cached = chains.get(track);
        if (cached == NONE) return null;
        if (cached != null && Strip.alive(cached)) return cached;
        Object found = null;
        try { found = track.KAS(); } catch (Throwable t) { Console.logOnce("track chain", t); } // the track's device chain
        if (found != null && !path(found).endsWith("/device_chain")) {
            Console.logOnce("track chain: unexpected path " + path(found), null);
            found = null;
        }
        chains.put(track, found != null ? found : NONE); // a track without one isn't asked again
        return found;
    }

    private static final Object NONE = new Object();

    static g2L project(Object o) {
        for (Object x = o; x != null; x = parent(x)) if (x instanceof g2L p) return p;
        return null;
    }

    /** Every track of the project (groups' members, effect tracks and the master included). */
    static List<xJo> all(g2L project) {
        List<xJo> out = new ArrayList<>();
        try { zjj.MRY(project, xJo.class, null, o -> { if (real((xJo) o)) out.add((xJo) o); }); } catch (Throwable t) { Console.logOnce("listing tracks", t); }
        return out;
    }

    /** Not one of Bitwig's internal tracks (the empty placeholder, the preview used while dragging something in). */
    static boolean real(xJo track) {
        String p = path(track);
        return !p.contains("dummy_") && !p.contains("preview");
    }

    /** A track that gets a strip: not the master and not an FX (return) track (user, 2026-11-30). */
    static boolean eligible(xJo track) {
        String p = path(track);
        return real(track) && !p.contains("effect_tracks") && !p.endsWith("master_track");
    }

    static String name(xJo track) {
        String p = path(track);
        int i = p.lastIndexOf('/');
        return i >= 0 ? p.substring(i + 1) : p;
    }

    static Object parent(Object o) { try { return o instanceof oDc d ? d.J_() : null; } catch (Throwable t) { return null; } }
    static String path(Object o) { try { return o instanceof oDc d && d.J_() != null ? d.veO() : ""; } catch (Throwable t) { return ""; } }
}
