package com.oxnull.seasonality.handler.client;

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.api.season.SeasonalityAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayDeque;
import java.util.Queue;

public class SeasonColorRefreshHandler {
    private AnnualSeason.SubPhase lastPhase;
    private final Queue<long[]> pending = new ArrayDeque<>();
    private static final int CHUNK_PER_TICK = 6;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        EntityPlayer player = mc.player;
        if(world == null || player == null) {
            lastPhase = null;
            pending.clear();
            return;
        }

        AnnualSeason.SubPhase phase = SeasonalityAPI.getTemporalState(world).getSubPhase();

        if(lastPhase != null && phase != lastPhase) {
            queueLoadedChunks(world, player);
        }
        lastPhase = phase;

        // Clear the queue little by little
        int budget = CHUNK_PER_TICK;
        while(budget-- > 0 && !pending.isEmpty()) {
            long[] c = pending.poll();
            int cx = (int) (c[0] >> 32);
            int cz = (int) c[1];
            // mixY = maxY = -1 => vanilla reconstructs the entire column (all 16x16x61 sections)
            world.markBlockRangeForRenderUpdate(cx << 4, -1, cz << 4, (cx << 4) + 15, -1, (cz << 4) + 15);
        }
    }

    private void queueLoadedChunks(WorldClient world, EntityPlayer player) {
        pending.clear();
        int rd = Math.max(2, mcRenderDistance());
        int pcx = MathHelper.floor(player.posX / 16.0);
        int pcz = MathHelper.floor(player.posZ / 16.0);
        for(int dx = -rd; dx <= rd; dx++) {
            for(int dz = -rd; dz <= rd; dz++) {
                int cx = pcx + dx, cz = pcz + dz;
                Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
                if(chunk != null && chunk.isLoaded()) {
                    pending.add(new long[]{ ((long) cx << 32), cz });
                }
            }
        }
    }

    private int mcRenderDistance() {
        GameSettings gs = Minecraft.getMinecraft().gameSettings;
        return gs.renderDistanceChunks;
    }
}
