/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Services;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.utils.mc.type.Location;
import java.lang.ref.WeakReference;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestMapFeatureReuse {
    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    @Test
    public void unchangedState_reusesFeature() {
        TestProvider provider = new TestProvider();
        provider.states = List.of(new State("first", "00:10"), new State("second", "00:20"));

        List<MapFeature> features = provider.getFeatures().toList();
        List<MapFeature> nextFeatures = provider.getFeatures().toList();

        Assertions.assertEquals(2, features.size());
        Assertions.assertSame(features.get(0), nextFeatures.get(0));
        Assertions.assertSame(features.get(1), nextFeatures.get(1));
    }

    @Test
    public void changedState_onlyRecreatesThatFeature() {
        TestProvider provider = new TestProvider();
        provider.states = List.of(new State("first", "00:10"), new State("second", "00:20"));
        List<MapFeature> features = provider.getFeatures().toList();

        provider.states = List.of(new State("first", "00:09"), new State("second", "00:20"));
        List<MapFeature> nextFeatures = provider.getFeatures().toList();

        Assertions.assertNotSame(features.get(0), nextFeatures.get(0));
        Assertions.assertSame(features.get(1), nextFeatures.get(1));
    }

    @Test
    public void removedState_removesFeature() {
        TestProvider provider = new TestProvider();
        provider.states = List.of(new State("first", "00:10"));
        MapFeature feature = provider.getFeatures().findFirst().orElseThrow();

        provider.states = List.of();
        Assertions.assertEquals(0, provider.getFeatures().count());

        provider.states = List.of(new State("first", "00:10"));
        Assertions.assertNotSame(feature, provider.getFeatures().findFirst().orElseThrow());
    }

    @Test
    public void unusedFeature_isNotKeptByAttributeCache() {
        WeakReference<MapFeature> feature = resolveUnusedFeature();

        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            while (feature.get() != null) {
                System.gc();
                Thread.sleep(10);
            }
        });
    }

    private static WeakReference<MapFeature> resolveUnusedFeature() {
        MapFeature feature = new MapLocationImpl("unused", "test:reuse", null, new Location(0, 0, 0));
        Assertions.assertSame(
                Services.MapData.resolveMapAttributes(feature), Services.MapData.resolveMapAttributes(feature));
        return new WeakReference<>(feature);
    }

    private record State(String id, String label) {}

    private static final class TestProvider extends BuiltInProvider {
        private List<State> states = List.of();

        @Override
        public Stream<MapFeature> getFeatures() {
            return reuseFeatures(
                    states.stream(),
                    state -> new MapLocationImpl(state.id(), "test:reuse", null, new Location(0, 0, 0)));
        }

        @Override
        public String getProviderId() {
            return "test-reuse";
        }

        @Override
        public void reloadData() {}
    }
}
