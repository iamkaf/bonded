package com.iamkaf.bonded.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
/*import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IntegerArgument;
*///?} else if >=1.21.2 {
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
//?} else {
/*import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
*///?}

import java.util.function.Predicate;

/** Command permissions and number arguments. From 26.4, commands accept only Minecraft's own argument types. */
final class CommandCompat {
    private CommandCompat() {
    }

    static Predicate<CommandSourceStack> gamemasters() {
        //? if >=26.4 {
        /*return Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);
        *///?} else if >=1.21.2 {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
        //?} else {
        /*return source -> source.hasPermission(2);
        *///?}
    }

    //? if >=26.4 {
    /*static ArgumentType<Integer> integer() {
        return IntegerArgument.integer();
    }

    static ArgumentType<Integer> integer(int min) {
        return IntegerArgument.integer(min);
    }

    static int getInteger(CommandContext<?> context, String name) {
        return IntegerArgument.getInteger(context, name);
    }

    static ArgumentType<Double> doubleArg(double min, double max) {
        return DoubleArgument.doubleArg(min, max);
    }

    static double getDouble(CommandContext<?> context, String name) {
        return DoubleArgument.getDouble(context, name);
    }
    *///?} else {
    static ArgumentType<Integer> integer() {
        return IntegerArgumentType.integer();
    }

    static ArgumentType<Integer> integer(int min) {
        return IntegerArgumentType.integer(min);
    }

    static int getInteger(CommandContext<?> context, String name) {
        return IntegerArgumentType.getInteger(context, name);
    }

    static ArgumentType<Double> doubleArg(double min, double max) {
        return DoubleArgumentType.doubleArg(min, max);
    }

    static double getDouble(CommandContext<?> context, String name) {
        return DoubleArgumentType.getDouble(context, name);
    }
    //?}
}
