/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.consumers.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.wynntils.core.persisted.Translatable;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public abstract class Command implements Translatable {
    public abstract String getCommandName();

    protected List<String> getAliases() {
        return List.of();
    }

    public String getDescription() {
        return getTranslation("description");
    }

    @Override
    public String getTypeName() {
        return "Command";
    }

    protected abstract LiteralArgumentBuilder<CommandSourceStack> getCommandBuilder(
            LiteralArgumentBuilder<CommandSourceStack> base, CommandBuildContext context);

    protected static <T> RequiredArgumentBuilder<CommandSourceStack, T> argument(String name, ArgumentType<T> type) {
        // Build the RequiredArgumentBuilder directly rather than using Commands.argument() to fix commands not working
        // when used with Fabric
        // API
        // https://github.com/FabricMC/fabric-api/blob/013e6114992cf78077009dda3988b3c56a1a44b8/fabric-command-api-v2/src/main/java/net/fabricmc/fabric/mixin/command/CommandsMixin.java#L57-L60
        return RequiredArgumentBuilder.argument(name, type);
    }

    public final List<LiteralArgumentBuilder<CommandSourceStack>> getCommandBuilders(CommandBuildContext context) {
        return Stream.concat(
                        Stream.of(Commands.literal(getCommandName())),
                        getAliases().stream().map(Commands::literal))
                .map(base -> getCommandBuilder(base, context))
                .toList();
    }
}
