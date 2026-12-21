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
package com.oxnull.seasonality.handler.season;

import com.oxnull.seasonality.api.season.AnnualSeason;
import com.oxnull.seasonality.api.season.ITemporalState;
import com.oxnull.seasonality.api.season.SeasonalityAPI;
import com.oxnull.seasonality.config.BiomeClimateRegistry;
import com.oxnull.seasonality.config.ClimateConfig;
import com.oxnull.seasonality.config.TemporalConfig;
import com.oxnull.seasonality.season.SeasonalityASMHelper;

import net.minecraft.block.Block;
import net.minecraft.block.BlockIce;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Iterator;

public class StochasticClimateHandler {
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if(event.phase != TickEvent.Phase.END || event.side != Side.SERVER) return;

        WorldServer world = (WorldServer) event.world;
        if (!TemporalConfig.isDimensionWhitelisted(world.provider.getDimension())) return;

        ITemporalState state = SeasonalityAPI.getTemporalState(world);
        AnnualSeason.SubPhase subPhase = state.getSubPhase();
        AnnualSeason season = subPhase.getParentSeason();

        if(TemporalConfig.weather.changeWeatherFrequency) {
            handleWeatherChanges(world, season);
        }

        boolean melting = season != AnnualSeason.WINTER;
        boolean accumulating = ClimateConfig.general.enableSnowAccumulation && !TemporalConfig.weather.disableSeasonalSnow;
        if(!melting && !accumulating) {
            return;
        }

        int meltChance;
        switch (subPhase) {
            case EARLY_SPRING:
                meltChance = 16;
                break;
            case MID_SPRING:
                meltChance = 12;
                break;
            case LATE_SPRING:
                meltChance = 8;
                break;
            default:
                meltChance = 4;
                break;
        }
        int accumChance = Math.max(1, ClimateConfig.general.snowAccumulationChance);
        int maxLayers = Math.max(1, Math.min(8, ClimateConfig.general.maxSnowLayers));

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Iterator<Chunk> iterator = world.getPersistentChunkIterable(world.getPlayerChunkMap().getChunkIterator());
        while(iterator.hasNext()) {
            Chunk chunk = iterator.next();
            if(chunk == null || !chunk.isLoaded() || chunk.unloadQueued) {
                continue;
            }
            boolean tryMelt = melting && world.rand.nextInt(meltChance) == 0;
            boolean tryAccumulate = accumulating && world.rand.nextInt(accumChance) == 0;
            if(!tryMelt && !tryAccumulate) {
                continue;
            }
            int baseX = chunk.x << 4;
            int baseZ = chunk.z << 4;
            int off = world.rand.nextInt(256);
            int px = baseX + (off & 15);
            int pz = baseZ + ((off >> 4) & 15);
            pos.setPos(px, 0, pz);
            Biome biome = chunk.getBiome(pos, world.getBiomeProvider());
            if (!BiomeClimateRegistry.isAffectedBySeasons(biome)) {
                continue;
            }

            int topY = chunk.getPrecipitationHeight(pos).getY();
            if (topY <= 0) {
                continue;
            }
            pos.setPos(px, topY, pz);
            float temperature = SeasonalityASMHelper.getFloatTemperature(world, biome, pos);
            if(temperature >= 0.15F) {
                if(tryMelt) {
                    meltAt(world, chunk, pos, topY);
                }
            } else if(tryAccumulate) {
                accumulateAt(world, chunk, pos, state, biome, maxLayers);
            }
        }
    }

    private void meltAt(WorldServer world, Chunk chunk, BlockPos.MutableBlockPos pos, int topY) {
        IBlockState topState = chunk.getBlockState(pos);
        Block topBlock = topState.getBlock();

        if(topBlock == Blocks.SNOW_LAYER) {
            int layers = topState.getValue(BlockSnow.LAYERS);
            if(ClimateConfig.general.gradualSnowMelt && layers > 1) {
                world.setBlockState(pos, topState.withProperty(BlockSnow.LAYERS, layers - 1), 2);
            } else {
                world.setBlockToAir(pos);
            }
            return;
        }
        if(topBlock == Blocks.ICE) {
            ((BlockIce) Blocks.ICE).turnIntoWater(world, pos);
            return;
        }
        if(!topState.isOpaqueCube() && topY - 1 >= 0) {
            pos.setPos(pos.getX(), topY - 1, pos.getZ());
            if (chunk.getBlockState(pos).getBlock() == Blocks.ICE) {
                ((BlockIce) Blocks.ICE).turnIntoWater(world, pos);
            }
        }
    }

    private void accumulateAt(WorldServer world, Chunk chunk, BlockPos pos, ITemporalState state, Biome biome, int maxLayers) {
        if(BiomeClimateRegistry.isSeasonalSnowDisabled(biome)) {
            return;
        }
        IBlockState current = chunk.getBlockState(pos);
        Block block = current.getBlock();
        if(block == Blocks.SNOW_LAYER) {
            int layers = current.getValue(BlockSnow.LAYERS);
            if(layers < maxLayers) {
                world.setBlockState(pos, current.withProperty(BlockSnow.LAYERS, layers + 1), 2);
            }
        } else if(block.isAir(current, world, pos) && SeasonalityASMHelper.canSnowAtInSeason(world, pos, true, state)) {
            world.setBlockState(pos, Blocks.SNOW_LAYER.getDefaultState(), 2);
        }
    }

    private void handleWeatherChanges(WorldServer world, AnnualSeason season) {
        if (season == AnnualSeason.WINTER) {
            if (world.getWorldInfo().isThundering()) world.getWorldInfo().setThundering(false);
            if (!world.getWorldInfo().isRaining() && world.getWorldInfo().getRainTime() > 36000) {
                world.getWorldInfo().setRainTime(world.rand.nextInt(24000) + 12000);
            }
        } else if (season == AnnualSeason.SPRING) {
            if (!world.getWorldInfo().isRaining() && world.getWorldInfo().getRainTime() > 96000) {
                world.getWorldInfo().setRainTime(world.rand.nextInt(84000) + 12000);
            }
        } else if (season == AnnualSeason.SUMMER) {
            if (!world.getWorldInfo().isThundering() && world.getWorldInfo().getThunderTime() > 36000) {
                world.getWorldInfo().setThunderTime(world.rand.nextInt(24000) + 12000);
            }
        }
    }
}
