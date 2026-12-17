package com.oxnull.seasonality.handler.client;

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.api.season.SeasonalityAPI;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.Queue;

public class SeasonColorRefreshHandler {
    private AnnualSeason.SubPhase lastPhase;
    private final Queue<ChunkPos> pending = new ArrayDeque<>();
    private static final int CHUNK_PER_TICK = 6;
    private static final int MAX_PENDING = 512;
    private int lastDimension = Integer.MIN_VALUE;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        EntityPlayer player = mc.player;
        if(world == null || player == null) {
            lastPhase = null;
            return;
        }

        onDimensionChange(player.dimension);
        AnnualSeason.SubPhase phase = SeasonalityAPI.getTemporalState(world).getSubPhase();

        if(lastPhase != null && phase != lastPhase) {
            addLoadedChunks(world, player);
        }
        lastPhase = phase;

        // Clear the queue little by little
        int budget = CHUNK_PER_TICK;
        while(budget-- > 0 && !pending.isEmpty()) {
            ChunkPos c = pending.poll();
            // mixY = maxY = -1 => vanilla reconstructs the entire column (all 16x16x61 sections)
            world.markBlockRangeForRenderUpdate(
                c.x << 4, -1, c.z << 4, 
                (c.x << 4) + 15, -1, (c.z << 4) + 15
            );
        }
    }

    private void addLoadedChunks(World world, EntityPlayer player) {
        int rd = Math.max(2, mcRenderDistance());
        int pcx = MathHelper.floor(player.posX / 16.0);
        int pcz = MathHelper.floor(player.posZ / 16.0);
        for (int dx = -rd; dx <= rd; dx++) {
            for (int dz = -rd; dz <= rd; dz++) {
                int cx = pcx + dx, cz = pcz + dz;
                Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
                if (chunk != null && chunk.isLoaded()) {
                    ChunkPos pos = new ChunkPos(cx, cz);
                    if (pending.size() < MAX_PENDING && !pending.contains(pos)) {
                        pending.add(pos);
                    }
                }
            }
        }
    }
    
    public void onDimensionChange(int dim) {
        if(dim != lastDimension) {
            pending.clear();
            lastDimension = dim;
        }
    }

    private int mcRenderDistance() {
        GameSettings gs = Minecraft.getMinecraft().gameSettings;
        return gs.renderDistanceChunks;
    }
}
