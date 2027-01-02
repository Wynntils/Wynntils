/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Service;
import com.wynntils.core.components.Services;
import com.wynntils.core.mod.event.WynntilsInitEvent;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.features.players.HadesFeature;
import com.wynntils.hades.objects.HadesConnection;
import com.wynntils.hades.protocol.builders.HadesNetworkBuilder;
import com.wynntils.hades.protocol.enums.Direction;
import com.wynntils.hades.protocol.enums.PacketAction;
import com.wynntils.hades.protocol.enums.PacketDirection;
import com.wynntils.hades.protocol.enums.PlayerPingType;
import com.wynntils.hades.protocol.enums.SocialType;
import com.wynntils.hades.protocol.packets.client.HCPacketGearUpdate;
import com.wynntils.hades.protocol.packets.client.HCPacketPing;
import com.wynntils.hades.protocol.packets.client.HCPacketPlayerPing;
import com.wynntils.hades.protocol.packets.client.HCPacketSocialUpdate;
import com.wynntils.hades.protocol.packets.client.HCPacketUpdateStatus;
import com.wynntils.hades.protocol.packets.client.HCPacketUpdateWorld;
import com.wynntils.mc.event.ChangeCarriedItemEvent;
import com.wynntils.mc.event.SetSlotEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.models.character.event.CharacterUpdateEvent;
import com.wynntils.models.inventory.type.InventoryAccessory;
import com.wynntils.models.inventory.type.InventoryArmor;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.encoding.type.EncodingSettings;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.players.event.HadesRelationsUpdateEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import com.wynntils.services.athena.event.AthenaLoginEvent;
import com.wynntils.services.hades.event.HadesEvent;
import com.wynntils.services.hades.providers.PlayerPingProvider;
import com.wynntils.services.hades.providers.PlayerProvider;
import com.wynntils.services.hades.type.GearShareOptions;
import com.wynntils.services.hades.type.PlayerPingData;
import com.wynntils.services.hades.type.PlayerStatus;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.TaskUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.ErrorOr;
import com.wynntils.utils.wynn.RaycastUtils;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;

public final class HadesService extends Service {
    private static final int TICKS_PER_UPDATE = 2;
    private static final int MS_PER_PING = 1000;
    private static final long PONG_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(30);
    private static final int FIRST_RETRY_MIN_SECONDS = 5;
    private static final int FIRST_RETRY_MAX_SECONDS = 30;
    private static final int RETRY_BASE_SECONDS = 60;
    private static final int MAX_RETRY_SECONDS = 300;
    private static final long FAILURE_MESSAGE_DELAY_MS = TimeUnit.MINUTES.toMillis(2);

    private static final PlayerProvider PLAYER_PROVIDER = new PlayerProvider();
    private static final PlayerPingProvider PLAYER_PING_PROVIDER = new PlayerPingProvider();
    private static final EncodingSettings HADES_ENCODING_SETTINGS = new EncodingSettings(false, false);

    @Persisted
    public final Config<Boolean> connectToHades = new Config<>(true);

    private final HadesUserRegistry userRegistry = new HadesUserRegistry();

    private CompletableFuture<Void> connectionFuture;
    private volatile HadesConnection hadesConnection;
    private volatile HadesClientHandler clientHandler;
    private int tickCountUntilUpdate = 0;
    private PlayerStatus lastSentStatus;
    private ScheduledExecutorService heartbeatScheduler;
    private Future<?> retryFuture;
    private int retryAttempt = 0;
    private volatile long firstFailureTime = 0;
    private volatile boolean failureMessageShown = false;
    private boolean announceNextConnection = true;
    private volatile Component announcementAwaitingWorld;

    @Persisted
    private final Storage<GearShareOptions> gearShareOptions = new Storage<>(new GearShareOptions());

    @Persisted
    private final Storage<Map<String, Boolean>> characterGearShareEnabled = new Storage<>(new TreeMap<>());

    @Persisted
    private final Storage<Map<String, GearShareOptions>> characterGearShareOptions = new Storage<>(new TreeMap<>());

    @Persisted
    private final Storage<Set<String>> ignoredPingUsers = new Storage<>(ConcurrentHashMap.newKeySet());

    // Original WynnItem cache to avoid unnecessary encoding
    private NavigableMap<InventoryArmor, WynnItem> armorCache = new TreeMap<>();
    private NavigableMap<InventoryAccessory, WynnItem> accessoriesCache = new TreeMap<>();
    private WynnItem heldItemCache = null;
    // Encoded items to be sent
    private final Map<InventoryArmor, String> armor = new TreeMap<>();
    private final Map<InventoryAccessory, String> accessories = new TreeMap<>();
    private String heldItem = "";

    public HadesService() {
        super(List.of());
    }

    @SubscribeEvent
    public void onModInitFinished(WynntilsInitEvent.ModInitFinished event) {
        Services.MapData.registerBuiltInProvider(PLAYER_PROVIDER, this, true);
        Services.MapData.registerBuiltInProvider(PLAYER_PING_PROVIDER, this, true);
    }

    public void setActivePings(Supplier<Stream<PlayerPingData>> activePings) {
        PLAYER_PING_PROVIDER.setActivePings(activePings);
    }

    public Stream<HadesUser> getHadesUsers() {
        return userRegistry.getHadesUserMap().values().stream();
    }

    public List<HadesUser> getPingEligibleHadesUsers() {
        List<HadesUser> hadesUsers = getHadesUsers().toList();
        List<String> partyMembers = Models.Party.getPartyMembers();

        List<HadesUser> hadesUsingPartyMembers = new ArrayList<>(hadesUsers.stream()
                .filter(hadesUser -> partyMembers.contains(hadesUser.getName()))
                .toList());

        List<HadesUser> warUsers = Models.War.getHadesUsers();

        for (HadesUser warUser : warUsers) {
            if (hadesUsingPartyMembers.stream()
                    .noneMatch(partyUser -> partyUser.getUuid().equals(warUser.getUuid()))) {
                hadesUsingPartyMembers.add(warUser);
            }
        }

        return hadesUsingPartyMembers;
    }

    public Optional<HadesUser> getHadesUser(UUID uuid) {
        return userRegistry.getUser(uuid);
    }

    private void login() {
        connect();
    }

    private synchronized void connect() {
        if (!connectToHades.get()) return;

        // Try to log in to Hades, if we're not already connected or trying to connect
        if (!isConnected() && !isConnecting()) {
            connectionFuture = CompletableFuture.runAsync(this::tryCreateConnection)
                    .exceptionally(e -> {
                        WynntilsMod.error("Unexpected error while connecting to Hades.", e);
                        return null;
                    });
        }
    }

    private boolean isConnecting() {
        return connectionFuture != null && !connectionFuture.isDone();
    }

    private void tryCreateConnection() {
        try {
            HadesConnection newConnection = new HadesNetworkBuilder()
                    .setAddress(InetAddress.getByName("io.wynntils.com"), 9000)
                    .setDirection(PacketDirection.SERVER)
                    .setCompressionThreshold(256)
                    .setHandlerFactory(connection -> {
                        clientHandler = new HadesClientHandler(connection, userRegistry);
                        return clientHandler;
                    })
                    .buildClient();

            hadesConnection = newConnection;
            tickCountUntilUpdate = 0;
            lastSentStatus = null;
            startHeartbeat(newConnection, clientHandler);
        } catch (Exception e) {
            WynntilsMod.error("Could not connect to Hades.", e);
            McUtils.mc().execute(this::scheduleRetry);
        }
    }

    public void tryDisconnect() {
        stopRetrying();

        if (hadesConnection != null && hadesConnection.isOpen()) {
            clientHandler.disconnect();
            connectionFuture = null;
        }
    }

    @SubscribeEvent
    public void onAuth(HadesEvent.Authenticated event) {
        announceAndResetRetries();

        if (Models.WorldState.onWorld()) {
            // Send initial world data if Hades login only happened after joining the player's class
            tryResendWorldData();
        }
        sendGearUpdate();
    }

    @SubscribeEvent
    public void onDisconnect(HadesEvent.Disconnected event) {
        if (event.getHandler() != clientHandler) return;

        if (event.isUnexpected()) {
            scheduleRetry();
        } else {
            stopRetrying();
        }
    }

    private synchronized void startHeartbeat(HadesConnection connection, HadesClientHandler handler) {
        if (heartbeatScheduler != null) {
            heartbeatScheduler.shutdown();
        }

        ScheduledExecutorService scheduler = TaskUtils.createSingleThreadScheduledExecutor("Wynntils-hades-ping-%d");
        scheduler.scheduleAtFixedRate(
                () -> heartbeat(connection, handler, scheduler), MS_PER_PING, MS_PER_PING, TimeUnit.MILLISECONDS);
        heartbeatScheduler = scheduler;
    }

    private void heartbeat(HadesConnection connection, HadesClientHandler handler, ScheduledExecutorService scheduler) {
        if (!connection.isOpen()) {
            scheduler.shutdown();
            return;
        }

        long now = System.currentTimeMillis();
        if (now - handler.getLastPongTime() > PONG_TIMEOUT_MS) {
            WynntilsMod.warn("No response from the remote player server in 30 seconds, dropping the connection.");
            connection.disconnect();
            return;
        }

        if (handler.isAuthenticated()) {
            connection.sendPacketAndFlush(new HCPacketPing(now));
        }
    }

    private static int retryDelaySeconds(int attempt) {
        if (attempt == 0) {
            return ThreadLocalRandom.current().nextInt(FIRST_RETRY_MIN_SECONDS, FIRST_RETRY_MAX_SECONDS + 1);
        }

        int doublings = Math.min(attempt - 1, 8);
        return Math.min(RETRY_BASE_SECONDS << doublings, MAX_RETRY_SECONDS);
    }

    private synchronized void scheduleRetry() {
        if (!canConnect()) return;

        if (firstFailureTime == 0) {
            firstFailureTime = System.currentTimeMillis();
        }

        cancelRetry();
        int delay = retryDelaySeconds(retryAttempt++);
        WynntilsMod.info("Retrying connection to the remote player server in " + delay + " seconds.");
        retryFuture = TaskUtils.schedule(() -> McUtils.mc().execute(this::retry), delay);
    }

    private void retry() {
        if (canConnect()) {
            connect();
        }
    }

    private synchronized void resetBackoff() {
        cancelRetry();
        retryAttempt = 0;
    }

    private synchronized void stopRetrying() {
        resetBackoff();
        firstFailureTime = 0;
        failureMessageShown = false;
        announceNextConnection = true;
        announcementAwaitingWorld = null;
    }

    private void cancelRetry() {
        if (retryFuture == null) return;
        retryFuture.cancel(false);
        retryFuture = null;
    }

    private boolean canConnect() {
        return connectToHades.get()
                && Models.WorldState.getCurrentState() != WorldState.NOT_CONNECTED
                && Managers.Connection.onServer()
                && Services.WynntilsAccount.isLoggedIn();
    }

    private synchronized void announceAndResetRetries() {
        if (failureMessageShown) {
            announce(
                    Component.translatable("service.wynntils.hades.reconnected").withStyle(ChatFormatting.GREEN));
        } else if (announceNextConnection) {
            announce(Component.literal("Successfully connected to the remote player server.")
                    .withStyle(ChatFormatting.GREEN));
        }

        resetBackoff();
        firstFailureTime = 0;
        failureMessageShown = false;
        announceNextConnection = false;
    }

    private synchronized void announce(Component message) {
        announcementAwaitingWorld = message;
        sendAnnouncementIfOnWorld();
    }

    private synchronized void sendAnnouncementIfOnWorld() {
        if (announcementAwaitingWorld == null || !Models.WorldState.onWorld()) return;

        McUtils.sendWynntilsPrefixMessage(announcementAwaitingWorld);
        announcementAwaitingWorld = null;
    }

    private synchronized void showFailureMessageIfStillDisconnected() {
        if (failureMessageShown || firstFailureTime == 0) return;
        if (isConnected()) return;
        if (System.currentTimeMillis() - firstFailureTime < FAILURE_MESSAGE_DELAY_MS) return;
        if (!canConnect()) return;

        sendFailedToConnectMessage();
    }

    private synchronized void sendFailedToConnectMessage() {
        MutableComponent failed =
                Component.translatable("service.wynntils.hades.failedToConnect").withStyle(ChatFormatting.GREEN);
        failed.append(Component.translatable("service.wynntils.hades.clickToConnect1")
                .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)));
        failed.append(Component.translatable("service.wynntils.hades.clickToConnect2")
                .withStyle(Style.EMPTY
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand("/wynntils reauth"))));
        failed.append(Component.translatable("service.wynntils.hades.clickToConnect3")
                .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)));

        McUtils.sendWynntilsPrefixMessage(failed);
        failureMessageShown = true;
    }

    @SubscribeEvent
    public void onFriendListUpdate(HadesRelationsUpdateEvent.FriendList event) {
        if (!isConnected()) return;
        if (!Managers.Feature.getFeatureInstance(HadesFeature.class)
                .shareWithFriends
                .get()) return;

        hadesConnection.sendPacket(new HCPacketSocialUpdate(
                event.getChangedPlayers().stream().toList(),
                event.getChangeType().getPacketAction(),
                SocialType.FRIEND));
    }

    @SubscribeEvent
    public void onPartyListUpdate(HadesRelationsUpdateEvent.PartyList event) {
        if (!isConnected()) return;
        if (!Managers.Feature.getFeatureInstance(HadesFeature.class)
                .shareWithParty
                .get()) return;

        hadesConnection.sendPacket(new HCPacketSocialUpdate(
                event.getChangedPlayers().stream().toList(),
                event.getChangeType().getPacketAction(),
                SocialType.PARTY));
    }

    @SubscribeEvent
    public void onGuildMemberListUpdate(HadesRelationsUpdateEvent.GuildMemberList event) {
        if (!isConnected()) return;
        if (!Managers.Feature.getFeatureInstance(HadesFeature.class)
                .shareWithGuild
                .get()) return;

        hadesConnection.sendPacket(new HCPacketSocialUpdate(
                event.getChangedPlayers().stream().toList(),
                event.getChangeType().getPacketAction(),
                SocialType.GUILD));
    }

    @SubscribeEvent
    public void onWorldStateChange(WorldStateEvent event) {
        if (!connectToHades.get()) return;

        if (event.getNewState() == WorldState.NOT_CONNECTED) {
            stopRetrying();
        } else {
            resetBackoff();
        }

        if (event.getNewState() != WorldState.NOT_CONNECTED && Services.WynntilsAccount.isLoggedIn()) {
            connect();
        }

        userRegistry.reset();

        if (event.isFirstJoinWorld() && !isConnected() && !isConnecting()) {
            sendFailedToConnectMessage();
            return;
        }

        tryResendWorldData();

        refreshGear();
    }

    @SubscribeEvent
    public void onAthenaLogin(AthenaLoginEvent event) {
        resetBackoff();

        if (Models.WorldState.getCurrentState() != WorldState.NOT_CONNECTED && !isConnected()) {
            if (Services.WynntilsAccount.isLoggedIn()) {
                login();
            }
        }
    }

    @SubscribeEvent
    public void onClassChange(CharacterUpdateEvent event) {
        String id = Models.Character.getId();

        characterGearShareOptions.get().putIfAbsent(id, new GearShareOptions());
        characterGearShareOptions.touched();

        tryResendWorldData();
    }

    @SubscribeEvent
    public void onSetSlot(SetSlotEvent.Post event) {
        if (!event.getContainer().equals(McUtils.inventory())) return;
        if (getGearShareOptions().shouldShare()) {
            for (InventoryAccessory accessory : InventoryAccessory.values()) {
                if (event.getSlot() == accessory.getSlot()) {
                    updateAccessoryCache(accessory);
                    sendGearUpdate();
                    return;
                }
            }

            for (InventoryArmor armorSlot : InventoryArmor.values()) {
                if (event.getSlot() == armorSlot.getInventorySlot()) {
                    updateArmorCache(armorSlot);
                    sendGearUpdate();
                    return;
                }
            }

            if (event.getSlot() == McUtils.player().getInventory().selected) {
                updateHeldItemCache();
                sendGearUpdate();
            }
        }
    }

    @SubscribeEvent
    public void onSwappedItem(ChangeCarriedItemEvent event) {
        if (getGearShareOptions().shouldShare()) {
            updateHeldItemCache();
            sendGearUpdate();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent event) {
        if (announcementAwaitingWorld != null) {
            sendAnnouncementIfOnWorld();
        }
        if (firstFailureTime != 0 && !failureMessageShown) {
            showFailureMessageIfStillDisconnected();
        }

        if (!isConnected()) return;
        if (!Models.WorldState.onWorld() || McUtils.player().hasEffect(MobEffects.NIGHT_VISION)) return;
        if (!Managers.Feature.getFeatureInstance(HadesFeature.class)
                        .shareWithParty
                        .get()
                && !Managers.Feature.getFeatureInstance(HadesFeature.class)
                        .shareWithGuild
                        .get()
                && !Managers.Feature.getFeatureInstance(HadesFeature.class)
                        .shareWithFriends
                        .get()) return;

        tickCountUntilUpdate--;

        if (tickCountUntilUpdate <= 0) {
            LocalPlayer player = McUtils.player();

            float pX = (float) player.getX();
            float pY = (float) player.getY();
            float pZ = (float) player.getZ();

            PlayerStatus newStatus = new PlayerStatus(
                    pX,
                    pY,
                    pZ,
                    Models.CharacterStats.getHealth().orElse(CappedValue.EMPTY),
                    Models.CharacterStats.getMana().orElse(CappedValue.EMPTY));

            if (newStatus.equals(lastSentStatus)) {
                tickCountUntilUpdate = 1;
                return;
            }

            tickCountUntilUpdate = TICKS_PER_UPDATE;
            lastSentStatus = newStatus;

            hadesConnection.sendPacketAndFlush(new HCPacketUpdateStatus(
                    lastSentStatus.x(),
                    lastSentStatus.y(),
                    lastSentStatus.z(),
                    lastSentStatus.health().current(),
                    lastSentStatus.health().max(),
                    lastSentStatus.mana().current(),
                    lastSentStatus.mana().max()));
        }
    }

    public void tryResendWorldData() {
        if (!isConnected()) return;

        hadesConnection.sendPacket(new HCPacketUpdateWorld(
                Models.WorldState.getCurrentWorldName(),
                Models.Character.getId().hashCode()));
    }

    private void sendGearUpdate() {
        if (!isConnected()) return;

        hadesConnection.sendPacketAndFlush(new HCPacketGearUpdate(
                armor.getOrDefault(InventoryArmor.HELMET, ""),
                armor.getOrDefault(InventoryArmor.CHESTPLATE, ""),
                armor.getOrDefault(InventoryArmor.LEGGINGS, ""),
                armor.getOrDefault(InventoryArmor.BOOTS, ""),
                accessories.getOrDefault(InventoryAccessory.RING_1, ""),
                accessories.getOrDefault(InventoryAccessory.RING_2, ""),
                accessories.getOrDefault(InventoryAccessory.BRACELET, ""),
                accessories.getOrDefault(InventoryAccessory.NECKLACE, ""),
                heldItem));
    }

    public void resetSocialType(SocialType socialType) {
        if (!isConnected()) return;

        hadesConnection.sendPacketAndFlush(new HCPacketSocialUpdate(List.of(), PacketAction.RESET, socialType));
    }

    public void resetHadesUsers() {
        userRegistry.getHadesUserMap().clear();
    }

    public GearShareOptions getGearShareOptions() {
        if (isCharacterGearShareEnabled()) {
            return characterGearShareOptions.get().getOrDefault(Models.Character.getId(), new GearShareOptions());
        }

        return gearShareOptions.get();
    }

    public void toggleCharacterGearShareEnabled() {
        characterGearShareEnabled.get().put(Models.Character.getId(), !isCharacterGearShareEnabled());
        characterGearShareEnabled.touched();
    }

    public boolean isCharacterGearShareEnabled() {
        return characterGearShareEnabled.get().getOrDefault(Models.Character.getId(), false);
    }

    public void saveGearShareOptions() {
        gearShareOptions.touched();
        characterGearShareOptions.touched();
        refreshGear();
    }

    public void sendPlayerPing(PlayerPingType type, String pingTarget) {
        if (!isConnected()) return;

        Optional<HitResult> hitResultOpt = RaycastUtils.getTargetedHitResult(75.0, true, true);

        if (hitResultOpt.isEmpty()) return;

        HitResult hitResult = hitResultOpt.get();
        BlockPos pos;
        Direction direction;
        if (hitResult instanceof BlockHitResult blockHitResult) {
            pos = blockHitResult.getBlockPos().relative(blockHitResult.getDirection());
            direction = Direction.valueOf(blockHitResult.getDirection().name());
        } else {
            EntityHitResult entityHitResult = (EntityHitResult) hitResult;
            pos = entityHitResult.getEntity().blockPosition();
            direction = Direction.UP;
        }

        hadesConnection.sendPacketAndFlush(
                new HCPacketPlayerPing(pos.getX(), pos.getY(), pos.getZ(), direction, type, pingTarget));
    }

    public boolean shouldIgnorePing(String username) {
        return ignoredPingUsers.get().contains(username);
    }

    public void addIgnoredPingUser(String username) {
        ignoredPingUsers.get().add(username);
        ignoredPingUsers.touched();
    }

    public void removeIgnoredPingUser(String username) {
        ignoredPingUsers.get().remove(username);
        ignoredPingUsers.touched();
    }

    public void clearIgnoredPingUsers() {
        ignoredPingUsers.get().clear();
        ignoredPingUsers.touched();
    }

    public Set<String> getIgnoredPingUsers() {
        return ignoredPingUsers.get();
    }

    private void refreshGear() {
        if (McUtils.player() == null) return;

        if (getGearShareOptions().shouldShare()) {
            for (InventoryArmor inventoryArmor : InventoryArmor.values()) {
                updateArmorCache(inventoryArmor);
            }

            for (InventoryAccessory inventoryAccessory : InventoryAccessory.values()) {
                updateAccessoryCache(inventoryAccessory);
            }

            updateHeldItemCache();
            sendGearUpdate();
        } else {
            armor.clear();
            armorCache.clear();
            accessories.clear();
            accessoriesCache.clear();
            heldItem = "";
            heldItemCache = null;
            sendGearUpdate();
        }
    }

    private boolean isConnected() {
        return hadesConnection != null && hadesConnection.isOpen();
    }

    private void updateArmorCache(InventoryArmor inventoryArmor) {
        Optional<WynnItem> armorItemOpt =
                Models.Item.getWynnItem(McUtils.inventory().getItem(inventoryArmor.getInventorySlot()));

        if (armorItemOpt.isEmpty()
                || (armorItemOpt.get() instanceof CraftedGearItem
                        && !getGearShareOptions().shareCraftedItems())
                || !getGearShareOptions().shouldShareArmor(inventoryArmor)) {
            armor.remove(inventoryArmor);
            armorCache.remove(inventoryArmor);
        } else if (!armorCache.containsKey(inventoryArmor)
                || !armorCache.get(inventoryArmor).equals(armorItemOpt.get())) {
            this.armor.put(inventoryArmor, encodeItem(armorItemOpt));
            this.armorCache.put(inventoryArmor, armorItemOpt.get());
        }
    }

    private void updateAccessoryCache(InventoryAccessory inventoryAccessory) {
        Optional<WynnItem> accessoryItemOpt =
                Models.Item.getWynnItem(McUtils.inventory().getItem(inventoryAccessory.getSlot()));

        if (accessoryItemOpt.isEmpty()
                || (accessoryItemOpt.get() instanceof CraftedGearItem
                        && !getGearShareOptions().shareCraftedItems())
                || !getGearShareOptions().shouldShareAccessory(inventoryAccessory)) {
            accessories.remove(inventoryAccessory);
            accessoriesCache.remove(inventoryAccessory);
        } else if (!accessoriesCache.containsKey(inventoryAccessory)
                || !accessoriesCache.get(inventoryAccessory).equals(accessoryItemOpt.get())) {
            this.accessories.put(inventoryAccessory, encodeItem(accessoryItemOpt));
            this.accessoriesCache.put(inventoryAccessory, accessoryItemOpt.get());
        }
    }

    private void updateHeldItemCache() {
        Optional<WynnItem> heldItemOpt =
                Models.Item.getWynnItem(McUtils.player().getMainHandItem());

        if (heldItemOpt.isEmpty()
                || (heldItemOpt.get() instanceof CraftedGearItem
                        && !getGearShareOptions().shareCraftedItems())
                || !getGearShareOptions().shouldShareHeldItem()) {
            heldItem = "";
            heldItemCache = null;
        } else if (heldItemCache == null || !heldItemCache.equals(heldItemOpt.get())) {
            heldItem = encodeItem(heldItemOpt);
            heldItemCache = heldItemOpt.get();
        }
    }

    private String encodeItem(Optional<WynnItem> item) {
        if (item.isPresent() && Models.ItemEncoding.canEncodeItem(item.get())) {
            ErrorOr<EncodedByteBuffer> errorOrEncodedByteBuffer =
                    Models.ItemEncoding.encodeItem(item.get(), HADES_ENCODING_SETTINGS);

            if (!errorOrEncodedByteBuffer.hasError()) {
                String itemName = "";

                if (getGearShareOptions().shareCraftedNames()
                        && item.get() instanceof CraftedGearItem craftedGearItem) {
                    itemName = " \"" + craftedGearItem.getName() + "\"";
                }

                return errorOrEncodedByteBuffer.getValue().toUtf16String() + itemName;
            }
        }

        return "";
    }
}
