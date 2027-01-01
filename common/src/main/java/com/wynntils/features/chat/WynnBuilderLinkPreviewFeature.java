/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.chat;

import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.text.StyledTextPart;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.mc.extension.ItemStackTemplateExtension;
import com.wynntils.services.wynnbuilder.WynnBuilderService;
import com.wynntils.services.wynnbuilder.type.WynnBuilderLinkItemStack;
import java.net.URI;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.CHAT)
public class WynnBuilderLinkPreviewFeature extends Feature {
    public WynnBuilderLinkPreviewFeature() {
        super(ProfileDefault.ENABLED);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onChatReceived(ChatMessageEvent.Edit event) {
        event.setMessage(event.getMessage().map(WynnBuilderLinkPreviewFeature::addTooltip));
    }

    private static StyledTextPart addTooltip(StyledTextPart part) {
        // Wynncraft splits long links over multiple lines, only the click event has the complete link
        if (!(part.getPartStyle().getClickEvent() instanceof ClickEvent.OpenUrl(URI uri))) return part;

        String link = uri.toString();
        if (!WynnBuilderService.LINK_PATTERN.matcher(link).matches()) return part;

        return part.withStyle(style -> style.withHoverEvent(createHoverEvent(link)));
    }

    private static HoverEvent createHoverEvent(String link) {
        ItemStackTemplate itemStackTemplate = new ItemStackTemplate(Items.STONE);
        ((ItemStackTemplateExtension) (Object) itemStackTemplate)
                .wynntils$setFakeItemStack(new WynnBuilderLinkItemStack(link));
        return new HoverEvent.ShowItem(itemStackTemplate);
    }
}
