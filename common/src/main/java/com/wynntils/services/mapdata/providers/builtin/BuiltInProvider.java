/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.providers.builtin;

import com.google.common.base.CaseFormat;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.type.MapDataProvider;
import com.wynntils.services.mapdata.type.MapCategory;
import com.wynntils.services.mapdata.type.MapDataProvidedType;
import com.wynntils.services.mapdata.type.MapIcon;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;

public abstract class BuiltInProvider implements MapDataProvider {
    // Replaced as a whole on every use, and never modified afterwards
    private volatile Map<Object, MapFeature> reusedFeatures = Map.of();

    protected final List<Consumer<MapDataProvidedType>> callbacks = new ArrayList<>();

    public abstract String getProviderId();

    public Component getName() {
        return Component.translatable(getTranslationKey("name"));
    }

    public Component getDescription() {
        return Component.translatable(getTranslationKey("description"));
    }

    private String getTranslationKey(String suffix) {
        String keyName = CaseFormat.LOWER_HYPHEN.to(CaseFormat.LOWER_CAMEL, getProviderId());
        return "service.wynntils.mapdata.provider." + keyName + "." + suffix;
    }

    @Override
    public Stream<MapFeature> getFeatures() {
        return Stream.empty();
    }

    @Override
    public Stream<MapCategory> getCategories() {
        return Stream.empty();
    }

    @Override
    public Stream<MapIcon> getIcons() {
        return Stream.empty();
    }

    @Override
    public void onChange(Consumer<MapDataProvidedType> callback) {
        callbacks.add(callback);
    }

    /**
     * Provides features that are based on frequently changing data, without recreating them on every call.
     * A feature is reused for as long as its state is present and stays the same. This also allows its resolved
     * attributes to be cached.
     *
     * @param states  The current state of each feature. A state must contain everything that the feature and its
     *                attributes depend on, and must implement equals and hashCode, so it should be a record.
     * @param factory Creates the feature for a new state
     */
    protected <S> Stream<MapFeature> reuseFeatures(Stream<S> states, Function<S, ? extends MapFeature> factory) {
        Map<Object, MapFeature> previousFeatures = reusedFeatures;
        Map<Object, MapFeature> currentFeatures = new LinkedHashMap<>();

        states.forEach(state -> {
            MapFeature previousFeature = previousFeatures.get(state);
            currentFeatures.put(state, previousFeature != null ? previousFeature : factory.apply(state));
        });

        reusedFeatures = currentFeatures;
        return currentFeatures.values().stream();
    }

    protected void notifyCallbacks(MapDataProvidedType type) {
        callbacks.forEach(c -> c.accept(type));
    }
}
