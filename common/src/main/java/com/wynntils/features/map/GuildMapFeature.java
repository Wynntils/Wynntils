/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.map;

import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.ExternalConfigurationScreen;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.consumers.features.properties.RegisterKeyBind;
import com.wynntils.core.keybinds.KeyBind;
import com.wynntils.core.keybinds.KeyBindDefinition;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.screens.maps.GuildMapScreen;
import com.wynntils.screens.maps.MainMapScreen;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.type.PointerType;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;

@ConfigCategory(Category.MAP)
public class GuildMapFeature extends Feature implements ExternalConfigurationScreen {
    @Persisted
    public final Config<PointerType> pointerType = new Config<>(PointerType.ARROW);

    @Persisted
    public final Config<CustomColor> pointerColor = new Config<>(new CustomColor(1f, 1f, 1f, 1f));

    @Persisted
    public final Config<Boolean> showQueueTime = new Config<>(true);

    @Persisted
    public final Config<Boolean> showPredictedDefences = new Config<>(true);

    @Persisted
    public final Config<Boolean> showPredictedBonuses = new Config<>(true);

    @Persisted
    public final Config<Boolean> showPredictedStats = new Config<>(true);

    @RegisterKeyBind
    public final KeyBind openGuildMapKeybind = KeyBindDefinition.OPEN_GUILD_MAP.create(this::openGuildMap);

    public GuildMapFeature() {
        super(
                new ProfileDefault.Builder()
                        .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.LITE, ConfigProfile.MINIMAL)
                        .build(),
                List.of(ConfigDependency.functionality(Models.Territory.territorySource)));
    }

    private void openGuildMap() {
        // If the current screen is already the map, and we get this event, this means we are holding the keybind
        // and should signal that we should close when the key is not held anymore.
        if (McUtils.screen() instanceof GuildMapScreen guildMapScreen) {
            guildMapScreen.setHoldingMapKey(true);
            return;
        } else if (McUtils.screen() instanceof MainMapScreen mainMapScreen) {
            mainMapScreen.changeToGuildMap();
            return;
        }

        McUtils.setScreen(GuildMapScreen.create());
    }

    @Override
    public Screen getExternalConfigurationScreen(Screen previousScreen) {
        return GuildMapScreen.create(previousScreen);
    }
}
