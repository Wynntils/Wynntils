/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.overlays;

import com.wynntils.core.components.Managers;
import com.wynntils.core.consumers.overlays.OverlayPosition;
import com.wynntils.core.consumers.overlays.OverlaySize;
import com.wynntils.core.consumers.overlays.TextOverlay;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.features.overlays.ArrowShieldTrackerOverlayFeature;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.VerticalAlignment;

public class ArrowShieldTrackerOverlay extends TextOverlay {
    private static final String ARROW_SYMBOL = " ⬈"; // leading space is on purpose

    private static final String TEMPLATE = ("{IF_STRING(AND(GT(ARROW_SHIELD_COUNT; 0); EQ_STR(SHIELD_TYPE;\"Arrow\")); "
            + "CONCAT(IF_STRING(%s; \"Arrow Shield: \"; \"\"); REPEAT(\"%s\"; ARROW_SHIELD_COUNT)); \"\")}");

    @Persisted
    private final Config<CustomColor> textColor = new Config<>(CommonColors.LIGHT_BLUE);

    public ArrowShieldTrackerOverlay() {
        super(
                new OverlayPosition(
                        120,
                        -5,
                        VerticalAlignment.TOP,
                        HorizontalAlignment.RIGHT,
                        OverlayPosition.AnchorSection.TOP_RIGHT),
                new OverlaySize(120, 14));
    }

    @Override
    public CustomColor getRenderColor() {
        return textColor.get();
    }

    @Override
    public String getTemplate() {
        ArrowShieldTrackerOverlayFeature feature =
                Managers.Feature.getFeatureInstance(ArrowShieldTrackerOverlayFeature.class);

        return TEMPLATE.formatted(feature.showLabelText.get().toString(), ARROW_SYMBOL);
    }

    @Override
    public String getPreviewTemplate() {
        return "Arrow Shield: {REPEAT(\"%s\"; 3)}".formatted(ARROW_SYMBOL);
    }
}
