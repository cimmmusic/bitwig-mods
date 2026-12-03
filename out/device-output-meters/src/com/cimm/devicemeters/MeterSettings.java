package com.cimm.devicemeters;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** Settings > Mods > Devices: Output Meters: what the dB readout shows and how long it holds. */
public final class MeterSettings implements PreferenceProvider {
    static final String[] READINGS = {"Peak", "RMS"};
    static final String[] HOLDS = {"Off", "1 second", "3 seconds"};
    static final long[] HOLD_MS = {0, 1000, 3000};

    static volatile int reading = Meters.MOD.settings().getInt("reading", 0);
    static volatile int hold = Meters.MOD.settings().getInt("hold", 1);

    static boolean rms() { return reading == 1; }
    static long holdMs() { return HOLD_MS[Math.max(0, Math.min(HOLD_MS.length - 1, hold))]; }

    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods");
        Section mine = preferences.section(mods, "device_output_meters", "Devices: Output Meters");
        preferences.dropdown("device_output_meters_reading", "Reading", READINGS)
                   .in(mine)
                   .value(() -> reading, i -> { reading = i; Meters.MOD.settings().putInt("reading", i); Meters.resetHolds(); });
        preferences.dropdown("device_output_meters_hold", "Hold", HOLDS)
                   .in(mine)
                   .value(() -> hold, i -> { hold = i; Meters.MOD.settings().putInt("hold", i); Meters.resetHolds(); });
    }
}
