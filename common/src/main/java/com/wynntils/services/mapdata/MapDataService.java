/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata;

import com.google.common.collect.MapMaker;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Service;
import com.wynntils.core.components.Services;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.services.mapdata.attributes.merge.MapAttributesMerger;
import com.wynntils.services.mapdata.attributes.resolving.MapAttributesResolver;
import com.wynntils.services.mapdata.attributes.resolving.OverrideMapAttributes;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapAttributes;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapVisibility;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMarkerOptions;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.features.type.MapArea;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.MapDataProviderInfo;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.services.mapdata.providers.builtin.CategoriesProvider;
import com.wynntils.services.mapdata.providers.builtin.CombatListProvider;
import com.wynntils.services.mapdata.providers.builtin.MapIconsProvider;
import com.wynntils.services.mapdata.providers.builtin.PlaceListProvider;
import com.wynntils.services.mapdata.providers.builtin.ServiceListProvider;
import com.wynntils.services.mapdata.providers.json.JsonOverrideProvider;
import com.wynntils.services.mapdata.providers.json.JsonProvider;
import com.wynntils.services.mapdata.providers.json.JsonProviderInfo;
import com.wynntils.services.mapdata.providers.type.MapDataOverrideProvider;
import com.wynntils.services.mapdata.providers.type.MapDataProvider;
import com.wynntils.services.mapdata.type.MapCategory;
import com.wynntils.services.mapdata.type.MapDataProvidedType;
import com.wynntils.services.mapdata.type.MapFeatureType;
import com.wynntils.services.mapdata.type.MapIcon;
import com.wynntils.utils.FileUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.type.Location;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Position;

public class MapDataService extends Service {
    public static final File LOCAL_PROVIDERS = WynntilsMod.getModStorageDir("localProviders");

    private static final CategoriesProvider CATEGORIES_PROVIDER = new CategoriesProvider();
    private static final MapIconsProvider MAP_ICONS_PROVIDER = new MapIconsProvider();
    private static final ServiceListProvider SERVICE_LIST_PROVIDER = new ServiceListProvider();
    private static final CombatListProvider COMBAT_LIST_PROVIDER = new CombatListProvider();
    private static final PlaceListProvider PLACE_LIST_PROVIDER = new PlaceListProvider();

    private static final MapDataProvider ONLINE_PLACEHOLDER_PROVIDER = new PlaceholderProvider();
    private static final MapDataProvider UNLOADED_PLACEHOLDER_PROVIDER = new PlaceholderProvider();

    private static final String JSON_PROVIDER_OWNER = "user";
    // FIXME: i18n
    private static final String NAMELESS_CATEGORY = "Category '%s'";

    // Every known provider (built-in and JSON), enabled or not, keyed by its complete id (e.g. "built-in:waypoints")
    private final LinkedHashMap<String, MapDataProviderInfo> registeredProviders = new LinkedHashMap<>();
    private final LinkedHashMap<String, MapDataOverrideProvider> overrideProviders = new LinkedHashMap();

    // Cache for resolved attributes and icons
    // The features are weak keys, so the ones that are no longer provided do not stay in the cache
    private final Map<MapFeature, ResolvedMapAttributes> resolvedAttributesCache =
            new MapMaker().weakKeys().makeMap();
    private final Map<String, Optional<MapIcon>> iconCache = new ConcurrentHashMap<>();

    // Storage for json providers, keyed by provider id
    @Persisted
    private final Storage<Map<String, JsonProviderInfo>> jsonProviders = new Storage<>(new LinkedHashMap<>());

    // User overrides of each provider's default enabled state, keyed by complete provider id
    // Note: Storages are loaded in alphabetical order, so this must remain the last json provider related storage
    @Persisted
    private final Storage<Map<String, Boolean>> providerEnabledOverrides = new Storage<>(new LinkedHashMap<>());

    // Storage for json override providers
    @Persisted
    private final Storage<Map<JsonOverrideProvider, Boolean>> jsonOverrideProviders =
            new Storage<>(new LinkedHashMap<>());

    public MapDataService() {
        super(List.of());

        FileUtils.mkdir(LOCAL_PROVIDERS);

        createBuiltInProviders();
    }

    @Override
    public void onStorageLoad(Storage<?> storage) {
        if (storage == providerEnabledOverrides) {
            // jsonProviders has been loaded before this
            refreshLocalJsonProviders();
            reloadJsonProviders();
        }
        if (storage == jsonOverrideProviders) {
            reloadJsonOverrideProviders();
        }
    }

    @Override
    public void reloadData() {
        // Reload disabled providers as well, so they are up to date when enabled
        registeredProviders.values().forEach(info -> info.provider().reloadData());
        refreshLocalJsonProviders();
        reloadJsonProviders();
        reloadJsonOverrideProviders();
    }

    public Stream<MapCategory> getDefinedCategories() {
        return getProviders().flatMap(MapDataProvider::getCategories);
    }

    public Stream<String> getFeatureCategoryIds() {
        return getFeatures().distinct().map(MapFeature::getCategoryId);
    }

    public Stream<String> allPossibleCategories() {
        return Stream.concat(getFeatureCategoryIds(), getDefinedCategories().map(MapCategory::getCategoryId))
                .distinct();
    }

    public Stream<MapFeature> getFeatures() {
        return getProviders().flatMap(MapDataProvider::getFeatures);
    }

    public Stream<MapIcon> getIcons() {
        return getProviders().flatMap(MapDataProvider::getIcons);
    }

    public Stream<MapFeature> getFeaturesForCategory(String categoryId) {
        return getFeatures().filter(f -> f.getCategoryId().startsWith(categoryId));
    }

    public Optional<MapAttributes> getBaseAttributesForCategory(String categoryId, String includedProviderId) {
        List<MapAttributes> attributesList = getCategoryDefinitions(categoryId, includedProviderId)
                .map(MapCategory::getAttributes)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());

        if (attributesList.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(MapAttributesMerger.mergeAttributes(attributesList));
    }

    /**
     * @param featureType Only include overrides that apply to this type of features
     */
    public Optional<MapAttributes> getOwnAttributesForCategory(String categoryId, MapFeatureType featureType) {
        return getOwnAttributesForCategory(categoryId, null, featureType);
    }

    public Optional<MapAttributes> getOwnAttributesForCategory(String categoryId, String includedProviderId) {
        return getOwnAttributesForCategory(categoryId, includedProviderId, null);
    }

    private Optional<MapAttributes> getOwnAttributesForCategory(
            String categoryId, String includedProviderId, MapFeatureType featureType) {
        List<MapAttributes> ownAttributes = new ArrayList<>();

        overrideProviders.values().stream()
                .filter(provider -> provider.getOverridenCategoryIds().anyMatch(categoryId::equals))
                .filter(provider -> featureType == null || appliesToType(provider, featureType))
                .map(provider -> provider.getOverrideAttributes(null))
                .filter(Objects::nonNull)
                .forEach(ownAttributes::add);

        getBaseAttributesForCategory(categoryId, includedProviderId).ifPresent(ownAttributes::add);

        if (ownAttributes.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(MapAttributesMerger.mergeAttributes(ownAttributes));
    }

    /**
     * @param featureType Only include overrides that apply to this type of features
     */
    public Optional<MapAttributes> getInheritedAttributesForCategory(String categoryId, MapFeatureType featureType) {
        return getInheritedAttributesForCategory(categoryId, null, featureType);
    }

    public Optional<MapAttributes> getInheritedAttributesForCategory(String categoryId, String includedProviderId) {
        return getInheritedAttributesForCategory(categoryId, includedProviderId, null);
    }

    private Optional<MapAttributes> getInheritedAttributesForCategory(
            String categoryId, String includedProviderId, MapFeatureType featureType) {
        List<MapAttributes> resolvedAttributes = new ArrayList<>();

        overrideProviders.values().stream()
                .filter(provider -> provider.getOverridenCategoryIds().anyMatch(id -> categoryId.startsWith(id + ":")))
                .filter(provider -> featureType == null || appliesToType(provider, featureType))
                .map(provider -> provider.getOverrideAttributes(null))
                .filter(Objects::nonNull)
                .forEach(resolvedAttributes::add);

        for (String id = categoryId; id != null; id = getParentCategoryId(id)) {
            getBaseAttributesForCategory(id, includedProviderId).ifPresent(resolvedAttributes::add);
        }

        if (resolvedAttributes.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(MapAttributesMerger.mergeAttributes(resolvedAttributes));
    }

    // region Lookup features and attribute resolution

    public ResolvedMapAttributes resolveMapAttributes(MapFeature feature) {
        return resolvedAttributesCache.computeIfAbsent(feature, k -> MapAttributesResolver.resolve(feature));
    }

    public ResolvedMapAttributes resolveMapAttributes(MapFeature feature, String includedProviderId) {
        if (includedProviderId == null || isProviderEnabled(includedProviderId)) {
            return resolveMapAttributes(feature);
        }

        return MapAttributesResolver.resolve(feature, includedProviderId);
    }

    public Stream<MapCategory> getCategoryDefinitions(String categoryId) {
        return getCategoryDefinitions(categoryId, null);
    }

    public Stream<MapCategory> getCategoryDefinitions(String categoryId, String includedProviderId) {
        return getProvidersIncluding(includedProviderId)
                .flatMap(MapDataProvider::getCategories)
                .filter(p -> p.getCategoryId().equals(categoryId));
    }

    /**
     * Get all definitions of a category and its parents, starting with the most specific ones.
     */
    public Stream<MapCategory> getCategoryHierarchy(String categoryId, String includedProviderId) {
        // All matching ids are a prefix of the category id, so a longer id is always more specific
        return getProvidersIncluding(includedProviderId)
                .flatMap(MapDataProvider::getCategories)
                .filter(category -> isSameOrParentCategory(category.getCategoryId(), categoryId))
                .sorted(Comparator.comparingInt((MapCategory category) ->
                                category.getCategoryId().length())
                        .reversed());
    }

    private static boolean isSameOrParentCategory(String parentId, String categoryId) {
        return categoryId.startsWith(parentId)
                && (categoryId.length() == parentId.length() || categoryId.charAt(parentId.length()) == ':');
    }

    public String getCategoryName(String categoryId) {
        return getCategoryDefinitions(categoryId)
                .map(MapCategory::getName)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .orElse(NAMELESS_CATEGORY.formatted(categoryId));
    }

    public Optional<MapIcon> getIcon(String iconId) {
        if (iconId.equals(MapIcon.NO_ICON_ID)) return Optional.empty();

        return iconCache.computeIfAbsent(iconId, k -> {
            Stream<MapIcon> allIcons = getProviders().flatMap(MapDataProvider::getIcons);
            return allIcons.filter(i -> i.getIconId().equals(iconId)).findFirst();
        });
    }

    public Optional<MapIcon> getIcon(String iconId, String includedProviderId) {
        if (includedProviderId == null || isProviderEnabled(includedProviderId)) {
            return getIcon(iconId);
        }

        if (iconId.equals(MapIcon.NO_ICON_ID)) return Optional.empty();

        return getProvidersIncluding(includedProviderId)
                .flatMap(MapDataProvider::getIcons)
                .filter(i -> i.getIconId().equals(iconId))
                .findFirst();
    }

    public Optional<MapIcon> getIcon(MapFeature feature) {
        return getIcon(resolveMapAttributes(feature).iconId());
    }

    public MapIcon getIconOrFallback(String iconId) {
        return getIcon(iconId)
                .orElse(Services.MapData.getIcon(MapIconsProvider.FALLBACK_ICON_ID)
                        .get());
    }

    public MapIcon getIconOrFallback(MapFeature feature) {
        return getIcon(feature)
                .orElse(Services.MapData.getIcon(MapIconsProvider.FALLBACK_ICON_ID)
                        .get());
    }

    public Optional<MapAttributes> getOverrideAttributesForFeature(MapFeature feature) {
        String categoryId = feature.getCategoryId();
        return OverrideMapAttributes.from(Stream.concat(
                        overrideProviders.values().stream()
                                .filter(attr -> attr.getOverridenFeatureIds()
                                        .anyMatch(attrFeatureId -> attrFeatureId.equals(feature.getFeatureId()))),
                        overrideProviders.values().stream()
                                .filter(attr -> attr.getOverridenCategoryIds()
                                        .anyMatch(attrCategoryId -> categoryId.equals(attrCategoryId)
                                                || categoryId.startsWith(attrCategoryId + ":"))))
                .filter(provider -> provider.getOverridenFeatureType()
                        .map(type -> type.matches(feature))
                        .orElse(true))
                .map(provider -> provider.getOverrideAttributes(feature))
                .toList());
    }

    private static boolean appliesToType(MapDataOverrideProvider provider, MapFeatureType featureType) {
        return provider.getOverridenFeatureType()
                .map(type -> type == featureType)
                .orElse(true);
    }

    // endregion

    // region Providers

    // In the future, per-account, per-character or shared
    // can be added just from disk, or downloaded from an url
    public void addJsonProvider(JsonProviderInfo providerInfo) {
        JsonProviderInfo oldInfo = jsonProviders.get().put(providerInfo.providerId(), providerInfo);
        boolean isNewProvider = oldInfo == null || !oldInfo.completeId().equals(providerInfo.completeId());
        if (oldInfo != null && isNewProvider) {
            unregisterProvider(oldInfo.completeId());
        }
        jsonProviders.touched();

        // Newly added providers are always enabled
        if (isNewProvider && providerEnabledOverrides.get().remove(providerInfo.completeId()) != null) {
            providerEnabledOverrides.touched();
        }

        registerJsonProvider(providerInfo);
    }

    public boolean removeJsonProvider(String providerId) {
        JsonProviderInfo providerInfo = jsonProviders.get().remove(providerId);
        if (providerInfo == null) return false;

        jsonProviders.touched();
        if (providerEnabledOverrides.get().remove(providerInfo.completeId()) != null) {
            providerEnabledOverrides.touched();
        }
        unregisterProvider(providerInfo.completeId());

        return true;
    }

    public Map<String, JsonProviderInfo> getJsonProviderInfos() {
        return Collections.unmodifiableMap(jsonProviders.get());
    }

    public Optional<JsonProviderInfo> getJsonProviderInfoByCompleteId(String completeId) {
        return jsonProviders.get().values().stream()
                .filter(info -> info.completeId().equals(completeId))
                .findFirst();
    }

    /**
     * @return Every registered provider, enabled or not, keyed by complete provider id
     */
    public Map<String, MapDataProviderInfo> getProviderInfos() {
        return Collections.unmodifiableMap(registeredProviders);
    }

    public boolean isProviderEnabled(String providerId) {
        MapDataProviderInfo info = registeredProviders.get(providerId);
        if (info == null) return false;

        // Overrides are ignored for structural providers, even if they end up in storage somehow
        if (!info.toggleable()) return info.enabledByDefault();

        return providerEnabledOverrides.get().getOrDefault(providerId, info.enabledByDefault());
    }

    /**
     * Toggles a provider's enabled state.
     *
     * @param providerId The complete provider id
     * @return false if no such provider is registered, or it is not toggleable
     */
    public boolean toggleProvider(String providerId) {
        return toggleProvider(providerId, null);
    }

    /**
     * Toggles a provider's enabled state.
     *
     * @param providerId The complete provider id
     * @param onLoaded Run once an enabled online provider has finished downloading, as until then it only has
     *                 placeholder data.
     *
     * @return false if no such provider is registered, or it is not toggleable
     */
    public boolean toggleProvider(String providerId, Runnable onLoaded) {
        MapDataProviderInfo info = registeredProviders.get(providerId);
        if (info == null || !info.toggleable()) return false;

        boolean enabled = !isProviderEnabled(providerId);
        if (enabled == info.enabledByDefault()) {
            providerEnabledOverrides.get().remove(providerId);
        } else {
            providerEnabledOverrides.get().put(providerId, enabled);
        }
        providerEnabledOverrides.touched();

        if (enabled && getJsonProviderInfoByCompleteId(providerId).isPresent()) {
            // Reload and validate JSON providers before enabling them, including previously failed providers as they
            // may have been fixed.
            getJsonProviderInfoByCompleteId(providerId).ifPresent(jsonInfo -> registerJsonProvider(jsonInfo, onLoaded));
        } else {
            invalidateCaches(info.provider());
        }

        return true;
    }

    public void ensureProviderLoaded(String completeProviderId, Runnable onLoaded) {
        loadPlaceholderProvider(completeProviderId, onLoaded);
    }

    private boolean loadPlaceholderProvider(String completeProviderId, Runnable onLoaded) {
        MapDataProviderInfo info = registeredProviders.get(completeProviderId);
        if (info == null || info.provider() != UNLOADED_PLACEHOLDER_PROVIDER) return false;

        Optional<JsonProviderInfo> jsonProviderInfo = getJsonProviderInfoByCompleteId(completeProviderId);
        if (jsonProviderInfo.isEmpty()) return false;

        loadJsonProvider(jsonProviderInfo.get(), onLoaded);
        return true;
    }

    public void addOverrideProvider(JsonOverrideProvider provider) {
        jsonOverrideProviders.get().keySet().removeIf(i -> i.getProviderId().equals(provider.getProviderId()));
        jsonOverrideProviders.get().put(provider, true);
        jsonOverrideProviders.touched();
        registerOverrideProvider(provider.getProviderId(), provider);
    }

    public void removeOverrideProvider(String providerId) {
        jsonOverrideProviders.get().keySet().removeIf(i -> i.getProviderId().equals(providerId));
        jsonOverrideProviders.touched();
        unregisterOverrideProvider(providerId);
    }

    public void toggleOverrideProvider(String providerId) {
        Optional<JsonOverrideProvider> providerOpt = jsonOverrideProviders.get().keySet().stream()
                .filter(info -> info.getProviderId().equals(providerId))
                .findFirst();
        if (providerOpt.isEmpty()) return;

        JsonOverrideProvider provider = providerOpt.get();
        boolean enabled = jsonOverrideProviders.get().get(provider);
        jsonOverrideProviders.get().put(provider, !enabled);
        jsonOverrideProviders.touched();

        if (enabled) {
            unregisterOverrideProvider(providerId);
        } else {
            registerOverrideProvider(providerId, provider);
        }
    }

    public JsonOverrideProvider getOverrideProvider(String providerId) {
        return jsonOverrideProviders.get().keySet().stream()
                .filter(info -> info.getProviderId().equals(providerId))
                .findFirst()
                .orElse(null);
    }

    public void registerOverrideProvider(String overrideProviderId, MapDataOverrideProvider provider) {
        overrideProviders.putFirst(overrideProviderId, provider);
        provider.onChange(this::onProviderChange);

        // Invalidate caches for the features that this provider overrides
        this.getFeatures()
                .filter(feature -> provider.getOverridenCategoryIds()
                                .anyMatch(categoryId -> feature.getCategoryId().startsWith(categoryId))
                        || provider.getOverridenFeatureIds().anyMatch(feature.getFeatureId()::equals))
                .forEach(this::onProviderChange);
    }

    public void unregisterOverrideProvider(String overrideProviderId) {
        MapDataOverrideProvider provider = overrideProviders.remove(overrideProviderId);
        if (provider == null) return;

        // Invalidate caches for the features that this provider overrides
        this.getFeatures()
                .filter(feature -> provider.getOverridenCategoryIds()
                                .anyMatch(categoryId -> feature.getCategoryId().startsWith(categoryId))
                        || provider.getOverridenFeatureIds().anyMatch(feature.getFeatureId()::equals))
                .forEach(this::onProviderChange);
    }

    /**
     * Register a built-in provider. Call this method in a listener for {@link com.wynntils.core.mod.event.WynntilsInitEvent.ModInitFinished}, unless you have a good reason not to.
     *
     * @param provider   The provider to register
     * @param owner      The component registering the provider
     * @param toggleable Whether users can disable this provider. Must be false for providers that other providers
     *                   depend on (e.g. category or icon definitions).
     */
    public void registerBuiltInProvider(BuiltInProvider provider, Object owner, boolean toggleable) {
        registerProvider(
                "built-in:" + provider.getProviderId(), new MapDataProviderInfo(provider, owner, toggleable, true));
        WynntilsMod.registerEventListener(provider);
    }

    private void createBuiltInProviders() {
        // Metadata, which all other providers depend on
        registerBuiltInProvider(CATEGORIES_PROVIDER, this, false);
        registerBuiltInProvider(MAP_ICONS_PROVIDER, this, false);

        // Locations
        registerBuiltInProvider(SERVICE_LIST_PROVIDER, this, true);
        registerBuiltInProvider(COMBAT_LIST_PROVIDER, this, true);
        registerBuiltInProvider(PLACE_LIST_PROVIDER, this, true);
    }

    private void registerProvider(String providerId, MapDataProviderInfo providerInfo) {
        MapDataProviderInfo oldInfo = registeredProviders.get(providerId);

        if (oldInfo == null) {
            registeredProviders.putFirst(providerId, providerInfo);
        } else {
            registeredProviders.put(providerId, providerInfo);
        }
        providerInfo.provider().onChange(this::onProviderChange);

        // Invalidate caches.
        if (oldInfo != null && oldInfo.provider() != providerInfo.provider()) {
            invalidateCaches(oldInfo.provider());
            oldInfo.provider().close();
        }
        invalidateCaches(providerInfo.provider());
    }

    private void unregisterProvider(String providerId) {
        MapDataProviderInfo providerInfo = registeredProviders.remove(providerId);
        if (providerInfo == null) return;

        invalidateCaches(providerInfo.provider());
        providerInfo.provider().close();
    }

    private void registerJsonProvider(JsonProviderInfo providerInfo) {
        registerJsonProvider(providerInfo, null);
    }

    private void registerJsonProvider(JsonProviderInfo providerInfo, Runnable onLoaded) {
        if (!providerEnabledOverrides.get().getOrDefault(providerInfo.completeId(), true)) {
            registerJsonProvider(providerInfo.completeId(), UNLOADED_PLACEHOLDER_PROVIDER);
            return;
        }

        loadJsonProvider(providerInfo, onLoaded);
    }

    private void loadJsonProvider(JsonProviderInfo providerInfo, Runnable onLoaded) {
        switch (providerInfo.providerType()) {
            case BUNDLED -> createBundledProvider(providerInfo.providerId(), providerInfo.providerFilename());
            case LOCAL -> createLocalProvider(providerInfo.providerId(), providerInfo.providerFilePath());
            case REMOTE -> createOnlineProvider(providerInfo.providerId(), providerInfo.providerUrl(), onLoaded);
        }
    }

    private void registerJsonProvider(String completeId, MapDataProvider provider) {
        if (provider == null) {
            WynntilsMod.warn("Provider missing for '" + completeId + "'");
            return;
        }

        // Check that all areas have valid bounding polygons instead of letting the renderer crash when it tries
        // to render them
        try {
            provider.getFeatures()
                    .filter(feature -> feature instanceof MapArea)
                    .map(feature -> (MapArea) feature)
                    .forEach(MapArea::getBoundingPolygon);
        } catch (AssertionError ae) {
            providerEnabledOverrides.get().put(completeId, false);
            providerEnabledOverrides.touched();
            WynntilsMod.error(
                    "Disabling map provider '" + completeId
                            + "', a polygon was found that is not convex or has less than 3 vertices",
                    ae);
            McUtils.sendErrorToClient(I18n.get("service.wynntils.mapdata.invalidProviderArea", completeId));
        }

        registerProvider(completeId, new MapDataProviderInfo(provider, JSON_PROVIDER_OWNER, true, true));
    }

    private void createBundledProvider(String id, String filename) {
        String completeId = "bundled:" + id;
        JsonProvider provider = JsonProvider.loadBundledResource(completeId, filename);
        registerJsonProvider(completeId, provider);
    }

    private void createLocalProvider(String id, String filename) {
        String completeId = "local:" + id;
        JsonProvider provider = JsonProvider.loadLocalFile(completeId, new File(filename));
        registerJsonProvider(completeId, provider);
    }

    private void createOnlineProvider(String id, String url, Runnable onLoaded) {
        String completeId = "online:" + id;
        // Register a dummy provider; this will be replaced once loading has finished
        registerJsonProvider(completeId, ONLINE_PLACEHOLDER_PROVIDER);
        JsonProvider.loadOnlineResource(completeId, url, (loadedId, provider) -> {
            // Do not resurrect a provider that was removed while it was downloading
            if (!registeredProviders.containsKey(loadedId)) {
                if (provider != null) {
                    provider.close();
                }
                return;
            }

            registerJsonProvider(loadedId, provider);

            if (onLoaded != null) {
                onLoaded.run();
            }
        });
    }

    private void reloadJsonProviders() {
        jsonProviders.get().values().forEach(this::registerJsonProvider);
    }

    /**
     * Adds local providers for new files, and removes the ones whose file no longer exists. Providers that are
     * already known are not read again
     */
    public void refreshLocalJsonProviders() {
        refreshLocalJsonProviders(false);
    }

    /**
     * Does what {@link #refreshLocalJsonProviders()} does, and also reads every known local provider from its file
     * again, so that changes made to the files take effect.
     */
    public void reloadLocalJsonProviders() {
        refreshLocalJsonProviders(true);
    }

    private void refreshLocalJsonProviders(boolean reloadKnown) {
        File[] files = LOCAL_PROVIDERS.listFiles();

        if (files != null) {
            for (File file : files) {
                if (!file.getName().endsWith(".json")) continue;

                Optional<JsonProviderInfo> knownInfo = jsonProviders.get().values().stream()
                        .filter(info -> info.providerType() == JsonProviderInfo.JsonProviderType.LOCAL
                                && info.providerFilePath().equals(file.getAbsolutePath()))
                        .findFirst();

                if (knownInfo.isPresent()) {
                    if (reloadKnown) {
                        reloadLocalProvider(knownInfo.get());
                    }
                    continue;
                }

                String providerId = file.getName().substring(0, file.getName().length() - ".json".length());

                JsonProviderInfo providerInfo = JsonProviderInfo.createLocal(providerId, file.getAbsolutePath());

                addJsonProvider(providerInfo);
            }
        }

        // Delete local providers whose file no longer exists
        jsonProviders.get().values().stream()
                .filter(info -> info.providerType() == JsonProviderInfo.JsonProviderType.LOCAL)
                .filter(info -> !new File(info.providerFilePath()).isFile())
                .map(JsonProviderInfo::providerId)
                .toList()
                .forEach(this::removeJsonProvider);
    }

    private void reloadLocalProvider(JsonProviderInfo providerInfo) {
        String completeId = providerInfo.completeId();

        // A provider that is disabled and has not been loaded is loaded from its file when it is viewed or enabled
        MapDataProviderInfo registeredInfo = registeredProviders.get(completeId);
        if (registeredInfo != null && registeredInfo.provider() == UNLOADED_PLACEHOLDER_PROVIDER) return;

        JsonProvider provider = JsonProvider.loadLocalFile(completeId, new File(providerInfo.providerFilePath()));
        if (provider == null) {
            // The file could not be read or parsed, so the previously loaded data is kept. Let the user know, as
            // otherwise the reload would seem to have worked
            McUtils.sendErrorToClient(I18n.get("service.wynntils.mapdata.localProviderReloadFailed", completeId));
            return;
        }

        registerJsonProvider(completeId, provider);
    }

    private void reloadJsonOverrideProviders() {
        jsonOverrideProviders.get().entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .forEach(provider -> this.registerOverrideProvider(provider.getProviderId(), provider));
    }

    private void onProviderChange(MapDataProvidedType mapDataProvidedType) {
        if (mapDataProvidedType instanceof MapFeature mapFeature) {
            resolvedAttributesCache.remove(mapFeature);
        } else if (mapDataProvidedType instanceof MapIcon mapIcon) {
            iconCache.remove(mapIcon.getIconId());
        } else if (mapDataProvidedType instanceof MapCategory mapCategory) {
            resolvedAttributesCache
                    .keySet()
                    .removeIf(feature -> feature.getCategoryId().startsWith(mapCategory.getCategoryId()));
        }
    }

    private void invalidateCaches(MapDataProvider provider) {
        // As only the icon id string is cached, there is no need to invalidate the cache for features that contain
        // this provider's icons. It's enough to invalidate the icon cache below, and the icon lookup will default to
        // the correct icon.
        List<MapFeature> toBeRemoved = resolvedAttributesCache.keySet().stream()
                .filter(feature ->
                        provider.getFeatures().anyMatch(f -> f.getFeatureId().equals(feature.getFeatureId()))
                                || provider.getCategories()
                                        .anyMatch(c -> feature.getCategoryId().startsWith(c.getCategoryId())))
                .toList();
        resolvedAttributesCache.keySet().removeAll(toBeRemoved);

        List<String> toBeRemovedIcons = iconCache.keySet().stream()
                .filter(iconId ->
                        provider.getIcons().anyMatch(i -> i.getIconId().equals(iconId)))
                .toList();
        iconCache.keySet().removeAll(toBeRemovedIcons);
    }

    public Stream<MapDataProvider> getProviders() {
        return getProvidersIncluding(null);
    }

    private Stream<MapDataProvider> getProvidersIncluding(String includedProviderId) {
        return registeredProviders.entrySet().stream()
                .filter(entry -> entry.getKey().equals(includedProviderId) || isProviderEnabled(entry.getKey()))
                .map(entry -> entry.getValue().provider());
    }

    public Optional<MapDataProvider> getProviderFromId(String completeProviderId) {
        return Optional.ofNullable(registeredProviders.get(completeProviderId)).map(MapDataProviderInfo::provider);
    }

    // endregion

    /**
     * This method requires a MapVisibility with all values non-empty to work correctly.
     */
    public float calculateVisibility(ResolvedMapVisibility mapVisibility, float zoomLevel) {
        float min = mapVisibility.min();
        float max = mapVisibility.max();
        float fade = mapVisibility.fade();

        // Having max larger than min is a way to represent "never show"
        if (max < min) {
            return 0f;
        }

        float startFadeIn = min - fade;
        float stopFadeIn = min + fade;
        float startFadeOut = max - fade;
        float stopFadeOut = max + fade;

        // If min or max is at the extremes, do not apply fading.
        // This is a way of representing "always show".
        if (min <= 1) {
            startFadeIn = 0;
            stopFadeIn = 0;
        }
        if (max >= 100) {
            startFadeOut = 101;
            stopFadeOut = 101;
        }

        if (zoomLevel < startFadeIn) {
            return 0;
        }
        if (zoomLevel < stopFadeIn) {
            // The visibility should be linearly interpolated between 0 and 1 for values
            // between startFadeIn and stopFadeIn.
            return (zoomLevel - startFadeIn) / (fade * 2);
        }

        if (zoomLevel < startFadeOut) {
            return 1;
        }

        if (zoomLevel < stopFadeOut) {
            // The visibility should be linearly interpolated between 1 and 0 for values
            // between startFadeIn and stopFadeIn.
            return 1 - (zoomLevel - startFadeOut) / (fade * 2);
        }

        return 0;
    }

    public double calculateMarkerVisibility(Location location, ResolvedMarkerOptions resolvedMarkerOptions) {
        return calculateMarkerVisibility(
                Math.sqrt(location.distanceToSqr(McUtils.player().position())), resolvedMarkerOptions);
    }

    public double calculateMarkerVisibility(MapArea mapArea, ResolvedMarkerOptions resolvedMarkerOptions) {
        Position position = McUtils.player().position();
        double distanceToEdge = mapArea.getBoundingPolygon().distanceToEdge(position.x(), position.z());

        // Without a minimum distance, the border should not fade out when standing next to it
        if (resolvedMarkerOptions.minDistance() <= 0) {
            distanceToEdge = Math.max(distanceToEdge, resolvedMarkerOptions.fade() + 0.001);
        }

        return calculateMarkerVisibility(distanceToEdge, resolvedMarkerOptions);
    }

    private double calculateMarkerVisibility(double distanceToPlayer, ResolvedMarkerOptions resolvedMarkerOptions) {
        double startFadeInDistance = resolvedMarkerOptions.maxDistance() + resolvedMarkerOptions.fade();
        double stopFadeInDistance = resolvedMarkerOptions.maxDistance() - resolvedMarkerOptions.fade();
        float startFadeOutDistance = resolvedMarkerOptions.minDistance() + resolvedMarkerOptions.fade();
        float stopFadeOutDistance = resolvedMarkerOptions.minDistance() - resolvedMarkerOptions.fade();

        if (distanceToPlayer > startFadeInDistance) {
            return 0;
        }

        if (distanceToPlayer > stopFadeInDistance) {
            return 1 - (distanceToPlayer - stopFadeInDistance) / (resolvedMarkerOptions.fade() * 2);
        }

        if (distanceToPlayer > startFadeOutDistance) {
            return 1;
        }

        if (distanceToPlayer > stopFadeOutDistance) {
            return (distanceToPlayer - stopFadeOutDistance) / (resolvedMarkerOptions.fade() * 2);
        }

        return 0;
    }

    private String getParentCategoryId(String categoryId) {
        int index = categoryId.lastIndexOf(':');
        if (index == -1) return null;
        return categoryId.substring(0, index);
    }

    private static final class PlaceholderProvider implements MapDataProvider {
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
        public void onChange(Consumer<MapDataProvidedType> callback) {}

        @Override
        public void reloadData() {}
    }
}
