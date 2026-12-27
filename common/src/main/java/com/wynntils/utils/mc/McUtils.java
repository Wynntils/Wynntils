/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.mc;

import com.mojang.blaze3d.platform.Window;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Services;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.fonts.wynnfonts.BannerPillFont;
import com.wynntils.utils.colors.CustomColor;
import java.io.File;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * This is a "high-quality misc" class for Minecraft utilities without an aspect on Wynntils
 * commonly used. Tags used more often should be moved elsewhere Keep the names short, but distinct.
 */
public final class McUtils {
    public static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public static UUID getUserProfileUUID() {
        // If we are running tests, then Minecraft is not available, so return a dummy UUID
        if (mc() == null) return UUID.fromString("00000000-0000-0000-0000-000000000000");

        return mc().getUser().getProfileId();
    }

    public static File getGameDirectory() {
        // If we are running tests, then Minecraft is not available, so return a suitable directory
        if (mc() == null) return new File("../build/tmp/");

        return mc().gameDirectory;
    }

    public static LocalPlayer player() {
        return mc().player;
    }

    public static String playerName() {
        return player().getName().getString();
    }

    public static Options options() {
        return mc().options;
    }

    public static InventoryMenu inventoryMenu() {
        return player().inventoryMenu;
    }

    public static AbstractContainerMenu containerMenu() {
        return player().containerMenu;
    }

    public static Inventory inventory() {
        return player().getInventory();
    }

    public static Window window() {
        return mc().getWindow();
    }

    public static double guiScale() {
        return window().getGuiScale();
    }

    public static Screen screen() {
        if (mc().gui == null) return null;

        return mc().gui.screen();
    }

    public static void setScreen(Screen screen) {
        mc().gui.setScreen(screen);
    }

    public static ChatComponent getChat() {
        return mc().gui.hud.getChat();
    }

    public static ToastManager toastManager() {
        return mc().gui.toastManager();
    }

    public static void playSoundUI(SoundEvent sound) {
        playSoundUI(sound, 0.25F, 1.0F);
    }

    public static void playSoundUI(SoundEvent sound, float volume, float pitch) {
        playSound(sound, SoundSource.UI, volume, pitch);
    }

    public static void playSoundMaster(SoundEvent sound) {
        playSoundMaster(sound, 1.0F, 1.0F);
    }

    public static void playSoundMaster(SoundEvent sound, float volume, float pitch) {
        playSound(sound, SoundSource.MASTER, volume, pitch);
    }

    public static void playSoundAmbient(SoundEvent sound) {
        playSoundAmbient(sound, 1.0F, 1.0F);
    }

    public static void playSoundAmbient(SoundEvent sound, float volume, float pitch) {
        playSound(sound, SoundSource.AMBIENT, volume, pitch);
    }

    private static void playSound(SoundEvent sound, SoundSource soundSource, float volume, float pitch) {
        // Pitch and volume are switched in the convenience method for creating this instance,
        // so use the fully qualified method with the correct order
        mc().getSoundManager()
                .play(new SimpleSoundInstance(
                        sound.location(),
                        soundSource,
                        volume,
                        pitch,
                        SoundInstance.createUnseededRandom(),
                        false,
                        0,
                        SoundInstance.Attenuation.NONE,
                        0.0,
                        0.0,
                        0.0,
                        true));
    }

    public static int getChatWidth() {
        return ChatComponent.getWidth(mc().options.chatWidth().get());
    }

    public static void sendMessageToClient(Component component) {
        mc().gui.chatListener().handleSystemMessage(component, false);
    }

    public static void sendWynntilsPrefixMessage(Component component) {
        StyledText styledText = StyledText.fromComponent(component);
        // If called early then addWynntilsPrefix will crash as it relies on options.chatWidth().
        // We can just log the message instead as it wouldn't be visible anyway
        if (options() == null) {
            WynntilsMod.info(styledText.getString());
            return;
        }

        StyledText wrapedText = StyledTextUtils.addWynntilsPrefix(styledText);

        sendMessageToClient(wrapedText.getComponent());
    }

    public static void sendWynntilsPillMessage(Component component) {
        sendMessageToClient(Component.empty()
                .append(BannerPillFont.buildMessage(
                        "wynntils",
                        CustomColor.fromChatFormatting(ChatFormatting.AQUA),
                        CustomColor.fromChatFormatting(ChatFormatting.BLACK),
                        " "))
                .append(component));
    }

    public static void removeMessageFromChat(Component component) {
        StyledText comparison = StyledText.fromComponent(component);
        Services.ChatTab.modifyChatHistory(allMessages -> allMessages.removeIf(
                guiMessage -> StyledText.fromComponent(guiMessage.content()).equals(comparison)));
    }

    public static void sendErrorToClient(String errorMsg) {
        WynntilsMod.warn("Chat error message sent: " + errorMsg);
        McUtils.sendWynntilsPrefixMessage(Component.literal(errorMsg).withStyle(ChatFormatting.RED));
    }

    public static void sendPacket(Packet<?> packet) {
        if (mc().getConnection() == null) {
            WynntilsMod.error(
                    "Tried to send packet: \"" + packet.getClass().getSimpleName() + "\", but connection was null.");
            return;
        }

        mc().getConnection().send(packet);
    }

    public static void sendSequencedPacket(PredictiveAction predictiveAction) {
        mc().gameMode.startPrediction(mc().level, predictiveAction);
    }

    /**
     * Sends some chat message directly to the server.
     * Does not respect ChatTabFeature settings.
     * @param message The message to send.
     */
    public static void sendChat(String message) {
        mc().getConnection().sendChat(message);
    }

    public static void openChatScreen(String keybindCommand) {
        ChatComponent.ChatMethod chatMethod =
                keybindCommand.startsWith("/") ? ChatComponent.ChatMethod.COMMAND : ChatComponent.ChatMethod.MESSAGE;

        // Route through ChatComponent so the existing createScreen mixin can post ChatScreenCreateEvent.
        getChat().saveAsDraft(keybindCommand);
        getChat().openScreen(chatMethod, ChatScreen::new);
    }

    public static void displayToast(Component title, Component message, long displayTimeMs) {
        toastManager().addToast(new SystemToast(new SystemToast.SystemToastId(displayTimeMs), title, message));
    }
}
