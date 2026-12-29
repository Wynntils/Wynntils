/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.abilitytree;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.core.text.type.StyleType;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.mc.event.KeyMappingEvent;
import com.wynntils.mc.event.MouseScrollEvent;
import com.wynntils.mc.event.ScreenClosedEvent;
import com.wynntils.models.abilitytree.parser.AbilityTreeParser;
import com.wynntils.models.abilitytree.type.AbilityPointProgression;
import com.wynntils.models.abilitytree.type.AbilityTreeInfo;
import com.wynntils.models.abilitytree.type.AbilityTreeNodeState;
import com.wynntils.models.abilitytree.type.AbilityTreeSkillNode;
import com.wynntils.models.abilitytree.type.SavableAbilityTree;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.containers.Container;
import com.wynntils.models.containers.containers.AbilityTreeContainer;
import com.wynntils.models.containers.containers.AbilityTreeResetContainer;
import com.wynntils.models.items.items.gui.AbilityTreeItem;
import com.wynntils.models.items.items.gui.AbilityTreeNodeItem;
import com.wynntils.models.items.items.gui.AbilityTreeResetItem;
import com.wynntils.models.statuseffects.type.StatusEffect;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

public final class AbilityTreeModel extends Model {
    public static final int ABILITY_TREE_PAGES = 9;
    private static final int MAX_ABILITY_TREE_RESCAN_ATTEMPTS = 3;
    public static final AbilityTreeParser ABILITY_TREE_PARSER = new AbilityTreeParser();
    public static final AbilityTreeContainerQueries ABILITY_TREE_CONTAINER_QUERIES = new AbilityTreeContainerQueries();
    private final AbilityTreeInfoRegistry abilityTreeInfoRegistry = new AbilityTreeInfoRegistry();

    private boolean disableKeys = false;
    private boolean cancelScreenClosing = false;
    private boolean rescanInProgress = false;
    private List<String> pendingScanResult = null;

    @Persisted
    private final Storage<Map<String, List<String>>> unlockedAbilities = new Storage<>(new TreeMap<>());

    public AbilityTreeModel() {
        super(List.of());
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        abilityTreeInfoRegistry.registerDownloads(registry);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onContentSet(ContainerSetContentEvent.Pre event) {
        if (rescanInProgress) return;

        Container currentContainer = Models.Container.getCurrentContainer();

        List<Integer> abilitySlots = new ArrayList<>();
        if (currentContainer instanceof AbilityTreeContainer abilityTreeContainer) {
            abilitySlots =
                    new ArrayList<>(abilityTreeContainer.getAbilityBounds().getSlots());
        }

        if (abilitySlots.isEmpty()) return;

        Map<String, List<String>> allEquippedAbilities = unlockedAbilities.get();
        String characterId = Models.Character.getId();
        List<String> equipped = allEquippedAbilities.computeIfAbsent(characterId, id -> new ArrayList<>());

        boolean changed = false;

        for (int i = 0; i < event.getItems().size(); i++) {
            boolean slotInsidePossibleSlots = abilitySlots.contains(i);

            if (!slotInsidePossibleSlots) continue;

            ItemStack itemStack = event.getItems().get(i);
            if (itemStack.isEmpty()) continue;

            Optional<AbilityTreeNodeItem> abilityItemOpt = Models.Item.asWynnItem(itemStack, AbilityTreeNodeItem.class);
            if (abilityItemOpt.isEmpty()) continue;

            AbilityTreeNodeItem abilityItem = abilityItemOpt.get();
            String abilityName = abilityItem.getName().getString(StyleType.NONE);
            boolean unlocked = abilityItem.getAbilityTreeNodeType().getState() == AbilityTreeNodeState.UNLOCKED;

            if (unlocked) {
                if (!equipped.contains(abilityName)) {
                    equipped.add(abilityName);
                    changed = true;
                }
            } else {
                if (equipped.remove(abilityName)) {
                    changed = true;
                }
            }
        }

        if (changed) {
            allEquippedAbilities.put(characterId, equipped);
            unlockedAbilities.store(allEquippedAbilities);
            unlockedAbilities.touched();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onContainerSetSlot(ContainerSetSlotEvent.Pre event) {
        if (rescanInProgress) return;

        Container currentContainer = Models.Container.getCurrentContainer();

        List<Integer> abilitySlots = new ArrayList<>();
        if (currentContainer instanceof AbilityTreeContainer abilityTreeContainer) {
            abilitySlots =
                    new ArrayList<>(abilityTreeContainer.getAbilityBounds().getSlots());
        }

        if (abilitySlots.isEmpty()) return;

        int changedSlot = event.getSlot();
        boolean slotInsidePossibleSlots = abilitySlots.contains(changedSlot);

        if (!slotInsidePossibleSlots) return;

        ItemStack changedItemStack = event.getItemStack();
        if (changedItemStack.isEmpty()) return;

        Optional<AbilityTreeNodeItem> abilityItemOpt =
                Models.Item.asWynnItem(changedItemStack, AbilityTreeNodeItem.class);
        if (abilityItemOpt.isEmpty()) return;

        AbilityTreeNodeItem abilityItem = abilityItemOpt.get();
        String abilityName = abilityItem.getName().getString(StyleType.NONE);
        boolean unlocked = abilityItem.getAbilityTreeNodeType().getState() == AbilityTreeNodeState.UNLOCKED;

        Map<String, List<String>> allEquippedAbilities = unlockedAbilities.get();
        String characterId = Models.Character.getId();
        List<String> equipped = allEquippedAbilities.computeIfAbsent(characterId, id -> new ArrayList<>());

        boolean changed = false;

        if (unlocked) {
            if (!equipped.contains(abilityName)) {
                equipped.add(abilityName);
                changed = true;
            }
        } else {
            if (equipped.remove(abilityName)) {
                changed = true;
            }
        }

        if (changed) {
            allEquippedAbilities.put(characterId, equipped);
            unlockedAbilities.store(allEquippedAbilities);
            unlockedAbilities.touched();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void handleAbilityTreeResetClick(ContainerClickEvent event) {
        if (rescanInProgress) return;

        Container currentContainer = Models.Container.getCurrentContainer();

        if (currentContainer instanceof AbilityTreeContainer) {
            ItemStack itemStack = event.getItemStack();
            if (itemStack.isEmpty()) return;

            Optional<AbilityTreeItem> abilityTreeItemOpt = Models.Item.asWynnItem(itemStack, AbilityTreeItem.class);
            if (abilityTreeItemOpt.isEmpty()) return;
            if (!abilityTreeItemOpt.get().getCanReset()) return;

            Map<String, List<String>> allEquippedAbilities = unlockedAbilities.get();
            allEquippedAbilities.put(Models.Character.getId(), new ArrayList<>());
            unlockedAbilities.store(allEquippedAbilities);
            unlockedAbilities.touched();
        } else if (currentContainer instanceof AbilityTreeResetContainer) {
            ItemStack itemStack = event.getItemStack();
            if (itemStack.isEmpty()) return;

            Optional<AbilityTreeResetItem> abilityResetItemOpt =
                    Models.Item.asWynnItem(itemStack, AbilityTreeResetItem.class);
            if (abilityResetItemOpt.isEmpty()) return;
            if (!abilityResetItemOpt.get().getCanReset()) return;

            if (event.getMouseButton() == InputConstants.MOUSE_BUTTON_LEFT) {
                Map<String, List<String>> allEquippedAbilities = unlockedAbilities.get();
                allEquippedAbilities.put(Models.Character.getId(), new ArrayList<>());
                unlockedAbilities.store(allEquippedAbilities);
                unlockedAbilities.touched();
            }
        }

        return;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void handleAbilityTreeEditClick(ContainerClickEvent event) {
        if (rescanInProgress) return;

        Container currentContainer = Models.Container.getCurrentContainer();

        if (!(currentContainer instanceof AbilityTreeContainer)) return;

        ItemStack itemStack = event.getItemStack();
        if (itemStack.isEmpty()) return;

        Optional<AbilityTreeNodeItem> abilityItemOpt = Models.Item.asWynnItem(itemStack, AbilityTreeNodeItem.class);
        if (abilityItemOpt.isEmpty()) return;

        StatusEffect statusEffect = Models.StatusEffect.searchStatusEffectByName("Tree Manipulation");

        if (statusEffect == null || event.getMouseButton() != InputConstants.MOUSE_BUTTON_RIGHT) return;

        AbilityTreeNodeItem abilityItem = abilityItemOpt.get();
        String abilityName = abilityItem.getName().getString(StyleType.NONE);
        AbilityTreeSkillNode abilityTreeSkillNode =
                getNodeFromNameAndClass(abilityName, Models.Character.getClassType());

        if (abilityTreeSkillNode == null) return;

        Set<AbilityTreeSkillNode> toRemove =
                computeCascadeRemoval(abilityTreeSkillNode, Models.Character.getClassType());

        Map<String, List<String>> allEquippedAbilities = unlockedAbilities.get();
        String characterId = Models.Character.getId();
        List<String> equipped = allEquippedAbilities.computeIfAbsent(characterId, id -> new ArrayList<>());

        for (AbilityTreeSkillNode node : toRemove) {
            equipped.remove(node.name());
        }

        allEquippedAbilities.put(characterId, equipped);
        unlockedAbilities.store(allEquippedAbilities);
        unlockedAbilities.touched();
    }

    private void releaseKeys() {
        Options options = McUtils.options();

        for (KeyMapping keyMapping : options.keyMappings) {
            KeyMapping.set(keyMapping.key, false);
        }
    }

    @SubscribeEvent
    public void onKey(KeyMappingEvent event) {
        if (!disableKeys) return;

        if (event.getKey().getValue() != InputConstants.KEY_ESCAPE) {
            Handlers.ContainerQuery.endAllQueries();

            McUtils.sendWynntilsPrefixMessage(
                    Component.translatable("command.wynntils.rescan.abortText").withColor(CommonColors.RED.asInt()));

            disableKeys = false;
        }
    }

    @SubscribeEvent
    public void onMouseScroll(MouseScrollEvent event) {
        if (!disableKeys) return;

        Handlers.ContainerQuery.endAllQueries();

        McUtils.sendWynntilsPrefixMessage(
                Component.translatable("command.wynntils.rescan.abortText").withColor(CommonColors.RED.asInt()));

        disableKeys = false;
    }

    @SubscribeEvent
    public void onScreenClose(ScreenClosedEvent.Pre e) {
        if (!cancelScreenClosing || !(e.getScreen() instanceof BuildLoadoutsScreen)) return;
        e.setCanceled(true);
    }

    public List<String> getUnlockedAbilities() {
        return unlockedAbilities.get().getOrDefault(Models.Character.getId(), new ArrayList<>());
    }

    public Optional<String> getUnlockedAbilityByName(String abilityName) {
        List<String> characterAbilities =
                unlockedAbilities.get().getOrDefault(Models.Character.getId(), new ArrayList<>());

        return characterAbilities.stream()
                .filter(aspect -> aspect.toLowerCase(Locale.ROOT).endsWith(abilityName.toLowerCase(Locale.ROOT)))
                .findFirst();
    }

    public AbilityTreeInfo getAbilityTree(ClassType type) {
        return abilityTreeInfoRegistry.getAbilityTree(type);
    }

    public AbilityTreeSkillNode getNodeFromNameAndClass(String name, ClassType classType) {
        return abilityTreeInfoRegistry.getNodeFromNameAndClass(name, classType);
    }

    public void clearUnlockedAbilitesAndRescan(
            Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete) {
        clearUnlockedAbilitesAndRescan(onStatus, onError, onComplete, 0);
    }

    private void clearUnlockedAbilitesAndRescan(
            Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete, int attempt) {
        rescanInProgress = true;
        pendingScanResult = null;

        disableKeys = true;
        releaseKeys();

        Managers.TickScheduler.scheduleNextTick(() ->
                Models.AbilityTree.ABILITY_TREE_CONTAINER_QUERIES.getUnlockedAbilityTree(
                        treeInfo -> pendingScanResult = treeInfo.nodes().stream()
                                .map(AbilityTreeSkillNode::name)
                                .collect(Collectors.toCollection(ArrayList::new)),
                        onStatus,
                        (error) -> {
                            rescanInProgress = false;
                            pendingScanResult = null;
                            disableKeys = false;
                            onError.accept(error);
                        },
                        (complete) -> {
                            if (pendingScanResult == null) {
                                rescanInProgress = false;
                                disableKeys = false;
                                onError.accept(I18n.get("model.wynntils.abilityTree.scanNoResult"));
                                return;
                            }

                            Set<String> seen = new HashSet<>();
                            boolean hasDuplicates = pendingScanResult.stream().anyMatch(n -> !seen.add(n));

                            if (hasDuplicates) {
                                if (attempt >= MAX_ABILITY_TREE_RESCAN_ATTEMPTS) {
                                    WynntilsMod.warn("Duplicate ability names still present after " + attempt
                                            + " rescans while clearing/rescanning: " + pendingScanResult);
                                    onError.accept(I18n.get("model.wynntils.abilityTree.scanFailed"));

                                    rescanInProgress = false;
                                    pendingScanResult = null;
                                    disableKeys = false;
                                    return;
                                }

                                WynntilsMod.warn("Duplicate ability names found while rescanning (attempt "
                                        + (attempt + 1) + "), retrying: " + pendingScanResult);
                                onStatus.accept(I18n.get(
                                        "model.wynntils.abilityTree.duplicateAbility",
                                        attempt + 1,
                                        MAX_ABILITY_TREE_RESCAN_ATTEMPTS));

                                clearUnlockedAbilitesAndRescan(onStatus, onError, onComplete, attempt + 1);
                                return;
                            }

                            Map<String, List<String>> updated = new TreeMap<>(unlockedAbilities.get());
                            updated.put(Models.Character.getId(), new ArrayList<>(pendingScanResult));
                            unlockedAbilities.store(updated);
                            unlockedAbilities.touched();

                            rescanInProgress = false;
                            pendingScanResult = null;
                            disableKeys = false;
                            onComplete.accept(I18n.get("model.wynntils.abilityTree.rescanned"));
                        }));
    }

    public void saveCurrentAbilityTree(
            String name, Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete) {
        readCurrentAbilityTree(onStatus, onError, abilityTree -> {
            Services.loadout.saveAbilityTreeLoadout(name, abilityTree);
            WynntilsMod.info("Saved ability tree loadout: " + name);
            onComplete.accept(I18n.get("model.wynntils.abilityTree.finishedDumping"));
        });
    }

    public void readCurrentAbilityTree(
            Consumer<String> onStatus, Consumer<String> onError, Consumer<SavableAbilityTree> onComplete) {
        readCurrentAbilityTree(onStatus, onError, onComplete, 0);
    }

    private void readCurrentAbilityTree(
            Consumer<String> onStatus, Consumer<String> onError, Consumer<SavableAbilityTree> onComplete, int attempt) {
        cancelScreenClosing = true;

        List<String> abilityNames = new ArrayList<>();
        ABILITY_TREE_CONTAINER_QUERIES.getUnlockedAbilityTree(
                treeInfo -> treeInfo.nodes().stream()
                        .map(AbilityTreeSkillNode::name)
                        .forEach(abilityNames::add),
                onStatus,
                (error) -> {
                    onError.accept(error);
                    cancelScreenClosing = false;
                },
                (complete) -> {
                    Set<String> seen = new HashSet<>();
                    boolean hasDuplicates = abilityNames.stream().anyMatch(n -> !seen.add(n));

                    if (!hasDuplicates) {
                        onComplete.accept(new SavableAbilityTree(abilityNames, Models.Character.getClassType()));
                        cancelScreenClosing = false;
                        return;
                    }

                    if (attempt >= MAX_ABILITY_TREE_RESCAN_ATTEMPTS) {
                        WynntilsMod.warn("Duplicate ability names still present after " + attempt
                                + " rescans while reading the current ability tree: " + abilityNames);
                        onError.accept(I18n.get("model.wynntils.abilityTree.scanFailed"));
                        cancelScreenClosing = false;
                        return;
                    }

                    WynntilsMod.warn("Duplicate ability names found while reading the current ability tree (attempt "
                            + (attempt + 1) + "), rescanning: " + abilityNames);
                    onStatus.accept(I18n.get(
                            "model.wynntils.abilityTree.duplicateAbility",
                            attempt + 1,
                            MAX_ABILITY_TREE_RESCAN_ATTEMPTS));

                    Managers.TickScheduler.scheduleNextTick(
                            () -> readCurrentAbilityTree(onStatus, onError, onComplete, attempt + 1));
                });
    }

    public void loadAbilityTree(
            String name, Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete) {
        SavableAbilityTree savedTree = Services.loadout.getAbilityTreeLoadout(name);
        if (savedTree == null) {
            onError.accept(I18n.get("model.wynntils.abilityTree.noSavedLoadout", name));
            return;
        }

        List<AbilityTreeSkillNode> ordered = getIdealApplicationOrder(savedTree, onError);
        if (ordered == null) return;
        if (ordered.isEmpty()) {
            onComplete.accept(I18n.get("model.wynntils.abilityTree.emptyLoadout", name));
            return;
        }

        ContainerUtils.closeBackgroundContainer();

        cancelScreenClosing = true;

        ABILITY_TREE_CONTAINER_QUERIES.applyAbilityTreeLoadout(
                ordered,
                onStatus,
                (error) -> {
                    onError.accept(error);
                    cancelScreenClosing = false;
                },
                (complete) -> {
                    onComplete.accept(complete);
                    cancelScreenClosing = false;
                });
    }

    public boolean isPossibleTree(SavableAbilityTree savedTree) {
        List<AbilityTreeSkillNode> remaining = savedTree.abilities().stream()
                .map(name -> getNodeFromNameAndClass(name, savedTree.classType()))
                .collect(Collectors.toCollection(ArrayList::new));
        if (remaining.contains(null)) return false;

        Map<String, AbilityTreeSkillNode> byName =
                remaining.stream().collect(Collectors.toMap(AbilityTreeSkillNode::name, n -> n, (a, b) -> a));
        if (remaining.stream().flatMap(node -> node.willBlock().stream()).anyMatch(byName::containsKey)) return false;

        int cost = remaining.stream().mapToInt(AbilityTreeSkillNode::cost).sum();
        if (cost > AbilityPointProgression.getPointsAtLevel(Models.CombatXp.MAX_LEVEL)) return false;

        AbilityTreeSkillNode root =
                getAbilityTree(savedTree.classType()).nodes().getFirst();
        Set<AbilityTreeSkillNode> unlocked = new HashSet<>();
        Map<String, Integer> archetypePoints = new HashMap<>();
        while (!remaining.isEmpty()) {
            Optional<AbilityTreeSkillNode> next = remaining.stream()
                    .filter(node -> node.id() == root.id() || isConnected(node, unlocked))
                    .filter(node -> isAvailable(node, byName, unlocked, archetypePoints))
                    .findFirst();
            if (next.isEmpty()) return false;

            remaining.remove(next.get());
            unlocked.add(next.get());
            if (next.get().archetypeInfo() != null) {
                archetypePoints.merge(next.get().archetypeInfo().archetype(), 1, Integer::sum);
            }
        }
        return true;
    }

    private List<AbilityTreeSkillNode> getIdealApplicationOrder(
            SavableAbilityTree savedTree, Consumer<String> onError) {
        List<AbilityTreeSkillNode> nodes = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        for (String abilityName : savedTree.abilities()) {
            AbilityTreeSkillNode node = getNodeFromNameAndClass(abilityName, savedTree.classType());
            if (node == null) {
                missing.add(abilityName);
            } else {
                nodes.add(node.withUnlockedType());
            }
        }

        if (!missing.isEmpty()) {
            WynntilsMod.warn("Saved ability tree loadout for " + savedTree.classType()
                    + " contains unknown ability node(s): " + missing);
            onError.accept(I18n.get(
                    "model.wynntils.abilityTree.unknownNodes", savedTree.classType(), String.join(", ", missing)));
            return null;
        }

        if (nodes.isEmpty()) return List.of();

        // If a loadout somehow contains a duplicate (idk how this happens) remove it.
        Map<Integer, AbilityTreeSkillNode> dedupedById = new LinkedHashMap<>();
        for (AbilityTreeSkillNode node : nodes) {
            if (dedupedById.putIfAbsent(node.id(), node) != null) {
                WynntilsMod.warn("Duplicate ability tree node id " + node.id() + " (" + node.name()
                        + ") found while building loadout application order, ignoring duplicate.");
            }
        }
        nodes = new ArrayList<>(dedupedById.values());

        Map<String, AbilityTreeSkillNode> byName =
                nodes.stream().collect(Collectors.toMap(AbilityTreeSkillNode::name, n -> n, (a, b) -> a));

        Map<Integer, AbilityTreeSkillNode> byId =
                nodes.stream().collect(Collectors.toMap(AbilityTreeSkillNode::id, n -> n));

        // Bidirectional adjacency from the directed connections list
        Map<Integer, List<Integer>> adjacency = new HashMap<>();
        for (AbilityTreeSkillNode node : nodes) {
            adjacency.computeIfAbsent(node.id(), k -> new ArrayList<>());
            for (int conn : node.connections()) {
                adjacency.get(node.id()).add(conn);
                adjacency.computeIfAbsent(conn, k -> new ArrayList<>()).add(node.id());
            }
        }

        Map<String, Long> dependents = nodes.stream()
                .filter(n -> n.requiredAbility() != null)
                .collect(Collectors.groupingBy(AbilityTreeSkillNode::requiredAbility, Collectors.counting()));

        List<AbilityTreeSkillNode> order = new ArrayList<>();
        Set<AbilityTreeSkillNode> unlocked = new HashSet<>();
        Map<String, Integer> archetypePoints = new HashMap<>();
        List<AbilityTreeSkillNode> remaining = new ArrayList<>(nodes);

        int currentPage = 1;

        while (!remaining.isEmpty()) {
            List<AbilityTreeSkillNode> available = new ArrayList<>();
            for (AbilityTreeSkillNode node : remaining) {
                if (isAvailable(node, byName, unlocked, archetypePoints)) {
                    available.add(node);
                }
            }

            if (available.isEmpty()) {
                onError.accept(I18n.get("model.wynntils.abilityTree.noApplicationOrder"));
                WynntilsMod.error("no valid order for remaining nodes: " + remaining);
                return null;
            }

            Map<AbilityTreeSkillNode, Integer> distances = computeGraphDistances(unlocked, adjacency, byId);

            AbilityTreeSkillNode next = pickBest(available, currentPage, dependents, distances);
            order.add(next);
            unlocked.add(next);
            remaining.remove(next);
            currentPage = next.location().page();

            if (next.archetypeInfo() != null) {
                archetypePoints.merge(next.archetypeInfo().archetype(), 1, Integer::sum);
            }
        }

        return order;
    }

    private static Map<AbilityTreeSkillNode, Integer> computeGraphDistances(
            Set<AbilityTreeSkillNode> unlocked,
            Map<Integer, List<Integer>> adjacency,
            Map<Integer, AbilityTreeSkillNode> byId) {
        Map<AbilityTreeSkillNode, Integer> distances = new HashMap<>();
        ArrayDeque<AbilityTreeSkillNode> queue = new ArrayDeque<>();
        Set<Integer> visited = new HashSet<>();

        for (AbilityTreeSkillNode start : unlocked) {
            queue.add(start);
            visited.add(start.id());
            distances.put(start, 0);
        }

        int distance = 0;
        while (!queue.isEmpty()) {
            int levelSize = queue.size();
            for (int i = 0; i < levelSize; i++) {
                AbilityTreeSkillNode current = queue.poll();

                for (int neighborId : adjacency.getOrDefault(current.id(), List.of())) {
                    if (!visited.add(neighborId)) continue;

                    AbilityTreeSkillNode neighbor = byId.get(neighborId);
                    if (neighbor != null) {
                        distances.put(neighbor, distance + 1);
                        queue.add(neighbor);
                    }
                }
            }
            distance++;
        }

        return distances;
    }

    private static boolean isConnected(AbilityTreeSkillNode node, Set<AbilityTreeSkillNode> unlocked) {
        // Connections go down, except for the ones in the same row. These go both ways, but are only stored in one
        // node.
        return unlocked.stream()
                .anyMatch(other -> other.connections().contains(node.id())
                        || (node.connections().contains(other.id())
                                && node.location().page() == other.location().page()
                                && node.location().row() == other.location().row()));
    }

    private static boolean isAvailable(
            AbilityTreeSkillNode node,
            Map<String, AbilityTreeSkillNode> byName,
            Set<AbilityTreeSkillNode> unlocked,
            Map<String, Integer> archetypePoints) {
        if (node.requiredAbility() != null) {
            AbilityTreeSkillNode required = byName.get(node.requiredAbility());
            if (required == null || !unlocked.contains(required)) {
                return false;
            }
        }

        if (node.requiredArchetype() != null) {
            int have = archetypePoints.getOrDefault(node.requiredArchetype().name(), 0);
            return have >= node.requiredArchetype().required();
        }

        return true;
    }

    private static AbilityTreeSkillNode pickBest(
            List<AbilityTreeSkillNode> available,
            int currentPage,
            Map<String, Long> dependents,
            Map<AbilityTreeSkillNode, Integer> distances) {
        return available.stream()
                .min(nodeComparator(currentPage, dependents, distances))
                .orElseThrow();
    }

    private static Comparator<AbilityTreeSkillNode> nodeComparator(
            int currentPage, Map<String, Long> dependents, Map<AbilityTreeSkillNode, Integer> distances) {
        return Comparator
                // 1. Prefer nodes closest in the connection graph
                .comparingInt((AbilityTreeSkillNode n) -> distances.getOrDefault(n, Integer.MAX_VALUE))

                // 2. Minimise UI page navigation
                .thenComparingInt((AbilityTreeSkillNode n) ->
                        pageDistance(currentPage, n.location().page()))

                // 3. Unlock prerequisites for the most downstream nodes first
                .thenComparing(
                        (AbilityTreeSkillNode n) -> dependents.getOrDefault(n.name(), 0L), Comparator.reverseOrder())

                // 4. Prefer archetypeInfo.archetype() contributors to hit thresholds sooner
                .thenComparing(
                        (AbilityTreeSkillNode n) ->
                                n.archetypeInfo() != null && n.archetypeInfo().archetype() != null,
                        Comparator.reverseOrder())

                // 5. Stable, deterministic tie-breaker
                .thenComparingInt(AbilityTreeSkillNode::id);
    }

    private static int pageDistance(int from, int to) {
        if (to == from) return 0; // Same page
        if (to > from) return to - from; // Forward
        return 1000 + (from - to); // Backward
    }

    private Set<AbilityTreeSkillNode> computeCascadeRemoval(AbilityTreeSkillNode clickedNode, ClassType classType) {
        AbilityTreeInfo treeInfo = getAbilityTree(classType);
        List<AbilityTreeSkillNode> allNodes = treeInfo.nodes();

        Map<String, AbilityTreeSkillNode> byName =
                allNodes.stream().collect(Collectors.toMap(AbilityTreeSkillNode::name, n -> n, (a, b) -> a));

        String characterId = Models.Character.getId();
        List<String> equippedNames = unlockedAbilities.get().getOrDefault(characterId, List.of());

        // Full set of nodes the player had before the removal (includes the clicked one)
        Set<AbilityTreeSkillNode> preEquipped = equippedNames.stream()
                .map(byName::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));

        // For each node, record its original parents (nodes that had this node's id in connections)
        // that were also equipped pre‑removal.
        Map<AbilityTreeSkillNode, Set<AbilityTreeSkillNode>> preParents = new HashMap<>();
        for (AbilityTreeSkillNode node : preEquipped) {
            Set<AbilityTreeSkillNode> parents = allNodes.stream()
                    .filter(p -> p.connections().contains(node.id()) && preEquipped.contains(p))
                    .collect(Collectors.toSet());
            preParents.put(node, parents);
        }

        // Start with the clicked node as removed
        Set<AbilityTreeSkillNode> removed = new HashSet<>();
        removed.add(clickedNode);
        Set<AbilityTreeSkillNode> remaining = new HashSet<>(preEquipped);
        remaining.remove(clickedNode);

        boolean changed;
        do {
            changed = false;
            Iterator<AbilityTreeSkillNode> it = remaining.iterator();
            while (it.hasNext()) {
                AbilityTreeSkillNode node = it.next();

                // 1. Explicit ability requirement no longer satisfied
                if (node.requiredAbility() != null
                        && removed.stream().anyMatch(r -> r.name().equals(node.requiredAbility()))) {
                    it.remove();
                    removed.add(node);
                    changed = true;
                    continue;
                }

                // 2. Archetype requirement no longer met
                if (node.requiredArchetype() != null) {
                    // Count archetype points from the *remaining* set, excluding the node itself
                    Map<String, Integer> archetypeCounts = new HashMap<>();
                    for (AbilityTreeSkillNode n : remaining) {
                        if (n != node
                                && n.archetypeInfo() != null
                                && n.archetypeInfo().archetype() != null) {
                            archetypeCounts.merge(n.archetypeInfo().archetype(), 1, Integer::sum);
                        }
                    }
                    String reqArch = node.requiredArchetype().name();
                    int needed = node.requiredArchetype().required();
                    int have = archetypeCounts.getOrDefault(reqArch, 0);
                    if (have < needed) {
                        it.remove();
                        removed.add(node);
                        changed = true;
                        continue;
                    }
                }

                // 3. Connectivity: only remove if it *had* a parent before and now has none
                Set<AbilityTreeSkillNode> origParents = preParents.get(node);
                if (origParents != null && !origParents.isEmpty()) {
                    boolean parentRemains = origParents.stream().anyMatch(remaining::contains);
                    if (!parentRemains) {
                        it.remove();
                        removed.add(node);
                        changed = true;
                    }
                }
            }
        } while (changed);

        return removed;
    }
}
