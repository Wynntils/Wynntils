/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.overlays;

import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.consumers.overlays.Overlay;
import com.wynntils.core.consumers.overlays.annotations.RegisterOverlay;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.overlays.ArrowShieldTrackerOverlay;

@ConfigCategory(Category.OVERLAYS)
public class ArrowShieldTrackerOverlayFeature extends Feature {
    @RegisterOverlay
    private final Overlay arrowShieldTrackerOverlay = new ArrowShieldTrackerOverlay();

    /**
     * {@code true} shows the "Arrow Shield:" label in the overlay with the arrow symbols.
     * {@code false} shows only the arrow symbols.
     */
    @Persisted
    public final Config<Boolean> showLabelText = new Config<>(true);

    public ArrowShieldTrackerOverlayFeature() {
        super(ProfileDefault.onlyDefault());
    }
}
