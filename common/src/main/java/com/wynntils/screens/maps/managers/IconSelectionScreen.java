/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.managers;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.screens.BoundedWynntilsScreen;
import com.wynntils.core.text.StyledText;
import com.wynntils.screens.base.widgets.TextInputBoxWidget;
import com.wynntils.screens.maps.managers.widgets.ManagerSearchWidget;
import com.wynntils.screens.maps.managers.widgets.StyledButton;
import com.wynntils.screens.maps.managers.widgets.TexturedTextInputBoxWidget;
import com.wynntils.screens.maps.managers.widgets.iconselection.IconGridScrollBarWidget;
import com.wynntils.screens.maps.managers.widgets.iconselection.IconSelectionProviderScrollBarWidget;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.impl.MapIconImpl;
import com.wynntils.services.mapdata.type.MapIcon;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.TextRenderer;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class IconSelectionScreen extends BoundedWynntilsScreen {
    private static final int WIDTH_OFFSET = 15;
    private static final int HEIGHT_OFFSET = 18;

    public static final String PROVIDER_ALL = "all";
    public static final String PROVIDER_BUILT_IN = "built-in:icons";
    public static final String PROVIDER_CUSTOM = "built-in:waypoints";
    public static final String CUSTOM_ICON_PREFIX = "wynntils:icon:personal:";
    private static final String PREVIEW_ICON_ID = "wynntils:icon:preview";

    private final Screen previousScreen;
    private final Consumer<MapIcon> onIconSelect;
    private final Component noIconText;

    private int offsetX;
    private int offsetY;

    private Mode mode = Mode.BROWSE;
    private String selectedProviderId = PROVIDER_ALL;
    private String selectedIconId;
    // Kept here rather than in the search widget, so it survives the widgets being rebuilt
    private String providerFilter = "";

    private ManagerSearchWidget providerSearchWidget;
    private IconSelectionProviderScrollBarWidget providerListScrollWidget;
    private StyledButton newIconButton;

    private IconGridScrollBarWidget iconGridScrollWidget;
    private StyledButton cancelButton;
    private StyledButton deleteButton;
    private StyledButton selectButton;

    private TexturedTextInputBoxWidget iconNameInput;
    private TexturedTextInputBoxWidget iconBase64Input;
    private StyledButton createCancelButton;
    private StyledButton createSaveButton;
    // The icon that is being created, under a fixed id so that every preview reuses the same texture
    private MapIconImpl previewIcon;
    // The texture input the preview was made from, so the texture is only decoded again when it changes
    private String parsedBase64;
    private Component textureError = Component.translatable("screens.wynntils.map.iconSelectionScreen.invalidBase64");
    // Why the icon cannot be created, or null if it can
    private Component errorText = Component.translatable("screens.wynntils.map.iconSelectionScreen.invalidName");

    private IconSelectionScreen(
            Screen previousScreen, Consumer<MapIcon> onIconSelect, String currentIconId, Component noIconText) {
        super(Component.literal("Icon Selection Screen"));
        this.previousScreen = previousScreen;
        this.onIconSelect = onIconSelect;
        this.noIconText = noIconText;
        this.selectedIconId = currentIconId == null || currentIconId.isEmpty() ? MapIcon.NO_ICON_ID : currentIconId;
    }

    public static IconSelectionScreen create(
            Screen previousScreen, Consumer<MapIcon> onIconSelect, String currentIconId) {
        return create(
                previousScreen,
                onIconSelect,
                currentIconId,
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconOptionWidget.noneText"));
    }

    public static IconSelectionScreen create(
            Screen previousScreen, Consumer<MapIcon> onIconSelect, String currentIconId, Component noIconText) {
        return new IconSelectionScreen(previousScreen, onIconSelect, currentIconId, noIconText);
    }

    @Override
    public void resize(int width, int height) {
        String name = iconNameInput != null ? iconNameInput.getTextBoxInput() : "";
        String base64 = iconBase64Input != null ? iconBase64Input.getTextBoxInput() : "";

        this.width = width;
        this.height = height;
        rebuildWidgets();

        if (iconNameInput != null && iconBase64Input != null) {
            iconNameInput.setTextBoxInput(name);
            iconBase64Input.setTextBoxInput(base64);
            tryParseIcon();
        }
    }

    @Override
    protected int getDesignWidth() {
        return Texture.MANAGER_BACKGROUND.width();
    }

    @Override
    protected int getDesignHeight() {
        return Texture.MANAGER_BACKGROUND.height();
    }

    @Override
    protected void doInit() {
        super.doInit();

        offsetX = (int) ((this.width - Texture.MANAGER_BACKGROUND.width()) / 2f);
        offsetY = (int) ((this.height - Texture.MANAGER_BACKGROUND.height()) / 2f);

        // Left column: provider search + provider list + new icon button
        providerListScrollWidget = new IconSelectionProviderScrollBarWidget(
                offsetX + WIDTH_OFFSET, offsetY + HEIGHT_OFFSET + 25, 200, 284 - 25 - 5 - 20, this);
        this.addRenderableWidget(providerListScrollWidget);

        providerSearchWidget = new ManagerSearchWidget(
                offsetX + WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET,
                200 - 5 - Texture.BUILD_LOADOUTS_SEARCH_ICON.width(),
                20,
                text -> {
                    providerFilter = text;
                    providerListScrollWidget.setFilter(text);
                },
                this);
        providerSearchWidget.setTextBoxInput(providerFilter);
        this.addRenderableWidget(providerSearchWidget);

        newIconButton = new StyledButton(
                offsetX + WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET + 284 - 20,
                200,
                20,
                Component.translatable("screens.wynntils.map.iconSelectionScreen.newIcon"),
                Texture.MANAGER_WIDGET_BACKGROUND_GREEN,
                Texture.MANAGER_WIDGET_BACKGROUND_DARKGREEN,
                () -> setMode(Mode.CREATE));
        if (!Services.MapData.isProviderEnabled(PROVIDER_CUSTOM)) {
            // Custom icons are provided by the waypoints provider, so a new icon could not be used while it is disabled
            newIconButton.active = false;
            newIconButton.setTooltip(Tooltip.create(
                    Component.translatable("screens.wynntils.map.iconSelectionScreen.newIconDisabledTooltip")));
        }
        this.addRenderableWidget(newIconButton);

        // Right column: icon grid + buttons
        int rightColumnX = offsetX + WIDTH_OFFSET + 200 + 5;
        int browseButtonsY = offsetY + HEIGHT_OFFSET + 284 - 20;
        int buttonWidth = 100;
        int buttonGap = (341 - buttonWidth * 3) / 2;

        iconGridScrollWidget =
                new IconGridScrollBarWidget(rightColumnX, offsetY + HEIGHT_OFFSET + 25, 341, 284 - 25 - 5 - 20, this);
        this.addRenderableWidget(iconGridScrollWidget);

        cancelButton = new StyledButton(
                rightColumnX,
                browseButtonsY,
                buttonWidth,
                20,
                Component.translatable("common.wynntils.cancel"),
                Texture.MANAGER_WIDGET_BACKGROUND_RED,
                this::onClose);
        this.addRenderableWidget(cancelButton);

        deleteButton = new StyledButton(
                rightColumnX + buttonGap + buttonWidth,
                browseButtonsY,
                buttonWidth,
                20,
                Component.translatable("screens.wynntils.map.iconSelectionScreen.delete"),
                Texture.MANAGER_WIDGET_BACKGROUND_RED,
                this::onDeleteClicked);
        this.addRenderableWidget(deleteButton);

        selectButton = new StyledButton(
                rightColumnX + buttonGap * 2 + buttonWidth * 2,
                browseButtonsY,
                buttonWidth,
                20,
                Component.translatable("screens.wynntils.map.iconSelectionScreen.select"),
                Texture.MANAGER_WIDGET_BACKGROUND_GREEN,
                Texture.MANAGER_WIDGET_BACKGROUND_DARKGREEN,
                this::onSelectClicked);
        this.addRenderableWidget(selectButton);

        // Create form
        iconNameInput = new TexturedTextInputBoxWidget(
                offsetX + WIDTH_OFFSET + 93 + 90,
                offsetY + HEIGHT_OFFSET + 63 + 14,
                360 - 90 - 14,
                24,
                text -> tryParseIcon(),
                this,
                TexturedTextInputBoxWidget.Mode.IDENTIFIER);
        this.addRenderableWidget(iconNameInput);

        iconBase64Input = new TexturedTextInputBoxWidget(
                offsetX + WIDTH_OFFSET + 93 + 90,
                offsetY + HEIGHT_OFFSET + 63 + 14 + 24 + 8,
                360 - 90 - 14,
                24,
                text -> tryParseIcon(),
                this,
                TexturedTextInputBoxWidget.Mode.STRING);
        iconBase64Input.setTooltip(
                Tooltip.create(Component.translatable("screens.wynntils.map.iconSelectionScreen.base64Tooltip")));
        this.addRenderableWidget(iconBase64Input);

        createCancelButton = new StyledButton(
                offsetX + WIDTH_OFFSET + 93 + 95,
                offsetY + HEIGHT_OFFSET + 63 + 146 + 8,
                80,
                20,
                Component.translatable("common.wynntils.cancel"),
                Texture.MANAGER_WIDGET_BACKGROUND_RED,
                () -> {
                    resetCreateForm();
                    setMode(Mode.BROWSE);
                });
        this.addRenderableWidget(createCancelButton);

        createSaveButton = new StyledButton(
                offsetX + WIDTH_OFFSET + 93 + 95 + 80 + 10,
                offsetY + HEIGHT_OFFSET + 63 + 146 + 8,
                80,
                20,
                Component.translatable("screens.wynntils.map.iconSelectionScreen.create"),
                Texture.MANAGER_WIDGET_BACKGROUND_GREEN,
                Texture.MANAGER_WIDGET_BACKGROUND_DARKGREEN,
                this::onCreateClicked);
        createSaveButton.active = false;
        this.addRenderableWidget(createSaveButton);

        providerListScrollWidget.syncSelection();
        iconGridScrollWidget.refreshIcons(true);

        wynntils$setFocusedTextInput(mode == Mode.CREATE ? iconNameInput : null);

        updateModeVisibility();
        updateBrowseButtons();
    }

    @Override
    public void doBoundedExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        if (mode == Mode.CREATE) {
            extractCreateForm(guiGraphics);
        } else {
            RenderUtils.blit(guiGraphics, Texture.MANAGER_BACKGROUND, offsetX, offsetY);
        }

        renderables.forEach(renderable -> renderable.extractRenderState(guiGraphics));
    }

    private void extractCreateForm(GuiGraphicsExtractor guiGraphics) {
        int cardX = offsetX + WIDTH_OFFSET + 93;
        int cardY = offsetY + HEIGHT_OFFSET + 63;

        RenderUtils.blitNineSlice(
                guiGraphics,
                Texture.MANAGER_WIDGET_BACKGROUND,
                cardX,
                cardY - Texture.MANAGER_SCROLL_BAR_HEADER.height() / 2f,
                360,
                146 + Texture.MANAGER_SCROLL_BAR_HEADER.height() / 2f);

        int headerX = cardX + 10;
        int headerY = cardY - Texture.MANAGER_SCROLL_BAR_HEADER.height() + 1;

        RenderUtils.blitNineSlice(
                guiGraphics,
                Texture.MANAGER_SCROLL_BAR_HEADER,
                headerX,
                headerY,
                170,
                Texture.MANAGER_SCROLL_BAR_HEADER.height());

        TextRenderer.text(
                guiGraphics,
                StyledText.fromComponent(Component.translatable("screens.wynntils.map.iconSelectionScreen.newIcon")),
                headerX + 10,
                headerY + Texture.MANAGER_SCROLL_BAR_HEADER.height() / 2f,
                CommonColors.WHITE,
                HorizontalAlignment.LEFT,
                VerticalAlignment.MIDDLE,
                TextShadow.NORMAL);

        // Labels, vertically centered on their input rows
        TextRenderer.text(
                guiGraphics,
                StyledText.fromComponent(Component.translatable("screens.wynntils.map.iconSelectionScreen.iconName")),
                cardX + 14,
                cardY + 14 + 12,
                CommonColors.WHITE,
                HorizontalAlignment.LEFT,
                VerticalAlignment.MIDDLE,
                TextShadow.NORMAL);

        TextRenderer.text(
                guiGraphics,
                StyledText.fromComponent(Component.translatable("screens.wynntils.map.iconSelectionScreen.base64")),
                cardX + 14,
                cardY + 14 + 24 + 8 + 12,
                CommonColors.WHITE,
                HorizontalAlignment.LEFT,
                VerticalAlignment.MIDDLE,
                TextShadow.NORMAL);

        // Preview tile under the labels
        int tileX = cardX + 14 + 11;
        int tileY = cardY + 14 + 24 + 8 + 24 + 12;

        RenderUtils.blitNineSlice(guiGraphics, Texture.MANAGER_TEXT_BOX_BACKGROUND, tileX, tileY, 48, 48);

        Component status;
        CustomColor statusColor;

        if (errorText != null) {
            status = errorText;
            statusColor = CustomColor.fromInt(0xbf3b46); // red
        } else {
            status = Component.literal(previewIcon.getWidth() + "x" + previewIcon.getHeight());
            statusColor = CustomColor.fromInt(0x6bc367); // green
        }

        if (previewIcon != null) {
            int iconWidth = previewIcon.getWidth();
            int iconHeight = previewIcon.getHeight();
            int largestSide = Math.max(iconWidth, iconHeight);

            float scale = largestSide >= 40 ? 40f / largestSide : Math.max(1, 40 / largestSide);
            float drawWidth = iconWidth * scale;
            float drawHeight = iconHeight * scale;

            RenderUtils.blitScaled(
                    guiGraphics,
                    previewIcon.getIdentifier(),
                    CommonColors.WHITE,
                    tileX + (48 - drawWidth) / 2f,
                    tileY + (48 - drawHeight) / 2f,
                    drawWidth,
                    drawHeight,
                    iconWidth,
                    iconHeight);
        }

        // Status and help text to the right of the tile, under the inputs
        TextRenderer.alignedTextInBox(
                guiGraphics,
                StyledText.fromComponent(status),
                cardX + 90,
                cardX + 360 - 14,
                tileY + 2,
                cardY + 146 - 16,
                360 - 90 - 14,
                statusColor,
                HorizontalAlignment.LEFT,
                VerticalAlignment.TOP,
                TextShadow.NORMAL);

        TextRenderer.alignedTextInBox(
                guiGraphics,
                StyledText.fromComponent(Component.translatable(
                        "screens.wynntils.map.iconSelectionScreen.help",
                        MapIconImpl.MAX_ICON_SIZE,
                        MapIconImpl.MAX_ICON_SIZE)),
                cardX + 90,
                cardX + 360 - 14,
                tileY + 2 + McUtils.mc().font.lineHeight + 4,
                cardY + 146 - 16,
                360 - 90 - 14,
                CommonColors.WHITE,
                HorizontalAlignment.LEFT,
                VerticalAlignment.TOP,
                TextShadow.NORMAL);
    }

    @Override
    public boolean doBoundedMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        TextInputBoxWidget focusedBefore = wynntils$getFocusedTextInput();
        boolean handled = super.doBoundedMouseClicked(event, isDoubleClick);

        TextInputBoxWidget focusedAfter = wynntils$getFocusedTextInput();
        if (focusedAfter != null && focusedAfter == focusedBefore && !focusedAfter.isMouseOver(event.x(), event.y())) {
            wynntils$setFocusedTextInput(null);
        }
        return handled;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE && mode == Mode.CREATE) {
            resetCreateForm();
            setMode(Mode.BROWSE);
            return true;
        }

        if (event.key() == InputConstants.KEY_TAB) {
            List<TextInputBoxWidget> inputs = new ArrayList<>();
            for (GuiEventListener child : children()) {
                if (child instanceof TextInputBoxWidget input && input.isVisible()) {
                    inputs.add(input);
                }
            }

            if (!inputs.isEmpty()) {
                int index = inputs.indexOf(wynntils$getFocusedTextInput());
                wynntils$setFocusedTextInput(inputs.get((index + 1) % inputs.size()));
            }
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        clearPreview();
        McUtils.setScreen(previousScreen);
    }

    public String getSelectedProviderId() {
        return selectedProviderId;
    }

    public void setSelectedProviderId(String providerId) {
        if (providerId == null || selectedProviderId.equals(providerId)) return;

        selectedProviderId = providerId;
        iconGridScrollWidget.refreshIcons(true);
        updateBrowseButtons();
    }

    public String getSelectedIconId() {
        return selectedIconId;
    }

    public Component getNoIconText() {
        return noIconText;
    }

    public void setSelectedIconId(String iconId) {
        selectedIconId = iconId;
        updateBrowseButtons();
    }

    public boolean isCustomIconId(String iconId) {
        return iconId != null && iconId.startsWith(CUSTOM_ICON_PREFIX);
    }

    public List<MapIcon> getIconsForSelectedProvider() {
        if (PROVIDER_ALL.equals(selectedProviderId)) {
            return Services.MapData.getIcons()
                    .sorted(Comparator.comparing(MapIcon::getIconId))
                    .toList();
        }

        return getIconsFromProvider(selectedProviderId);
    }

    private List<MapIcon> getIconsFromProvider(String completeProviderId) {
        if (!Services.MapData.isProviderEnabled(completeProviderId)) return List.of();

        return Services.MapData.getProviderFromId(completeProviderId)
                .map(provider -> provider.getIcons()
                        .sorted(Comparator.comparing(MapIcon::getIconId))
                        .toList())
                .orElse(List.of());
    }

    private void onDeleteClicked() {
        if (selectedIconId == null || !isCustomIconId(selectedIconId)) return;

        // Deleting cannot be undone, and waypoints may still be using the icon, so ask first
        String iconId = selectedIconId;
        String iconName = iconId.substring(CUSTOM_ICON_PREFIX.length());
        long waypointsUsingIcon = Services.Waypoints.getWaypoints().stream()
                .filter(waypoint -> waypoint.getAttributes()
                        .flatMap(MapAttributes::getIconId)
                        .filter(iconId::equals)
                        .isPresent())
                .count();

        Component message = waypointsUsingIcon > 0
                ? Component.translatable(
                        "screens.wynntils.map.iconSelectionScreen.deleteConfirm.messageInUse",
                        iconName,
                        waypointsUsingIcon)
                : Component.translatable("screens.wynntils.map.iconSelectionScreen.deleteConfirm.message", iconName);

        McUtils.setScreen(new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        deleteCustomIcon(iconId);
                    }

                    // The widgets are rebuilt when this screen is shown again, which also updates the icon grid
                    McUtils.setScreen(this);
                },
                Component.translatable("screens.wynntils.map.iconSelectionScreen.deleteConfirm.title"),
                message));
    }

    private void deleteCustomIcon(String iconId) {
        Services.Waypoints.getCustomIcons().stream()
                .filter(icon -> icon.getIconId().equals(iconId))
                .findFirst()
                .ifPresent(Services.Waypoints::removeCustomIcon);

        if (iconId.equals(selectedIconId)) {
            selectedIconId = null;
        }
    }

    private void onSelectClicked() {
        if (selectedIconId == null || selectedIconId.isEmpty()) return;

        if (selectedIconId.equals(MapIcon.NO_ICON_ID)) {
            onIconSelect.accept(null);
        } else {
            Optional<MapIcon> icon = Services.MapData.getIcon(selectedIconId);

            if (icon.isEmpty()) {
                setSelectedIconId(null);
                iconGridScrollWidget.refreshIcons(false);
                return;
            }

            onIconSelect.accept(icon.get());
        }

        this.onClose();
    }

    private void onIconCreated(MapIconImpl icon) {
        selectedIconId = icon.getIconId();
        selectedProviderId = PROVIDER_CUSTOM;
        providerListScrollWidget.syncSelection();
        iconGridScrollWidget.refreshIcons(true);
        updateBrowseButtons();
    }

    private void setMode(Mode newMode) {
        mode = newMode;
        updateModeVisibility();
        if (newMode == Mode.CREATE) {
            wynntils$setFocusedTextInput(iconNameInput);
        } else {
            wynntils$setFocusedTextInput(null);
            updateBrowseButtons();
        }
    }

    private void updateModeVisibility() {
        boolean browse = mode == Mode.BROWSE;

        providerSearchWidget.setVisible(browse);
        providerListScrollWidget.setVisible(browse);
        newIconButton.setVisible(browse);

        iconGridScrollWidget.setVisible(browse);
        cancelButton.setVisible(browse);
        selectButton.setVisible(browse);
        deleteButton.setVisible(browse && isSelectedIconCustom());

        iconNameInput.setVisible(!browse);
        iconBase64Input.setVisible(!browse);
        createCancelButton.setVisible(!browse);
        createSaveButton.setVisible(!browse);
    }

    private void updateBrowseButtons() {
        if (deleteButton == null) return;

        deleteButton.setVisible(mode == Mode.BROWSE && isSelectedIconCustom());
        selectButton.active = selectedIconId != null && !selectedIconId.isEmpty();
    }

    private boolean isSelectedIconCustom() {
        return isCustomIconId(selectedIconId);
    }

    private void onCreateClicked() {
        if (errorText != null || previewIcon == null) return;

        MapIconImpl icon;
        try {
            icon = new MapIconImpl(
                    CUSTOM_ICON_PREFIX + iconNameInput.getTextBoxInput().trim(), previewIcon.getTextureBytes());
        } catch (IOException e) {
            WynntilsMod.warn("Failed to create custom icon", e);
            return;
        }

        Services.Waypoints.addCustomIcon(icon);
        onIconCreated(icon);
        resetCreateForm();
        setMode(Mode.BROWSE);
    }

    private void tryParseIcon() {
        if (createSaveButton == null) return;

        String name = iconNameInput.getTextBoxInput().trim();
        String base64 = iconBase64Input.getTextBoxInput().trim();

        // The name changes on every key press, but the texture only has to be decoded again when it has changed
        if (!base64.equals(parsedBase64)) {
            parsedBase64 = base64;
            parseTexture(base64);
        }

        if (name.isEmpty()) {
            errorText = Component.translatable("screens.wynntils.map.iconSelectionScreen.invalidName");
        } else if (isCustomIconNameTaken(name)) {
            errorText = Component.translatable("screens.wynntils.map.iconSelectionScreen.duplicateName");
        } else {
            errorText = previewIcon == null ? textureError : null;
        }

        createSaveButton.active = errorText == null;
    }

    private boolean isCustomIconNameTaken(String name) {
        String candidateId = CUSTOM_ICON_PREFIX + name;
        return Services.Waypoints.getCustomIcons().stream()
                .anyMatch(icon -> icon.getIconId().equals(candidateId));
    }

    private void parseTexture(String base64) {
        clearPreview();
        textureError = Component.translatable("screens.wynntils.map.iconSelectionScreen.invalidBase64");

        if (base64.isEmpty()) return;

        if (base64.length() > MapIconImpl.MAX_BASE64_LENGTH) {
            // Checked before decoding, so that a huge texture is never even decoded
            textureError = getTooLargeText();
            return;
        }

        try {
            previewIcon = new MapIconImpl(PREVIEW_ICON_ID, Base64.getDecoder().decode(base64));
        } catch (MapIconImpl.IconTooLargeException e) {
            textureError = getTooLargeText();
        } catch (IOException | IllegalArgumentException e) {
            // Expected while the texture is being typed, the error is shown on the screen
        }
    }

    private static Component getTooLargeText() {
        return Component.translatable(
                "screens.wynntils.map.iconSelectionScreen.tooLarge",
                MapIconImpl.MAX_ICON_SIZE,
                MapIconImpl.MAX_ICON_SIZE);
    }

    private void resetCreateForm() {
        if (iconNameInput != null) {
            iconNameInput.setTextBoxInput("");
        }
        if (iconBase64Input != null) {
            iconBase64Input.setTextBoxInput("");
        }
        clearPreview();
        parsedBase64 = null;
        errorText = Component.translatable("screens.wynntils.map.iconSelectionScreen.invalidName");
        if (createSaveButton != null) {
            createSaveButton.active = false;
        }
    }

    private void clearPreview() {
        if (previewIcon != null) {
            previewIcon.close();
            previewIcon = null;
        }
    }

    private enum Mode {
        BROWSE,
        CREATE
    }
}
