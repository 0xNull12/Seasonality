/*
 *   Copyright (c) 2026 0xNull
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *   GNU General Public License for more details.
 *
 *   You should have received a copy of the GNU General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.oxnull.seasonality.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Track the duration of the season by world
public class CommandSeasonDuration extends CommandBase {
    private static final List<String> SUBS = Arrays.asList("show", "mode", "year", "season", "subphase", "random", "reset");
    private static final List<String> MODES = Arrays.asList("DEFAULT", "YEAR_LENGTH", "PER_SEASON", "PER_SUBPHASE", "RANDOM_RANGE");
    private static final List<String> SEASONS = Arrays.asList("spring", "summer", "autumn", "winter");
    @Override public String getName() { 
        return "seasonduration"; 
    }
    @Override public int getRequiredPermissionLevel() { 
        return 2; 
    }
    @Override public String getUsage(ICommandSender s) {
        return "commands.seasonality.seasonduration.usage";
    }
    @Override public List<String> getAliases() { 
        return Collections.singletonList("sduration"); 
    }
    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if(args.length == 0) {
            throw new WrongUsageException(getUsage(sender));
        }

        World world = sender.getEntityWorld();
        String sub = args[0].toLowerCase();
        switch(sub) {
            case "show":
                sender.sendMessage(SeasonDurationService.describe(world));
                return;
            case "mode": {
                if(args.length < 2) {
                    throw new WrongUsageException("/seasonduration mode <" + String.join("|", MODES) + ">");
                }
                String mode = args[1].toUpperCase();
                if(!MODES.contains(mode)) {
                    throw new CommandException("Invalid mode: %s", args[1]);
                }
                SeasonDurationService.setMode(world, mode);
                ok(sender, "commands.seasonality.seasonduration.mode.durationmode.ok", mode);
                return;
            } case "year": {
                if(args.length < 2) {
                    throw new WrongUsageException("/seasonduration year <days>");
                }
                int days = parseInt(args[1], 1, 3650);
                SeasonDurationService.setYearLength(world, days);
                ok(sender, "commands.seasonality.seasonduration.year.ok", days);
                return;
            } case "season": {
                if(args.length < 3) {
                    throw new WrongUsageException("/seasonduration season <" + String.join("|", SEASONS) + "> <days>");
                }
                int idx = seasonIndex(args[1]);
                int days = parseInt(args[2], 1, 3650);
                SeasonDurationService.setSeasonDays(world, idx, days);
                ITextComponent seasonName = new TextComponentTranslation("seasonality.season." + SEASONS.get(idx));
				ok(sender, "commands.seasonality.seasonduration.season.ok", seasonName, days);
                return;
            } case "subphase": {
                if(args.length < 13) {
                    throw new WrongUsageException("/seasonduration subphase <12 values in days>");
                }
                int[] d = new int[12];
                for(int i = 0; i < 12; i++) {
                    d[i] = parseInt(args[i + 1], 1, 3650);
                }
                SeasonDurationService.setSubPhaseDays(world, d);
                ok(sender, "commands.seasonality.seasonduration.subphase.ok");
                return;
            } case "random": {
                if(args.length < 4) {
                    throw new WrongUsageException("/seasonduration random <" + String.join("|", SEASONS) + "> <min> <max>");
                }
                int idx = seasonIndex(args[1]);
                int min = parseInt(args[2], 1, 3650);
                int max = parseInt(args[3], 1, 3650);
                if(min > max) {
                    error("commands.seasonality.seasonduration.random.errormaxthanmin");
                }
                SeasonDurationService.setRandomRange(world, idx, min, max);
                ITextComponent seasonName = new TextComponentTranslation("seasonality.season." + SEASONS.get(idx));
				ok(sender, "commands.seasonality.seasonduration.random.ok", seasonName, min, max);
                return;
            } case "reset":
                SeasonDurationService.reset(world);
                ok(sender, "commands.seasonality.seasonduration.reset.ok");
                return;
            default:
                throw new WrongUsageException(getUsage(sender));
        }
    }

    private static int seasonIndex(String name) throws CommandException {
        int i = SEASONS.indexOf(name.toLowerCase());
        if(i < 0) {
            error("commands.seasonality.seasonduration.seasonIndex", name);
        }
        return i;
    }

    private static void ok(ICommandSender s, String m) {
        s.sendMessage(new TextComponentTranslation(m));
    }

    private static void ok(ICommandSender s, String m, Object... format) {
        s.sendMessage(new TextComponentTranslation(m, format));
    }

    private static void msg(ICommandSender s, String m) {
        s.sendMessage(new TextComponentTranslation(m));
    }

    private static void error(String lang, Object... format) throws CommandException {
        throw new CommandException(lang, format);
    }

    private static void error(String lang) throws CommandException {
        throw new CommandException(lang);
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos) {
        if(args.length == 1) {
            return getListOfStringsMatchingLastWord(args, SUBS);
        }
        if(args.length == 2) {
            if(args[0].equalsIgnoreCase("mode")) {
                return getListOfStringsMatchingLastWord(args, MODES);
            }
            if(args[0].equalsIgnoreCase("season") || args[0].equalsIgnoreCase("random")) {
                return getListOfStringsMatchingLastWord(args, SEASONS);
            }
        }
        return Collections.emptyList();
    }
}
