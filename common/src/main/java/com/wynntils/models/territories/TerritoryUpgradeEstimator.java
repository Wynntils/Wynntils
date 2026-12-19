/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories;

import com.wynntils.core.components.Models;
import com.wynntils.models.territories.type.GuildResource;
import com.wynntils.models.territories.type.GuildResourceValues;
import com.wynntils.models.territories.type.TerritoryCombatStats;
import com.wynntils.models.territories.type.TerritoryUpgrade;
import com.wynntils.models.territories.type.TerritoryUpgradeEstimate;
import com.wynntils.models.territories.type.UpgradeLevelRange;
import com.wynntils.utils.type.CappedValue;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Estimates the upgrades and tower stats of territories from the public API, which only exposes their stored resources,
 * production and defence tier.
 *
 * <p>Every resource tick (once a minute), a territory receives the resources that its upgrades cost for the next
 * minute, and then uses them up every second. The amount that is stored at a known point in that minute therefore
 * reveals the upkeep, and with it the upgrades:
 *
 * <ol>
 *   <li>The current second of the resource tick is calculated from the emeralds stored in territories with a high
 *       emerald production, as those fill up at a known rate.
 *   <li>For every territory, the stored resources minus its own production since the tick are saved as a snapshot.
 *       Snapshots are combined to narrow down the upkeep, and discarded when the territory changes.
 *   <li>Each defence is paid with its own resource, shared with a few other upgrades (see {@link ResourceUpgrades}).
 *       For each resource, all levels that would leave exactly the stored amounts of every snapshot are collected,
 *       after accounting for the cost of emerald upgrades. If there are none, the closest levels are used.
 *   <li>Different upgrades can have the same cost, so the likeliest combination is picked. It should match the defence
 *       tier shown by the API, have few upgrades that do not affect the tower, and have evenly upgraded defences.
 *       Equally likely combinations are returned as a range.
 * </ol>
 *
 * <p>Headquarters store resources for the whole guild, so their upkeep can't be measured. They are assumed to be fully
 * upgraded instead.
 */
final class TerritoryUpgradeEstimator {
    private static final int RESOURCE_TICK_SECONDS = 60;
    private static final int MAX_STORAGE_SNAPSHOTS = 4;
    private static final double ROUNDING_EPSILON = 1.0e-6;

    private static final double UTILITY_UPGRADE_PENALTY = 4.0;
    private static final double EMERALD_SEEKING_PENALTY = 1.5;

    private static final Map<TerritoryUpgrade, Integer> HEADQUARTERS_LEVELS = Map.of(
            TerritoryUpgrade.DAMAGE, 11,
            TerritoryUpgrade.ATTACK, 11,
            TerritoryUpgrade.HEALTH, 11,
            TerritoryUpgrade.DEFENCE, 11,
            TerritoryUpgrade.TOWER_AURA, 3,
            TerritoryUpgrade.TOWER_VOLLEY, 3,
            TerritoryUpgrade.TOWER_MULTI_ATTACKS, 1,
            TerritoryUpgrade.STRONGER_MINIONS, 4);

    private static final List<ResourceUpgrades> RESOURCE_UPGRADES = List.of(
            new ResourceUpgrades(
                    GuildResource.ORE,
                    TerritoryUpgrade.DAMAGE,
                    TerritoryUpgrade.TOWER_VOLLEY,
                    List.of(TerritoryUpgrade.PVP_DAMAGE)),
            new ResourceUpgrades(
                    GuildResource.CROP,
                    TerritoryUpgrade.ATTACK,
                    TerritoryUpgrade.TOWER_AURA,
                    List.of(TerritoryUpgrade.MOB_DAMAGE)),
            new ResourceUpgrades(
                    GuildResource.WOOD,
                    TerritoryUpgrade.HEALTH,
                    TerritoryUpgrade.STRONGER_MINIONS,
                    List.of(TerritoryUpgrade.EMERALD_SEEKING, TerritoryUpgrade.GATHERING_EXPERIENCE)),
            new ResourceUpgrades(
                    GuildResource.FISH,
                    TerritoryUpgrade.DEFENCE,
                    TerritoryUpgrade.TOWER_MULTI_ATTACKS,
                    List.of(TerritoryUpgrade.TOME_SEEKING, TerritoryUpgrade.MOB_EXPERIENCE)));
    private static final Map<ResourceUpgrades, List<UpgradeCandidate>> UPGRADE_CANDIDATES = createUpgradeCandidates();

    // Base values gotten from: https://github.com/titantimes/valor-lite/blob/master/util/mappings.py#L220-L223
    private static final double BASE_MIN_DAMAGE = 1000.0;
    private static final double BASE_MAX_DAMAGE = 1500.0;
    private static final double BASE_ATTACK_SPEED = 0.5;
    private static final double BASE_HEALTH = 300000.0;
    private static final double BASE_DEFENCE = 0.1;

    private static final int LOW_TIER_CUTOFF = -2;
    private static final int MEDIUM_TIER_CUTOFF = 11;
    private static final int HIGH_TIER_CUTOFF = 23;
    private static final int VERY_HIGH_TIER_CUTOFF = 41;
    private static final int NO_AURA_PENALTY = 5;
    private static final int NO_VOLLEY_PENALTY = 3;

    private static final double CONNECTION_BONUS = 0.3;
    private static final double HEADQUARTERS_BONUS = 1.5;
    private static final double HEADQUARTERS_EXTERNAL_CONNECTION_BONUS = 0.25;

    private static final int BASE_RESOURCE_STORAGE = 300;
    private static final int BASE_EMERALD_STORAGE = 3000;
    private static final int BASE_HEADQUARTERS_EMERALD_STORAGE = 5000;

    private static final int TICK_MIN_EMERALD_GENERATION = 250000;
    private static final int TICK_MIN_EMERALD_STORAGE = 6000;
    private static final int TICK_MAX_RESOURCE_GENERATION = 4800;

    private static final Map<Integer, List<EmeraldProductionUpgrade>> EMERALD_PRODUCTION_UPGRADES =
            createEmeraldProductionUpgrades();
    private static final Map<Integer, ResourceProductionUpgrade> RESOURCE_PRODUCTION_UPGRADES =
            createResourceProductionUpgrades();

    private final TerritoryNetwork territoryNetwork;

    private int mapTick = 0;
    private Map<String, TerritoryHistory> territoryHistories = Map.of();

    TerritoryUpgradeEstimator(TerritoryNetwork territoryNetwork) {
        this.territoryNetwork = territoryNetwork;
    }

    void onApiTerritoriesUpdated() {
        mapTick = calculateMapTick();
        updateTerritoryHistories();
    }

    public Optional<TerritoryUpgradeEstimate> getEstimate(TerritoryInfo territoryInfo) {
        if (!territoryInfo.hasDetails() || !TerritoryNetwork.hasOwner(territoryInfo)) return Optional.empty();

        if (territoryInfo.isHeadquarters()) {
            return Optional.of(createEstimate(List.of(HEADQUARTERS_LEVELS), territoryInfo));
        }

        if (!isMapTickKnown()) return Optional.empty();

        TerritoryHistory history = territoryHistories.get(territoryInfo.getName());
        if (history == null || !history.key().equals(createResetKey(territoryInfo))) return Optional.empty();

        return Optional.of(createEstimate(estimateUpgradeLevels(territoryInfo, history.snapshots()), territoryInfo));
    }

    private void updateTerritoryHistories() {
        if (!isMapTickKnown()) return;

        Map<String, TerritoryHistory> updated = new HashMap<>();

        for (TerritoryInfo territoryInfo : Models.Territory.getApiTerritoryInfos()) {
            if (!canBeEstimated(territoryInfo)) continue;

            ResetKey key = createResetKey(territoryInfo);
            TerritoryHistory previous = territoryHistories.get(territoryInfo.getName());

            List<StorageSnapshot> snapshots =
                    previous != null && previous.key().equals(key) ? previous.snapshots() : List.of();

            updated.put(territoryInfo.getName(), new TerritoryHistory(key, addSnapshot(snapshots, territoryInfo)));
        }

        territoryHistories = Map.copyOf(updated);
    }

    private List<StorageSnapshot> addSnapshot(List<StorageSnapshot> snapshots, TerritoryInfo territoryInfo) {
        StorageSnapshot newSnapshot = createSnapshot(territoryInfo);

        // We poll more often than the API updates, so skip data we already have
        if (!snapshots.isEmpty() && snapshots.getLast().equals(newSnapshot)) return snapshots;

        List<StorageSnapshot> updatedSnapshots = new ArrayList<>(snapshots);
        updatedSnapshots.add(newSnapshot);

        if (updatedSnapshots.size() > MAX_STORAGE_SNAPSHOTS) {
            updatedSnapshots.removeFirst();
        }

        return List.copyOf(updatedSnapshots);
    }

    private StorageSnapshot createSnapshot(TerritoryInfo territoryInfo) {
        Map<GuildResource, Double> storedResources = new EnumMap<>(GuildResource.class);

        for (ResourceUpgrades resourceUpgrades : RESOURCE_UPGRADES) {
            CappedValue storage = territoryInfo.getStorage(resourceUpgrades.resource());
            if (storage == null) continue;

            storedResources.put(
                    resourceUpgrades.resource(),
                    storage.current() - getProductionSinceTick(territoryInfo, resourceUpgrades.resource()));
        }

        return new StorageSnapshot(mapTick, storedResources);
    }

    private boolean canBeEstimated(TerritoryInfo territoryInfo) {
        return territoryInfo.hasDetails()
                && TerritoryNetwork.hasOwner(territoryInfo)
                && !territoryInfo.isHeadquarters();
    }

    private ResetKey createResetKey(TerritoryInfo territoryInfo) {
        Map<GuildResource, Integer> storageLimits = new EnumMap<>(GuildResource.class);
        Map<GuildResource, Integer> generation = new EnumMap<>(GuildResource.class);

        for (GuildResource resource : GuildResource.values()) {
            CappedValue storage = territoryInfo.getStorage(resource);
            storageLimits.put(resource, storage == null ? -1 : storage.max());
            generation.put(resource, territoryInfo.getGeneration(resource));
        }

        return new ResetKey(
                territoryInfo.getGuild(),
                territoryInfo.getAcquired(),
                territoryInfo.getDefences(),
                storageLimits,
                generation);
    }

    private boolean isMapTickKnown() {
        return mapTick > 0 && mapTick < RESOURCE_TICK_SECONDS;
    }

    private TerritoryUpgradeEstimate createEstimate(
            List<Map<TerritoryUpgrade, Integer>> possibleLevels, TerritoryInfo territoryInfo) {
        Set<TerritoryUpgrade> upgrades = new LinkedHashSet<>();
        possibleLevels.forEach(upgradeLevels -> upgrades.addAll(upgradeLevels.keySet()));

        Map<TerritoryUpgrade, UpgradeLevelRange> ranges = new EnumMap<>(TerritoryUpgrade.class);
        for (TerritoryUpgrade upgrade : upgrades) {
            UpgradeLevelRange range =
                    UpgradeLevelRange.exact(possibleLevels.getFirst().getOrDefault(upgrade, 0));

            for (Map<TerritoryUpgrade, Integer> upgradeLevels : possibleLevels) {
                range = range.include(upgradeLevels.getOrDefault(upgrade, 0));
            }

            ranges.put(upgrade, range);
        }

        double connectionMultiplier = getConnectionMultiplier(territoryInfo);

        TerritoryCombatStats lowStats = null;
        TerritoryCombatStats highStats = null;
        for (Map<TerritoryUpgrade, Integer> upgradeLevels : possibleLevels) {
            TerritoryCombatStats stats = estimateStats(upgradeLevels, connectionMultiplier);

            lowStats = lowStats == null ? stats : TerritoryCombatStats.lowest(lowStats, stats);
            highStats = highStats == null ? stats : TerritoryCombatStats.highest(highStats, stats);
        }

        int upgradeTotal = getUpgradeTotal(possibleLevels.getFirst());
        return new TerritoryUpgradeEstimate(
                ranges,
                lowStats,
                highStats,
                getPredictedDefences(upgradeTotal, territoryInfo.isHeadquarters()),
                getTierDistance(upgradeTotal, territoryInfo) == 0);
    }

    private List<Map<TerritoryUpgrade, Integer>> estimateUpgradeLevels(
            TerritoryInfo territoryInfo, List<StorageSnapshot> snapshots) {
        List<List<UpgradeCandidate>> best = new ArrayList<>();
        Likelihood bestLikelihood = null;

        for (Map<GuildResource, Long> emeraldUpgradeCosts : getEmeraldUpgradeCosts(territoryInfo, snapshots)) {
            List<List<UpgradeCandidate>> candidates = new ArrayList<>();
            int unexplainedResources = 0;

            for (ResourceUpgrades resourceUpgrades : RESOURCE_UPGRADES) {
                long emeraldUpgradeCost = emeraldUpgradeCosts.getOrDefault(resourceUpgrades.resource(), 0L);

                List<UpgradeCandidate> fitting = findFittingCandidates(resourceUpgrades, emeraldUpgradeCost, snapshots);
                if (fitting.isEmpty()) {
                    // The upgrades might have changed since the older snapshots
                    fitting = findFittingCandidates(resourceUpgrades, emeraldUpgradeCost, List.of(snapshots.getLast()));
                }
                if (fitting.isEmpty()) {
                    // Resources passing through the territory are indistinguishable from upkeep
                    fitting = findClosestCandidates(resourceUpgrades, emeraldUpgradeCost, snapshots.getLast());
                    unexplainedResources++;
                }

                candidates.add(fitting);
            }

            // If a territory has any upgrades, assume that all defences are at least level 1
            boolean hasUpgrades = !candidates.stream()
                    .allMatch(resourceCandidates ->
                            resourceCandidates.stream().anyMatch(candidate -> candidate.hourlyCost() == 0));
            candidates.replaceAll(resourceCandidates -> keepLikeliest(resourceCandidates, hasUpgrades));

            for (List<UpgradeCandidate> combination : getCombinations(candidates)) {
                Likelihood likelihood = getLikelihood(combination, unexplainedResources, territoryInfo);
                int comparison =
                        bestLikelihood == null ? -1 : Likelihood.LIKELIEST_FIRST.compare(likelihood, bestLikelihood);
                if (comparison > 0) continue;

                if (comparison < 0) {
                    best.clear();
                    bestLikelihood = likelihood;
                }
                best.add(combination);
            }
        }

        return best.stream().map(this::mergeLevels).distinct().toList();
    }

    private Map<TerritoryUpgrade, Integer> mergeLevels(List<UpgradeCandidate> combination) {
        Map<TerritoryUpgrade, Integer> merged = new EnumMap<>(TerritoryUpgrade.class);
        combination.forEach(candidate -> merged.putAll(candidate.levels()));
        return merged;
    }

    private List<List<UpgradeCandidate>> getCombinations(List<List<UpgradeCandidate>> candidates) {
        List<List<UpgradeCandidate>> combinations = new ArrayList<>();

        for (UpgradeCandidate damage : candidates.get(0)) {
            for (UpgradeCandidate attack : candidates.get(1)) {
                for (UpgradeCandidate health : candidates.get(2)) {
                    for (UpgradeCandidate defence : candidates.get(3)) {
                        combinations.add(List.of(damage, attack, health, defence));
                    }
                }
            }
        }

        return combinations;
    }

    private Likelihood getLikelihood(
            List<UpgradeCandidate> combination, int unexplainedResources, TerritoryInfo territoryInfo) {
        int upgradeTotal = 0;
        int levelSum = 0;
        double penalty = 0;
        for (UpgradeCandidate candidate : combination) {
            upgradeTotal += candidate.upgradeTotal();
            levelSum += candidate.defenceLevel();
            penalty += candidate.penalty();
        }

        // Guilds tend to upgrade their defences evenly
        double averageLevel = (double) levelSum / combination.size();
        for (UpgradeCandidate candidate : combination) {
            double deviation = candidate.defenceLevel() - averageLevel;
            penalty += deviation * deviation;
        }

        return new Likelihood(unexplainedResources, getTierDistance(upgradeTotal, territoryInfo), penalty, levelSum);
    }

    // Checking every combination is slow enough to cause lag spikes, so only keep the ones that could be the likeliest
    private List<UpgradeCandidate> keepLikeliest(List<UpgradeCandidate> candidates, boolean hasUpgrades) {
        Map<LevelKey, UpgradeCandidate> likeliest = new LinkedHashMap<>();

        for (UpgradeCandidate candidate : candidates) {
            UpgradeCandidate adjusted = hasUpgrades ? candidate.withBaseLevel() : candidate;

            likeliest.merge(
                    new LevelKey(adjusted.defenceLevel(), adjusted.upgradeTotal()),
                    adjusted,
                    UpgradeCandidate::getLikelier);
        }

        return List.copyOf(likeliest.values());
    }

    private static int getUpgradeTotal(Map<TerritoryUpgrade, Integer> upgradeLevels) {
        int total = 0;

        for (Map.Entry<TerritoryUpgrade, Integer> entry : upgradeLevels.entrySet()) {
            int level = entry.getValue();

            total += switch (entry.getKey()) {
                case DAMAGE, ATTACK, HEALTH, DEFENCE -> level;
                case TOWER_AURA -> level == 0 ? -NO_AURA_PENALTY : level;
                case TOWER_VOLLEY -> level == 0 ? -NO_VOLLEY_PENALTY : level;
                default -> 0;
            };
        }

        return total;
    }

    private static GuildResourceValues getTierForTotal(int total) {
        if (total >= VERY_HIGH_TIER_CUTOFF) return GuildResourceValues.VERY_HIGH;
        if (total >= HIGH_TIER_CUTOFF) return GuildResourceValues.HIGH;
        if (total >= MEDIUM_TIER_CUTOFF) return GuildResourceValues.MEDIUM;
        if (total >= LOW_TIER_CUTOFF) return GuildResourceValues.LOW;

        return GuildResourceValues.VERY_LOW;
    }

    private static GuildResourceValues getPredictedDefences(int upgradeTotal, boolean headquarters) {
        GuildResourceValues tier = getTierForTotal(upgradeTotal);
        if (!headquarters || tier == GuildResourceValues.VERY_HIGH) return tier;

        return GuildResourceValues.normalValues()[tier.getLevel()];
    }

    private static int getTierDistance(int upgradeTotal, TerritoryInfo territoryInfo) {
        GuildResourceValues actual = territoryInfo.getDefences();
        if (actual == null || actual == GuildResourceValues.NONE) return 0;

        GuildResourceValues predicted = getPredictedDefences(upgradeTotal, territoryInfo.isHeadquarters());
        return Math.abs(predicted.getLevel() - actual.getLevel());
    }

    private List<UpgradeCandidate> findFittingCandidates(
            ResourceUpgrades resourceUpgrades, long emeraldUpgradeCost, List<StorageSnapshot> snapshots) {
        List<UpgradeCandidate> fitting = UPGRADE_CANDIDATES.get(resourceUpgrades);

        for (StorageSnapshot snapshot : snapshots) {
            fitting = snapshot.getFitting(resourceUpgrades.resource(), fitting, emeraldUpgradeCost);
        }

        return fitting;
    }

    private List<UpgradeCandidate> findClosestCandidates(
            ResourceUpgrades resourceUpgrades, long emeraldUpgradeCost, StorageSnapshot snapshot) {
        List<UpgradeCandidate> closest = new ArrayList<>();
        double closestDistance = Double.MAX_VALUE;

        for (UpgradeCandidate candidate : UPGRADE_CANDIDATES.get(resourceUpgrades)) {
            double distance = snapshot.getDistance(resourceUpgrades.resource(), candidate, emeraldUpgradeCost);
            if (distance > closestDistance + ROUNDING_EPSILON) continue;

            if (distance < closestDistance - ROUNDING_EPSILON) {
                closest.clear();
                closestDistance = distance;
            }
            closest.add(candidate);
        }

        return closest;
    }

    private List<Map<GuildResource, Long>> getEmeraldUpgradeCosts(
            TerritoryInfo territoryInfo, List<StorageSnapshot> snapshots) {
        Map<GuildResource, Long> storageCosts = new EnumMap<>(GuildResource.class);

        int emeraldStorageLevel = getEmeraldStorageLevel(territoryInfo);
        if (emeraldStorageLevel > 0) {
            TerritoryUpgrade emeraldStorage = TerritoryUpgrade.EMERALD_STORAGE;
            storageCosts.put(emeraldStorage.getCostResource(), emeraldStorage.getLevels()[emeraldStorageLevel].cost());
        }

        List<EmeraldProductionUpgrade> emeraldUpgrades = getPossibleEmeraldProductionUpgrades(territoryInfo, snapshots);
        if (emeraldUpgrades.isEmpty()) return List.of(storageCosts);

        List<Map<GuildResource, Long>> emeraldUpgradeCosts = new ArrayList<>();
        for (EmeraldProductionUpgrade upgrade : emeraldUpgrades) {
            Map<GuildResource, Long> costs = new EnumMap<>(storageCosts);
            costs.put(TerritoryUpgrade.EFFICIENT_EMERALDS.getCostResource(), upgrade.efficiencyCost());
            costs.put(TerritoryUpgrade.EMERALD_RATE.getCostResource(), upgrade.rateCost());

            emeraldUpgradeCosts.add(costs);
        }

        return emeraldUpgradeCosts;
    }

    private List<EmeraldProductionUpgrade> getPossibleEmeraldProductionUpgrades(
            TerritoryInfo territoryInfo, List<StorageSnapshot> snapshots) {
        int baseProduction = territoryInfo.getBaseGeneration(GuildResource.EMERALD);
        if (baseProduction == 0) return List.of();

        double treasuryModifier = 1.0 + territoryNetwork.getTreasuryBonus(territoryInfo);
        double productionModifier = (double) territoryInfo.getGeneration(GuildResource.EMERALD) / baseProduction;
        int key = (int) Math.round(productionModifier / treasuryModifier * 100);

        return EMERALD_PRODUCTION_UPGRADES.getOrDefault(key, List.of()).stream()
                .filter(upgrade -> snapshots.stream()
                        .anyMatch(snapshot -> snapshot.canAfford(GuildResource.CROP, upgrade.rateCost())))
                .filter(upgrade -> snapshots.stream()
                        .anyMatch(snapshot -> snapshot.canAfford(GuildResource.ORE, upgrade.efficiencyCost())))
                .toList();
    }

    private double getProductionSinceTick(TerritoryInfo territoryInfo, GuildResource resource) {
        int production = territoryInfo.getGeneration(resource);
        int baseProduction = territoryInfo.getBaseGeneration(resource);
        if (production == 0 || baseProduction == 0) return 0.0;

        double treasuryModifier = 1.0 + territoryNetwork.getTreasuryBonus(territoryInfo);
        double productionModifier = (double) production / baseProduction;

        double efficiencyModifier;
        double resourceRate;

        ResourceProductionUpgrade upgrade =
                RESOURCE_PRODUCTION_UPGRADES.get((int) Math.round(productionModifier / treasuryModifier * 100.0));
        if (upgrade != null) {
            TerritoryUpgrade.Level[] efficiencyLevels = TerritoryUpgrade.EFFICIENT_RESOURCES.getLevels();
            TerritoryUpgrade.Level[] rateLevels = TerritoryUpgrade.RESOURCE_RATE.getLevels();

            efficiencyModifier = efficiencyLevels[upgrade.efficiencyLevel()].bonus() / 100.0 + 1.0;
            resourceRate = rateLevels[upgrade.rateLevel()].bonus();
        } else {
            efficiencyModifier = production / (baseProduction * treasuryModifier);
            resourceRate = 4.0;
        }

        double productionPerSecond = baseProduction * treasuryModifier * efficiencyModifier / 3600.0;
        return productionPerSecond * 4.0 * Math.floor(mapTick / resourceRate);
    }

    private TerritoryCombatStats estimateStats(
            Map<TerritoryUpgrade, Integer> upgradeLevels, double connectionMultiplier) {
        double damageMultiplier = getUpgradeMultiplier(upgradeLevels, TerritoryUpgrade.DAMAGE);
        double minDamage = BASE_MIN_DAMAGE * damageMultiplier * connectionMultiplier;
        double maxDamage = BASE_MAX_DAMAGE * damageMultiplier * connectionMultiplier;
        double attackSpeed = BASE_ATTACK_SPEED * getUpgradeMultiplier(upgradeLevels, TerritoryUpgrade.ATTACK);
        double health =
                BASE_HEALTH * getUpgradeMultiplier(upgradeLevels, TerritoryUpgrade.HEALTH) * connectionMultiplier;
        double defence = BASE_DEFENCE * getUpgradeMultiplier(upgradeLevels, TerritoryUpgrade.DEFENCE);

        // This is intentionally not the midpoint of the minimum and maximum damage
        double averageDamage = minDamage * 2.0;
        double averageDps = averageDamage * attackSpeed;
        double effectiveHealth = defence >= 1.0 ? Double.POSITIVE_INFINITY : health / (1.0 - defence);

        return new TerritoryCombatStats(
                minDamage, maxDamage, attackSpeed, health, defence, averageDps, effectiveHealth);
    }

    private double getConnectionMultiplier(TerritoryInfo territoryInfo) {
        double connectionMultiplier = 1.0 + CONNECTION_BONUS * territoryNetwork.getOwnedConnectionCount(territoryInfo);
        if (!territoryInfo.isHeadquarters()) return connectionMultiplier;

        int externalConnections = territoryNetwork.getOwnedExternalConnectionCount(territoryInfo);
        return (HEADQUARTERS_BONUS + HEADQUARTERS_EXTERNAL_CONNECTION_BONUS * externalConnections)
                * connectionMultiplier;
    }

    private double getUpgradeMultiplier(Map<TerritoryUpgrade, Integer> upgradeLevels, TerritoryUpgrade upgrade) {
        TerritoryUpgrade.Level[] levels = upgrade.getLevels();
        int level = Math.clamp(upgradeLevels.getOrDefault(upgrade, 0), 0, levels.length - 1);
        return 1.0 + levels[level].bonus() / 100.0;
    }

    private int calculateMapTick() {
        Map<Integer, Integer> tickCounts = new TreeMap<>();
        Instant oneMinuteAgo = Instant.now().minusSeconds(RESOURCE_TICK_SECONDS);

        for (TerritoryInfo territoryInfo : Models.Territory.getApiTerritoryInfos()) {
            if (territoryInfo.getAcquired() == null
                    || territoryInfo.getAcquired().isAfter(oneMinuteAgo)) continue;
            if (territoryInfo.isHeadquarters()) continue;

            int emeraldGeneration = territoryInfo.getGeneration(GuildResource.EMERALD);
            if (emeraldGeneration < TICK_MIN_EMERALD_GENERATION) continue;
            if (hasResourceProductionBuff(territoryInfo)) continue;

            CappedValue emeraldStorage = territoryInfo.getStorage(GuildResource.EMERALD);
            if (emeraldStorage == null || emeraldStorage.max() < TICK_MIN_EMERALD_STORAGE) continue;

            int resourceStorageLevel = getResourceStorageLevel(territoryInfo);
            if (resourceStorageLevel < 1) continue;

            long resourceStorageCost = TerritoryUpgrade.RESOURCE_STORAGE.getLevels()[resourceStorageLevel].cost();
            float emeraldsPerMinute = (emeraldGeneration - resourceStorageCost) / 60f;
            int tick = Math.round((emeraldStorage.current() / emeraldsPerMinute) * 60);

            tickCounts.merge(tick, 1, Integer::sum);
        }

        int mostCommonTick = 0;
        int highestCount = 0;
        for (Map.Entry<Integer, Integer> tickCount : tickCounts.entrySet()) {
            if (tickCount.getValue() > highestCount) {
                mostCommonTick = tickCount.getKey();
                highestCount = tickCount.getValue();
            }
        }

        return mostCommonTick;
    }

    private boolean hasResourceProductionBuff(TerritoryInfo territoryInfo) {
        for (GuildResource resource : GuildResource.values()) {
            if (!resource.isMaterialResource()) continue;

            if (territoryInfo.getGeneration(resource) >= TICK_MAX_RESOURCE_GENERATION) {
                return true;
            }
        }

        return false;
    }

    private int getResourceStorageLevel(TerritoryInfo territoryInfo) {
        for (GuildResource resource : GuildResource.values()) {
            if (!resource.isMaterialResource()) continue;

            CappedValue storage = territoryInfo.getStorage(resource);
            if (storage != null) {
                return getStorageLevel(TerritoryUpgrade.RESOURCE_STORAGE, BASE_RESOURCE_STORAGE, storage.max());
            }
        }

        return 0;
    }

    private int getEmeraldStorageLevel(TerritoryInfo territoryInfo) {
        CappedValue storage = territoryInfo.getStorage(GuildResource.EMERALD);
        if (storage == null) return 0;

        int baseStorage = territoryInfo.isHeadquarters() ? BASE_HEADQUARTERS_EMERALD_STORAGE : BASE_EMERALD_STORAGE;
        return getStorageLevel(TerritoryUpgrade.EMERALD_STORAGE, baseStorage, storage.max());
    }

    private int getStorageLevel(TerritoryUpgrade storageUpgrade, int baseStorage, int maxStorage) {
        TerritoryUpgrade.Level[] levels = storageUpgrade.getLevels();
        for (int level = 0; level < levels.length; level++) {
            if (Math.round(baseStorage * (1.0 + levels[level].bonus() / 100.0)) == maxStorage) {
                return level;
            }
        }

        return -1;
    }

    private static Map<ResourceUpgrades, List<UpgradeCandidate>> createUpgradeCandidates() {
        Map<ResourceUpgrades, List<UpgradeCandidate>> candidates = new HashMap<>();

        for (ResourceUpgrades resourceUpgrades : RESOURCE_UPGRADES) {
            List<Map<TerritoryUpgrade, Integer>> combinations =
                    List.of(new EnumMap<TerritoryUpgrade, Integer>(TerritoryUpgrade.class));

            for (TerritoryUpgrade upgrade : resourceUpgrades.getAllUpgrades()) {
                List<Map<TerritoryUpgrade, Integer>> extendedCombinations = new ArrayList<>();

                for (Map<TerritoryUpgrade, Integer> combination : combinations) {
                    for (int level = 0; level < upgrade.getLevels().length; level++) {
                        Map<TerritoryUpgrade, Integer> extended = new EnumMap<>(TerritoryUpgrade.class);
                        extended.putAll(combination);
                        extended.put(upgrade, level);

                        extendedCombinations.add(extended);
                    }
                }

                combinations = extendedCombinations;
            }

            candidates.put(
                    resourceUpgrades,
                    combinations.stream()
                            .map(levels -> UpgradeCandidate.create(resourceUpgrades, levels))
                            .toList());
        }

        return Map.copyOf(candidates);
    }

    // Wynncraft rounds the cost of each upgrade down to hundredths of a resource per second
    private static long getUsedPerSecond(long hourlyCost) {
        return hourlyCost / 36;
    }

    private static int getProductionModifierKey(double efficiency, double rate) {
        return (int) ((100 + efficiency) * (4.0 / rate));
    }

    private static Map<Integer, List<EmeraldProductionUpgrade>> createEmeraldProductionUpgrades() {
        Map<Integer, List<EmeraldProductionUpgrade>> upgrades = new HashMap<>();
        TerritoryUpgrade.Level[] efficiencyLevels = TerritoryUpgrade.EFFICIENT_EMERALDS.getLevels();
        TerritoryUpgrade.Level[] rateLevels = TerritoryUpgrade.EMERALD_RATE.getLevels();

        for (TerritoryUpgrade.Level efficiencyLevel : efficiencyLevels) {
            for (TerritoryUpgrade.Level rateLevel : rateLevels) {
                int key = getProductionModifierKey(efficiencyLevel.bonus(), rateLevel.bonus());

                upgrades.computeIfAbsent(key, _ -> new ArrayList<>())
                        .add(new EmeraldProductionUpgrade(efficiencyLevel.cost(), rateLevel.cost()));
            }
        }

        return Map.copyOf(upgrades);
    }

    private static Map<Integer, ResourceProductionUpgrade> createResourceProductionUpgrades() {
        Map<Integer, ResourceProductionUpgrade> upgrades = new HashMap<>();
        TerritoryUpgrade.Level[] efficiencyLevels = TerritoryUpgrade.EFFICIENT_RESOURCES.getLevels();
        TerritoryUpgrade.Level[] rateLevels = TerritoryUpgrade.RESOURCE_RATE.getLevels();

        for (int efficiency = 0; efficiency < efficiencyLevels.length; efficiency++) {
            for (int rate = 0; rate < rateLevels.length; rate++) {
                int key = getProductionModifierKey(efficiencyLevels[efficiency].bonus(), rateLevels[rate].bonus());
                long cost = efficiencyLevels[efficiency].cost() + rateLevels[rate].cost();

                ResourceProductionUpgrade existing = upgrades.get(key);
                if (existing == null || cost < existing.cost()) {
                    upgrades.put(key, new ResourceProductionUpgrade(efficiency, rate, cost));
                }
            }
        }

        return Map.copyOf(upgrades);
    }

    private record ResourceUpgrades(
            GuildResource resource,
            TerritoryUpgrade upgrade,
            TerritoryUpgrade bonus,
            List<TerritoryUpgrade> utilityUpgrades) {
        public List<TerritoryUpgrade> getAllUpgrades() {
            List<TerritoryUpgrade> upgrades = new ArrayList<>(List.of(upgrade, bonus));
            upgrades.addAll(utilityUpgrades);
            return upgrades;
        }
    }

    private record UpgradeCandidate(
            ResourceUpgrades resourceUpgrades,
            Map<TerritoryUpgrade, Integer> levels,
            long hourlyCost,
            long usedPerSecond,
            double penalty,
            int utilityLevels,
            int defenceLevel,
            int upgradeTotal) {
        private static final Comparator<UpgradeCandidate> LIKELIEST_FIRST = Comparator.comparingDouble(
                        UpgradeCandidate::penalty)
                .thenComparingInt(UpgradeCandidate::utilityLevels)
                .thenComparingInt(candidate ->
                        candidate.levels().get(candidate.resourceUpgrades().bonus()));

        public static UpgradeCandidate create(
                ResourceUpgrades resourceUpgrades, Map<TerritoryUpgrade, Integer> levels) {
            long hourlyCost = 0;
            long usedPerSecond = 0;
            for (Map.Entry<TerritoryUpgrade, Integer> entry : levels.entrySet()) {
                long cost = entry.getKey().getLevels()[entry.getValue()].cost();
                hourlyCost += cost;
                usedPerSecond += getUsedPerSecond(cost);
            }

            double penalty = 0;
            int utilityLevels = 0;
            for (TerritoryUpgrade upgrade : resourceUpgrades.utilityUpgrades()) {
                int level = levels.get(upgrade);
                if (level == 0) continue;

                penalty +=
                        upgrade == TerritoryUpgrade.EMERALD_SEEKING ? EMERALD_SEEKING_PENALTY : UTILITY_UPGRADE_PENALTY;
                utilityLevels += level;
            }

            return new UpgradeCandidate(
                    resourceUpgrades,
                    levels,
                    hourlyCost,
                    usedPerSecond,
                    penalty,
                    utilityLevels,
                    levels.get(resourceUpgrades.upgrade()),
                    getUpgradeTotal(levels));
        }

        public static UpgradeCandidate getLikelier(UpgradeCandidate a, UpgradeCandidate b) {
            return LIKELIEST_FIRST.compare(a, b) <= 0 ? a : b;
        }

        public UpgradeCandidate withBaseLevel() {
            if (defenceLevel > 0) return this;

            Map<TerritoryUpgrade, Integer> baseLevels = new EnumMap<>(levels);
            baseLevels.put(resourceUpgrades.upgrade(), 1);
            return new UpgradeCandidate(
                    resourceUpgrades,
                    baseLevels,
                    hourlyCost,
                    usedPerSecond,
                    penalty,
                    utilityLevels,
                    1,
                    getUpgradeTotal(baseLevels));
        }
    }

    private record LevelKey(int defenceLevel, int upgradeTotal) {}

    private record Likelihood(int unexplainedResources, int tierDistance, double penalty, int levelSum) {
        private static final Comparator<Likelihood> LIKELIEST_FIRST = Comparator.comparingInt(
                        Likelihood::unexplainedResources)
                .thenComparingInt(Likelihood::tierDistance)
                .thenComparingDouble(Likelihood::penalty)
                .thenComparing(Comparator.comparingInt(Likelihood::levelSum).reversed());
    }

    // The stored resources do not include what the territory produced itself since the tick
    private record StorageSnapshot(int tick, Map<GuildResource, Double> storedResources) {
        public List<UpgradeCandidate> getFitting(
                GuildResource resource, List<UpgradeCandidate> candidates, long emeraldUpgradeCost) {
            Double storedAmount = storedResources.get(resource);
            if (storedAmount == null) return List.of();

            double stored = storedAmount;
            List<UpgradeCandidate> fitting = new ArrayList<>();
            for (UpgradeCandidate candidate : candidates) {
                double remaining = getRemaining(candidate, emeraldUpgradeCost) + ROUNDING_EPSILON;
                if (remaining >= stored && remaining < stored + 1.0) {
                    fitting.add(candidate);
                }
            }

            return fitting;
        }

        public double getDistance(GuildResource resource, UpgradeCandidate candidate, long emeraldUpgradeCost) {
            // The stored amount is rounded down, so compare to the middle of the possible values
            return Math.abs(
                    getRemaining(candidate, emeraldUpgradeCost) - storedResources.getOrDefault(resource, 0.0) - 0.5);
        }

        public boolean canAfford(GuildResource resource, long hourlyCost) {
            Double stored = storedResources.get(resource);
            return stored != null && (stored + 1.0) * 3600.0 / (RESOURCE_TICK_SECONDS - tick) > hourlyCost;
        }

        private double getRemaining(UpgradeCandidate candidate, long emeraldUpgradeCost) {
            long usedPerSecond = candidate.usedPerSecond() + getUsedPerSecond(emeraldUpgradeCost);
            return (candidate.hourlyCost() + emeraldUpgradeCost) / 60.0 - tick * usedPerSecond / 100.0;
        }
    }

    // If any of these change, the upgrades have likely changed too
    private record ResetKey(
            String guild,
            Instant acquired,
            GuildResourceValues defences,
            Map<GuildResource, Integer> storageLimits,
            Map<GuildResource, Integer> generation) {}

    private record TerritoryHistory(ResetKey key, List<StorageSnapshot> snapshots) {}

    private record EmeraldProductionUpgrade(long efficiencyCost, long rateCost) {}

    private record ResourceProductionUpgrade(int efficiencyLevel, int rateLevel, long cost) {}
}
