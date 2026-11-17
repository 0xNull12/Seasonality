package com.oxnull.seasonality.compat.weather2;

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.core.Seasonality;
import com.oxnull.seasonality.config.Weather2Config;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Seasonal modifiers for Weather2 Remastered
 */
public class Weather2SeasonalBridge {
    private static final String API   = "net.mrbt0907.weather2.api.WeatherAPI";
    private static final String CWIND = "net.mrbt0907.weather2.config.ConfigWind";
    private AnnualSeason lastSeason;
    private boolean warned = false;
    private Double baseWindMin, baseWindMax;
    private int gustCooldown = 0;
    // lastAppliedGust, lastFactor
    private final java.util.Map<Integer, float[]> gustState = new java.util.HashMap<>();

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if(event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        if(!Weather2Compat.isLoaded()) return;
        AnnualSeason season = Weather2Compat.season(event.world);
        if(season == null || season == lastSeason) return;
        lastSeason = season;
        try {
            applyWind(event.world);
            applyStorms(event.world);
        } catch (Throwable t) {
            if(!warned) {
                warned = true;
                Seasonality.LOGGER.warn("[Seasonality-Weather2Compat] The seasonal reference value could not be applied: {}", t.toString());
            }
        }
        if(--gustCooldown <= 0) {
            gustCooldown = 10;
            applyGusts(event.world);
        }
    }

    // seasonal wind
    private void applyWind(World world) throws Exception {
        float factor = Weather2Compat.windFactor(world);
        Class<?> cw = Class.forName(CWIND);
        if(baseWindMin == null) baseWindMin = readNumeric(cw, "windSpeedMin");
        if(baseWindMax == null) baseWindMax = readNumeric(cw, "windSpeedMax");

        writeNumeric(cw, "windSpeedMin", baseWindMin * factor);
        writeNumeric(cw, "windSpeedMax", baseWindMax * factor);
        Object manager = manager(world);
        if (manager != null) {
            Object wm = manager.getClass().getField("windManager").get(manager);
            if (wm != null) {
                Field f = wm.getClass().getDeclaredField("nextWindRefresh");
                f.setAccessible(true);
                f.setLong(wm, 0L);
            }
        }
    }

    // Stages of Seasonal Storms and Tornadoes
    private void applyStorms(World world) throws Exception {
        float factor = Weather2Compat.stormFactor(world);
        Class<?> api = Class.forName(API);
        api.getMethod("refreshStages").invoke(null);
        scaleList(api.getMethod("getTornadoStageList").invoke(null), factor);
        scaleList(api.getMethod("getHurricaneStageList").invoke(null), factor);
    }

    @SuppressWarnings("unchecked")
    private void scaleList(Object list, float factor) throws Exception {
        if (list == null) return;
        Map<String, Object[]> map = (Map<String, Object[]>) list.getClass().getMethod("toMap").invoke(list);
        Method clear = list.getClass().getMethod("clear");
        Method add = list.getClass().getMethod("add", String.class, Object[].class);
        clear.invoke(list);
        for(Map.Entry<String, Object[]> e : map.entrySet()) {
            Object[] vals = e.getValue().clone();
            for(int i = 0; i < vals.length; i++) {
                if (vals[i] instanceof Number) vals[i] = ((Number) vals[i]).floatValue() * factor;
            }
            add.invoke(list, e.getKey(), vals);
        }
    }
    
    // Intensifies gusts based on the season
    private void applyGusts(World world) {
        float factor = Weather2Compat.gustFactor(world);
        try {
            Object manager = manager(world);
            if(manager == null) return;
            Object wm = manager.getClass().getField("windManager").get(manager);
            if(wm == null) return;

            java.lang.reflect.Field f = wm.getClass().getField("windSpeedGust");
            float current = f.getFloat(wm);
            int dim = world.provider.getDimension();
            float[] st = gustState.computeIfAbsent(dim, k -> new float[]{Float.NaN, 1.0F});
            float lastApplied = st[0], lastFactor = st[1];

            float base;
            if(Float.isNaN(lastApplied) || current != lastApplied) {
                base = current;
            } else {
                base = lastApplied / lastFactor;
            }

            float scaled = base * factor;
            f.setFloat(wm, scaled);
            st[0] = scaled;
            st[1] = factor;
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Seasonality.LOGGER.warn("[Seasonality-Weather2Compat] Cannot access Gust's internal data: {}", t.toString());
            }
        }
    }

    private Object manager(World world) throws Exception {
        return Class.forName(API).getMethod("getManager", World.class).invoke(null, world);
    }

    private double readNumeric(Class<?> c, String name) throws Exception {
        Field f = c.getField(name);
        return ((Number) f.get(null)).doubleValue();
    }

    private void writeNumeric(Class<?> c, String name, double value) throws Exception {
        Field f = c.getField(name);
        Class<?> t = f.getType();
        if(t == float.class)       f.setFloat(null, (float) value);
        else if(t == double.class) f.setDouble(null, value);
        else if(t == int.class)    f.setInt(null, (int) value);
    }
}
