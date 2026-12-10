/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.cosmetics;

import com.mojang.blaze3d.platform.NativeImage;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Service;
import com.wynntils.features.embellishments.WynntilsCosmeticsFeature;
import com.wynntils.models.players.WynntilsUser;
import com.wynntils.models.players.type.CosmeticInfo;
import com.wynntils.services.cosmetics.type.WynntilsCapeLayer;
import com.wynntils.services.cosmetics.type.WynntilsElytraLayer;
import com.wynntils.services.cosmetics.type.WynntilsLayer;
import com.wynntils.utils.mc.McUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;

public class CosmeticsService extends Service {
    private static final BiFunction<
                    LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel>,
                    EntityRendererProvider.Context,
                    WynntilsLayer>
            CAPE_LAYER = (playerRenderer, renderProviderContext) ->
                    new WynntilsCapeLayer(playerRenderer, renderProviderContext);
    private static final BiFunction<
                    LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel>,
                    EntityRendererProvider.Context,
                    WynntilsLayer>
            ELYTRA_LAYER = (playerRenderer, renderProviderContext) ->
                    new WynntilsElytraLayer(playerRenderer, renderProviderContext);

    private static final List<
                    BiFunction<
                            LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel>,
                            EntityRendererProvider.Context,
                            WynntilsLayer>>
            REGISTERED_LAYERS = List.of(CAPE_LAYER, ELYTRA_LAYER);

    private final Map<UUID, Identifier[]> cosmeticTextures = new ConcurrentHashMap<>();

    public CosmeticsService() {
        super(List.of());
    }

    // Note: This method is static deliberately.
    // We don't want to reference Models in the mixin this is called, due to it's unpredictable class loading.
    public static List<
                    BiFunction<
                            LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel>,
                            EntityRendererProvider.Context,
                            WynntilsLayer>>
            getRegisteredLayers() {
        return REGISTERED_LAYERS;
    }

    public boolean shouldRenderCape(Player player, boolean elytra) {
        if (player.isInvisible() || !player.isModelPartShown(PlayerModelPart.CAPE)) return false;
        if (Models.Player.getWynntilsUser(player) == null || getUserCosmeticTexture(player) == null) {
            return false;
        }

        if (McUtils.player() == player
                && !Managers.Feature.getFeatureInstance(WynntilsCosmeticsFeature.class)
                        .renderOwnCape
                        .get()) {
            return false;
        }

        CosmeticInfo cosmetics = Models.Player.getWynntilsUser(player).cosmetics();
        return (elytra ? cosmetics.hasElytra() : cosmetics.hasCape());
    }

    public Identifier getCapeTexture(Player player) {
        Identifier[] textures = getUserCosmeticTexture(player);
        if (textures == null) return null;

        int frames = textures.length;
        if (frames == 1) return textures[0];

        // This makes animated capes cycle through all their frames in 2 seconds,
        // regardless of how many frames of animation are present. Could be changed to an account setting?
        double percentage = ((System.currentTimeMillis() % 2000) / 2000d);
        int currentFrame = (int) (frames * percentage);
        return textures[currentFrame];
    }

    public void loadCosmeticTextures(UUID uuid, WynntilsUser user) {
        if (user.cosmetics().texture() == null || user.cosmetics().texture().isEmpty()) return;
        if (cosmeticTextures.containsKey(uuid)) return;

        byte[] textureBytes = Base64.getDecoder().decode(user.cosmetics().texture());
        ByteArrayInputStream byteStream = new ByteArrayInputStream(textureBytes);
        try (NativeImage image = NativeImage.read(byteStream)) {
            int frames = (image.getHeight() * 2) / image.getWidth();
            int frameHeight = image.getHeight() / frames;

            Identifier[] locations = new Identifier[frames];
            String baseLocation = "wynntils:capes/" + uuid.toString().replace("-", "");

            if (frames == 1) { // not animated
                locations[0] = Identifier.parse(baseLocation);
                TextureResources texture = TextureResources.from2dImage(() -> uuid + " Wynntils Cape", image);
                McUtils.mc().getTextureManager().registerProvider(locations[0], new ExternalTextureProvider(texture));
            } else { // animated
                for (int i = 0; i < frames; i++) {
                    try (NativeImage frame = new NativeImage(frameHeight * 2, frameHeight, false)) {
                        image.copyRect(frame, 0, frameHeight * i, 0, 0, frameHeight * 2, frameHeight, false, false);

                        locations[i] = Identifier.parse(baseLocation + "/" + i);
                        String label = uuid + " Wynntils Cape frame " + i;
                        TextureResources texture = TextureResources.from2dImage(() -> label, frame);
                        McUtils.mc()
                                .getTextureManager()
                                .registerProvider(locations[i], new ExternalTextureProvider(texture));
                    }
                }
            }

            cosmeticTextures.put(uuid, locations);
        } catch (IOException e) {
            WynntilsMod.warn("IOException occurred while loading cosmetics for user " + uuid, e);
        }
    }

    private Identifier[] getUserCosmeticTexture(Player player) {
        return cosmeticTextures.getOrDefault(Models.Player.getUserUUID(player), null);
    }
}
