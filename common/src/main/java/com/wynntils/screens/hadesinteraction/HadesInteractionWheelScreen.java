/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.hadesinteraction;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.screens.WynntilsScreen;
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.fonts.WynnFont;
import com.wynntils.core.text.fonts.wynnfonts.WynncraftKeybindsFont;
import com.wynntils.features.players.HadesFeature;
import com.wynntils.features.players.PlayerPingFeature;
import com.wynntils.features.players.PlayerViewerFeature;
import com.wynntils.hades.protocol.enums.PlayerPingType;
import com.wynntils.screens.hadesinteraction.type.HadesWheelLayout;
import com.wynntils.services.hades.HadesUser;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class HadesInteractionWheelScreen extends WynntilsScreen {
    private static final float WHEEL_CENTER_X = 108.5f;
    private static final float WHEEL_CENTER_Y = 109.5f;
    private static final int DEAD_ZONE_RADIUS = 36;

    private static final float SELECTED_SLOT_OFFSET = 3.4f;
    private static final int LABEL_OFFSET_Y = 29;
    private static final int SINGLE_LINE_LABEL_OFFSET_Y = 31;

    // The following positions are all relative to the wheel texture
    private static final int PING_TITLE_Y = 86;
    private static final int PING_TARGET_Y = 97;
    private static final int PING_TARGET_MAX_WIDTH = 54;
    private static final int MOUSE_Y = 109;
    private static final int TARGET_INDICATOR_Y = 125;
    private static final int TARGET_INDICATOR_SPACING_X = 6;
    private static final int TARGET_INDICATOR_SPACING_Y = 5;
    private static final int TARGET_INDICATORS_PER_ROW = 5;
    private static final int TARGET_INDICATORS_PER_PAGE = 2 * TARGET_INDICATORS_PER_ROW;

    private static final int BANNER_Y = 215;
    private static final int VINES_Y = 180;
    private static final int VINES_MIN_X = 29;
    private static final int VINES_MAX_X = 191;

    // The following positions are all relative to the banner texture
    private static final int BANNER_PADDING = 31;
    private static final int BANNER_TEXT_Y = 14;
    private static final float BANNER_MOUSE_Y = 11.6f;
    private static final int BANNER_MOUSE_WIDTH = 14;
    private static final int BANNER_ACTION_SPACING = 12;
    private static final int LEFT_VINE_INSET = 6;
    private static final int RIGHT_VINE_INSET = 3;

    private final HadesFeature hadesFeature;
    private final PlayerPingFeature playerPingFeature;
    private final PlayerViewerFeature playerViewerFeature;
    private final Optional<Player> hoveredPlayer;
    private final PlayerPingFeature.WheelMode wheelMode;
    private final List<WheelOption> options = new ArrayList<>();
    // The first target is always an empty string, meaning everyone
    private final List<String> pingTargets = new ArrayList<>();

    private HadesWheelLayout layout;
    private int wheelX;
    private int wheelY;
    private int selectedPingTarget;
    private int hoveredOption = -1;

    private HadesInteractionWheelScreen(
            HadesFeature hadesFeature,
            PlayerPingFeature playerPingFeature,
            PlayerViewerFeature playerViewerFeature,
            Optional<Player> hoveredPlayer,
            PlayerPingFeature.WheelMode wheelMode) {
        super(Component.literal("Hades Interaction Wheel"));
        this.hadesFeature = hadesFeature;
        this.playerViewerFeature = playerViewerFeature;
        this.playerPingFeature = playerPingFeature;
        this.hoveredPlayer = hoveredPlayer;
        this.wheelMode = wheelMode;
    }

    public static Screen create(
            HadesFeature hadesFeature,
            PlayerPingFeature playerPingFeature,
            PlayerViewerFeature playerViewerFeature,
            Optional<Player> hoveredPlayer,
            PlayerPingFeature.WheelMode wheelMode) {
        return new HadesInteractionWheelScreen(
                hadesFeature, playerPingFeature, playerViewerFeature, hoveredPlayer, wheelMode);
    }

    @Override
    protected void doInit() {
        super.doInit();

        rememberKeyHolds();
        createOptions();
        createPingTargets();

        wheelX = (this.width - layout.background().width()) / 2;
        wheelY = (this.height - layout.background().height()) / 2;
    }

    @Override
    public void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        hoveredOption = getHoveredOption(guiGraphics.mouseX(), guiGraphics.mouseY());

        extractBanner(guiGraphics);
        extractWheel(guiGraphics);

        for (int i = 0; i < options.size(); i++) {
            extractOption(guiGraphics, i, i == hoveredOption);
        }

        extractPingTargetSelector(guiGraphics);
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor guiGraphics) {}

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor partialTick) {}

    private boolean isHoldMode() {
        return wheelMode == PlayerPingFeature.WheelMode.HOLD;
    }

    private void createOptions() {
        options.clear();

        if (hoveredPlayer.isPresent() && playerViewerFeature.isEnabled()) {
            options.add(new WheelOption(
                    Component.translatable("screens.wynntils.hadesInteractionWheel.viewPlayer"),
                    Texture.HADES_WHEEL_PLAYER_VIEWER_ICON,
                    null));
        }

        for (PlayerPingType pingType : PlayerPingType.values()) {
            options.add(createPingOption(pingType));
        }

        layout = HadesWheelLayout.fromSlotCount(options.size());
    }

    private void createPingTargets() {
        pingTargets.clear();
        pingTargets.add("");

        List<HadesUser> hadesUsingPartyMembers = Services.Hades.getPingEligibleHadesUsers();

        for (HadesUser partyMember : hadesUsingPartyMembers) {
            if (partyMember.getName().equals(McUtils.playerName())) continue;

            pingTargets.add(partyMember.getName());
        }

        selectedPingTarget = 0;
    }

    private void extractWheel(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawTexturedRect(guiGraphics, layout.background(), wheelX, wheelY);

        if (hoveredOption != -1) {
            RenderUtils.drawTexturedRect(
                    guiGraphics, layout.slots().get(hoveredOption).selectedTexture(), wheelX, wheelY);
        }
    }

    private void extractOption(GuiGraphicsExtractor guiGraphics, int index, boolean hovered) {
        WheelOption option = options.get(index);
        HadesWheelLayout.Slot slot = layout.slots().get(index);

        int iconX = wheelX + slot.iconX();
        int iconY = wheelY + slot.iconY();

        if (hovered) {
            double angle = 2 * Math.PI * index / options.size();
            iconX += (int) Math.round(SELECTED_SLOT_OFFSET * Math.sin(angle));
            iconY -= (int) Math.round(SELECTED_SLOT_OFFSET * Math.cos(angle));
        }

        RenderUtils.drawTexturedRect(guiGraphics, option.icon(), iconX, iconY);

        StyledText[] labelLines = Arrays.stream(option.label().getString().split(" "))
                .map(word ->
                        StyledText.fromComponent(Component.literal(word).withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)))
                .toArray(StyledText[]::new);
        int labelY = iconY + (labelLines.length == 1 ? SINGLE_LINE_LABEL_OFFSET_Y : LABEL_OFFSET_Y);

        FontRenderer.getInstance()
                .renderAlignedTextInBox(
                        guiGraphics,
                        labelLines,
                        iconX,
                        iconX + option.icon().width(),
                        labelY,
                        labelY,
                        0,
                        hovered ? playerPingFeature.textColorHovered.get() : playerPingFeature.textColor.get(),
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.TOP,
                        playerPingFeature.textShadow.get(),
                        1f);
    }

    private void extractPingTargetSelector(GuiGraphicsExtractor guiGraphics) {
        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable("screens.wynntils.hadesInteractionWheel.ping")
                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)),
                        wheelX + WHEEL_CENTER_X,
                        wheelY + PING_TITLE_Y,
                        CustomColor.fromHexString("#c5b490"),
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE);

        String pingTarget = pingTargets.get(selectedPingTarget);
        Component targetName = pingTarget.isEmpty()
                ? Component.translatable("screens.wynntils.hadesInteractionWheel.everyone")
                        .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)
                : Component.literal(pingTarget).withStyle(CommonStyles.LANGUAGE_WYNNCRAFT);

        FontRenderer.getInstance()
                .renderScrollingText(
                        guiGraphics,
                        StyledText.fromComponent(targetName),
                        wheelX + WHEEL_CENTER_X,
                        wheelY + PING_TARGET_Y + FontRenderer.getInstance().getFont().lineHeight / 2f,
                        PING_TARGET_MAX_WIDTH,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.OUTLINE);

        // I'm not really a fan of using an icon for this, but otherwise positioning the font relative to the arrows
        // will be annoying. And the mouse icon is slightly different.
        RenderUtils.drawTexturedRect(
                guiGraphics,
                Texture.HADES_WHEEL_MOUSE_CENTER,
                wheelX + WHEEL_CENTER_X - Texture.HADES_WHEEL_MOUSE_CENTER.width() / 2f,
                wheelY + MOUSE_Y);

        extractPingTargetIndicators(guiGraphics, wheelX + WHEEL_CENTER_X);
    }

    private void extractPingTargetIndicators(GuiGraphicsExtractor guiGraphics, float centerX) {
        int pageStart = selectedPingTarget - selectedPingTarget % TARGET_INDICATORS_PER_PAGE;
        int pageEnd = Math.min(pageStart + TARGET_INDICATORS_PER_PAGE, pingTargets.size());

        for (int rowStart = pageStart; rowStart < pageEnd; rowStart += TARGET_INDICATORS_PER_ROW) {
            int rowSize = Math.min(TARGET_INDICATORS_PER_ROW, pageEnd - rowStart);
            int rowWidth = (rowSize - 1) * TARGET_INDICATOR_SPACING_X + Texture.HADES_WHEEL_PLUS.width();
            int row = (rowStart - pageStart) / TARGET_INDICATORS_PER_ROW;

            for (int i = 0; i < rowSize; i++) {
                RenderUtils.drawTexturedRect(
                        guiGraphics,
                        rowStart + i == selectedPingTarget
                                ? Texture.HADES_WHEEL_PLUS_SELECTED
                                : Texture.HADES_WHEEL_PLUS,
                        centerX - rowWidth / 2f + i * TARGET_INDICATOR_SPACING_X,
                        wheelY + TARGET_INDICATOR_Y + row * TARGET_INDICATOR_SPACING_Y);
            }
        }
    }

    private void extractBanner(GuiGraphicsExtractor guiGraphics) {
        List<BannerAction> actions = List.of(
                isHoldMode()
                        ? new BannerAction(
                                null,
                                StyledText.fromComponent(
                                        Component.translatable("screens.wynntils.hadesInteractionWheel.releaseToPing")
                                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)))
                        : new BannerAction(
                                StyledText.fromComponent(WynnFont.asFont("left_click", WynncraftKeybindsFont.class)),
                                StyledText.fromComponent(
                                        Component.translatable("screens.wynntils.hadesInteractionWheel.ping")
                                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT))),
                new BannerAction(
                        StyledText.fromComponent(WynnFont.asFont("right_click", WynncraftKeybindsFont.class)),
                        StyledText.fromComponent(Component.translatable("screens.wynntils.hadesInteractionWheel.close")
                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT))));

        int contentWidth =
                actions.stream().mapToInt(BannerAction::width).sum() + (actions.size() - 1) * BANNER_ACTION_SPACING - 1;
        int bannerWidth = contentWidth + 2 * BANNER_PADDING;

        int bannerX = (int) (wheelX + WHEEL_CENTER_X - bannerWidth / 2f);
        int bannerY = wheelY + BANNER_Y;

        extractVines(guiGraphics, bannerX, bannerWidth);
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics,
                Texture.HADES_WHEEL_BOTTOM_BANNER,
                bannerX,
                bannerY,
                bannerWidth,
                Texture.HADES_WHEEL_BOTTOM_BANNER.height());

        int actionX = bannerX + BANNER_PADDING;
        for (BannerAction action : actions) {
            extractBannerAction(guiGraphics, action, actionX, bannerY);
            actionX += action.width() + BANNER_ACTION_SPACING;
        }
    }

    private void extractVines(GuiGraphicsExtractor guiGraphics, int bannerX, int bannerWidth) {
        int leftVineX = Math.max(bannerX + LEFT_VINE_INSET, wheelX + VINES_MIN_X);
        int rightVineX = Math.min(bannerX + bannerWidth - RIGHT_VINE_INSET, wheelX + VINES_MAX_X)
                - Texture.HADES_WHEEL_VINE_RIGHT.width();

        RenderUtils.drawTexturedRect(guiGraphics, Texture.HADES_WHEEL_VINE_LEFT, leftVineX, wheelY + VINES_Y);
        RenderUtils.drawTexturedRect(guiGraphics, Texture.HADES_WHEEL_VINE_RIGHT, rightVineX, wheelY + VINES_Y);
    }

    private void extractBannerAction(GuiGraphicsExtractor guiGraphics, BannerAction action, int x, int bannerY) {
        if (action.mouse() != null) {
            FontRenderer.getInstance()
                    .renderText(
                            guiGraphics,
                            action.mouse(),
                            x,
                            bannerY + BANNER_MOUSE_Y,
                            CommonColors.WHITE,
                            HorizontalAlignment.LEFT,
                            VerticalAlignment.TOP,
                            TextShadow.NONE,
                            1.6f);
        }

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        action.text(),
                        x + action.mouseWidth(),
                        bannerY + BANNER_TEXT_Y,
                        CommonColors.WHITE,
                        HorizontalAlignment.LEFT,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE);
    }

    private WheelOption createPingOption(PlayerPingType pingType) {
        return switch (pingType) {
            case FOCUS ->
                new WheelOption(
                        Component.translatable("screens.wynntils.hadesInteractionWheel.focus"),
                        Texture.HADES_WHEEL_FOCUS_ICON,
                        pingType);
            case NEED_HELP ->
                new WheelOption(
                        Component.translatable("screens.wynntils.hadesInteractionWheel.needHelp"),
                        Texture.HADES_WHEEL_NEED_HELP_ICON,
                        pingType);
            case WAIT_HERE ->
                new WheelOption(
                        Component.translatable("screens.wynntils.hadesInteractionWheel.waitHere"),
                        Texture.HADES_WHEEL_WAIT_HERE_ICON,
                        pingType);
            case ATTACK_HERE ->
                new WheelOption(
                        Component.translatable("screens.wynntils.hadesInteractionWheel.attackHere"),
                        Texture.HADES_WHEEL_ATTACK_HERE_ICON,
                        pingType);
            case LOOK_HERE ->
                new WheelOption(
                        Component.translatable("screens.wynntils.hadesInteractionWheel.lookHere"),
                        Texture.HADES_WHEEL_LOOK_HERE_ICON,
                        pingType);
            case GROUP_UP ->
                new WheelOption(
                        Component.translatable("screens.wynntils.hadesInteractionWheel.groupUp"),
                        Texture.HADES_WHEEL_GROUP_UP_ICON,
                        pingType);
        };
    }

    @Override
    public boolean doMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            onClose();
            return true;
        }

        executeOption(getHoveredOption(event.x(), event.y()));
        return super.doMouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (isHoldMode()
                && hadesFeature.openInteractionWheelKeybind.getKeyMapping().matchesMouse(event)) {
            executeOption(getHoveredOption(event.x(), event.y()));
            return false;
        }

        return super.mouseReleased(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (isHoldMode()
                && hadesFeature.openInteractionWheelKeybind.getKeyMapping().matches(event)) {
            MouseHandler mouseHandler = McUtils.mc().mouseHandler;
            executeOption(getHoveredOption(
                    mouseHandler.getScaledXPos(McUtils.window()), mouseHandler.getScaledYPos(McUtils.window())));
            return false;
        }

        return super.keyReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0 || pingTargets.isEmpty()) return true;

        selectedPingTarget = Math.floorMod(selectedPingTarget - (int) Math.signum(scrollY), pingTargets.size());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        InputConstants.Key key = InputConstants.getKey(event);
        KeyMapping.set(key, true);

        if (event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }

        return false;
    }

    private int getHoveredOption(double mouseX, double mouseY) {
        double distanceX = mouseX - (wheelX + WHEEL_CENTER_X);
        double distanceY = mouseY - (wheelY + WHEEL_CENTER_Y);
        if (Math.hypot(distanceX, distanceY) < DEAD_ZONE_RADIUS) return -1;

        // Clockwise, starting at the top
        double angle = Math.atan2(distanceX, -distanceY);
        double slotAngle = 2 * Math.PI / options.size();
        return Math.floorMod((int) Math.round(angle / slotAngle), options.size());
    }

    private void executeOption(int optionIndex) {
        if (optionIndex < 0 || optionIndex >= options.size()) {
            onClose();
            return;
        }

        WheelOption option = options.get(optionIndex);
        onClose();
        if (option.pingType() != null) {
            Services.Hades.sendPlayerPing(option.pingType(), pingTargets.get(selectedPingTarget));
        } else if (playerViewerFeature.isEnabled()) {
            hadesFeature.tryOpenPlayerViewer(hoveredPlayer);
        }
    }

    private record WheelOption(Component label, Texture icon, PlayerPingType pingType) {}

    private record BannerAction(StyledText mouse, StyledText text) {
        private int mouseWidth() {
            return mouse == null ? 0 : BANNER_MOUSE_WIDTH;
        }

        private int width() {
            return mouseWidth() + FontRenderer.getInstance().getFont().width(text.getComponent());
        }
    }
}
