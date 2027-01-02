/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.bossbar;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handler;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.bossbar.event.BossBarAddedEvent;
import com.wynntils.mc.event.BossHealthUpdateEvent;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.world.BossEvent;
import net.neoforged.bus.api.SubscribeEvent;

public final class BossBarHandler extends Handler {
    private final Map<UUID, TrackedBar> presentBars = new HashMap<>();
    private final List<TrackedBar> knownBars = new ArrayList<>();

    public void registerBar(TrackedBar trackedBar) {
        knownBars.add(trackedBar);
    }

    // FixPacketBugsFeature gets in the way if receiveCanceled is not set
    @SubscribeEvent(receiveCanceled = true)
    public void onHealthBarEvent(BossHealthUpdateEvent event) {
        ClientboundBossEventPacket packet = event.getPacket();

        packet.dispatch(new TrackedBarHandler(event));
    }

    private final class TrackedBarHandler implements ClientboundBossEventPacket.Handler {
        private final BossHealthUpdateEvent event;

        private TrackedBarHandler(BossHealthUpdateEvent event) {
            this.event = event;
        }

        @Override
        public void add(
                UUID id,
                Component name,
                float progress,
                BossEvent.BossBarColor color,
                BossEvent.BossBarOverlay overlay,
                boolean darkenScreen,
                boolean playMusic,
                boolean createWorldFog) {
            Optional<Pair<TrackedBar, Matcher>> trackedBarOpt = matchBar(name);
            if (trackedBarOpt.isEmpty()) return;

            LerpingBossEvent bossEvent =
                    new LerpingBossEvent(id, name, progress, color, overlay, darkenScreen, playMusic, createWorldFog);
            trackBar(id, bossEvent, trackedBarOpt.get());
        }

        private void trackBar(UUID id, LerpingBossEvent bossEvent, Pair<TrackedBar, Matcher> match) {
            TrackedBar trackedBar = match.a();
            trackBar(id, bossEvent, trackedBarOpt.get());
        }

        private void trackBar(UUID id, LerpingBossEvent bossEvent, Pair<TrackedBar, Matcher> match) {
            TrackedBar trackedBar = match.a();
            trackedBar.setEvent(bossEvent);

            // Allow for others to try and cancel event
            BossBarAddedEvent barAddEvent = new BossBarAddedEvent(trackedBar);
            WynntilsMod.postEvent(barAddEvent);

            if (barAddEvent.isCanceled()) {
                event.getBossEvents().remove(id);
                event.getBossEvents().remove(id);
                trackedBar.setRendered(false);
                event.setCanceled(true);
            } else {
                trackedBar.setRendered(true);
            }

            trackedBar.onUpdateName(match.b());
            trackedBar.onUpdateProgress(trackedBar.getTargetProgress());
            trackedBar.onUpdateName(match.b());
            trackedBar.onUpdateProgress(trackedBar.getTargetProgress());

            presentBars.put(id, trackedBar);
        }

        private void handleBarUpdate(UUID id, Consumer<TrackedBar> consumer) {
            TrackedBar trackedBar = presentBars.get(id);

            if (trackedBar != null) {
                if (!trackedBar.isRendered()) {
                    event.setCanceled(true);
                }

                consumer.accept(trackedBar);
            }
        }

        private Optional<Pair<TrackedBar, Matcher>> matchBar(Component name) {
            StyledText nameText = StyledText.fromComponent(name);
            StyledText nameText = StyledText.fromComponent(name);
            return knownBars.stream()
                    .flatMap(trackedBar -> trackedBar.patterns.stream().map(pattern -> new Pair<>(trackedBar, pattern)))
                    .map(pair -> new Pair<>(pair.a(), nameText.getMatcher(pair.b())))
                    .map(pair -> new Pair<>(pair.a(), nameText.getMatcher(pair.b())))
                    .filter(pair -> pair.b().matches())
                    .findFirst();
        }

        @Override
        public void remove(UUID id) {
            handleBarUpdate(id, trackedBar -> {
                trackedBar.reset();
                presentBars.remove(id);
            });
        }

        @Override
        public void updateProgress(UUID id, float progress) {
            handleBarUpdate(id, trackedBar -> {
                trackedBar.getEvent().setProgress(progress);
                trackedBar.onUpdateProgress(progress);
            });
        }

        @Override
        public void updateName(UUID id, Component name) {
            // Some bars can start with a placeholder shared by unrelated bars
            // Some bars can start with a placeholder shared by unrelated bars
            if (!presentBars.containsKey(id)) {
                LerpingBossEvent bossEvent = event.getBossEvents().get(id);
                if (bossEvent == null) return;

                matchBar(name).ifPresent(match -> {
                    bossEvent.setName(name);
                    trackBar(id, bossEvent, match);
                });
                return;
                LerpingBossEvent bossEvent = event.getBossEvents().get(id);
                if (bossEvent == null) return;

                matchBar(name).ifPresent(match -> {
                    bossEvent.setName(name);
                    trackBar(id, bossEvent, match);
                });
                return;
            }

            handleBarUpdate(id, trackedBar -> {
                // Only parse the identified bar's values.
                trackedBar.getEvent().setName(name);
                // Only parse the identified bar's values.
                trackedBar.getEvent().setName(name);
                StyledText nameText = StyledText.fromComponent(name);

                for (Pattern pattern : trackedBar.patterns) {
                    Matcher matcher = nameText.getMatcher(pattern);
                    if (matcher.matches()) {
                        trackedBar.onUpdateName(matcher);
                        return;
                    }
                }

                WynntilsMod.error("Failed to match already matched boss bar");
                return;
            });
        }

        // We need to cancel the event even though we don't process it here
        @Override
        public void updateStyle(UUID id, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
            handleBarUpdate(id, trackedBar -> {});
        }

        @Override
        public void updateProperties(UUID id, boolean darkenScreen, boolean playMusic, boolean createWorldFog) {
            handleBarUpdate(id, trackedBar -> {});
        }
    }
}
