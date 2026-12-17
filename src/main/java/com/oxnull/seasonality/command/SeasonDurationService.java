package com.oxnull.seasonality.command;

import com.oxnull.seasonality.api.season.ITemporalState;
import com.oxnull.seasonality.api.season.SeasonalityAPI;
import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.handler.season.TemporalManager;
import com.oxnull.seasonality.season.ScheduledCalendar;
import com.oxnull.seasonality.season.TemporalCalendar;
import com.oxnull.seasonality.season.TemporalSavedData;
import com.oxnull.seasonality.season.duration.DurationMode;
import com.oxnull.seasonality.season.duration.DurationSettings;
import com.oxnull.seasonality.season.duration.AnnualSchedule;

import net.minecraft.world.World;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

// Changes in Duration by world
public final class SeasonDurationService {
    private SeasonDurationService() {}
    public static void setMode(World w, String mode)       { apply(w, "mode", mode, null); }
    public static void setYearLength(World w, int days)     { apply(w, "year", null, new int[]{days}); }
    public static void setSeasonDays(World w, int i, int d) { apply(w, "season", null, new int[]{i, d}); }
    public static void setSubPhaseDays(World w, int[] d)    { apply(w, "subphase", null, d); }
    public static void setRandomRange(World w, int i, int mn, int mx) { apply(w, "random", null, new int[]{i, mn, mx}); }
    public static void reset(World w)                       { apply(w, "reset", null, null); }
    private static void apply(World w, String op, String sArg, int[] nums) {
        if(w.isRemote) return;
        TemporalSavedData data = TemporalManager.getTemporalSavedData(w);
        DurationSettings next = new DurationSettings();
        next.copyFrom(data.getSettings());
        switch(op) {
            case "mode":
                next.mode = DurationMode.parse(sArg);
                break;
            case "year":
                next.yearLengthDays = nums[0];
                next.mode = DurationMode.YEAR_LENGTH;
                break;
            case "season":
                next.seasonDays[nums[0]] = nums[1];
                if (next.mode == DurationMode.DEFAULT) next.mode = DurationMode.PER_SEASON;
                break;
            case "subphase":
                System.arraycopy(nums, 0, next.subPhaseDays, 0, DurationSettings.SUBPHASES);
                next.mode = DurationMode.PER_SUBPHASE;
                break;
            case "random":
                next.randomMin[nums[0]] = nums[1];
                next.randomMax[nums[0]] = nums[2];
                next.mode = DurationMode.RANDOM_RANGE;
                break;
            case "reset":
                next = new DurationSettings();
                break;
            default:
                return;
        }
        next.sanitize();
        data.applySettings(next, TemporalCalendar.ZERO.getDayDuration(), w.rand);
        TemporalManager.sendSeasonUpdate(w);
    }

    public static ITextComponent describe(World w) {
        TemporalSavedData data = TemporalManager.getTemporalSavedData(w);
        DurationSettings s = data.getSettings();
        int dayDuration = Math.max(1, TemporalCalendar.ZERO.getDayDuration());
        data.ensureSchedule(dayDuration, w.rand);
        int yearTicks, remaining;
        AnnualSeason.SubPhase phase;
        if(data.isScheduled()) {
            AnnualSchedule sch = data.getSchedule();
            yearTicks = (int) sch.totalTicks();
            remaining = (int) sch.remainingInPhase(data.seasonCycleTicks);
            phase = AnnualSeason.SubPhase.VALUES[sch.phaseIndexAt(data.seasonCycleTicks)];
        } else {
            TemporalCalendar cal = new TemporalCalendar(data.seasonCycleTicks);
            yearTicks = cal.getCycleDuration();
            remaining = cal.getSubPhaseDuration() - (data.seasonCycleTicks % cal.getSubPhaseDuration());
            phase = cal.getSubPhase();
        }

        int mcDays = remaining / dayDuration;
        int mcHours = (int) ((remaining % dayDuration) * 24L / dayDuration);

        ITextComponent phaseName = new TextComponentTranslation("commands.seasonality.phase." + phase.name().toLowerCase());
		return new TextComponentTranslation(
			"commands.seasonality.seasonduration.show",
			s.mode.name(),
			(yearTicks / dayDuration),
			phaseName,
			mcDays,
			mcHours
		);
    }
}
