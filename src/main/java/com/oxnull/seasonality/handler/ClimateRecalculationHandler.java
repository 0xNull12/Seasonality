/*
 * Copyright (C) 2026 0xNull
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 */
package com.oxnull.seasonality.handler;

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.api.season.SeasonalityAPI;
import com.oxnull.seasonality.config.BiomeClimateRegistry;
import com.oxnull.seasonality.config.ClimateConfig;
import com.oxnull.seasonality.config.TemporalConfig;
import com.oxnull.seasonality.core.Seasonality;
import com.oxnull.seasonality.data.ChunkTimestampTracker;
import com.oxnull.seasonality.season.SeasonalityASMHelper;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ClimateRecalculationHandler {
    private static final Queue<Chunk> recalculationQueue = new ConcurrentLinkedQueue<>();
    private static final ConcurrentHashMap<String, Long> trackedPlayerChunks = new ConcurrentHashMap<>();
    private static final Set<Chunk> queuedChunks = ConcurrentHashMap.newKeySet();
    private int recalculationCooldown = 0;
    private boolean isRecalculationEnabled(World world) {
        return !world.isRemote && world.provider.getDimension() == 0 && ClimateConfig.general.shouldRecalculateSnow;
    }

    private int getRecalculationIntervalTicks() {
        int delayMinutes = ClimateConfig.general.timeToRecalculateSnow;
        if(delayMinutes <= 0) {
            return 200;
        }
        return Math.max(200, delayMinutes * 60 * 20); 
    }

    private int getDelayMinutes() {
        int delay = ClimateConfig.general.timeToRecalculateSnow;
        return Math.max(0, delay);
    }

    @SubscribeEvent
	public void onWorldTick(TickEvent.WorldTickEvent event) {
		if (event.phase != TickEvent.Phase.END || event.side != Side.SERVER) return;
		World world = event.world;
		if (!isRecalculationEnabled(world)) return;

		if (--recalculationCooldown <= 0) {
			recalculationCooldown = getRecalculationIntervalTicks();
			checkPlayerMovement(world);
		}
		if (recalculationQueue.isEmpty()) return;

		int budget = Math.max(1, ClimateConfig.general.chunksPerTick);
		int processed = 0;
		int maxAttempts = recalculationQueue.size();
		int attempts = 0;
		AnnualSeason.SubPhase subPhase = SeasonalityAPI.getTemporalState(world).getSubPhase();
		while(processed < budget && attempts < maxAttempts && !recalculationQueue.isEmpty()) {
			attempts++;
			Chunk chunk = recalculationQueue.poll();
			if(chunk == null) {
				continue;
			}
			queuedChunks.remove(chunk);

			if(chunk.unloadQueued || !chunk.isLoaded()) {
				continue;
			}

			if(!areNeighborsLoaded(world.getChunkProvider(), chunk)) {
				continue;
			}
			processChunk(world, chunk, subPhase);
			ChunkTimestampTracker.setChunkTimeStamp(chunk, currentTimeMinutes());
			processed++;
		}
	}

    private void scheduleChunksAroundPlayer(World world, int centerX, int centerZ, int currentTime) {
        int radius = 5;
        int delay = getDelayMinutes();
        for(int x = -radius; x <= radius; x++) {
            for(int z = -radius; z <= radius; z++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(centerX + x, centerZ + z);
                if(chunk != null && chunk.isLoaded() && needsRecalculation(chunk, currentTime, delay)) {
                    if(queuedChunks.add(chunk)) {
                        recalculationQueue.offer(chunk);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onChunkLoaded(ChunkEvent.Load event) {
        World world = event.getWorld();
        if (!isRecalculationEnabled(world)) return;
        Chunk chunk = event.getChunk();
        int now = currentTimeMinutes();
        int delay = getDelayMinutes();
        enqueueIfNeeded(chunk, now, delay);
        IChunkProvider provider = world.getChunkProvider();
        enqueueIfNeeded(provider.getLoadedChunk(chunk.x - 1, chunk.z), now, delay);
        enqueueIfNeeded(provider.getLoadedChunk(chunk.x + 1, chunk.z), now, delay);
        enqueueIfNeeded(provider.getLoadedChunk(chunk.x, chunk.z - 1), now, delay);
        enqueueIfNeeded(provider.getLoadedChunk(chunk.x, chunk.z + 1), now, delay);
    }

    private boolean needsRecalculation(Chunk chunk, int currentTime, int delayMinutes) {
        if(delayMinutes <= 0) {
            return true;
        }
        int lastRecalc = ChunkTimestampTracker.getChunkTimeStamp(chunk);
        if (lastRecalc == 0) return true;
        return (currentTime - lastRecalc) >= delayMinutes;
    }

    private static int currentTimeMinutes() {
        return (int) (System.currentTimeMillis() / 60000L);
    }

    private void checkPlayerMovement(World world) {
        int currentTimeMinutes = (int) (System.currentTimeMillis() / 60000L);
        Set<String> currentPlayerNames = new HashSet<>();
        for (EntityPlayer player : world.playerEntities) {
            String name = player.getName();
            currentPlayerNames.add(name);
            
            int chunkX = MathHelper.floor(player.posX / 16.0D);
            int chunkZ = MathHelper.floor(player.posZ / 16.0D);
            long currentChunkKey = ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);

            Long lastChunkKey = trackedPlayerChunks.get(name);
            if (lastChunkKey == null || lastChunkKey != currentChunkKey) {
                trackedPlayerChunks.put(name, currentChunkKey);
                scheduleChunksAroundPlayer(world, chunkX, chunkZ, currentTimeMinutes);
            }
        }
        
        trackedPlayerChunks.keySet().removeIf(name -> !currentPlayerNames.contains(name));
    }

    private boolean processChunk(World world, Chunk chunk, AnnualSeason.SubPhase subPhase) {
		int baseX = chunk.x << 4;
		int baseZ = chunk.z << 4;
		IChunkProvider provider = world.getChunkProvider();
		byte[] biomeIds = chunk.getBiomeArray();
		BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
		boolean changed = false;
		for(int x = 0; x < 16; ++x) {
			for(int z = 0; z < 16; ++z) {
				Biome biome = Biome.getBiomeForId(biomeIds[(z << 4) | x] & 255);
				if(biome == null) continue;

				mutablePos.setPos(baseX + x, 0, baseZ + z);
				BlockPos precipPos = chunk.getPrecipitationHeight(mutablePos);
				BlockPos downPos = precipPos.down();
                float temp = SeasonalityASMHelper.getFloatTemperature(subPhase, biome, precipPos);
                if(temp >= 0.15F && !world.canBlockFreezeWater(precipPos.down())) {
                    continue;
                }

                if(world.canBlockFreezeWater(downPos)) {
                    if(!TemporalConfig.weather.generateIce) { 
                        if(world.getBlockState(downPos).getBlock() == Blocks.ICE) {
                            world.setBlockState(downPos, Blocks.WATER.getDefaultState(), 2);
                        }
                    } else {
                        changed |= world.setBlockState(downPos, Blocks.ICE.getDefaultState(), 2);
                    }
                }

                if(world.canSnowAt(precipPos, true)) {
                    if(!TemporalConfig.weather.disableSeasonalSnow && !BiomeClimateRegistry.isSeasonalSnowDisabled(biome)) {
                        changed |= world.setBlockState(precipPos, Blocks.SNOW_LAYER.getDefaultState(), 2);
                    }
                }
				if(SeasonalityASMHelper.getFloatTemperature(subPhase, biome, precipPos) >= 0.15F) {
					if(chunk.getBlockState(downPos).getBlock() == Blocks.ICE) {
						changed |= world.setBlockState(downPos, Blocks.WATER.getDefaultState(), 2);
					}
					if(chunk.getBlockState(precipPos).getBlock() == Blocks.SNOW_LAYER) {
						changed |= world.setBlockState(precipPos, Blocks.AIR.getDefaultState(), 2);
					}
				}
			}
		}
		return changed;
	}
	
	private static boolean neighborsLoaded(IChunkProvider provider, Chunk chunk, int x, int z) {
		if (x == 0  && provider.getLoadedChunk(chunk.x - 1, chunk.z) == null) return false;
		if (x == 15 && provider.getLoadedChunk(chunk.x + 1, chunk.z) == null) return false;
		if (z == 0  && provider.getLoadedChunk(chunk.x, chunk.z - 1) == null) return false;
		if (z == 15 && provider.getLoadedChunk(chunk.x, chunk.z + 1) == null) return false;
		return true;
	}

    private static boolean areNeighborsLoaded(IChunkProvider provider, Chunk chunk) {
        return provider.getLoadedChunk(chunk.x - 1, chunk.z) != null && provider.getLoadedChunk(chunk.x + 1, chunk.z) != null
            && provider.getLoadedChunk(chunk.x, chunk.z - 1) != null && provider.getLoadedChunk(chunk.x, chunk.z + 1) != null;
    }

    private void enqueueIfNeeded(Chunk chunk, int currentTime, int delay) {
        if(chunk != null && chunk.isLoaded() && !chunk.unloadQueued && needsRecalculation(chunk, currentTime, delay)) {
            if(queuedChunks.add(chunk)) {
                recalculationQueue.offer(chunk);
            }
        }
    }

    @SubscribeEvent
	public void onWorldUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
		if(!event.getWorld().isRemote && event.getWorld().provider.getDimension() == 0) {
			recalculationQueue.clear();
			queuedChunks.clear();
			trackedPlayerChunks.clear();
		}
	}

    @SubscribeEvent
    public void playerJoined(PlayerEvent.PlayerLoggedInEvent event) {
        World world = event.player.world;
        if (!isRecalculationEnabled(world)) return;
        
        Seasonality.LOGGER.debug("Seasonality: Player {} joined, scheduling chunk recalculation", event.player.getName());
        
        int chunkX = MathHelper.floor(event.player.posX / 16.0D);
        int chunkZ = MathHelper.floor(event.player.posZ / 16.0D);
        scheduleChunksAroundPlayer(world, chunkX, chunkZ, (int) (System.currentTimeMillis() / 60000L));
    }

    @SubscribeEvent
    public void playerLeft(PlayerEvent.PlayerLoggedOutEvent event) {
        trackedPlayerChunks.remove(event.player.getName());
    }

    private boolean shouldMelt(World world, BlockPos pos, AnnualSeason.SubPhase subPhase) {
        Biome biome = world.getBiome(pos);
        return SeasonalityASMHelper.getFloatTemperature(subPhase, biome, pos) >= 0.15F;
    }
}
