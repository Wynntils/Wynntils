/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades.providers;

import com.wynntils.services.hades.type.PlayerPingData;
import com.wynntils.services.hades.type.PlayerPingIcon;
import com.wynntils.services.hades.type.PlayerPingLocation;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.utils.mc.type.Location;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class PlayerPingProvider extends BuiltInProvider {
    private Supplier<Stream<PlayerPingData>> activePings = Stream::empty;

    // Providers are used before features are registered, so this can't look up PlayerPingFeature by itself
    public void setActivePings(Supplier<Stream<PlayerPingData>> activePings) {
        this.activePings = activePings;
    }

    @Override
    public String getProviderId() {
        return "player-pings";
    }

    @Override
    public Stream<MapFeature> getFeatures() {
        return reuseFeatures(activePings.get().map(PingState::from), PingState::createFeature);
    }

    @Override
    public void reloadData() {}

    private record PingState(String pingTarget, Location location, PlayerPingIcon icon) {
        private static PingState from(PlayerPingData pingData) {
            String pingTarget = pingData.getPingTarget();
            return new PingState(
                    pingTarget == null || pingTarget.isBlank() ? "" : pingTarget,
                    pingData.getLocation(),
                    PlayerPingIcon.fromPingType(pingData.getPingType()));
        }

        private MapFeature createFeature() {
            return new PlayerPingLocation(pingTarget, location, icon);
        }
    }
}
