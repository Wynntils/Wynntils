/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.guides.gear;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Services;
import com.wynntils.screens.guides.widgets.GuideButton;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;

public class GearGuideButton extends GuideButton {
    private static final Map<String, Texture> WEAPON_ICONS = Map.<String, Texture>ofEntries(
            Map.entry("bow.air1", Texture.GUIDE_BOW_AIR_1),
            Map.entry("bow.air2", Texture.GUIDE_BOW_AIR_2),
            Map.entry("bow.air3", Texture.GUIDE_BOW_AIR_3),
            Map.entry("bow.basicGold", Texture.GUIDE_BOW_BASIC_GOLD),
            Map.entry("bow.basicWood", Texture.GUIDE_BOW_BASIC_WOOD),
            Map.entry("bow.earth1", Texture.GUIDE_BOW_EARTH_1),
            Map.entry("bow.earth2", Texture.GUIDE_BOW_EARTH_2),
            Map.entry("bow.earth3", Texture.GUIDE_BOW_EARTH_3),
            Map.entry("bow.fire1", Texture.GUIDE_BOW_FIRE_1),
            Map.entry("bow.fire2", Texture.GUIDE_BOW_FIRE_2),
            Map.entry("bow.fire3", Texture.GUIDE_BOW_FIRE_3),
            Map.entry("bow.multi1", Texture.GUIDE_BOW_MULTI_1),
            Map.entry("bow.multi2", Texture.GUIDE_BOW_MULTI_2),
            Map.entry("bow.multi3", Texture.GUIDE_BOW_MULTI_3),
            Map.entry("bow.phoenix", Texture.GUIDE_BOW_PHOENIX),
            Map.entry("bow.thunder1", Texture.GUIDE_BOW_THUNDER_1),
            Map.entry("bow.thunder2", Texture.GUIDE_BOW_THUNDER_2),
            Map.entry("bow.thunder3", Texture.GUIDE_BOW_THUNDER_3),
            Map.entry("bow.water1", Texture.GUIDE_BOW_WATER_1),
            Map.entry("bow.water2", Texture.GUIDE_BOW_WATER_2),
            Map.entry("bow.water3", Texture.GUIDE_BOW_WATER_3),
            Map.entry("dagger.air1", Texture.GUIDE_DAGGER_AIR_1),
            Map.entry("dagger.air2", Texture.GUIDE_DAGGER_AIR_2),
            Map.entry("dagger.air3", Texture.GUIDE_DAGGER_AIR_3),
            Map.entry("dagger.basicGold", Texture.GUIDE_DAGGER_BASIC_GOLD),
            Map.entry("dagger.basicWood", Texture.GUIDE_DAGGER_BASIC_WOOD),
            Map.entry("dagger.earth1", Texture.GUIDE_DAGGER_EARTH_1),
            Map.entry("dagger.earth2", Texture.GUIDE_DAGGER_EARTH_2),
            Map.entry("dagger.earth3", Texture.GUIDE_DAGGER_EARTH_3),
            Map.entry("dagger.fire1", Texture.GUIDE_DAGGER_FIRE_1),
            Map.entry("dagger.fire2", Texture.GUIDE_DAGGER_FIRE_2),
            Map.entry("dagger.fire3", Texture.GUIDE_DAGGER_FIRE_3),
            Map.entry("dagger.multi1", Texture.GUIDE_DAGGER_MULTI_1),
            Map.entry("dagger.multi2", Texture.GUIDE_DAGGER_MULTI_2),
            Map.entry("dagger.multi3", Texture.GUIDE_DAGGER_MULTI_3),
            Map.entry("dagger.phoenix", Texture.GUIDE_DAGGER_PHOENIX),
            Map.entry("dagger.thunder1", Texture.GUIDE_DAGGER_THUNDER_1),
            Map.entry("dagger.thunder2", Texture.GUIDE_DAGGER_THUNDER_2),
            Map.entry("dagger.thunder3", Texture.GUIDE_DAGGER_THUNDER_3),
            Map.entry("dagger.water1", Texture.GUIDE_DAGGER_WATER_1),
            Map.entry("dagger.water2", Texture.GUIDE_DAGGER_WATER_2),
            Map.entry("dagger.water3", Texture.GUIDE_DAGGER_WATER_3),
            Map.entry("wand.air1", Texture.GUIDE_WAND_AIR_1),
            Map.entry("wand.air2", Texture.GUIDE_WAND_AIR_2),
            Map.entry("wand.air3", Texture.GUIDE_WAND_AIR_3),
            Map.entry("wand.basicDiamond", Texture.GUIDE_WAND_BASIC_DIAMOND),
            Map.entry("wand.basicGold", Texture.GUIDE_WAND_BASIC_GOLD),
            Map.entry("wand.basicWood", Texture.GUIDE_WAND_BASIC_WOOD),
            Map.entry("wand.earth1", Texture.GUIDE_WAND_EARTH_1),
            Map.entry("wand.earth2", Texture.GUIDE_WAND_EARTH_2),
            Map.entry("wand.earth3", Texture.GUIDE_WAND_EARTH_3),
            Map.entry("wand.fire1", Texture.GUIDE_WAND_FIRE_1),
            Map.entry("wand.fire2", Texture.GUIDE_WAND_FIRE_2),
            Map.entry("wand.fire3", Texture.GUIDE_WAND_FIRE_3),
            Map.entry("wand.multi1", Texture.GUIDE_WAND_MULTI_1),
            Map.entry("wand.multi2", Texture.GUIDE_WAND_MULTI_2),
            Map.entry("wand.multi3", Texture.GUIDE_WAND_MULTI_3),
            Map.entry("wand.phoenix", Texture.GUIDE_WAND_PHOENIX),
            Map.entry("wand.thunder1", Texture.GUIDE_WAND_THUNDER_1),
            Map.entry("wand.thunder2", Texture.GUIDE_WAND_THUNDER_2),
            Map.entry("wand.thunder3", Texture.GUIDE_WAND_THUNDER_3),
            Map.entry("wand.water1", Texture.GUIDE_WAND_WATER_1),
            Map.entry("wand.water2", Texture.GUIDE_WAND_WATER_2),
            Map.entry("wand.water3", Texture.GUIDE_WAND_WATER_3),
            Map.entry("relik.air1", Texture.GUIDE_RELIK_AIR_1),
            Map.entry("relik.air2", Texture.GUIDE_RELIK_AIR_2),
            Map.entry("relik.air3", Texture.GUIDE_RELIK_AIR_3),
            Map.entry("relik.basicGold", Texture.GUIDE_RELIK_BASIC_GOLD),
            Map.entry("relik.basicWood", Texture.GUIDE_RELIK_BASIC_WOOD),
            Map.entry("relik.earth1", Texture.GUIDE_RELIK_EARTH_1),
            Map.entry("relik.earth2", Texture.GUIDE_RELIK_EARTH_2),
            Map.entry("relik.earth3", Texture.GUIDE_RELIK_EARTH_3),
            Map.entry("relik.fire1", Texture.GUIDE_RELIK_FIRE_1),
            Map.entry("relik.fire2", Texture.GUIDE_RELIK_FIRE_2),
            Map.entry("relik.fire3", Texture.GUIDE_RELIK_FIRE_3),
            Map.entry("relik.multi1", Texture.GUIDE_RELIK_MULTI_1),
            Map.entry("relik.multi2", Texture.GUIDE_RELIK_MULTI_2),
            Map.entry("relik.multi3", Texture.GUIDE_RELIK_MULTI_3),
            Map.entry("relik.phoenix", Texture.GUIDE_RELIK_PHOENIX),
            Map.entry("relik.thunder1", Texture.GUIDE_RELIK_THUNDER_1),
            Map.entry("relik.thunder2", Texture.GUIDE_RELIK_THUNDER_2),
            Map.entry("relik.thunder3", Texture.GUIDE_RELIK_THUNDER_3),
            Map.entry("relik.water1", Texture.GUIDE_RELIK_WATER_1),
            Map.entry("relik.water2", Texture.GUIDE_RELIK_WATER_2),
            Map.entry("relik.water3", Texture.GUIDE_RELIK_WATER_3),
            Map.entry("spear.air1", Texture.GUIDE_SPEAR_AIR_1),
            Map.entry("spear.air2", Texture.GUIDE_SPEAR_AIR_2),
            Map.entry("spear.air3", Texture.GUIDE_SPEAR_AIR_3),
            Map.entry("spear.basicGold", Texture.GUIDE_SPEAR_BASIC_GOLD),
            Map.entry("spear.basicWood", Texture.GUIDE_SPEAR_BASIC_WOOD),
            Map.entry("spear.earth1", Texture.GUIDE_SPEAR_EARTH_1),
            Map.entry("spear.earth2", Texture.GUIDE_SPEAR_EARTH_2),
            Map.entry("spear.earth3", Texture.GUIDE_SPEAR_EARTH_3),
            Map.entry("spear.fire1", Texture.GUIDE_SPEAR_FIRE_1),
            Map.entry("spear.fire2", Texture.GUIDE_SPEAR_FIRE_2),
            Map.entry("spear.fire3", Texture.GUIDE_SPEAR_FIRE_3),
            Map.entry("spear.multi1", Texture.GUIDE_SPEAR_MULTI_1),
            Map.entry("spear.multi2", Texture.GUIDE_SPEAR_MULTI_2),
            Map.entry("spear.multi3", Texture.GUIDE_SPEAR_MULTI_3),
            Map.entry("spear.phoenix", Texture.GUIDE_SPEAR_PHOENIX),
            Map.entry("spear.thunder1", Texture.GUIDE_SPEAR_THUNDER_1),
            Map.entry("spear.thunder2", Texture.GUIDE_SPEAR_THUNDER_2),
            Map.entry("spear.thunder3", Texture.GUIDE_SPEAR_THUNDER_3),
            Map.entry("spear.water1", Texture.GUIDE_SPEAR_WATER_1),
            Map.entry("spear.water2", Texture.GUIDE_SPEAR_WATER_2),
            Map.entry("spear.water3", Texture.GUIDE_SPEAR_WATER_3));

    private final GuideGearItemStack gearItemStack;
    private final Optional<Texture> weaponIcon;

    public GearGuideButton(int x, int y, GuideGearItemStack itemStack) {
        super(x, y, itemStack);

        this.gearItemStack = itemStack;
        this.weaponIcon =
                itemStack.getGearInfo().metaInfo().material().modelName().flatMap(this::getWeapontexture);

        // FIXME: This should be applied to the ItemMaterial when deserialized
        itemStack.set(
                DataComponents.TOOLTIP_STYLE,
                Identifier.withDefaultNamespace(
                        gearItemStack.getGearInfo().tier().getApiName()));
    }

    @Override
    protected void extractIcon(GuiGraphicsExtractor guiGraphics, int x, int y) {
        if (weaponIcon.isPresent()) {
            RenderUtils.drawScalingTexturedRect(guiGraphics, weaponIcon.get(), x, y, 16, 16);
        } else {
            super.extractIcon(guiGraphics, x, y);
        }
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (!itemName.isEmpty() && input.hasShiftDown()) {
            Services.Favorites.toggleFavorite(itemName);
            return;
        }

        if (input.input() == InputConstants.MOUSE_BUTTON_LEFT) {
            gearItemStack.changePage();
        }
    }

    @Override
    protected CustomColor getColor() {
        return CustomColor.fromTextColor(gearItemStack.getGearInfo().tier().getTextColor());
    }

    private Optional<Texture> getWeapontexture(String modelName) {
        return Optional.ofNullable(WEAPON_ICONS.get(modelName));
    }
}
