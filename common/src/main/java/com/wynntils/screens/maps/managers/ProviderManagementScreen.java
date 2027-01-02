/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.managers;

import com.google.common.collect.Lists;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.screens.BoundedWynntilsScreen;
import com.wynntils.core.text.StyledText;
import com.wynntils.screens.base.TooltipProvider;
import com.wynntils.screens.base.widgets.TextInputBoxWidget;
import com.wynntils.screens.maps.managers.type.ProviderManagerMode;
import com.wynntils.screens.maps.managers.type.ProviderType;
import com.wynntils.screens.maps.managers.widgets.ManagerSearchWidget;
import com.wynntils.screens.maps.managers.widgets.StyledInfoButton;
import com.wynntils.screens.maps.managers.widgets.providermanager.DescriptionScrollBarWidget;
import com.wynntils.screens.maps.managers.widgets.providermanager.NewProviderButton;
import com.wynntils.screens.maps.managers.widgets.providermanager.OpenLocalProviderFolderButton;
import com.wynntils.screens.maps.managers.widgets.providermanager.ProviderInfoScrollBarWidget;
import com.wynntils.screens.maps.managers.widgets.providermanager.ProviderScrollBarWidget;
import com.wynntils.screens.maps.managers.widgets.providermanager.RefreshLocalProvidersButton;
import com.wynntils.screens.maps.managers.widgets.providermanager.RemoteProviderCreationWidget;
import com.wynntils.screens.maps.managers.widgets.providermanager.RemoveProviderButton;
import com.wynntils.screens.maps.managers.widgets.providermanager.SaveRemoteProviderButton;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.services.mapdata.providers.json.JsonProvider;
import com.wynntils.services.mapdata.providers.json.JsonProviderInfo;
import com.wynntils.services.mapdata.providers.type.MapDataProvider;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.TextRenderer;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ProviderManagementScreen extends BoundedWynntilsScreen {
    private static final int WIDTH_OFFSET = 15;
    private static final int HEIGHT_OFFSET = 18;

    private final Screen previousScreen;
    private int offsetX;
    private int offsetY;

    private ProviderManagerMode providerManagerMode = ProviderManagerMode.NONE;

    private String selectedCompleteProviderId = "";
    private ProviderType selectedProviderType;
    // Kept here rather than in the info widget, so it survives the widgets being rebuilt on resize
    private ProviderInfoScrollBarWidget.Mode selectedInfoMode = ProviderInfoScrollBarWidget.Mode.FEATURES;

    private StyledInfoButton infoWidget;
    public ManagerSearchWidget providerSearchWidget;
    public ProviderScrollBarWidget providerScrollBarWidget;

    public ProviderInfoScrollBarWidget providerInfoScrollBarWidget;
    public DescriptionScrollBarWidget descriptionScrollBarWidget;
    public RemoveProviderButton removeProviderButton;

    public NewProviderButton newProviderButton;
    public RefreshLocalProvidersButton refreshLocalProvidersButton;

    public OpenLocalProviderFolderButton openLocalProviderFolderButton;
    public RemoteProviderCreationWidget remoteProviderCreationWidget;

    private ProviderManagementScreen(Screen previousScreen) {
        super(Component.literal("Provider Management Screen"));
        this.previousScreen = previousScreen;
    }

    public static Screen create(Screen previousScreen) {
        return new ProviderManagementScreen(previousScreen);
    }

    // This makes it so when we open a color picker screen or an icon selection screen that the widgets do not get
    // cleared.
    @Override
    protected void rebuildWidgets() {
        providerInfoScrollBarWidget.populateWidgets();
    }

    @Override
    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        super.rebuildWidgets();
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

        infoWidget = new StyledInfoButton(
                offsetX + WIDTH_OFFSET + 546 - 20,
                offsetY + HEIGHT_OFFSET,
                Component.translatable("screens.wynntils.map.managers.providerManager.infoWidget.overview.title"),
                buildInfoTooltip());
        this.addRenderableWidget(infoWidget);

        providerSearchWidget = new ManagerSearchWidget(
                offsetX + WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET,
                250 - 5 - Texture.BUILD_LOADOUTS_SEARCH_ICON.width(),
                20,
                (text) -> providerScrollBarWidget.updateWidgetPositions(),
                this);
        this.addRenderableWidget(providerSearchWidget);

        providerScrollBarWidget =
                new ProviderScrollBarWidget(offsetX + WIDTH_OFFSET, offsetY + HEIGHT_OFFSET + 25, 250, 284 - 50, this);
        this.addRenderableWidget(providerScrollBarWidget);

        // provider info menu

        providerInfoScrollBarWidget = new ProviderInfoScrollBarWidget(
                offsetX + WIDTH_OFFSET + 250 + 5, offsetY + HEIGHT_OFFSET + 25 + 18, 291, 284 - 25 - 100 - 27, this);
        this.addRenderableWidget(providerInfoScrollBarWidget);

        descriptionScrollBarWidget = new DescriptionScrollBarWidget(
                offsetX + WIDTH_OFFSET + 250 + 5, offsetY + HEIGHT_OFFSET + 207 - 27, 291, 79, this);
        this.addRenderableWidget(descriptionScrollBarWidget);

        removeProviderButton = new RemoveProviderButton(
                offsetX + WIDTH_OFFSET + 250 + 5 + 291 / 2 - 100 / 2,
                offsetY + HEIGHT_OFFSET + 207 + 52 + 5,
                100,
                20,
                this);
        this.addRenderableWidget(removeProviderButton);

        // end region

        // new provider menu

        newProviderButton =
                new NewProviderButton(offsetX + WIDTH_OFFSET, offsetY + HEIGHT_OFFSET + 25 + 284 - 45, 100, 20, this);
        this.addRenderableWidget(newProviderButton);

        refreshLocalProvidersButton = new RefreshLocalProvidersButton(
                offsetX + WIDTH_OFFSET + 100 + 10, offsetY + HEIGHT_OFFSET + 25 + 284 - 45, 140, 20, this);
        this.addRenderableWidget(refreshLocalProvidersButton);

        openLocalProviderFolderButton = new OpenLocalProviderFolderButton(
                offsetX + WIDTH_OFFSET + 250 + 5 + 5, offsetY + HEIGHT_OFFSET + 55, 291 - 10, 20, this);
        this.addRenderableWidget(openLocalProviderFolderButton);

        remoteProviderCreationWidget = new RemoteProviderCreationWidget(
                offsetX + WIDTH_OFFSET + 250 + 5, offsetY + HEIGHT_OFFSET + 25 + 100, 291, 284 - 50 - 100, this);
        this.addRenderableWidget(remoteProviderCreationWidget);

        // end region

        if (providerManagerMode == ProviderManagerMode.DEFAULT) {
            // The widgets were rebuilt (for example on resize), so apply the selection to them again
            setSelectedProvider(selectedCompleteProviderId, selectedProviderType);
        } else {
            updateMenu();
        }
    }

    @Override
    public void doBoundedExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        extractBackgroundTexture(guiGraphics);

        extractNewProviderMenu(guiGraphics);

        renderables.forEach(renderable -> renderable.extractRenderState(guiGraphics));
        extractTooltips(guiGraphics);
    }

    private void extractBackgroundTexture(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.blit(guiGraphics, Texture.MANAGER_BACKGROUND, offsetX, offsetY);
    }

    private void extractNewProviderMenu(GuiGraphicsExtractor guiGraphics) {
        if (providerManagerMode == ProviderManagerMode.NEW_PROVIDER) {
            // Local provider
            RenderUtils.blitNineSlice(
                    guiGraphics,
                    Texture.MANAGER_WIDGET_BACKGROUND,
                    offsetX + WIDTH_OFFSET + 250 + 5,
                    offsetY + HEIGHT_OFFSET + 25,
                    291,
                    100 - 44);

            RenderUtils.blitNineSlice(
                    guiGraphics,
                    Texture.MANAGER_SCROLL_BAR_HEADER,
                    offsetX + WIDTH_OFFSET + 250 + 5 + 10,
                    offsetY + HEIGHT_OFFSET + 25 - 8 + 1,
                    150,
                    16);

            TextRenderer.text(
                    guiGraphics,
                    StyledText.fromComponent(
                            Component.translatable("screens.wynntils.map.managers.providerManager.localProviderText")),
                    offsetX + WIDTH_OFFSET + 250 + 5 + 10 + 20,
                    offsetY + HEIGHT_OFFSET + 25 + 1,
                    CommonColors.WHITE,
                    HorizontalAlignment.LEFT,
                    VerticalAlignment.MIDDLE,
                    TextShadow.NORMAL);
            // end region

            // The remote provider section is rendered by the RemoteProviderCreationWidget
        }
    }

    private List<Component> buildInfoTooltip() {
        List<Component> lines = new ArrayList<>();

        // Overview
        lines.add(Component.translatable("screens.wynntils.map.managers.providerManager.infoWidget.overview.title")
                .withStyle(ChatFormatting.GOLD));

        Component overviewDescription =
                Component.translatable("screens.wynntils.map.managers.providerManager.infoWidget.overview.description");

        lines.add(overviewDescription.copy().withStyle(ChatFormatting.GRAY));

        lines.add(Component.empty());

        // Provider types
        lines.add(Component.translatable("screens.wynntils.map.managers.providerManager.infoWidget.types.title")
                .withStyle(ChatFormatting.GOLD));

        Component typesDescription =
                Component.translatable("screens.wynntils.map.managers.providerManager.infoWidget.types.description");

        lines.add(typesDescription.copy().withStyle(ChatFormatting.GRAY));

        ProviderType currentType = selectedProviderType;

        for (ProviderType type : ProviderType.values()) {
            lines.add(Component.empty());

            boolean isCurrent = type == currentType;
            ChatFormatting labelColor = isCurrent ? ChatFormatting.RED : ChatFormatting.WHITE;

            Component typeLabel = Component.literal(type.getDisplayName()).withStyle(labelColor);

            if (isCurrent) {
                typeLabel = typeLabel
                        .copy()
                        .append(" ")
                        .append(Component.translatable(
                                        "screens.wynntils.map.managers.providerManager.infoWidget.types.current")
                                .withStyle(labelColor));
            }

            lines.add(Component.literal("- ").withStyle(ChatFormatting.GOLD).append(typeLabel));

            Component typeDescription = switch (type) {
                case BUILT_IN ->
                    Component.translatable(
                            "screens.wynntils.map.managers.providerManager.infoWidget.types.builtIn.description");
                case JSON_BUNDLED ->
                    Component.translatable(
                            "screens.wynntils.map.managers.providerManager.infoWidget.types.jsonBundled.description");
                case JSON_LOCAL ->
                    Component.translatable(
                            "screens.wynntils.map.managers.providerManager.infoWidget.types.jsonLocal.description");
                case JSON_REMOTE ->
                    Component.translatable(
                            "screens.wynntils.map.managers.providerManager.infoWidget.types.jsonRemote.description");
            };

            lines.add(typeDescription.copy().withStyle(ChatFormatting.GRAY));
        }

        return lines;
    }

    private void extractTooltips(GuiGraphicsExtractor guiGraphics) {
        for (GuiEventListener child : children()) {
            if (!child.isMouseOver(guiGraphics.mouseX(), guiGraphics.mouseY())) continue;

            TooltipProvider tooltipProvider = null;

            if (child instanceof TooltipProvider provider) {
                tooltipProvider = provider;

            } else if (child == remoteProviderCreationWidget) {
                SaveRemoteProviderButton saveButton = remoteProviderCreationWidget.getSaveButton();

                if (saveButton.isMouseOver(guiGraphics.mouseX(), guiGraphics.mouseY())) {
                    tooltipProvider = saveButton;
                }
            }

            if (tooltipProvider == null) continue;

            List<Component> lines = tooltipProvider.getTooltipLines();
            if (lines.isEmpty()) continue;

            guiGraphics.setTooltipForNextFrame(
                    Lists.transform(lines, Component::getVisualOrderText), guiGraphics.mouseX(), guiGraphics.mouseY());
            break;
        }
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
    public void onClose() {
        McUtils.setScreen(previousScreen);
    }

    private void updateMenu() {
        providerInfoScrollBarWidget.setVisible(false);
        descriptionScrollBarWidget.setVisible(false);
        openLocalProviderFolderButton.setVisible(false);
        removeProviderButton.setVisible(false);
        remoteProviderCreationWidget.setVisible(providerManagerMode == ProviderManagerMode.NEW_PROVIDER);

        if (providerManagerMode == ProviderManagerMode.DEFAULT) {
            providerInfoScrollBarWidget.setVisible(true);
            descriptionScrollBarWidget.setVisible(true);
            descriptionScrollBarWidget.updateContentHeight();

            // Bundled providers ship with Wynntils, so only local and remote ones can be removed
            boolean removable = getSelectedJsonProviderInfo()
                    .map(info -> info.providerType() != JsonProviderInfo.JsonProviderType.BUNDLED)
                    .orElse(false);

            if (removable) {
                removeProviderButton.setVisible(true);
                descriptionScrollBarWidget.setHeight(79);
            } else {
                removeProviderButton.setVisible(false);
                descriptionScrollBarWidget.setHeight(79 + 25);
            }

        } else if (providerManagerMode == ProviderManagerMode.NEW_PROVIDER) {
            openLocalProviderFolderButton.setVisible(true);
        }
    }

    public void setSelectedProvider(String completeProviderId, ProviderType providerType) {
        selectedCompleteProviderId = completeProviderId;
        selectedProviderType = providerType;

        Services.MapData.ensureProviderLoaded(completeProviderId, () -> scheduleRefreshAfterLoad(completeProviderId));

        providerInfoScrollBarWidget.populateWidgets();
        infoWidget.setTooltipLines(buildInfoTooltip());

        Optional<MapDataProvider> providerOptional =
                Services.MapData.getProviderFromId(getSelectedCompleteProviderId());

        if (providerOptional.isEmpty()) {
            descriptionScrollBarWidget.setDescription(null);
            setProviderManagerMode(ProviderManagerMode.NONE);
            return;
        }

        if (providerOptional.isPresent()) {
            MapDataProvider provider = providerOptional.get();

            if (provider instanceof BuiltInProvider builtInProvider) {
                descriptionScrollBarWidget.setDescription(StyledText.fromComponent(builtInProvider.getDescription()));

            } else if (provider instanceof JsonProvider jsonProvider) {
                descriptionScrollBarWidget.setDescription(jsonProvider
                        .getDescription()
                        .map(StyledText::fromComponent)
                        .orElse(null));

            } else {
                descriptionScrollBarWidget.setDescription(null);
            }
        }

        descriptionScrollBarWidget.updateContentHeight();
        setProviderManagerMode(ProviderManagerMode.DEFAULT);
        updateMenu();
    }

    /**
     * Rebuilds what is shown for the provider once it has finished loading. Safe to call from any thread, the refresh
     * itself is run on the main thread.
     */
    public void scheduleRefreshAfterLoad(String completeProviderId) {
        McUtils.mc().execute(() -> refreshAfterProviderLoaded(completeProviderId));
    }

    private void refreshAfterProviderLoaded(String completeProviderId) {
        if (McUtils.screen() != this) return;
        if (!completeProviderId.equals(selectedCompleteProviderId)) return;

        refreshSelectedProvider();
    }

    public void refreshSelectedProvider() {
        if (providerManagerMode != ProviderManagerMode.DEFAULT) return;

        setSelectedProvider(selectedCompleteProviderId, selectedProviderType);
    }

    public void clearSelectionIfProviderMissing() {
        if (providerManagerMode != ProviderManagerMode.DEFAULT) return;
        if (Services.MapData.getProviderFromId(selectedCompleteProviderId).isPresent()) return;

        setSelectedProvider("", null);
    }

    public String getSelectedCompleteProviderId() {
        return selectedCompleteProviderId;
    }

    public Optional<JsonProviderInfo> getSelectedJsonProviderInfo() {
        return Services.MapData.getJsonProviderInfoByCompleteId(selectedCompleteProviderId);
    }

    public ProviderType getSelectedProviderType() {
        return selectedProviderType;
    }

    public void setProviderManagerMode(ProviderManagerMode providerManagerMode) {
        this.providerManagerMode = providerManagerMode;
        updateMenu();
    }

    public ProviderInfoScrollBarWidget.Mode getSelectedInfoMode() {
        return selectedInfoMode;
    }

    public void setSelectedInfoMode(ProviderInfoScrollBarWidget.Mode mode) {
        selectedInfoMode = mode;
    }
}
