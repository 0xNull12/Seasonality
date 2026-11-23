package com.oxnull.seasonality.command;

import com.oxnull.seasonality.api.season.ITemporalState;
import com.oxnull.seasonality.api.season.SeasonalityAPI;
import net.minecraft.world.World;

/**
 * TODO: Falta desarrollarlo
 */
public final class SeasonDurationService {
    private SeasonDurationService() {}
    public static void setMode(World w, String mode)        { apply(w, "mode", mode, null); }
    public static void setYearLength(World w, int days)      { apply(w, "year", null, new int[]{days}); }
    public static void setSeasonDays(World w, int i, int d)  { apply(w, "season", null, new int[]{i, d}); }
    public static void setSubPhaseDays(World w, int[] d)     { apply(w, "subphase", null, d); }
    public static void setRandomRange(World w, int i, int mn, int mx) { apply(w, "random", null, new int[]{i, mn, mx}); }
    public static void reset(World w)                        { apply(w, "reset", null, null); }

    public static String describe(World w) {
        ITemporalState st = SeasonalityAPI.getTemporalState(w);
        return "Estacion actual: " + st.getSubPhase()
                + " | día " + st.getDay()
                + " | ticks de ciclo " + st.getCycleTicks();
    }

    private static void apply(World w, String op, String sArg, int[] nums) {
        throw new UnsupportedOperationException("Wire to the duration engine (phases 1–3)");
    }
}
