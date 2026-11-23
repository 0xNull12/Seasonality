package com.oxnull.seasonality.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Per-world season duration control. */
public class CommandSeasonDuration extends CommandBase {

    private static final List<String> SUBS = Arrays.asList(
            "show", "mode", "year", "season", "subphase", "random", "reset");
    private static final List<String> MODES = Arrays.asList(
            "DEFAULT", "YEAR_LENGTH", "PER_SEASON", "PER_SUBPHASE", "RANDOM_RANGE");
    private static final List<String> SEASONS = Arrays.asList("spring", "summer", "autumn", "winter");

    @Override public String getName() { return "seasonduration"; }

    @Override public int getRequiredPermissionLevel() { return 2; }

    @Override public String getUsage(ICommandSender s) {
        return "/seasonduration <show|mode|year|season|subphase|random|reset> ...";
    }

    @Override public List<String> getAliases() { return Collections.singletonList("sduration"); }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        World world = sender.getEntityWorld();
        String sub = args[0].toLowerCase();

        switch (sub) {
            case "show":
                msg(sender, SeasonDurationService.describe(world));
                return;
            case "mode": {
                if (args.length < 2) throw new WrongUsageException("/seasonduration mode <" + String.join("|", MODES) + ">");
                String mode = args[1].toUpperCase();
                if (!MODES.contains(mode)) throw new CommandException("Modo inválido: %s", args[1]);
                SeasonDurationService.setMode(world, mode);
                ok(sender, "Modo de duración: " + mode);
                return;
            }
            case "year": {
                if (args.length < 2) throw new WrongUsageException("/seasonduration year <días>");
                int days = parseInt(args[1], 1, 3650);
                SeasonDurationService.setYearLength(world, days);
                ok(sender, "Año completo = " + days + " días");
                return;
            }
            case "season": {
                if (args.length < 3) throw new WrongUsageException("/seasonduration season <" + String.join("|", SEASONS) + "> <días>");
                int idx = seasonIndex(args[1]);
                int days = parseInt(args[2], 1, 3650);
                SeasonDurationService.setSeasonDays(world, idx, days);
                ok(sender, SEASONS.get(idx) + " = " + days + " días");
                return;
            }
            case "subphase": {
                if (args.length < 13) throw new WrongUsageException("/seasonduration subphase <12 valores en días>");
                int[] d = new int[12];
                for (int i = 0; i < 12; i++) d[i] = parseInt(args[i + 1], 1, 3650);
                SeasonDurationService.setSubPhaseDays(world, d);
                ok(sender, "12 sub-fases actualizadas");
                return;
            }
            case "random": {
                if (args.length < 4) throw new WrongUsageException("/seasonduration random <" + String.join("|", SEASONS) + "> <min> <max>");
                int idx = seasonIndex(args[1]);
                int min = parseInt(args[2], 1, 3650);
                int max = parseInt(args[3], 1, 3650);
                if (min > max) throw new CommandException("min no puede ser mayor que max");
                SeasonDurationService.setRandomRange(world, idx, min, max);
                ok(sender, SEASONS.get(idx) + " aleatorio entre " + min + " y " + max + " días");
                return;
            }
            case "reset":
                SeasonDurationService.reset(world);
                ok(sender, "Duraciones restablecidas a DEFAULT");
                return;
            default:
                throw new WrongUsageException(getUsage(sender));
        }
    }

    private static int seasonIndex(String name) throws CommandException {
        int i = SEASONS.indexOf(name.toLowerCase());
        if (i < 0) throw new CommandException("Estación inválida: %s", name);
        return i;
    }

    private static void ok(ICommandSender s, String m) {
        s.sendMessage(new TextComponentString(TextFormatting.GREEN + "[Seasonality] " + TextFormatting.RESET + m));
    }

    private static void msg(ICommandSender s, String m) {
        s.sendMessage(new TextComponentString(TextFormatting.AQUA + m));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender,
                                          String[] args, @Nullable BlockPos pos) {
        if (args.length == 1) return getListStringsMatchingLastWord(args, SUBS);
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("mode"))   return getListStringsMatchingLastWord(args, MODES);
            if (args[0].equalsIgnoreCase("season") || args[0].equalsIgnoreCase("random"))
                return getListStringsMatchingLastWord(args, SEASONS);
        }
        return Collections.emptyList();
    }
}
