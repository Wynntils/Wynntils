/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.handlers.tooltip.builders.LoadoutTooltipBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.models.items.FakeItemStack;
import com.wynntils.models.items.WynnItem;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.utils.type.ErrorOr;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class WynnBuilderLinkItemStack extends FakeItemStack {
    private final String link;

    private List<Component> errorLines = List.of();
    private LoadoutTooltipBuilder tooltipBuilder;
    private boolean decoded;

    public WynnBuilderLinkItemStack(String link) {
        super(new WynnItem(), ItemSourceType.ENCODED, "WynnBuilder");
        this.link = link;
    }

    @Override
    public ItemStack copy() {
        return new WynnBuilderLinkItemStack(link);
    }

    @Override
    public List<Component> getWynnTooltip() {
        try {
            if (!decoded) {
                decodeLink();
            }

            return tooltipBuilder == null
                    ? errorLines
                    : tooltipBuilder.getTooltipLines(Models.Character.getClassType());
        } catch (Throwable t) {
            WynntilsMod.error("Failed to create tooltip for " + link, t);

            decoded = true;
            tooltipBuilder = null;
            errorLines = createErrorLines(I18n.get("service.wynntils.wynnBuilder.importFailed"));

            return errorLines;
        }
    }

    private void decodeLink() {
        decoded = Services.WynnBuilder.hasData();

        ErrorOr<WynnBuilderResult<Loadout>> errorOrResult = Services.WynnBuilder.decodeLoadout(link, "");
        if (errorOrResult.hasError()) {
            errorLines = createErrorLines(errorOrResult.getError());
            return;
        }

        WynnBuilderResult<Loadout> result = errorOrResult.getValue();
        tooltipBuilder = Handlers.Tooltip.buildNew(
                result.value(), result.warnings().size(), false, getSourceType(), getSource());
        set(DataComponents.TOOLTIP_STYLE, tooltipBuilder.getTier().getTooltipStyle(false));
    }

    private static List<Component> createErrorLines(String error) {
        return List.of(Component.literal(error).withStyle(ChatFormatting.RED));
    }
}
