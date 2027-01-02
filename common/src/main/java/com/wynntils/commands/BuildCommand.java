/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.commands.Command;
import com.wynntils.models.abilitytree.type.SavableAbilityTree;
import com.wynntils.models.aspects.type.SavableAspectSet;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.character.type.SavableTomeSet;
import com.wynntils.screens.queryprogress.QueryProgressScreen;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.services.loadout.type.LoadoutType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderResult;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.ErrorOr;
import java.net.URI;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public class BuildCommand extends Command {
    @Override
    public String getCommandName() {
        return "build";
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> getCommandBuilder(
            LiteralArgumentBuilder<CommandSourceStack> base, CommandBuildContext context) {
        return base.then(Commands.literal("export").executes(this::exportBuild)).executes(this::syntaxError);
    }

    private int exportBuild(CommandContext<CommandSourceStack> context) {
        if (!Models.WorldState.onWorld()) {
            return fail(context, "command.wynntils.build.notOnWorld");
        }
        if (!Services.WynnBuilder.hasData()) {
            return fail(context, "service.wynntils.wynnBuilder.dataNotAvailable");
        }

        Screen progressScreen = QueryProgressScreen.create(
                Component.translatable("command.wynntils.build.title"),
                Component.translatable("command.wynntils.build.reading"),
                3,
                this::readBuildAndSendLink);
        // Delay is needed to prevent chat screen overwriting the new screen
        Managers.TickScheduler.scheduleLater(() -> McUtils.setScreen(progressScreen), 2);
        return 1;
    }

    private void readBuildAndSendLink(QueryProgressScreen progressScreen) {
        readBuild(progressScreen, loadout -> {
            progressScreen.finish();
            sendLink(loadout);
        });
    }

    private void readBuild(QueryProgressScreen progressScreen, Consumer<Loadout> onComplete) {
        readSkillPointsAndTomes(
                progressScreen,
                (skillPoints, tomes) -> readAbilityTree(
                        progressScreen,
                        abilityTree -> readAspects(
                                progressScreen,
                                aspects -> onComplete.accept(new Loadout(
                                        "",
                                        LoadoutType.BUILD,
                                        skillPoints,
                                        tomes,
                                        abilityTree,
                                        aspects.orElse(null),
                                        false)))));
    }

    private void readSkillPointsAndTomes(
            QueryProgressScreen progressScreen, BiConsumer<SavableSkillPointSet, SavableTomeSet> onComplete) {
        Models.SkillPoint.populateSkillPoints(
                error -> onReadingFailed(progressScreen, error),
                () -> progressScreen.completeStep(() -> onComplete.accept(
                        Models.SkillPoint.getCurrentSkillPointsAndItems(), Models.Character.getCurrentTomeSet())));
    }

    private void readAbilityTree(QueryProgressScreen progressScreen, Consumer<SavableAbilityTree> onComplete) {
        Models.AbilityTree.readCurrentAbilityTree(
                progressScreen::setStatus,
                error -> onReadingFailed(progressScreen, error),
                abilityTree -> progressScreen.completeStep(() -> onComplete.accept(abilityTree)));
    }

    private void readAspects(QueryProgressScreen progressScreen, Consumer<Optional<SavableAspectSet>> onComplete) {
        Models.Aspect.readCurrentAspects(
                progressScreen::setStatus,
                error -> onReadingFailed(progressScreen, error),
                aspects -> progressScreen.completeStep(() -> onComplete.accept(aspects)));
    }

    private void sendLink(Loadout loadout) {
        ErrorOr<WynnBuilderResult<URI>> errorOrResult = Services.WynnBuilder.encodeLoadout(loadout);
        if (errorOrResult.hasError()) {
            McUtils.sendErrorToClient(errorOrResult.getError());
            return;
        }

        URI link = errorOrResult.getValue().value();
        McUtils.sendWynntilsPrefixMessage(Component.translatable("command.wynntils.build.exported")
                .withStyle(ChatFormatting.GREEN)
                .append(" ")
                .append(Component.translatable("command.wynntils.build.clickHere")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.UNDERLINE)
                        .withStyle(style -> style.withClickEvent(new ClickEvent.OpenUrl(link)))));
        errorOrResult.getValue().warnings().forEach(this::sendWarning);
    }

    private void onReadingFailed(QueryProgressScreen progressScreen, String error) {
        progressScreen.fail(I18n.get("command.wynntils.build.readingFailed", error));
    }

    private void sendWarning(String warning) {
        McUtils.sendWynntilsPrefixMessage(Component.literal(warning).withStyle(ChatFormatting.YELLOW));
    }

    private int fail(CommandContext<CommandSourceStack> context, String translationKey) {
        context.getSource().sendFailure(Component.translatable(translationKey).withStyle(ChatFormatting.RED));
        return 0;
    }

    private int syntaxError(CommandContext<CommandSourceStack> context) {
        context.getSource().sendFailure(Component.literal("Missing argument").withStyle(ChatFormatting.RED));
        return 0;
    }
}
