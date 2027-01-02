/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.profession;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.mod.event.WynntilsInitEvent;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.handlers.labels.event.LabelIdentifiedEvent;
import com.wynntils.handlers.labels.event.LabelsRemovedEvent;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.models.items.items.game.MaterialItem;
import com.wynntils.models.profession.event.ProfessionXpGainEvent;
import com.wynntils.models.profession.label.CraftingStationLabelParser;
import com.wynntils.models.profession.label.GatheringNodeHarvestLabelInfo;
import com.wynntils.models.profession.label.GatheringNodeHarvestLabelParser;
import com.wynntils.models.profession.label.GatheringNodeLabelParser;
import com.wynntils.models.profession.label.ProfessionGatheringNodeLabelInfo;
import com.wynntils.models.profession.providers.GatheringNodeProvider;
import com.wynntils.models.profession.type.GatheringNodeType;
import com.wynntils.models.profession.type.GatheringToolInfo;
import com.wynntils.models.profession.type.HarvestInfo;
import com.wynntils.models.profession.type.MaterialInfo;
import com.wynntils.models.profession.type.MaterialType;
import com.wynntils.models.profession.type.MiscGatheringType;
import com.wynntils.models.profession.type.ProfessionProgress;
import com.wynntils.models.profession.type.ProfessionType;
import com.wynntils.models.profession.type.SourceMaterial;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.TimedSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

public final class ProfessionModel extends Model {
    private static final GatheringNodeProvider GATHERING_NODE_PROVIDER = new GatheringNodeProvider();

    private final GatheringToolInfoRegistry gatheringToolInfoRegistry = new GatheringToolInfoRegistry();
    private final MaterialInfoRegistry materialInfoRegistry = new MaterialInfoRegistry();
    private final GatheringNodeRegistry gatheringNodeRegistry = new GatheringNodeRegistry(GATHERING_NODE_PROVIDER);

    // §dx2.0 §7[+§d28 §fⒺ §7Scribing XP] §6[56%]
    private static final Pattern PROFESSION_CRAFT_PATTERN = Pattern.compile(
            "(§dx[\\d\\.]+ )?§7\\[\\+(§d)?(?<gain>\\d+) §f[ⓀⒸⒷⒿⒺⒹⓁⒶⒼⒻⒾⒽ] §7(?<name>.+) XP\\] §6\\[(?<current>[\\d.]+)%\\]");

    private static final Pattern PROFESSION_LEVELUP_PATTERN =
            Pattern.compile("§e\\s+You are now level (?<level>\\d+) in §f[ⓀⒸⒷⒿⒺⒹⓁⒶⒼⒻⒾⒽ]§e (?<name>.+)");

    private static final Pattern INFO_MENU_PROFESSION_LORE_PATTERN =
            Pattern.compile("§6- §7[ⓀⒸⒷⒿⒺⒹⓁⒶⒼⒻⒾⒽ] Lv. (\\d+) (.+)§8 \\[([\\d.]+)%\\]");

    private static final int MAX_HARVEST_LABEL_AGE = 4000;

    /*
     * These values were taken from a community made spreadsheet that claims these values were provided by Salted at 1/30/2023
     * https://docs.google.com/spreadsheets/d/1ubp52M-3kJCkaKcs3VLtVWQTVfea2Aflg3tUNuyDEtw/edit?gid=1950989180#gid=1950989180
     */
    private static final int[] LEVEL_UP_XP_REQUIREMENTS = {
        30, 35, 42, 48, 56, 64, 74, 84, 96, 109, 123, 140, 158, 178, 200, 225, 253, 284, 319, 358, 401, 449, 502, 562,
        629, 703, 786, 878, 981, 1096, 1224, 1367, 1526, 1704, 1901, 2122, 2368, 2643, 2948, 3289, 3670, 4094, 4567,
        5094, 5682, 6337, 7068, 7882, 8791, 9804, 10933, 12193, 13597, 15162, 16908, 18855, 21025, 23445, 26143, 29151,
        32506, 36246, 40416, 45066, 50250, 56031, 62477, 69664, 77677, 86612, 96574, 107682, 120068, 133877, 149275,
        166444, 185587, 206932, 230731, 257267, 286855, 319845, 356629, 397643, 443374, 494364, 551218, 614610, 685292,
        764103, 851977, 949956, 1059203, 1181014, 1316832, 1468270, 1637123, 1825394, 2035317, 2269380, 2530361,
        2821354, 3145812, 3507582, 3910956, 4360718, 4862203, 5421358, 6044816, 6739972, 7515071, 8379306, 9342928,
        10417367, 11615366, 12951135, 14440517, 16101179, 17952817, 20017392, 22319395, 24886127, 27748034, 30939059,
        34497053, 38464216, 42887603, 47819680, 53318945, 59450625, 66287449
    };
    public static final int MAX_LEVEL = 132;

    @Persisted
    private final Storage<Integer> professionDryStreak = new Storage<>(0);

    // Keyed by map data category id. Gathering nodes are hidden until the user asks for them.
    @Persisted
    private final Storage<Map<String, Boolean>> visibleGatheringNodeTypes = new Storage<>(new TreeMap<>());

    private long lastGatherTime = 0L;
    private HarvestInfo lastHarvest;
    private Pair<Long, MaterialItem> lastHarvestItemGain = Pair.of(0L, null);

    private final TimedSet<Integer> harvestIds = new TimedSet<>(MAX_HARVEST_LABEL_AGE, TimeUnit.MILLISECONDS, true);
    private Map<ProfessionType, ProfessionProgress> professionProgressMap = new ConcurrentHashMap<>();
    private final Map<ProfessionType, TimedSet<Float>> rawXpGainInLastMinute = new HashMap<>();
    private ProfessionType lastProfessionXpGain;
    private final Set<ProfessionGatheringNodeLabelInfo> nodesSet = new HashSet<>();

    public ProfessionModel() {
        super(List.of());

        Handlers.Label.registerParser(new GatheringNodeLabelParser());
        Handlers.Label.registerParser(new CraftingStationLabelParser());
        Handlers.Label.registerParser(new GatheringNodeHarvestLabelParser());

        for (ProfessionType pt : ProfessionType.values()) {
            rawXpGainInLastMinute.put(pt, new TimedSet<>(1, TimeUnit.MINUTES, true));
        }
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        gatheringToolInfoRegistry.registerDownloads(registry);
        materialInfoRegistry.registerDownloads(registry);
        gatheringNodeRegistry.registerDownloads(registry);
    }

    @SubscribeEvent
    public void onModInitFinished(WynntilsInitEvent.ModInitFinished event) {
        Services.MapData.registerBuiltInProvider(GATHERING_NODE_PROVIDER, this, true);
    }

    @Override
    public void onStorageLoad(Storage<?> storage) {
        if (storage == visibleGatheringNodeTypes) {
            GATHERING_NODE_PROVIDER.applyFilter();
        }
    }

    @SubscribeEvent
    public void onContainerSetSlot(ContainerSetSlotEvent.Post event) {
        Optional<MaterialItem> materialItem = Models.Item.asWynnItem(event.getItemStack(), MaterialItem.class);

        if (materialItem.isEmpty()) return;

        lastHarvestItemGain = Pair.of(System.currentTimeMillis(), materialItem.get());
    }

    @SubscribeEvent
    public void onLabelIdentified(LabelIdentifiedEvent event) {
        if (event.getLabelInfo() instanceof GatheringNodeHarvestLabelInfo gatheringInfo) {
            if (harvestIds.stream()
                    .anyMatch(id -> id == event.getLabelInfo().getEntity().getId())) {
                if (gatheringInfo.getHarvestMaterial().isEmpty()) return;

                if (lastGatherTime + MAX_HARVEST_LABEL_AGE >= System.currentTimeMillis()) {
                    lastHarvest = new HarvestInfo(
                            lastGatherTime, gatheringInfo.getHarvestMaterial().get(), gatheringInfo.getXpGain());
                    lastGatherTime = 0L;
                }

                if (lastHarvestItemGain.a() + MAX_HARVEST_LABEL_AGE >= System.currentTimeMillis()
                        && lastHarvestItemGain.b() != null) {
                    MaterialItem materialItem = lastHarvestItemGain.b();
                    int tier = materialItem.getQualityTier();

                    lastHarvest = new HarvestInfo(
                            lastGatherTime, lastHarvest.harvestMaterial().withTier(tier), gatheringInfo.getXpGain());

                    lastHarvestItemGain = Pair.of(0L, null);

                    if (tier == 3) {
                        professionDryStreak.store(0);
                    } else {
                        professionDryStreak.store(professionDryStreak.get() + 1);
                    }
                }

                return;
            }
            harvestIds.put(gatheringInfo.getEntity().getId());
            lastGatherTime = System.currentTimeMillis();
            lastProfessionXpGain = gatheringInfo.getProfessionType();
            WynntilsMod.postEvent(new ProfessionXpGainEvent(
                    gatheringInfo.getProfessionType(), gatheringInfo.getXpGain(), gatheringInfo.getCurrentXp()));
        }

        if (event.getLabelInfo() instanceof ProfessionGatheringNodeLabelInfo nodeInfo) {
            nodesSet.add(nodeInfo);
        }
    }

    @SubscribeEvent
    public void onChatMessage(ChatMessageEvent.Match event) {
        StyledText message = event.getMessage();

        Matcher craftMatcher = message.getMatcher(PROFESSION_CRAFT_PATTERN);
        if (craftMatcher.matches()) {
            lastProfessionXpGain = ProfessionType.fromString(craftMatcher.group("name"));
            ProfessionXpGainEvent xpGainEvent = new ProfessionXpGainEvent(
                    ProfessionType.fromString(craftMatcher.group("name")),
                    Float.parseFloat(craftMatcher.group("gain")),
                    Float.parseFloat(craftMatcher.group("current")));
            WynntilsMod.postEvent(xpGainEvent);
            if (xpGainEvent.isCanceled()) {
                event.cancelChat();
            }
            return;
        }

        Matcher levelUpMatcher = message.getMatcher(PROFESSION_LEVELUP_PATTERN);
        if (levelUpMatcher.matches()) {
            updateLevel(
                    ProfessionType.fromString(levelUpMatcher.group("name")),
                    Integer.parseInt(levelUpMatcher.group("level")));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onXpGain(ProfessionXpGainEvent event) {
        ProfessionType profession = event.getProfession();
        ProfessionProgress oldValue = professionProgressMap.getOrDefault(profession, ProfessionProgress.NO_PROGRESS);

        // We leveled up, but we don't know how many times.
        // Set the progress, level will be parsed from other messages.
        float newPercentage = event.getCurrentXpPercentage();
        if (newPercentage == 100) {
            newPercentage = 0;
        }

        professionProgressMap.put(profession, new ProfessionProgress(oldValue.level(), newPercentage));

        rawXpGainInLastMinute.get(profession).put(event.getGainedXpRaw());
    }

    @SubscribeEvent
    public void onLabelsRemoved(LabelsRemovedEvent event) {
        event.getRemovedLabels().forEach(labelInfo -> {
            if (labelInfo instanceof ProfessionGatheringNodeLabelInfo info) {
                nodesSet.remove(info);
            }
        });
    }

    public void resetValueFromItem(ItemStack professionInfoItem) {
        Map<ProfessionType, ProfessionProgress> levels = new ConcurrentHashMap<>();
        List<StyledText> professionLore = LoreUtils.getLore(professionInfoItem);
        for (StyledText line : professionLore) {
            Matcher matcher = line.getMatcher(INFO_MENU_PROFESSION_LORE_PATTERN);

            if (matcher.matches()) {
                // NOTE: When writing this, progress was quite a bit off in this lore. Still, parse it and use it while
                // we don't have accurate info.
                levels.put(
                        ProfessionType.fromString(matcher.group(2)),
                        new ProfessionProgress(Integer.parseInt(matcher.group(1)), Float.parseFloat(matcher.group(3))));
            }
        }

        for (ProfessionType value : ProfessionType.values()) {
            levels.putIfAbsent(value, ProfessionProgress.NO_PROGRESS);
        }

        professionProgressMap = levels;
    }

    public GatheringToolInfo getToolFromName(String name) {
        GatheringToolInfo gatheringToolInfo = gatheringToolInfoRegistry.getFromDisplayName(name);

        if (gatheringToolInfo == null) {
            WynntilsMod.warn("Could not find gathering tool info for " + name);
            return null;
        }

        return gatheringToolInfo;
    }

    public Stream<GatheringToolInfo> getAllGatheringToolInfos() {
        return gatheringToolInfoRegistry.getGatheringToolInfoStream();
    }

    public MaterialInfo getMaterialInfoFromName(String name) {
        MaterialInfo materialInfo = materialInfoRegistry.getFromDisplayName(name);

        if (materialInfo == null) {
            WynntilsMod.warn("Could not find material info for " + name);
            return null;
        }

        return materialInfo;
    }

    public Optional<MaterialInfo> getMaterialInfoFromApiName(String apiName) {
        return Optional.ofNullable(materialInfoRegistry.getFromApiName(apiName));
    }

    public Stream<MaterialInfo> getAllMaterialInfos() {
        return materialInfoRegistry.getMaterialInfoStream();
    }

    public Optional<MaterialInfo> findMaterialInfoFromSourceAndResource(
            String sourceMaterialName, String resourceTypeName) {
        return Optional.ofNullable(materialInfoRegistry.getFromSourceAndResource(sourceMaterialName, resourceTypeName));
    }

    public Optional<Pair<MaterialType, SourceMaterial>> findMaterialBySourceName(
            String name, ChatFormatting labelColor) {
        Optional<Pair<MaterialType, SourceMaterial>> material =
                materialInfoRegistry.findBySourceMaterialName(name, labelColor);

        return material.or(() ->
                findMiscMaterialBySourceName(name).filter(pair -> pair.key().getLabelColor() == labelColor));
    }

    public Optional<Pair<MaterialType, SourceMaterial>> findMaterialBySourceName(String name) {
        Optional<Pair<MaterialType, SourceMaterial>> material = materialInfoRegistry.findBySourceMaterialName(name);

        return material.or(() -> findMiscMaterialBySourceName(name));
    }

    private Optional<Pair<MaterialType, SourceMaterial>> findMiscMaterialBySourceName(String name) {
        MiscGatheringType miscGatheringType = MiscGatheringType.fromResourceName(name);
        if (miscGatheringType == null) return Optional.empty();

        MaterialType materialType = materialInfoRegistry.getMaterialType(miscGatheringType.getProfessionType());
        if (materialType == null) return Optional.empty();

        return Optional.of(new Pair<>(materialType, new SourceMaterial(name, miscGatheringType.getLevel())));
    }

    private void updateLevel(ProfessionType type, int newLevel) {
        ProfessionProgress oldValue = professionProgressMap.getOrDefault(type, ProfessionProgress.NO_PROGRESS);

        professionProgressMap.put(type, new ProfessionProgress(newLevel, oldValue.progress()));
    }

    public int getLevel(ProfessionType type) {
        return professionProgressMap
                .getOrDefault(type, ProfessionProgress.NO_PROGRESS)
                .level();
    }

    public double getProgress(ProfessionType type) {
        return professionProgressMap
                .getOrDefault(type, ProfessionProgress.NO_PROGRESS)
                .progress();
    }

    public Optional<HarvestInfo> getLastHarvest() {
        return Optional.ofNullable(lastHarvest);
    }

    public Map<ProfessionType, TimedSet<Float>> getRawXpGainInLastMinute() {
        return Collections.unmodifiableMap(rawXpGainInLastMinute);
    }

    public int getProfessionDryStreak() {
        return professionDryStreak.get();
    }

    public int getXpPointsNeededToLevelUp(ProfessionType type) {
        int levelIndex = getLevel(type) - 1;
        if (levelIndex >= LEVEL_UP_XP_REQUIREMENTS.length) {
            return Integer.MAX_VALUE;
        }
        if (levelIndex < 0) {
            return 0;
        }
        return LEVEL_UP_XP_REQUIREMENTS[levelIndex];
    }

    public CappedValue getXP(ProfessionType type) {
        int maxXP = getXpPointsNeededToLevelUp(type);
        return CappedValue.fromProgress((float) (getProgress(type) / 100), maxXP);
    }

    public Optional<ProfessionType> getLastProfessionXpGain() {
        return Optional.ofNullable(lastProfessionXpGain);
    }

    public Set<ProfessionGatheringNodeLabelInfo> getNodesSet() {
        return Collections.unmodifiableSet(nodesSet);
    }

    public List<GatheringNodeType> getGatheringNodeTypes() {
        return GATHERING_NODE_PROVIDER.getNodeTypes();
    }

    public boolean isGatheringNodeTypeVisible(GatheringNodeType gatheringNodeType) {
        return visibleGatheringNodeTypes.get().getOrDefault(gatheringNodeType.categoryId(), false);
    }

    public void setGatheringNodeTypeVisible(GatheringNodeType gatheringNodeType, boolean visible) {
        visibleGatheringNodeTypes.get().put(gatheringNodeType.categoryId(), visible);
        visibleGatheringNodeTypes.touched();

        GATHERING_NODE_PROVIDER.applyFilter();
    }

    public void setAllGatheringNodeTypesVisible(boolean visible) {
        setGatheringNodeTypesVisible(getGatheringNodeTypes(), visible);
    }

    public void setAllGatheringNodeTypesVisible(MaterialType materialType, boolean visible) {
        setGatheringNodeTypesVisible(
                getGatheringNodeTypes().stream()
                        .filter(nodeType -> nodeType.materialType() == materialType)
                        .toList(),
                visible);
    }

    private void setGatheringNodeTypesVisible(List<GatheringNodeType> gatheringNodeTypes, boolean visible) {
        gatheringNodeTypes.forEach(nodeType -> visibleGatheringNodeTypes.get().put(nodeType.categoryId(), visible));
        visibleGatheringNodeTypes.touched();

        GATHERING_NODE_PROVIDER.applyFilter();
    }

    public ChatFormatting getColorForTier(Integer tier) {
        return switch (tier) {
            case 3 -> ChatFormatting.AQUA;
            case 2 -> ChatFormatting.LIGHT_PURPLE;
            case 1 -> ChatFormatting.YELLOW;
            default -> ChatFormatting.DARK_GRAY;
        };
    }

    public List<ProfessionType> getIngredientProfessionOrder() {
        return List.of(
                ProfessionType.WEAPONSMITHING,
                ProfessionType.WOODWORKING,
                ProfessionType.ARMOURING,
                ProfessionType.TAILORING,
                ProfessionType.ALCHEMISM,
                ProfessionType.JEWELING,
                ProfessionType.SCRIBING,
                ProfessionType.COOKING);
    }
}
