/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Services;
import com.wynntils.features.players.HadesFeature;
import com.wynntils.hades.objects.HadesConnection;
import com.wynntils.hades.protocol.enums.HadesVersion;
import com.wynntils.hades.protocol.interfaces.adapters.IHadesClientAdapter;
import com.wynntils.hades.protocol.packets.client.HCPacketAuthenticate;
import com.wynntils.hades.protocol.packets.server.HSPacketAuthenticationResponse;
import com.wynntils.hades.protocol.packets.server.HSPacketClearMutual;
import com.wynntils.hades.protocol.packets.server.HSPacketDisconnect;
import com.wynntils.hades.protocol.packets.server.HSPacketDiscordLobbyServer;
import com.wynntils.hades.protocol.packets.server.HSPacketPlayerPing;
import com.wynntils.hades.protocol.packets.server.HSPacketPong;
import com.wynntils.hades.protocol.packets.server.HSPacketUpdateMutual;
import com.wynntils.services.hades.event.HadesEvent;
import com.wynntils.services.hades.event.HadesPlayerPingEvent;
import com.wynntils.services.hades.event.HadesUserEvent;
import com.wynntils.services.hades.type.PlayerPingData;
import com.wynntils.utils.mc.McUtils;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class HadesClientHandler implements IHadesClientAdapter {
    private final HadesConnection hadesConnection;
    private final HadesUserRegistry userRegistry;

    private volatile boolean explicitDisconnect = false;
    private volatile boolean disconnectReasonShown = false;
    private volatile boolean authenticated = false;
    private volatile long lastPongTime = System.currentTimeMillis();

    public HadesClientHandler(HadesConnection hadesConnection, HadesUserRegistry userRegistry) {
        this.hadesConnection = hadesConnection;
        this.userRegistry = userRegistry;

        // FIXME: This is needed for patching class loading issue with Forge EventBus:
        //        https://github.com/MinecraftForge/EventBus/issues/44
        Thread.currentThread().setContextClassLoader(WynntilsMod.class.getClassLoader());
    }

    public void disconnect() {
        explicitDisconnect = true;
        hadesConnection.disconnect();
    }

    private void disconnectWithReasonShown() {
        disconnectReasonShown = true;
        disconnect();
    }

    public long getLastPongTime() {
        return lastPongTime;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    @Override
    public void onConnect() {
        if (!Services.WynntilsAccount.isLoggedIn()) {
            disconnectWithReasonShown();

            if (Managers.Connection.onServer()) {
                McUtils.sendErrorToClient(
                        "Could not connect to the remote player server because you are not logged in on Athena.");
            }

            throw new IllegalStateException(
                    "Tried to auth to the remote player server without being logged in on Athena.");
        }

        hadesConnection.sendPacketAndFlush(
                new HCPacketAuthenticate(Services.WynntilsAccount.getToken(), HadesVersion.VERSION_0_7_0));
    }

    @Override
    public void onDisconnect() {
        boolean unexpected = !explicitDisconnect;
        McUtils.mc().execute(() -> WynntilsMod.postEvent(new HadesEvent.Disconnected(this, unexpected)));

        if (!unexpected && !disconnectReasonShown && Managers.Connection.onServer()) {
            McUtils.sendErrorToClient("Disconnected from the remote player server.");
        }

        WynntilsMod.info("Disconnected from the remote player server.");

        userRegistry.getHadesUserMap().clear();
    }

    @Override
    public void handleAuthenticationResponse(HSPacketAuthenticationResponse packet) {
        switch (packet.getResponse()) {
            case SUCCESS -> {
                WynntilsMod.info("Successfully connected to the remote player server: " + packet.getMessage());
                lastPongTime = System.currentTimeMillis();
                authenticated = true;
                McUtils.mc().execute(() -> WynntilsMod.postEvent(new HadesEvent.Authenticated()));
            }
            case INVALID_TOKEN -> {
                WynntilsMod.error(
                        "Got invalid token when trying to connect to the remote player server: " + packet.getMessage());
                disconnectWithReasonShown();

                if (Managers.Connection.onServer()) {
                    McUtils.sendWynntilsPrefixMessage(
                            Component.literal("Got invalid token when connecting the remote player server.")
                                    .withStyle(ChatFormatting.RED));
                }
            }
            case ERROR -> {
                WynntilsMod.error("Got an error trying to connect to the remote player server: " + packet.getMessage());
                hadesConnection.disconnect();
            }
        }
    }

    @Override
    public void handlePing(HSPacketPong packet) {
        lastPongTime = System.currentTimeMillis();
    }

    @Override
    public void handleUpdateMutual(HSPacketUpdateMutual packet) {
        if (!Managers.Feature.getFeatureInstance(HadesFeature.class)
                .getOtherPlayerInfo
                .get()) return;

        Optional<HadesUser> userOptional = userRegistry.getUser(packet.getUser());
        if (userOptional.isPresent()) {
            userOptional.get().updateFromPacket(packet);
        } else {
            HadesUser hadesUser = new HadesUser(packet);
            userRegistry.putUser(packet.getUser(), hadesUser);
            WynntilsMod.postEventOnMainThread(new HadesUserEvent.Added(hadesUser));
        }
    }

    @Override
    public void handlePlayerPing(HSPacketPlayerPing packet) {
        if (packet.getUsername().equals(McUtils.playerName())) {
            WynntilsMod.postEventOnMainThread(new HadesPlayerPingEvent.Self(PlayerPingData.fromPacket(packet)));
        } else if (!Services.Hades.shouldIgnorePing(packet.getUsername())) {
            WynntilsMod.postEventOnMainThread(new HadesPlayerPingEvent.Other(PlayerPingData.fromPacket(packet)));
        }
    }

    @Override
    public void handleDiscordLobbyServer(HSPacketDiscordLobbyServer packet) {
        // noop for now
    }

    @Override
    public void handleClearMutual(HSPacketClearMutual packet) {
        HadesUser oldUser = userRegistry.removeUser(packet.getUser());
        WynntilsMod.postEventOnMainThread(new HadesUserEvent.Removed(oldUser));
    }

    @Override
    public void handleDisconnect(HSPacketDisconnect packet) {
        WynntilsMod.info("Disconnected from the remote player server. Reason: " + packet.getReason());

        // Mark the disconnect as explicit before anything that can throw, or the close would be retried
        disconnectWithReasonShown();
        userRegistry.getHadesUserMap().clear();

        if (Managers.Connection.onServer()) {
            String reason = ChatFormatting.stripFormatting(packet.getReason());
            String text = reason == null || reason.isBlank()
                    ? "Disconnected from the remote player server."
                    : "Disconnected from the remote player server: " + reason;
            Component message = Component.literal(text).withStyle(ChatFormatting.YELLOW);
            McUtils.mc().execute(() -> McUtils.sendWynntilsPrefixMessage(message));
        }
    }
}
