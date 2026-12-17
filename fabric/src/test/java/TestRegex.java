/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
import com.wynntils.core.WynntilsMod;
import com.wynntils.features.chat.MessageFilterFeature;
import com.wynntils.features.inventory.PersonalStorageUtilitiesFeature;
import com.wynntils.features.redirects.ChatRedirectFeature;
import com.wynntils.features.ui.BulkBuyFeature;
import com.wynntils.handlers.chat.type.RecipientType;
import com.wynntils.models.abilities.bossbars.MantraBar;
import com.wynntils.models.abilities.bossbars.OphanimBar;
import com.wynntils.models.abilities.label.ArcherCrowParser;
import com.wynntils.models.abilities.label.ArcherHoundParser;
import com.wynntils.models.abilities.label.ArcherSnakeParser;
import com.wynntils.models.abilities.label.ShamanTotemLabelParser;
import com.wynntils.models.abilitytree.parser.AbilityTreeParser;
import com.wynntils.models.account.AccountModel;
import com.wynntils.models.activities.worldevents.WorldEventModel;
import com.wynntils.models.bonustotems.label.BonusTotemLabelParser;
import com.wynntils.models.combat.bossbar.DamageBar;
import com.wynntils.models.combat.label.DamageLabelParser;
import com.wynntils.models.combat.label.KillLabelParser;
import com.wynntils.models.containers.containers.AbilityTreeContainer;
import com.wynntils.models.containers.containers.PlayerTradeContainer;
import com.wynntils.models.gear.GearModel;
import com.wynntils.models.guild.GuildModel;
import com.wynntils.models.items.annotators.game.IngredientAnnotator;
import com.wynntils.models.items.annotators.game.MountAnnotator;
import com.wynntils.models.items.annotators.game.RuneAnnotator;
import com.wynntils.models.items.annotators.game.TomeAnnotator;
import com.wynntils.models.items.annotators.gui.AbilityTreeAnnotator;
import com.wynntils.models.items.annotators.gui.ArchetypeAbilitiesAnnotator;
import com.wynntils.models.items.annotators.gui.CharacterAnnotator;
import com.wynntils.models.items.annotators.gui.GambitAnnotator;
import com.wynntils.models.items.annotators.gui.LeaderboardSeasonAnnotator;
import com.wynntils.models.items.annotators.gui.SkillPointAnnotator;
import com.wynntils.models.items.annotators.gui.TerritoryUpgradeAnnotator;
import com.wynntils.models.lootrun.LootrunBeaconModel;
import com.wynntils.models.lootrun.scoreboard.LootrunScoreboardPart;
import com.wynntils.models.mount.actionbar.matchers.MountTraitsSegmentMatcher;
import com.wynntils.models.npc.label.BossAltarLabelParser;
import com.wynntils.models.npc.label.FastTravelLabelParser;
import com.wynntils.models.npc.label.NpcLabelParser;
import com.wynntils.models.players.FriendsModel;
import com.wynntils.models.players.PartyModel;
import com.wynntils.models.players.scoreboard.PartyScoreboardPart;
import com.wynntils.models.profession.label.GatheringNodeHarvestLabelParser;
import com.wynntils.models.raid.RaidModel;
import com.wynntils.models.raid.bossbar.ParasiteOvertakenBar;
import com.wynntils.models.spells.actionbar.matchers.SpellCastSegmentMatcher;
import com.wynntils.models.territories.GuildAttackTimerModel;
import com.wynntils.models.timetrials.label.TimeTrialLabelParser;
import com.wynntils.models.trademarket.TradeMarketModel;
import com.wynntils.models.war.bossbar.WarTowerBar;
import com.wynntils.models.worlds.BombModel;
import com.wynntils.models.worlds.WorldStateModel;
import com.wynntils.models.worlds.bossbars.InfoBar;
import com.wynntils.models.wynnitem.parsing.WynnItemParser;
import com.wynntils.utils.mc.StyledTextUtils;
import java.lang.reflect.Field;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestRegex {
    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    public static final class PatternTester {
        private final String regexName;
        private final Pattern pattern;

        private PatternTester(String regexName, Class<?> clazz, Object obj, String fieldName) {
            this.regexName = regexName;
            Pattern pattern = null;

            try {
                Field field = clazz.getDeclaredField(fieldName);
                field.setAccessible(true);
                pattern = (Pattern) field.get(obj);
            } catch (NoSuchFieldException e) {
                Assertions.fail("Pattern field " + regexName + " does not exist");
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
            this.pattern = pattern;
        }

        public PatternTester(Class<?> clazz, String fieldName) {
            this(clazz.getSimpleName() + "." + fieldName, clazz, null, fieldName);
        }

        public PatternTester(Enum<?> enumType, String fieldName) {
            this(
                    enumType.getDeclaringClass().getSimpleName() + "." + enumType.name() + "." + fieldName,
                    enumType.getDeclaringClass(),
                    enumType,
                    fieldName);
        }

        public void shouldMatch(String s) {
            Assertions.assertTrue(
                    pattern.matcher(s).matches(),
                    "Regex failure: " + regexName + " should have matched " + s + ", but it did not.");
        }

        public void shouldNotMatch(String s) {
            Assertions.assertFalse(
                    pattern.matcher(s).matches(),
                    "Regex failure: " + regexName + " should NOT have matched " + s + ", but it did.");
        }

        public void shouldFind(String s, int expectedCount) {
            Matcher matcher = pattern.matcher(s);

            int count = 0;
            while (matcher.find()) {
                count++;
            }

            Assertions.assertEquals(
                    expectedCount,
                    count,
                    "Regex failure: " + regexName + " expected to find " + expectedCount + " matches in: " + s
                            + " but found " + count);
        }
    }

    @Test
    public void AbilityTreeAnnotator_ABILITY_POINTS_PATTERN() {
        PatternTester p = new PatternTester(AbilityTreeAnnotator.class, "ABILITY_POINTS_PATTERN");
        p.shouldMatch("§b✦ Available Points: §f0§7/45");
        p.shouldMatch("§b✦ Available Points: §f15§7/45");
    }

    @Test
    public void AbilityTreeAnnotator_NODE_NAME_PATTERN_PATTERN() {
        PatternTester p = new PatternTester(AbilityTreeParser.class, "NODE_NAME_PATTERN");
        p.shouldMatch("§aUnlock §f§lCheaper Meteor§a ability");
        p.shouldMatch("§#87dd47ff§lMeteor");
        p.shouldMatch("§aUnlock §#f747c2ff§lManastorm§a ability");
        p.shouldMatch("§#ff4545ff§lChaos Explosion");
        p.shouldMatch("§#ffe14dff§lShooting Star");
    }

    @Test
    public void AbilityTreeContainer_TITLE_PATTERN() {
        PatternTester p = new PatternTester(AbilityTreeContainer.class, "TITLE_PATTERN");
        p.shouldMatch("\uDAFF\uDFEA\uE000");
    }

    @Test
    public void AccountModel_SILVERBULL_DURATION_PATTERN() {
        PatternTester p = new PatternTester(AccountModel.class, "SILVERBULL_DURATION_PATTERN");
        p.shouldMatch("§#00a2e8ff- §7Expiration: §f1 week 5 days");
        p.shouldMatch("§#00a2e8ff- §7Expiration: §f5 days");
        p.shouldMatch("§#00a2e8ff- §7Expiration: §f1 week");
        p.shouldMatch("§#00a2e8ff- §7Expiration: §f2 days 12 hours");
    }

    @Test
    public void ArcherCrowParser_CROW_PATTERN() {
        PatternTester p = new PatternTester(ArcherCrowParser.class, "CROW_PATTERN");
        p.shouldMatch("ShadowCat117's Crow\n57s");
    }

    @Test
    public void ArcherHoundParser_HOUND_PATTERN() {
        PatternTester p = new PatternTester(ArcherHoundParser.class, "HOUND_PATTERN");
        p.shouldMatch("ShadowCat117's Hound\n17s");
    }

    @Test
    public void ArcherSnakeParser_SNAKE_PATTERN() {
        PatternTester p = new PatternTester(ArcherSnakeParser.class, "SNAKE_PATTERN");
        p.shouldMatch("ShadowCat117's Snake\n9s");
    }

    @Test
    public void ArchetypeAbilitiesAnnotator_ARCHETYPE_NAME() {
        PatternTester p = new PatternTester(ArchetypeAbilitiesAnnotator.class, "ARCHETYPE_NAME");
        p.shouldMatch("§#eb3dfeff§lSharpshooter Archetype");
        p.shouldMatch("§#dae069ff§lBoltslinger Archetype");
        p.shouldMatch("§#87dd47ff§lTrapper Archetype");
        p.shouldMatch("§#60c5cdff§lRiftwalker Archetype");
        p.shouldMatch("§#eb3dfeff§lArcanist Archetype");
        p.shouldMatch("§#f0c435ff§lSummoner Archetype");
        p.shouldMatch("§#87dd47ff§lRitualist Archetype");
        p.shouldMatch("§#ffa057ff§lAcolyte Archetype");
        p.shouldMatch("§#ffa057ff§lFallen Archetype");
        p.shouldMatch("§#dae069ff§lBattle Monk Archetype");
        p.shouldMatch("§#60c5cdff§lPaladin Archetype");
        p.shouldMatch("§#ffa057ff§lShadestepper Archetype");
        p.shouldMatch("§#eb3dfeff§lTrickster Archetype");
        p.shouldMatch("§#b8b0b0ff§lAcrobat Archetype");
    }

    @Test
    public void ArchetypeAbilitiesAnnotator_ARCHETYPE_PATTERN() {
        PatternTester p = new PatternTester(ArchetypeAbilitiesAnnotator.class, "ARCHETYPE_PATTERN");
        p.shouldMatch("§a✔ §7Unlocked Abilities: §f14§7/15");
        p.shouldMatch("§a✔ §7Unlocked Abilities: §f2§7/16");
        p.shouldMatch("§a✔ §7Unlocked Abilities: §f2§7/16");
        p.shouldMatch("§a✔ §7Unlocked Abilities: §f5§7/16");
        p.shouldMatch("§a✔ §7Unlocked Abilities: §f14§7/15");
        p.shouldMatch("§a✔ §7Unlocked Abilities: §f0§7/15");
    }

    @Test
    public void BombModel_BOMB_BELL_PATTERN() {
        PatternTester p = new PatternTester(BombModel.class, "BOMB_BELL_PATTERN");

        p.shouldMatch(
                "§#fddd5cff\uE01E\uE002 Wanytails has thrown a §#f3e6b2ffProfession Speed Bomb§#fddd5cff on §#f3e6b2ff§nNA3");
        p.shouldMatch(
                "§#fddd5cff\uE001 Wanytails has thrown a §#f3e6b2ffCombat Experience Bomb§#fddd5cff on §#f3e6b2ff§nNA3");
        p.shouldMatch(
                "§#fddd5cff\uE001 xX_NoScope_Xx has thrown a §#f3e6b2ffProfession Experience Bomb§#fddd5cff  on §#f3e6b2ff§nEU5");
    }

    @Test
    public void BombModel_BOMB_THROWN_PATTERN() {
        PatternTester p = new PatternTester(BombModel.class, "BOMB_THROWN_PATTERN");
        p.shouldMatch("§#a0c84bff\uE014\uE002 §lProfession Speed Bomb");
        p.shouldMatch("§#a0c84bff\uE001 §lProfession Experience Bomb");
    }

    @Test
    public void BombModel_BOMB_EXPIRED_PATTERN() {
        PatternTester p = new PatternTester(BombModel.class, "BOMB_EXPIRED_PATTERN");
        p.shouldMatch("§#a0c84bff\uE014\uE002 §#ffd750ff§o§<1>ShadowCat§#a0c84bff Profession Speed Bomb has expired! ");
    }

    @Test
    public void BulkBuyFeature_PRICE_PATTERN() {
        PatternTester p = new PatternTester(BulkBuyFeature.class, "PRICE_PATTERN");
        // normal font, simple items (tp scrolls, potions)
        p.shouldMatch("§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §a✔§6 §f62² §8(62²)");
        p.shouldMatch("§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §c✖§6 §f70² §8(1²½ 6²)");
        // wynncraft font, gear items
        p.shouldMatch("§f\uDB00\uDC05§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §f\uDB00\uDC00§c✖§f 7,552² §8(1¼² 54²½)");
        p.shouldMatch("§f\uDB00\uDC05§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §f\uDB00\uDC00§a✔§f 896² §8(14²½)");
    }

    @Test
    public void BulkBuyFeature_TREASURE_MERCHANT_PRICE_PATTERN() {
        PatternTester p = new PatternTester(BulkBuyFeature.class, "TREASURE_MERCHANT_PRICE_PATTERN");
        // treasure merchant
        p.shouldMatch("§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §c✖§6 §f1x §6Sunken Artifact");
        p.shouldMatch("§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §a✔§6 §f1x §6Sunken Gold Nugget");
    }

    @Test
    public void ChatRedirectFeature_LoginRedirector_PATTERN() {
        PatternTester p = new PatternTester(ChatRedirectFeature.LoginRedirector.class, "PATTERN");
        // hero+ nickname
        p.shouldMatch("§f\uE08A §#d4448cff§oZepart Heal§f §dhas just logged in!");
        // hero
        p.shouldMatch("§f\uE01B §#d44fe0ffShadowFRCS§f §dhas just logged in!");
        // vip+
        p.shouldMatch("§f\uE024 §#4c8dfcff§owater abso§f §3has just logged in!");
        // champion nickname
        p.shouldMatch("§f\uE017 §#e8c00cff§oInfernal Defender§f §6has just logged in!");
    }

    @Test
    public void DamageBar_DAMAGE_BAR_PATTERN() {
        PatternTester p = new PatternTester(DamageBar.class, "DAMAGE_BAR_PATTERN");
        p.shouldMatch("§cShrieking Observer§r - §c20.6k§4❤");
        p.shouldMatch("§cLongleg Gripper§r - §c3902§4❤§r - §2\uE001Dam §e\uE003§c\uE002Def");
        p.shouldMatch("§cBlinder§r - §c1543§4❤");
        p.shouldMatch("§cLight of Freedom§r - §c107k§4❤§r - §b\uE004Dam \uE004§e\uE003Def");
        p.shouldMatch("§cVoid Vassal§r - §c42.6k§4❤§r - §2\uE001§f\uE000Weak §b\uE004Dam ");
        p.shouldMatch("§cAzure Necromancer§r - §c104k§4❤§r - §b\uE004§e\uE003Dam §b\uE004Def");
        p.shouldMatch("§cCerulean Crustacean§r - §c7559§4❤§r - §2\uE001Weak §b\uE004Dam \uE004§c\uE002Def");
        p.shouldMatch("§cSoul Shrub§r - §c485k§4❤§r - §b\uE004Weak §e\uE003§f\uE000Dam §e\uE003§2\uE001Def");
        p.shouldMatch(
                "§cShift Singularity§r - §c159k§4❤§r - §e\uE003Weak §b\uE004§2\uE001§f\uE000§c\uE002Dam §b\uE004§2\uE001§f\uE000§c\uE002Def");
        p.shouldMatch("§cDespairing Crawler§r - §c3.4m§4❤§r - §e\uE003§c\uE002Dam §b\uE004§2\uE001Def");
        p.shouldMatch(
                "§9§lThe §1§k12345§9§l Anomaly§r - §c27.7m§4❤§r - §b\uE004§e\uE003§f\uE000Dam §b\uE004§e\uE003§f\uE000Def");
    }

    @Test
    public void DamageLabelParser_DAMAGE_LABEL_PATTERN() {
        PatternTester p = new PatternTester(DamageLabelParser.class, "DAMAGE_LABEL_PATTERN");
        p.shouldMatch("§e509");
        p.shouldMatch("§42.8k");
        p.shouldMatch("§5200k");
        p.shouldMatch("§42.8k\uDB00\uDC0A§e19.7k\uDB00\uDC0A§c7.1k\uDB00\uDC0A§b7.9k\uDB00\uDC0A§f12.8k");
        p.shouldMatch("§c1.2k\uDB00\uDC0A§b300\uDB00\uDC0A§e45.6k\uDB00\uDC0A§f999");
    }

    @Test
    public void KillLabelParser_KILL_LABEL_PATTERN() {
        PatternTester p = new PatternTester(KillLabelParser.class, "KILL_LABEL_PATTERN");
        // No guild xp
        p.shouldMatch("§7[§f+483 Combat XP§7]\n[ShadowCat117]");
        // Dxp no guild xp
        p.shouldMatch("§dx2 §7[§f+§d6§f Combat XP§7]\n[ShadowCat117]");
        // Guild xp
        p.shouldMatch("§7[§f+0 Combat XP§7]\n[§f+11 Guild XP§7]\n[ShadowCat117]");
        // Dxp guild xp
        p.shouldMatch("§dx2 §7[§f+§d0§f Combat XP§7]\n§dx2 §7[§f+§d2132§f Guild XP§7]\n[ShadowCat117]");
        // Guild xp with blessing
        p.shouldMatch("§7[§f+0 Combat XP§7]\n§bx1.1 §7[§f+§b1058§f Guild XP§7]\n[ShadowCat117]");
        // Dxp guild xp with blessing
        p.shouldMatch("§dx2 §7[§f+§d0§f Combat XP§7]\n§dx2 §bx1.1 §7[§f+§b1661§f Guild XP§7]\n[ShadowCat117]");
        // 1.5x xp
        p.shouldMatch("§dx1.5 §7[§f+§d0§f Combat XP§7]\n§dx1.5 §7[§f+§d1438§f Guild XP§7]\n[ShadowCat117]");
    }

    @Test
    public void FastTravelLabelParser_FAST_TRAVEL_LABEL_PATTERN() {
        PatternTester p = new PatternTester(FastTravelLabelParser.class, "FAST_TRAVEL_LABEL_PATTERN");

        p.shouldMatch(
                "§#8193ffff\uE060\uDAFF\uDFFF\uE035\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFBE§0\uE005\uE000\uE012\uE013 \uE013\uE011\uE000\uE015\uE004\uE00B\uDB00\uDC02§#8193ffff\n§#f9e79effGate of Recall\n§0 \n§7\uE01C §oTo Lutho§r§7 \uE01C\n§0 ");
        p.shouldMatch(
                "§#8193ffff\uE060\uDAFF\uDFFF\uE035\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFBE§0\uE005\uE000\uE012\uE013 \uE013\uE011\uE000\uE015\uE004\uE00B\uDB00\uDC02§#8193ffff\n§#f9e79effMysterious Obelisk\n§0 \n§7\uE01C §oTo Nemract§r§7 \uE01C\n§0 \n§f\uE001§7 Right-Click to interact\n§0 ");
        p.shouldMatch(
                "§#8193ffff\uE060\uDAFF\uDFFF\uE035\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFBE§0\uE005\uE000\uE012\uE013 \uE013\uE011\uE000\uE015\uE004\uE00B\uDB00\uDC02§#8193ffff\n§#f9e79effMysterious Obelisk\n§0 \n§7\uE01C §oTo Tempo Town§r§7 \uE01C\n§0 \n§f\uE001§7 Right-Click to interact\n§0 ");
        p.shouldMatch(
                "§#8193ffff\uE060\uDAFF\uDFFF\uE035\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFBE§0\uE005\uE000\uE012\uE013 \uE013\uE011\uE000\uE015\uE004\uE00B\uDB00\uDC02§#8193ffff\n§#f9e79effThe Nexus\n§0 \n§7\uE01C §oTo the Nexus Hub§r§7 \uE01C\n§0 ");
    }

    @Test
    public void FriendsModel_ONLINE_FRIENDS_HEADER() {
        PatternTester p = new PatternTester(FriendsModel.class, "ONLINE_FRIENDS_HEADER");
        p.shouldMatch("§a\uE001 Online Friends:");
        p.shouldMatch("§a\uE008\uE002 Online Friends:");
    }

    @Test
    public void FriendsModel_ONLINE_FRIEND() {
        PatternTester p = new PatternTester(FriendsModel.class, "ONLINE_FRIEND");
        p.shouldMatch("§a\uE001 §2 - §aShadowCat118§2 [Server: §aNA11§2]");
    }

    @Test
    public void FriendsModel_JOIN_PATTERN() {
        PatternTester p = new PatternTester(FriendsModel.class, "JOIN_PATTERN");
        p.shouldMatch("§aShadowCat118§2 has logged into server §aEU16§2 as §aa Shaman");
    }

    @Test
    public void FriendsModel_LEAVE_PATTERN() {
        PatternTester p = new PatternTester(FriendsModel.class, "LEAVE_PATTERN");
        p.shouldMatch("§amag_icus left the game.");
        p.shouldMatch("§aShadowCat118 left the game.");
    }

    @Test
    public void GatheringNodeHarvestLabelParser_EXPERIENCE_PATTERN() {
        PatternTester p = new PatternTester(GatheringNodeHarvestLabelParser.class, "EXPERIENCE_PATTERN");

        p.shouldMatch("§f+3852 §7Ⓑ Mining XP §6[0%]");
        p.shouldMatch("§f+2660 §7Ⓒ Woodcutting XP §6[1.75%]");
        p.shouldMatch("§#ffd750ff[§#a0c84bffx2§#ffd750ff] §#a0c84bff+4252 §7Ⓒ Woodcutting XP §6[2.13%]");
        p.shouldMatch("§#ffd750ff[§#a0c84bffx2§#ffd750ff] §#a0c84bff+3670 §7Ⓚ Fishing XP §6[1.69%]");
    }

    @Test
    public void GatheringNodeHarvestLabelParser_HARVEST_PATTERN() {
        PatternTester p = new PatternTester(GatheringNodeHarvestLabelParser.class, "HARVEST_PATTERN");

        p.shouldMatch("§f+1 §#3cb0e6ffHemp String");
        p.shouldMatch("§f+1 §#3cb0e6ffHemp Grains");
        p.shouldMatch("§f+1 §#3cb0e6ffSky Plank");
        p.shouldMatch("§f+1 §#3cb0e6ffSky Paper");
        p.shouldMatch("§f+1 §#3cb0e6ffStarfish Oil");
        p.shouldMatch("§f+1 §#3cb0e6ffStarfish Meat");
        p.shouldMatch("§f+1 §#3cb0e6ffVoidstone Ingot");
        p.shouldMatch("§f+1 §#3cb0e6ffVoidstone Gem");
        p.shouldMatch("§#ffd750ff[§#a0c84bffx2§#ffd750ff] §#a0c84bff+2 §#3cb0e6ffOak Plank");
    }

    @Test
    public void GuildAttackTimerModel_CAPTURED_PATTERN() {
        PatternTester p = new PatternTester(GuildAttackTimerModel.class, "CAPTURED_PATTERN");
        p.shouldMatch("§c\uE001 [YCY] captured the territory Paper Trail.");
        p.shouldMatch("§c\uE001 [ANO] captured the territory Collapsed Bridge.");
        p.shouldMatch("§c\uE006\uE002 [Tsd] captured the territory Paper Trail.");
    }

    @Test
    public void GuildAttackTimerModel_WAR_MESSAGE_PATTERN() {
        PatternTester p = new PatternTester(GuildAttackTimerModel.class, "WAR_MESSAGE_PATTERN");
        p.shouldMatch("§c\uE006\uE002 The war for Detlas will start in 1 minute.");
        p.shouldMatch("§c\uE001 The war for Detlas will start in 1 minute.");
        p.shouldMatch("§c\uE006\uE002 The war for Detlas will start in 2 minutes.");
        p.shouldMatch("§c\uE006\uE002 The war for Detlas will start in 1 minute and 30 seconds.");
        p.shouldMatch("§c\uE006\uE002 The war for Detlas Close Suburbs will start in 30 seconds.");
    }

    @Test
    public void GuildModel_GUILD_NAME_MATCHER() {
        PatternTester p = new PatternTester(GuildModel.class, "GUILD_NAME_MATCHER");
        // Guild menu item
        p.shouldMatch("§3guildName§b [aAaA]");
        p.shouldMatch("§3guild Name§b [aaaa]");
        p.shouldMatch("§3GUILD NAME§b [wynn]");
        // Allied guild item
        p.shouldMatch("§a§lGUILD NAME [wynn]");
    }

    @Test
    public void GuildModel_GUILD_RANK_MATCHER() {
        PatternTester p = new PatternTester(GuildModel.class, "GUILD_RANK_MATCHER");
        p.shouldMatch("§7Rank: §fRecruit");
        p.shouldMatch("§7Rank: §fRecruiter");
        p.shouldMatch("§7Rank: §fCaptain");
        p.shouldMatch("§7Rank: §fStrategist");
        p.shouldMatch("§7Rank: §fChief");
        p.shouldMatch("§7Rank: §fOwner");
    }

    @Test
    public void GuildModel_LEVEL_MATCHER() {
        PatternTester p = new PatternTester(GuildModel.class, "LEVEL_MATCHER");
        p.shouldMatch("§b§lChiefs Of Corkus§3§l [Lv. 87]");
    }

    @Test
    public void GuildModel_LEVEL_PROGRESS_MATCHER() {
        PatternTester p = new PatternTester(GuildModel.class, "LEVEL_PROGRESS_MATCHER");
        p.shouldMatch("§f20,588,573,849§7/25,447,702,087 XP");
    }

    @Test
    public void GuildModel_MEMBER_LEFT() {
        PatternTester p = new PatternTester(GuildModel.class, "MEMBER_LEFT");
        p.shouldMatch("§b\uE006\uE002 ShadowCat118 has left the guild");
    }

    @Test
    public void GuildModel_MEMBER_JOIN() {
        PatternTester p = new PatternTester(GuildModel.class, "MEMBER_JOIN");
        p.shouldMatch("§b\uE001 ShadowCat118 has joined the guild, say hello!");
    }

    @Test
    public void GuildModel_MEMBER_KICKED() {
        PatternTester p = new PatternTester(GuildModel.class, "MEMBER_KICKED");
        p.shouldMatch("§b\uE006\uE002 ShadowCat117 has kicked ShadowCat118 from the guild");
    }

    @Test
    public void GuildModel_MSG_LEFT_GUILD() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_LEFT_GUILD");
        p.shouldMatch("§3You have left §bExample Guild§3!");
    }

    @Test
    public void GuildModel_MSG_JOINED_GUILD() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_JOINED_GUILD");
        p.shouldMatch("§3You have joined §bExample Guild§3!");
    }

    @Test
    public void GuildModel_MSG_RANK_CHANGED() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_RANK_CHANGED");
        p.shouldMatch("§b\uE006\uE002 ShadowCat117 has set ShadowCat118 guild rank from §3 Recruit§b to §3Strategist");
    }

    @Test
    public void GuildModel_MSG_OBJECTIVE_COMPLETED() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_OBJECTIVE_COMPLETED");
        p.shouldMatch("§3[INFO]§b Flyxdre has finished their weekly objective.");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 has finished their weekly objective.");
    }

    @Test
    public void GuildModel_MSG_NEW_OBJECTIVES() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_NEW_OBJECTIVES");
        p.shouldMatch("§3[INFO]§b New Weekly Guild Objectives are being assigned.");
    }

    @Test
    public void GuildModel_MSG_TRIBUTE_SCHEDULED() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_TRIBUTE_SCHEDULED");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled 1 Emerald per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓙ 1 Crop per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓚ 1 Fish per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓒ 1 Wood per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓑ 1 Ore per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled 2 Emeralds per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓙ 2 Crops per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓚ 2 Fish per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓒ 2 Wood per hour to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 scheduled Ⓑ 2 Ore per hour to Example Guild");
    }

    @Test
    public void GuildModel_MSG_TRIBUTE_STOPPED() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_TRIBUTE_STOPPED");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 stopped scheduling Emeralds to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 stopped scheduling Fish to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 stopped scheduling Ore to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 stopped scheduling Wood to Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 stopped scheduling Crops to Example Guild");
        p.shouldMatch("§3[INFO]§b Example Guild stopped scheduling Emeralds to Example Guild");
    }

    @Test
    public void GuildModel_MSG_ALLIANCE_FORMED() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_ALLIANCE_FORMED");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 formed an alliance with Example Guild");
        p.shouldMatch("§3[INFO]§b Example Guild formed an alliance with Example Guild");
    }

    @Test
    public void GuildModel_MSG_ALLIANCE_REVOKED() {
        PatternTester p = new PatternTester(GuildModel.class, "MSG_ALLIANCE_REVOKED");
        p.shouldMatch("§3[INFO]§b Example Guild revoked the alliance with Example Guild");
        p.shouldMatch("§3[INFO]§b ExamplePlayer1 revoked the alliance with Example Guild");
    }

    @Test
    public void GuildModel_OBJECTIVES_COMPLETED_PATTERN() {
        PatternTester p = new PatternTester(GuildModel.class, "OBJECTIVES_COMPLETED_PATTERN");
        p.shouldMatch("§6Current Guild Goal: §f23§7/30");
    }

    @Test
    public void GuildModel_OBJECTIVE_STREAK_PATTERN() {
        PatternTester p = new PatternTester(GuildModel.class, "OBJECTIVE_STREAK_PATTERN");
        p.shouldMatch("§a- §7Streak: §f14");
    }

    @Test
    public void GuildModel_TRIBUTE_PATTERN() {
        PatternTester p = new PatternTester(GuildModel.class, "TRIBUTE_PATTERN");
        p.shouldMatch("§fⒷ -1000 Ore per Hour");
        p.shouldMatch("§6Ⓒ -1000 Wood per Hour");
        p.shouldMatch("§bⓀ -11000 Fish per Hour");
        p.shouldMatch("§eⒿ -1000 Crops per Hour");
        p.shouldMatch("§fⒷ -1 Ore per Hour");
        p.shouldMatch("§6Ⓒ -1 Wood per Hour");
        p.shouldMatch("§bⓀ -1 Fish per Hour");
        p.shouldMatch("§eⒿ -1 Crop per Hour");
        p.shouldMatch("§a-1 Emerald per Hour");
        p.shouldMatch("§a-2 Emeralds per Hour");
        p.shouldMatch("§a+9000 Emeralds per Hour");
    }

    @Test
    public void GuildModel_ALLIED_GUILD_PATTERN() {
        PatternTester p = new PatternTester(GuildModel.class, "ALLIED_GUILD_PATTERN");
        p.shouldMatch("§a- §7GUILD NAME [wynn]");
    }

    @Test
    public void InfoBar_BOMB_INFO_PATTERN() {
        PatternTester p = new PatternTester(InfoBar.class, "BOMB_INFO_PATTERN");
        p.shouldMatch("§#a0c84bffProfession Speed from §#ffd750ffRoseGeckoOlaf955§#a0c84bff §7[§f3m§7]");
        p.shouldMatch("§#a0c84bffDouble Profession Experience from §#ffd750ffRoseGeckoOlaf955§#a0c84bff §7[§f13m§7]");
    }

    @Test
    public void InfoBar_GUILD_INFO_PATTERN() {
        PatternTester p = new PatternTester(InfoBar.class, "GUILD_INFO_PATTERN");
        p.shouldMatch("§7Lv. 92§f - §bKingdom Foxes§f - §762% XP");
    }

    @Test
    public void InfoBar_TERRITORY_INFO_PATTERN() {
        PatternTester p = new PatternTester(InfoBar.class, "TERRITORY_INFO_PATTERN");
        p.shouldMatch(
                "§aNexus of Light§2 \uE060\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE062\uDAFF\uDFE6§f\uE00C\uE004\uE00B\uE013\uDB00\uDC02"); // MELT tag
        p.shouldMatch(
                "§bFleris Cranny§3 \uE060\uDAFF\uDFFF\uE037\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE062\uDAFF\uDFEC§f\uE007\uE00E\uE002\uDB00\uDC02"); // HOC tag
        p.shouldMatch(
                "§cCinfras§4 \uE060\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE062\uDAFF\uDFEE§f\uE008\uE002\uE00E\uDB00\uDC02"); // ICO tag
    }

    @Test
    public void IngredientAnnotator_INGREDIENT_PATTERN() {
        PatternTester p = new PatternTester(IngredientAnnotator.class, "INGREDIENT_PATTERN");
        p.shouldMatch("\uDAFC\uDC00§#20aa20ffBlueshift Beacon\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#20aa20ffDernic Sludgebomb\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#20aa20ffWorm Sign\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#20aa20ffSludge Parasite\uDAFC\uDC00");
    }

    @Test
    public void OphanimBar_OPHANIM_PATTERN() {
        PatternTester p = new PatternTester(OphanimBar.class, "OPHANIM_PATTERN");
        p.shouldMatch("§710s Healed: §f66% §3[§b⏺⏺⏺⏺⏺⏺§3]");
        p.shouldMatch("§710s Healed: §f0% §3[§b⏺§b⏺§b⏺§b⏺§b⏺§b⏺§3]");
        p.shouldMatch("§710s Healed: §f0% §4[§c⏺§c⏺§c⏺§c⏺§c⏺§7⏺§4]");
        p.shouldMatch("§710s Healed: §f0% §4[§e⏺§e⏺§e⏺§c⏺§c⏺§e⏺§4]");
        p.shouldMatch("§710s Healed: §f0% §6[§e⏺§e⏺§e⏺§e⏺§e⏺§e⏺§6]");
        p.shouldMatch("§710s Healed: §f22% §3[§b⏺§b⏺§b⏺§b⏺§b⏺§b⏺§3]");
        p.shouldMatch("§710s Healed: §f12% §3[§e⏺§b⏺§e⏺§b⏺⏺⏺§3]");
        p.shouldMatch("§710s Healed: §f0% §4[§c⏺⏺⏺§e⏺⏺⏺§4]");
        p.shouldMatch("§710s Healed: §f0% §8[]");
    }

    @Test
    public void LeaderboardSeasonAnnotator_SEASON_PATTERN() {
        PatternTester p = new PatternTester(LeaderboardSeasonAnnotator.class, "SEASON_PATTERN");
        p.shouldMatch("§d§lSeason 0");
        p.shouldMatch("§d§lSeason 20");
    }

    @Test
    public void LootrunBeaconModel_BEACONS_PATTERN() {
        PatternTester p = new PatternTester(LootrunBeaconModel.class, "BEACONS_PATTERN");
        p.shouldMatch("\uDB00\uDC0A§#ff00ffff§lVibrant Purple Beacon§r\uDB00\uDC1B§#5c5ce6ff§lVibrant Blue Beacon");
        p.shouldMatch("\uDB00\uDC0C§#ffff33ff§lVibrant Yellow Beacon§r\uDB00\uDC1F§#ff0000ff§lVibrant Red Beacon");
        p.shouldMatch(
                "\uDAFF\uDFFF§#808080ff§lVibrant Dark Grey Beacon§r\uDB00\uDC07§#ff9500ff§lVibrant Orange Beacon");
        p.shouldMatch("\uDB00\uDC23§#ff00ffff§lPurple Beacon§r\uDB00\uDC4B§b§lAqua Beacon");
        p.shouldMatch("\uDB00\uDC2A§#5c5ce6ff§lBlue Beacon§r\uDB00\uDC4F§#ffff33ff§lYellow Beacon");
        p.shouldMatch("\uDB00\uDC0A§#ff00ffff§lVibrant Purple Beacon§r\uDB00\uDC34§#5c5ce6ff§lBlue Beacon");
        p.shouldMatch("\uDB00\uDC25§#ffff33ff§lYellow Beacon§r\uDB00\uDC46§#ff9500ff§lOrange Beacon");
        p.shouldMatch("\uDB00\uDC72§#ffff33ff§lYellow Beacon");
        p.shouldMatch("\uDB00\uDC60§#ff0000ff§lVibrant Red Beacon");
    }

    @Test
    public void LootrunBeaconModel_ORANGE_AMOUNT_PATTERN() {
        PatternTester p = new PatternTester(LootrunBeaconModel.class, "ORANGE_AMOUNT_PATTERN");
        p.shouldMatch("\uDB00\uDC20§7for §#00fff2ff15§7 Challenges§r\uDB00\uDC48§7this Lootrun");
        p.shouldMatch("\uDB00\uDC21§7+1 Beacon Choice§r\uDB00\uDC3B§7+§#00fff2ff20§7 Challenges to");
        p.shouldMatch("\uDB00\uDC28§7this Lootrun§r\uDB00\uDC48§7for 10 Challenges");
        p.shouldMatch("\uDB00\uDC4D\uDB00\uDC6D§7for 10 Challenges");
        p.shouldMatch("\uDB00\uDC2B§7100% Potency§r\uDB00\uDC4B§7for 10 Challenges");
        p.shouldMatch("\uDB00\uDC6D§7for §#cf45ffff20§7 Challenges");
        p.shouldMatch("\uDB00\uDC2B§#cf45ffff300§7% Potency§r\uDB00\uDC4B§7for §#00f000ff25§7 Challenges");
    }

    @Test
    public void LootrunBeaconModel_RAINBOW_AMOUNT_PATTERN() {
        PatternTester p = new PatternTester(LootrunBeaconModel.class, "RAINBOW_AMOUNT_PATTERN");
        p.shouldMatch("\uDB00\uDC4D\uDB00\uDC6A§7next §#cf45ffff30§7 Challenges");
    }

    @Test
    public void MantraBar_MANTRA_BAR_PATTERN() {
        PatternTester p = new PatternTester(MantraBar.class, "MANTRA_BAR_PATTERN");
        p.shouldMatch(
                "§#f4557dff\uE024 Lunatic §f+114%§8 | §#99e9ffff\uE022 Heretic §a+200%§8 | §#ffc251ff\uE023 Fanatic §f+58%");
        p.shouldMatch(
                "§#f4557dff\uE024 Lunatic §a+200%§8 | §#99e9ffff\uE022 Heretic §a+200%§8 | §#ffc251ff\uE023 Fanatic §f+12%");
        p.shouldMatch(
                "§#f4557dff\uE024 Lunatic §a+200%§8 | §#99e9ffff\uE022 Heretic §a+200%§8 | §#ffc251ff\uE023 Fanatic §c+0%");
    }

    @Test
    public void MessageFilterFeature_PARTY_FINDER() {
        PatternTester p = new PatternTester(MessageFilterFeature.class, "PARTY_FINDER");
        p.shouldMatch(
                "§5\uE00A\uE002 Party Finder:§d Hey §oShadowCat§r§d, over here! Join the §bNest of the Grootslangs§d queue and match up with §e3§d other players!");
        p.shouldMatch(
                "§5\uE00A\uE002 Party Finder:§d Hey §oShadowCat§r§d, over here! Join the §bTheNameless Anomaly§d queue and match up with §e3§d other players!");
    }

    @Test
    public void MessageFilterFeature_SYSTEM_INFO() {
        PatternTester p = new PatternTester(MessageFilterFeature.class, "SYSTEM_INFO");
        p.shouldMatch(
                "§#a0aec0ff\uE01B\uE002 Follow us on Twitter to stay up to date with Wynncraft at §#77aefcffwynn.gg/twitter");
    }

    @Test
    public void MountAnnotator_MOUNT_PATTERN() {
        PatternTester p = new PatternTester(MountAnnotator.class, "MOUNT_PATTERN");
        p.shouldMatch("\uDAFC\uDC00Mystic Cinder's Reins\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00Dust Rose's Harness\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00Wyvern Reins\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00Horse Saddle\uDAFC\uDC00");
    }

    @Test
    public void MountAnnotator_POTENTIAL_PATTERN() {
        PatternTester p = new PatternTester(MountAnnotator.class, "POTENTIAL_PATTERN");
        p.shouldMatch("§f\uDB00\uDC01§#ede0d4ff240§f Potential");
        p.shouldMatch("§f\uDB00\uDC01§#ede0d4ff640§f Potential");
        p.shouldMatch("§f\uDB00\uDC01§#ede0d4ff979§f Potential");
        p.shouldMatch("§f\uDB00\uDC01§#ede0d4ff1k§f Potential");
        p.shouldMatch("§f\uDB00\uDC01§#ede0d4ff1.3k§f Potential");
    }

    @Test
    public void MountAnnotator_COLOR_PATTERN() {
        PatternTester p = new PatternTester(MountAnnotator.class, "COLOR_PATTERN");
        p.shouldMatch("§f\uE00E\uDB00\uDC01§7 Chestnut-Reddish");
        p.shouldMatch("§f\uE00E\uDB00\uDC01§7 Azure-Horn");
    }

    @Test
    public void MountAnnotator_ENERGY_PATTERN() {
        PatternTester p = new PatternTester(MountAnnotator.class, "ENERGY_PATTERN");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#ede0d4ff\uE023§7\uDB00\uDC05Energy 317/317");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#ede0d4ff\uE01F§7\uDB00\uDC05Energy 210/221");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#ede0d4ff\uE01E§7\uDB00\uDC05Energy 210/229");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#ede0d4ff\uE010§7\uDB00\uDC05Energy 100/204");
    }

    @Test
    public void MountAnnotator_STAT_PATTERN() {
        PatternTester p = new PatternTester(MountAnnotator.class, "STAT_PATTERN");
        // With max
        p.shouldMatch(
                "§fSpeed\uDAFF\uDFE7\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fAcceleration\uDAFF\uDFCA\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fJump Height\uDAFF\uDFCC\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fAltitude\uDAFF\uDFDF\uDB00\uDC7D§#acfac6ff1§7/30 §8(30)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uDB00\uDC09§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fEnergy\uDAFF\uDFE2\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fHandling\uDAFF\uDFDD\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fToughness\uDAFF\uDFD2\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fBoost\uDAFF\uDFE8\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7\uF008");
        p.shouldMatch(
                "§fTraining\uDAFF\uDFDD\uDB00\uDC68§#acfac6ff2§7/60 §8(80)§#acfac6ff §8\uE023\uDAFF\uDFF7§a\uE000§7\uDAFF\uDFF7");

        // Without max
        p.shouldMatch(
                "§fSpeed\uDAFF\uDFE7\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fAcceleration\uDAFF\uDFCA\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fJump Height\uDAFF\uDFCC\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fAltitude\uDAFF\uDFDF\uDB00\uDC56§#acfac6ff46§7/64§f §8\uE023\uDAFF\uDFF7§a\uE017§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fEnergy\uDAFF\uDFE2\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fHandling\uDAFF\uDFDD\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fToughness\uDAFF\uDFD2\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fBoost\uDAFF\uDFE8\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
        p.shouldMatch(
                "§fTraining\uDAFF\uDFDD\uDB00\uDC44§#acfac6ff140§7/140§f §8\uE023\uDAFF\uDFF7§a\uE023§7\uDAFF\uDFF7\uDB00\uDC09");
    }

    @Test
    public void MountTraitsSegmentMatcher_MOUNT_TRAITS_PATTERN() {
        PatternTester p = new PatternTester(MountTraitsSegmentMatcher.class, "MOUNT_TRAITS_PATTERN");
        p.shouldMatch(
                "\uDB00\uDC0B\uE060\uDB00\uDC01\uE061\uDAFF\uDFE2\uDB00\uDC15\uE05E\uDAFF\uDFE2\uDB00\uDC0B\uE02C\uDAFF\uDFEC");
        p.shouldMatch(
                "\uDB00\uDC15\uE05E\uDAFF\uDFE2\uDB00\uDC0B\uE00F\uDAFF\uDFEC\uDB00\uDC0B\uE060\uDB00\uDC01\uE061\uDAFF\uDFE2");
        p.shouldMatch(
                "\uDB00\uDC15\uE05E\uDAFF\uDFE2\uDB00\uDC0B\uE010\uDAFF\uDFEC\uDB00\uDC0B\uE060\uDB00\uDC01\uE061\uDAFF\uDFE2");
        p.shouldMatch(
                "\uDB00\uDC15\uE05E\uDAFF\uDFE2\uDB00\uDC0B\uE060\uDB00\uDC01\uE061\uDAFF\uDFE2\uDB00\uDC0B\uE021\uDAFF\uDFEC");
        p.shouldMatch(
                "\uDB00\uDC15\uE05E\uDAFF\uDFE2\uDB00\uDC0B\uE021\uDAFF\uDFEC\uDB00\uDC0B\uE060\uDB00\uDC01\uE061\uDAFF\uDFE2");
    }

    @Test
    public void BonusTotemLabelParser_BONUS_TOTEM_PATTERN() {
        PatternTester p = new PatternTester(BonusTotemLabelParser.class, "BONUS_TOTEM_PATTERN");
        p.shouldMatch("§#ffd750ff§oShadowCat§r§#ffd750ff's§#a0c84bff Mob Totem\n§d\uE01F §74m 59s");
        p.shouldMatch("§#ffd750ff§oShadowCat§r§#ffd750ff's§#a0c84bff Mob Totem\n§d\uE01F §749s");
        p.shouldMatch("§#ffd750ffConventionality's§#a0c84bff Gathering Totem\n§d\uE01F §74m 40s");
    }

    @Test
    public void BossAltarLabelParser_BOSS_ALTAR_LABEL_PATTERN() {
        PatternTester p = new PatternTester(BossAltarLabelParser.class, "BOSS_ALTAR_LABEL_PATTERN");

        p.shouldMatch(
                "§#d9822bff\uE060\uDAFF\uDFFF\uE031\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE062\uDAFF\uDFC4§0\uE001\uE00E\uE012\uE012 \uE000\uE00B\uE013\uE000\uE011\uDB00\uDC02§#d9822bff\n§#f2d349ffBovine Barn§#d9822bff\n\n§7Recommended Level: §f20\n\n§7tribute [8]");
        p.shouldMatch(
                "§#d9822bff\uE060\uDAFF\uDFFF\uE031\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE062\uDAFF\uDFC4§0\uE001\uE00E\uE012\uE012 \uE000\uE00B\uE013\uE000\uE011\uDB00\uDC02§#d9822bff\n§#f2d349ffDeserter's Refuge§#d9822bff\n\n§7Recommended Level: §f119\n\n§7tribute [1]");
        p.shouldMatch(
                "§#d9822bff\uE060\uDAFF\uDFFF\uE031\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE062\uDAFF\uDFC4§0\uE001\uE00E\uE012\uE012 \uE000\uE00B\uE013\uE000\uE011\uDB00\uDC02§#d9822bff\n§#f2d349ff§kREDACTED§#d9822bff\n\n§7Recommended Level: §f70\n\n§7tribute [1]");
    }

    @Test
    public void ParasiteOvertakenBar_OVERTAKEN_PATTERN() {
        PatternTester p = new PatternTester(ParasiteOvertakenBar.class, "OVERTAKEN_PATTERN");
        p.shouldMatch(
                "§#aa00ffff|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF§r\uDAFF\uDF81§fOVERTAKEN\uDB00\uDC49");
        p.shouldMatch(
                "§#aa00ffff|\uDAFF\uDFFF§8|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF§r\uDAFF\uDF81§fOVERTAKEN\uDB00\uDC49");
        p.shouldMatch(
                "§8|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF|\uDAFF\uDFFF§r\uDAFF\uDF81§fOVERTAKEN\uDB00\uDC49");
    }

    @Test
    public void PersonalStorageUtilitiesFeature_PAGE_PATTERN() {
        PatternTester p = new PatternTester(PersonalStorageUtilitiesFeature.class, "PAGE_PATTERN");
        p.shouldMatch("§7- §f\uE006§8 Page 1");
        p.shouldMatch("§7- §f\uE007§8 Page 3");
    }

    @Test
    public void PlayerTradeContainer_TITLE_PATTERN() {
        PatternTester p = new PatternTester(PlayerTradeContainer.class, "TITLE_PATTERN");
        p.shouldMatch("ShadowCat118         ShadowCat11");
        p.shouldMatch("ShadowCat117         ShadowCat11");
        p.shouldMatch("ShadowCat117         Wanytails");
        p.shouldMatch("Wanytails            ShadowCat11");
        p.shouldNotMatch("AUsernameLongerThan21ShadowCat");
        p.shouldNotMatch("NameWithUnicode\uE007   ShadowCat");
        p.shouldNotMatch("TooFewSpaces ShadowCat");
    }

    @Test
    public void RecipientType_GLOBAL_pattern() {
        PatternTester p = new PatternTester(RecipientType.GLOBAL, "pattern");
        // wc5 106(archer)VAI CHAMPION v8j: test
        p.shouldNotMatch(
                "§f\uE056\uE042\uE065§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE066§8\uE00E§f\uE012\uE012\uE013\uE02C§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r\uE013\uE017\uE013\u2064\u2064§#ffe60000v8j: §ftest");
        // wc5 106(archer)VAI VIP v8j: hello 2
        p.shouldNotMatch(
                "§f\uE056\uE042\uE065§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE066§8\uE00E§f\uE012\uE012\uE013\uE02C§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r\uE013\uE023\uE013\u2064\u2064§#44aa3300v8j: §fhello 2");
        // REMOTE wc6 105(mage) UNVERIFIED Sebastiankungen: 4
        p.shouldMatch(
                "§7\uE056\uE042\uE066§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00F§f\uE012\uE013\uE013\u2064\u2064\u2064\u2064§8\uE011§f\uE012\u2064\uE030\u2064\u2064\u2064§r\uE013\uE013\u2064\u2064\u2064§7Sebastiankungen: §f4");
        // wc37 104(skyseer)VAI silverbullVIP+ v8j: test
        p.shouldNotMatch(
                "§f\uE056\uE042\uE063\uE067§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE064§8\uE00E§f\uE012\uE012\uE013\uE02F§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r  \u2064\u2064\u2064§f\uE02B\u2064\u2064§r\uE024\uE013\u2064\u2064§#8a99ee00v8j: §ftest");
        // REMOTE wc3 105(archer)BXP VERIFIED moumbear: oblivion
        p.shouldMatch(
                "§7\uE056\uE042\uE063§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00E§f\uE012\uE012\uE013\uE02C§8\uE00F§f\uE012\uE041§8\uE00F§f\uE012\uE057§8\uE00F§f\uE012\uE04F§8\uE011\u2064§r\uE013\uE013\u2064\u2064\u2064§fmoumbear: oblivion");
        // REMOTE wc1 105(archer)SEQ GuildMilestone2 VERIFIED warpo: i love bolt
        p.shouldMatch(
                "§7\uE056\uE042\uE061§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00E§f\uE012\uE012\uE013\uE02C§8\uE00F§f\uE012\uE052§8\uE00F§f\uE012\uE044§8\uE00F§f\uE012\uE050§8\uE011\u2064§r §#54fcfc00\uE07C \u2064§r\uE013\u2064\u2064\u2064§fwarpo: i love bolt");
        // REMOTE wc25 106(warrior)FURS GuildMilestone1 silverbullCHAMPION angycathy: 6500
        p.shouldMatch(
                "§7\uE056\uE042\uE062\uE065§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE066§8\uE00E§f\uE012\uE012\uE013\uE030§8\uE00F§f\uE012\uE045§8\uE00F§f\uE012\uE054§8\uE00F§f\uE012\uE051§8\uE00F§f\uE012\uE052§8\uE011\u2064§r §#54fcfc00\uE07B \u2064\u2064\u2064§f\uE02B\u2064\u2064§r\uE017\uE013\u2064\u2064§#ffe60000angycathy: §f6500");
        // REMOTE wc1 105(warrior)MAG GuildMilestone2 HERO Mythicized: gaming
        p.shouldMatch(
                "§7\uE056\uE042\uE061§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00E§f\uE012\uE012\uE013\uE030§8\uE00F§f\uE012\uE04C§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE046§8\uE011\u2064§r §#54fcfc00\uE07C \u2064§r\uE01B\uE013\u2064\u2064§#a344aa00Mythicized: §fgaming");
    }

    @Test
    public void RecipientType_LOCAL_pattern() {
        PatternTester p = new PatternTester(RecipientType.LOCAL, "pattern");
        // wc5 106(archer)VAI CHAMPION v8j: test
        p.shouldMatch(
                "§f\uE056\uE042\uE065§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE066§8\uE00E§f\uE012\uE012\uE013\uE02C§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r\uE013\uE017\uE013\u2064\u2064§#ffe60000v8j: §ftest");
        // wc5 (friend)58(mage)VAI UNVERIFIED Mirvun: test
        p.shouldMatch(
                "§f\uE056\uE042\uE065§r §#00a80000\uE010\u2064\uE00F§f\uE012\uE065§#00a80000\uE00F§f\uE012\uE068§#00a80000\uE00E§f\uE012\uE012\uE013\uE02E§#00a80000\uE00F§f\uE012\uE055§#00a80000\uE00F§f\uE012\uE040§#00a80000\uE00F§f\uE012\uE048§#00a80000\uE011\u2064§r\uE013\uE013\u2064\u2064\u2064§7Mirvun: §f.");
        // wc5 (guild)58(mage)VAI UNVERIFIED Mirvun: bingbing
        p.shouldMatch(
                "§f\uE056\uE042\uE065§r §#4ec7c700\uE010\u2064\uE00F§f\uE012\uE065§#4ec7c700\uE00F§f\uE012\uE068§#4ec7c700\uE00E§f\uE012\uE012\uE013\uE02E§#4ec7c700\uE00F§f\uE012\uE055§#4ec7c700\uE00F§f\uE012\uE040§#4ec7c700\uE00F§f\uE012\uE048§#4ec7c700\uE011\u2064§r\uE013\uE013\u2064\u2064\u2064§7Mirvun: §fbingbing)");
        // wc5 106(archer)VAI VIP v8j: hello 2
        p.shouldMatch(
                "§f\uE056\uE042\uE065§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE066§8\uE00E§f\uE012\uE012\uE013\uE02C§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r\uE013\uE023\uE013\u2064\u2064§#44aa3300v8j: §fhello 2");
        // wc5 105(warrior)VAI HERO v8j: 4
        p.shouldMatch(
                "§f\uE056\uE042\uE065§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00E§f\uE012\uE012\uE013\uE030§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r\uE013\uE01B\uE013\u2064\u2064§#a344aa00v8j: §f4");
        // wc37 105(assassin)VAI VIP+ v8j: 5test4
        p.shouldMatch(
                "§f\uE056\uE042\uE063\uE067§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00E§f\uE012\uE012\uE013\uE02D§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r\uE013\uE024\uE013\u2064\u2064§#8a99ee00v8j: §f5test4");
        // REMOTE wc6 105(mage) UNVERIFIED Sebastiankungen: 4
        p.shouldNotMatch(
                "§7\uE056\uE042\uE066§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00F§f\uE012\uE013\uE013\u2064\u2064\u2064\u2064§8\uE011§f\uE012\u2064\uE030\u2064\u2064\u2064§r\uE013\uE013\u2064\u2064\u2064§7Sebastiankungen: §f4");
        // wc37 104(skyseer)VAI silverbullVIP+ v8j: test
        p.shouldMatch(
                "§f\uE056\uE042\uE063\uE067§r §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE064§8\uE00E§f\uE012\uE012\uE013\uE02F§8\uE00F§f\uE012\uE055§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE048§8\uE011\u2064§r  \u2064\u2064\u2064§f\uE02B\u2064\u2064§r\uE024\uE013\u2064\u2064§#8a99ee00v8j: §ftest");

        // The reset code after the server is not always present
        p.shouldMatch(
                "§f\uE056\uE042\uE061\uE061 §8\uE010\u2064\uE070§f\uE071\uE061§8\uE00F§f\uE012\uE060§8\uE00F§f\uE012\uE065§8\uE00E§f\uE012\u2064\u2064\uE02C§8\uE00F§f\uE012\uE040§8\uE00F§f\uE012\uE04D§8\uE00F§f\uE012\uE04E§8\uE011\u2064§r §#54fcfcff\uE07D \u2064§r\uE017\uE013\u2064\u2064§#ffe600ff§obol§r§#ffe600ff: §fc");
    }

    @Test
    public void RecipientType_GUILD_pattern() {
        PatternTester p = new PatternTester(RecipientType.GUILD, "pattern");
        // Message is <guild prefix> <rank background> <rank name> <player name>: <message>
        p.shouldMatch(
                "§b\uDAFF\uDFFC\uE006\uDAFF\uDFFF\uE002\uDAFF\uDFFE \uE060\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE062\uDAFF\uDFD6§0\uE002\uE000\uE00F\uE013\uE000\uE008\uE00D\uDB00\uDC02§b §3§obol§r§3:§b test");
    }

    @Test
    public void RecipientType_PARTY_pattern() {
        PatternTester p = new PatternTester(RecipientType.PARTY, "pattern");
        p.shouldMatch("§e\uDAFF\uDFFC\uE005\uDAFF\uDFFF\uE002\uDAFF\uDFFE You must leave your current party first.");
        p.shouldMatch("§e\uDAFF\uDFFC\uE001\uDB00\uDC06 You must leave your current party first.");
        p.shouldMatch("§e\uDAFF\uDFFC\uE005\uDAFF\uDFFF\uE002\uDAFF\uDFFE §obol§r§e: §fasd");
    }

    @Test
    public void RecipientType_PRIVATE_pattern() {
        PatternTester p = new PatternTester(RecipientType.PRIVATE, "pattern");
        p.shouldMatch(
                "§#ddcc99ff\uDAFF\uDFFC\uE007\uDAFF\uDFFF\uE002\uDAFF\uDFFE §#e8c00cff§oShadowCat§#ddcc99ff \uE003 §#e8c00cff§oShadowCat§r§#e8c00cff§[1]:§#ddcc99ff §fHi ");
    }

    @Test
    public void RecipientType_SHOUT_pattern() {
        PatternTester p = new PatternTester(RecipientType.SHOUT, "pattern");
        p.shouldMatch(
                "§#bd45ffff\uDAFF\uDFFC\uE015\uDAFF\uDFFF\uE002\uDAFF\uDFFE §oShadowCat§r§#bd45ffff \uE060\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE056\uDAFF\uDFFF\uE062\uDAFF\uDFEC§0\uE00D\uE000\uE026\uDB00\uDC02§#bd45ffff shouts: §#fad9f7ffo/");
        p.shouldMatch(
                "§#bd45ffff\uDAFF\uDFFC\uE015\uDAFF\uDFFF\uE002\uDAFF\uDFFE CBI2004 \uE060\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE051\uDAFF\uDFFF\uE062\uDAFF\uDFEE§0\uE000\uE012\uE021\uDB00\uDC02§#bd45ffff shouts: §#fad9f7ffAeq recruit AS raider or join notg\n§#bd45ffff\uDAFF\uDFFC\uE001\uDB00\uDC06 §#fad9f7ffas pf or invite me as pf we got 2ppl rn. /msg CBI2004 if\n§#bd45ffff\uDAFF\uDFFC\uE001\uDB00\uDC06 §#fad9f7ffinterested");
    }

    @Test
    public void RecipientType_PETS_pattern() {
        PatternTester p = new PatternTester(RecipientType.PETS, "pattern");
        p.shouldMatch("§6\uDAFF\uDFFC\uE016\uDAFF\uDFFF\uE002\uDAFF\uDFFE Duck: §#ffdd99ff§oquack");
        p.shouldMatch("§6\uDAFF\uDFFC\uE001\uDB00\uDC06 §oCosmo§r§6: §#ffdd99ff§obreezy squeak");
        p.shouldMatch(
                "§6\uDAFF\uDFFC\uE016\uDAFF\uDFFF\uE002\uDAFF\uDFFE §oHanafubuki§r§6: §#ffdd99ffThose grooks look awfully... tempting.");
    }

    @Test
    public void RecipientType_BOMB_BELL_pattern() {
        PatternTester p = new PatternTester(RecipientType.BOMB_BELL, "pattern");
        p.shouldMatch(
                "§#fddd5cff\uDAFF\uDFFC\uE01E\uDAFF\uDFFF\uE002\uDAFF\uDFFE FoXr8 has thrown a §#f3e6b2ffCombat Experience Bomb§#fddd5cff on §#f3e6b2ff§nAS14");
        p.shouldMatch(
                "§#fddd5cff\uDAFF\uDFFC\uE001\uDB00\uDC06 _Smm has thrown a §#f3e6b2ffProfession Speed Bomb§#fddd5cff on §#f3e6b2ff§nAS13");
    }

    @Test
    public void RecipientType_BOMB_pattern() {
        PatternTester p = new PatternTester(RecipientType.BOMB, "pattern");
        p.shouldMatch(
                "§#a0c84bff\uDAFF\uDFFC\uE014\uDAFF\uDFFF\uE002\uDAFF\uDFFE §#ffd750ffBritishLesbian§#a0c84bff Profession Speed Bomb has expired!\n\uDAFF\uDFFC\uE001\uDB00\uDC06 Get your own bombs at §#ffd750ff§n§[1]wynncraft.com/store");
        p.shouldMatch("§#a0c84bff\uDAFF\uDFFC\uE014\uDAFF\uDFFF\uE002\uDAFF\uDFFE \uDB00\uDC4C§lProfession Speed Bomb");
        p.shouldMatch(
                "§#a0c84bff\uDAFF\uDFFC\uE014\uDAFF\uDFFF\uE002\uDAFF\uDFFE Flyxdre has gotten a §#dd55ffffFuturistic Relik§#a0c84bff from their crate!\n\uDAFF\uDFFC\uE001\uDB00\uDC06 Get your own at §#ffd750ff§[1]wynncraft.com/store§#a0c84bff or type §#ffd750ff§[2]/store");
    }

    @Test
    public void RecipientType_WORLD_EVENT_pattern() {
        PatternTester p = new PatternTester(RecipientType.WORLD_EVENT, "pattern");
        p.shouldMatch("§#00bdbfff\uDAFF\uDFFC\uE00D\uDAFF\uDFFF\uE002\uDAFF\uDFFE You are now within the event radius");
        p.shouldMatch("§#00bdbfff\uDAFF\uDFFC\uE001\uDB00\uDC06 Create a party to play with others");
        p.shouldMatch(
                "§#00bdbfff\uDAFF\uDFFC\uE001\uDB00\uDC06 \uDB00\uDC78\uE060\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE062\uDAFF\uDFBE§0\uE016\uE00E\uE011\uE00B\uE003 \uE004\uE015\uE004\uE00D\uE013\uDB00\uDC02");
        p.shouldMatch("§#00bdbfff\uDAFF\uDFFC\uE001\uDB00\uDC06 \uDB00\uDC72§fEvent Completed");
        // The completed message contains empty ones (just the prefix)
        p.shouldMatch("§#00bdbfff\uDAFF\uDFFC\uE001\uDB00\uDC06 ");
    }

    @Test
    public void RecipientType_SYSTEM_INFO_pattern() {
        PatternTester p = new PatternTester(RecipientType.SYSTEM_INFO, "pattern");
        p.shouldMatch(
                "§#a0aec0ff\uDAFF\uDFFC\uE01B\uDAFF\uDFFF\uE002\uDAFF\uDFFE §#da43e8ff&lFestival of the Heroes:§#a0aec0ff §#deabebffGrab 3 free Gilded Heroes\n§#a0aec0ff\uDAFF\uDFFC\uE001\uDB00\uDC06 §#deabebffCrates on our store at §#5198fcff&n§[1]wynncraft.com/store!§#deabebff The festival\n§#a0aec0ff\uDAFF\uDFFC\uE001\uDB00\uDC06 §#deabebffcloses its doors in §#da43e8ff15 days.");
    }

    @Test
    public void RecipientType_MERCHANT_pattern() {
        PatternTester p = new PatternTester(RecipientType.MERCHANT, "pattern");
        p.shouldMatch(
                "§5\uDAFF\uDFFC\uE00A\uDAFF\uDFFF\uE002\uDAFF\uDFFE Party Finder:§d Hey Flyxdre, over here! Join the §bNest of the\n§5\uDAFF\uDFFC\uE001\uDB00\uDC06 §bGrootslangs§d queue and match up with §e2§d other players!");
        p.shouldMatch(
                "§5\uDAFF\uDFFC\uE00A\uDAFF\uDFFF\uE002\uDAFF\uDFFE Blacksmith: §dYou have sold §51 item&d for §a3²");
    }

    @Test
    public void RecipientType_ERROR_OR_WARNING_pattern() {
        PatternTester p = new PatternTester(RecipientType.ERROR_OR_WARNING, "pattern");
        p.shouldMatch(
                "§4\uDAFF\uDFFC\uE008\uDAFF\uDFFF\uE002\uDAFF\uDFFE Sorry, you can't teleport... Try moving away from blocks.");
    }

    @Test
    public void RecipientType_COMMAND_pattern() {
        PatternTester p = new PatternTester(RecipientType.COMMAND, "pattern");
        p.shouldMatch(
                "§a\uDAFF\uDFFC\uE008\uDAFF\uDFFF\uE002\uDAFF\uDFFE You can no longer see level 100 popups in game!");
    }

    @Test
    public void RecipientType_MOUNT_pattern() {
        PatternTester p = new PatternTester(RecipientType.MOUNT, "pattern");
        p.shouldMatch(
                "§#8f663dff\uDAFF\uDFFC\uE01F\uDAFF\uDFFF\uE002\uDAFF\uDFFE You have destroyed the item used to summon your mount.");
    }

    @Test
    public void RuneAnnotator_RUNE_PATTERN() {
        PatternTester p = new PatternTester(RuneAnnotator.class, "RUNE_PATTERN");
        p.shouldMatch("\uDAFC\uDC00§#b0f3fcffAz Rune\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#fdb9feffNii Rune\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#bacefbffUth Rune\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#b8fcb3ffTol Rune\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§#ffd39effEk Rune\uDAFC\uDC00");
    }

    @Test
    public void ShamanTotemLabelParser_SHAMAN_TOTEM_PATTERN() {
        PatternTester p = new PatternTester(ShamanTotemLabelParser.class, "SHAMAN_TOTEM_PATTERN");
        // Timer only
        p.shouldMatch("§bShadowCat117's §7Totem\n §d\uE01F §77s");
        // Timer + regen
        p.shouldMatch("§bShadowCat117's §7Totem\n§c+1644❤§7/s §d\uE01F §753s");
        // Timer + summons attack speed
        p.shouldMatch("§bShadowCat117's §7Totem\n§e\uE013 §71s §d\uE01F §749s");
        // Timer + transfused
        p.shouldMatch("§bShadowCat117's §7Totem\n§4\uE020 §72 §d\uE01F §749s");
        // Timer + transfused + poison
        p.shouldMatch("§bShadowCat117's §7Totem\n§4\uE020 §72 §5\uE011 §763.1k §d\uE01F §749s");
        // Timer + poison + regen
        p.shouldMatch("§bShadowCat117's §7Totem\n§c+1644❤§7/s §5\uE011 §763.1k §d\uE01F §753s");
        // Timer + regen + summons attack speed
        p.shouldMatch("§bShadowCat117's §7Totem\n§c+986❤§7/s §e\uE013 §71s §d\uE01F §750s");
    }

    @Test
    public void SkillPointAnnotator_SKILL_POINT_PATTERN() {
        PatternTester p = new PatternTester(SkillPointAnnotator.class, "SKILL_POINT_PATTERN");
        p.shouldMatch("\uDB00\uDC07§dUpgrade your §2\uE001 Strength§d skill");
        p.shouldMatch("\uDB00\uDC06§dUpgrade your §e\uE003 Dexterity§d skill");
        p.shouldMatch("\uDB00\uDC00§dUpgrade your §b\uE004 Intelligence§d skill");
        p.shouldMatch("\uDB00\uDC09§dUpgrade your §c\uE002 Defence§d skill");
        p.shouldMatch("\uDB00\uDC0F§dUpgrade your §f\uE000 Agility§d skill");
    }

    @Test
    public void SkillPointAnnotator_LORE_PATTERN() {
        PatternTester p = new PatternTester(SkillPointAnnotator.class, "LORE_PATTERN");
        p.shouldMatch("\uDB00\uDC03§7116 points§r\uDB00\uDC10       \uDB00\uDC10§6117 points");
        p.shouldMatch("\uDB00\uDC03§7110 points§r\uDB00\uDC10       \uDB00\uDC10§6111 points");
        p.shouldMatch("\uDB00\uDC06§798 points§r\uDB00\uDC13       \uDB00\uDC13§699 points");
        p.shouldMatch("\uDB00\uDC03§7162 points§r\uDB00\uDC10       \uDB00\uDC10§6163 points");
        p.shouldMatch("\uDB00\uDC06§790 points§r\uDB00\uDC13       \uDB00\uDC13§691 points");
        p.shouldMatch("\uDB00\uDC03§7-29 points§r\uDB00\uDC10       \uDB00\uDC10§6-28 points");
    }

    @Test
    public void SkillPointAnnotator_MODIFIED_GEAR_PATTERN() {
        PatternTester p = new PatternTester(SkillPointAnnotator.class, "MODIFIED_GEAR_PATTERN");
        p.shouldMatch("\uDB00\uDC0D§b*§8 Modified by your gear (+4)");
        p.shouldMatch("\uDB00\uDC10§b*§8 Modified by your gear (0)");
        p.shouldMatch("\uDB00\uDC10§b*§8 Modified by your gear (-5)");
    }

    @Test
    public void SpellCastSegmentMatcher_SPELL_REGEX() {
        PatternTester p = new PatternTester(SpellCastSegmentMatcher.class, "SPELL_REGEX");
        p.shouldMatch("\uDAFF\uDFCEIce Snake Cast! -30 \uE531\uDAFF\uDFCE");
        p.shouldMatch("\uDAFF\uDFD5Meteor Cast! -69 \uE531\uDAFF\uDFD4");
        p.shouldMatch("\uDAFF\uDFD1Teleport Cast! -15 \uE531\uDAFF\uDFD1");
        p.shouldMatch("\uDAFF\uDFDAHeal Cast! -34 \uE531\uDAFF\uDFDA");
        p.shouldMatch("\uDAFF\uDFC1Charge Cast! -12 \uE531 -1138 \uE530\uDAFF\uDFC1");
    }

    @Test
    public void TerritoryUpgradeAnnotator_TERRITORY_UPGRADE_PATTERN() {
        PatternTester p = new PatternTester(TerritoryUpgradeAnnotator.class, "TERRITORY_UPGRADE_PATTERN");
        p.shouldMatch("§6§lDamage §7[Lv. 10]");
        p.shouldMatch("§d§lEmerald Rate §7[Lv. 2]");
        p.shouldMatch("§d§lTower Aura §7[Lv. 3]§8 (Max)");
        p.shouldMatch("§d§lEmerald Seeking §7[Lv. 5]§8 (Max)");
    }

    @Test
    public void TomeAnnotator_TOME_PATTERN() {
        PatternTester p = new PatternTester(TomeAnnotator.class, "TOME_PATTERN");
        p.shouldMatch("\uDAFC\uDC00§bBrute's Tome of Allegiance\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§cSyndicate's Tome of Care I\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§bTome of Combat Mastery\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§cNimble Tome of Combat Mastery III\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§cSurefooted Tome of the Marathon I\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§cClouded Tome of Defensive Mastery II\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§5Everlasting Tome of Defensive Mastery II\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§cEphemeral Tome of Mysticism II\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§5Pegasus' Tome of Mysticism II\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§5Tome of Remedial Expertise III\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§5Everlasting Tome of Defensive Mastery II\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§bTome of Defensive Mastery\uDAFC\uDC00");
    }

    @Test
    public void TradeMarketModel_PRICE_CHECK_BID_PATTERN() {
        PatternTester p = new PatternTester(TradeMarketModel.class, "PRICE_CHECK_BID_PATTERN");
        p.shouldMatch("§7Highest Buy Offer: §f806 §8(12²½ 38²)");
    }

    @Test
    public void TradeMarketModel_PRICE_CHECK_ASK_PATTERN() {
        PatternTester p = new PatternTester(TradeMarketModel.class, "PRICE_CHECK_ASK_PATTERN");
        p.shouldMatch("§7Cheapest Sell Offer: §f806 §8(12²½ 38²)");
    }

    @Test
    public void TradeMarketModel_PRICE_PATTERN() {
        PatternTester p = new PatternTester(TradeMarketModel.class, "PRICE_PATTERN");
        p.shouldMatch("§7 - §f525§7² §8(8²½ 13²)");
        p.shouldMatch("§7 - §f21,111§7² §8(5¼² 9²½ 55²)");
        p.shouldMatch("§7 - §f8 §7x §f127§7² §8(1²½ 63²)");
        p.shouldMatch("§7 - §f308 §7x §f§m16§7§m²§b ✮ 15§3² §8(15²)");
        p.shouldMatch("§7 - §f308 §7x §f§m16§7§m²§b ✮ 15§3² §8(15²)");
    }

    @Test
    public void TradeMarketModel_SELL_ITEM_NAME_PATTERN() {
        PatternTester p = new PatternTester(TradeMarketModel.class, "SELL_ITEM_NAME_PATTERN");
        // Regular items
        p.shouldMatch("\uDAFC\uDC00§bTorrential Tide\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§bX-PM4 Deadlock\uDAFC\uDC00");
        // Items without ITEM_NAME_MARKER
        p.shouldMatch("§#82eff4ffAbility Shard");
        p.shouldMatch("§4Broken Galleon'sÀÀÀGraveyard Key");
        // Items without color code
        p.shouldMatch("\uDAFC\uDC00Wyvern Reins\uDAFC\uDC00");
    }

    @Test
    public void WynnItemParser_BLACK_BANNER_TEXT_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "BLACK_BANNER_TEXT_PATTERN");
        p.shouldFind("§0Set name§7 2/5", 1);
        p.shouldFind("§0Set§b banner §0Name§7 1/3", 2);
    }

    @Test
    public void WynnItemParser_CLASS_REQ_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "CLASS_REQ_PATTERN");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Class Type\uDAFF\uDFC4\uDB00\uDC53§7Mage/Dark Wizard");
        p.shouldMatch("§f\uE007\uDAFF\uDFFF Class Type\uDAFF\uDFC4\uDB00\uDC5A§7Shaman/Skyseer");
        p.shouldMatch("§f\uE007\uDAFF\uDFFF Class Type\uDAFF\uDFC4\uDB00\uDC44§7Assassin/Ninja");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Class Type\uDAFF\uDFC4\uDB00\uDC49§7Warrior/Knight");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Class Type\uDAFF\uDFC4\uDB00\uDC44§7Archer/Hunter");
    }

    @Test
    public void WynnItemParser_COMMUNITY_EVENT_WINNER_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "COMMUNITY_EVENT_WINNER_PATTERN");
        p.shouldMatch(
                "§f\uDB00\uDC0C§7\uE060\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE044\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE048\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE062\uDAFF\uDF82§0\uE002\uE00E\uE00C\uE00C\uE014\uE00D\uE008\uE013\uE018 \uE004\uE015\uE004\uE00D\uE013 \uE016\uE008\uE00D\uE00D\uE004\uE011\uDB00\uDC02");
        p.shouldMatch(
                "§f\uDB00\uDC11§7\uE060\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE044\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE048\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE045\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE062\uDAFF\uDF82§0\uE002\uE00E\uE00C\uE00C\uE014\uE00D\uE008\uE013\uE018 \uE004\uE015\uE004\uE00D\uE013 \uE016\uE008\uE00D\uE00D\uE004\uE011\uDB00\uDC02");
    }

    @Test
    public void WynnItemParser_CONSUMABLE_CHARGES_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "CONSUMABLE_CHARGES_PATTERN");
        p.shouldMatch("3/3 Charges");
        p.shouldMatch("1/10 Charges");
        p.shouldNotMatch("3 Charges");
    }

    @Test
    public void WynnItemParser_CONSUMABLE_DURATION_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "CONSUMABLE_DURATION_PATTERN");
        p.shouldMatch("30s Duration");
        p.shouldMatch("2m 10s Duration");
        p.shouldMatch("1h 2m 3s Duration");
        p.shouldNotMatch("2 minutes Duration");
    }

    @Test
    public void WynnItemParser_CONSUMABLE_HEALTH_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "CONSUMABLE_HEALTH_PATTERN");
        p.shouldMatch("§fHealth\uDAFF\uDFE5\uDB00\uDC69§#acfac6ff+8.33/s");
        p.shouldMatch("§fHealth\uDAFF\uDFE5\uDB00\uDC69§#acfac6ff+7.67/s");
        p.shouldMatch("§fHealth\uDAFF\uDFE5\uDB00\uDC58§#acfac6ff+1842.67/s");
    }

    @Test
    public void WynnItemParser_CRAFTED_BY_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "CRAFTED_BY_PATTERN");
        p.shouldMatch("§f\uDB00\uDC0F§#aed4d4ffCrafted by AtaraxiaSeo");
        p.shouldMatch("§f\uDB00\uDC36§#aed4d4ffCrafted by ShadowCat117");
    }

    @Test
    public void WynnItemParser_DPS_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "DPS_PATTERN");
        p.shouldMatch("§#f2c2f2ff330§f DPS");
        p.shouldMatch("§#e0b3e6ff759§f DPS");
        p.shouldMatch("§#cff9f9ff516§f DPS");
        p.shouldMatch("§#e0b3e6ff1,009§f DPS");
        p.shouldMatch("§#e0b3e6ff501§f DPS");
    }

    @Test
    public void WynnItemParser_DURABILITY_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "DURABILITY_PATTERN");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#aed4d4ff\uE01B§7 Durability 163/194");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#aed4d4ff\uE01D§7 Durability 297/328");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#aed4d4ff\uE01A§7 Durability 88/109");
        p.shouldMatch("§8\uE023\uDAFF\uDFF7§#aed4d4ff\uE01B§7 Durability 208/247");
    }

    @Test
    public void WynnItemParser_HEALTH_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "HEALTH_PATTERN");
        p.shouldMatch("§#f2c2f2ff+2,800§f Health");
        p.shouldMatch("§#cff9f9ff+5,135§f Health");
        p.shouldMatch("§#f2c2f2ff+2,870§f Health");
        p.shouldMatch("§#e0b3e6ff+5,230§f Health");
        p.shouldMatch("§#cff9f9ff+425§f Health");
    }

    @Test
    public void WynnItemParser_IDENTIFICATION_STAT_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "IDENTIFICATION_STAT_PATTERN");
        p.shouldMatch("§fDefence\uDAFF\uDFDD\uDB00\uDC73§#acfac6ff+40§f §8\uE023\uDAFF\uDFF7§#00f000ff\uE023");
        p.shouldMatch("§fLife Steal\uDAFF\uDFD5\uDB00\uDC61§#acfac6ff+535/3s§f §8\uE023\uDAFF\uDFF7§#d7fe55ff\uE019");
        p.shouldMatch("§fMana Steal\uDAFF\uDFD1\uDB00\uDC67§#acfac6ff+13/3s§f §8\uE023\uDAFF\uDFF7§#55fefeff\uE023");
        p.shouldMatch("§fHealth\uDAFF\uDFE5\uDB00\uDC68§#acfac6ff+2,730§f §8\uE023\uDAFF\uDFF7§#fee947ff\uE014");
        p.shouldMatch("§fFire Damage\uDAFF\uDFCC\uDB00\uDC6E§#acfac6ff+28%§f §8\uE023\uDAFF\uDFF7§#c2fe55ff\uE01A");
        p.shouldMatch(
                "§fMain Attack Damage\uDAFF\uDFAB\uDB00\uDC6D§#acfac6ff+49%§f §8\uE023\uDAFF\uDFF7§#55fe98ff\uE01E");
        p.shouldMatch("§fHeal Cost\uDAFF\uDFD7\uDB00\uDC78§#faacacff+4§f §8\uE023\uDAFF\uDFF7§#fecb63ff\uE010");
        p.shouldMatch("§fStrength\uDAFF\uDFDA\uDB00\uDC95§#acfac6ff+2");
        p.shouldMatch("§fDexterity\uDAFF\uDFD7\uDB00\uDC95§#acfac6ff+2");
        p.shouldMatch("§fIntelligence\uDAFF\uDFCD\uDB00\uDC95§#acfac6ff+2");
        p.shouldMatch("§fDefence\uDAFF\uDFDD\uDB00\uDC95§#acfac6ff+2");
        p.shouldMatch("§fAgility\uDAFF\uDFE6\uDB00\uDC95§#acfac6ff+2");
        p.shouldMatch("§fDexterity\uDAFF\uDFD7\uDB00\uDC86§#acfac6ff+37§f §8\uDAFF\uDFFC");
    }

    @Test
    public void WynnItemParser_ITEM_ATTACK_SPEED_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "ITEM_ATTACK_SPEED_PATTERN");
        p.shouldMatch("§f\uE007§7 Slow §8(1.5 hits/s)");
        p.shouldMatch("§f\uE007§7 Very Fast §8(3.1 hits/s)");
        p.shouldMatch("§f\uE007§7 Normal §8(2.05 hits/s)");
        p.shouldNotMatch("§f\uE007§7 Slow §8(1x5 hits/s)");
        p.shouldMatch("§f\uE007§7 Slow §8(1.5 hits/s)");
        p.shouldMatch("§f\uE007§7 Fast §8(2.5 hits/s)");
    }

    @Test
    public void WynnItemParser_ITEM_DAMAGE_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "ITEM_DAMAGE_PATTERN");
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §775-105§f \uE001\uDAFF\uDFFF §739-164§f \uE002 §765-138",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE003 §783-143§f \uE004\uDAFF\uDFFF §745-135", 2);
        p.shouldFind("§f\uDB00\uDC02\uDAFF\uDFFF\uE005\uDAFF\uDFFF §73-3§f \uE001\uDAFF\uDFFF §7230-276", 2);
        p.shouldFind("§f\uDB00\uDC02\uDAFF\uDFFF\uE005\uDAFF\uDFFF §730-60§f \uE004\uDAFF\uDFFF §7125-145", 2);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE005\uDAFF\uDFFF §740-50§f \uDAFF\uDFFF\uE000\uDAFF\uDFFF §780-100", 2);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7267-392", 1);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE005\uDAFF\uDFFF §7165-200§f \uDAFF\uDFFF\uE000\uDAFF\uDFFF §755-60§f \uE001\uDAFF\uDFFF §755-60",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE002 §755-60§f \uE003 §755-60§f \uE004\uDAFF\uDFFF §755-60", 3);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE005\uDAFF\uDFFF §766-90§f \uE001\uDAFF\uDFFF §774-139§f \uE002 §7170-310",
                3);
        p.shouldFind("§f\uE003§r§f §7215-343", 1);
    }

    @Test
    public void WynnItemParser_ITEM_DEFENCE_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "ITEM_DEFENCE_PATTERN");
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7-100\uDB00\uDC09 §f\uE001\uDAFF\uDFFF §7+115\uDB00\uDC05 §f\uE002 §7-148\uDB00\uDC04",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7+177\uDB00\uDC06\uDB00\uDC28\uDB00\uDC28", 1);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7+125\uDB00\uDC09 §f\uE002 §7-27\uDB00\uDC0A §f\uE003 §7+293\uDB00\uDC04",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE001\uDAFF\uDFFF §7-175\uDB00\uDC09 §f\uE003 §7+125\uDB00\uDC04\uDB00\uDC2A", 2);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7+70\uDB00\uDC0C §f\uE001\uDAFF\uDFFF §7+100\uDB00\uDC04 §f\uE002 §7-220\uDB00\uDC04",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE002 §7+70\uDB00\uDC0A\uDB00\uDC28\uDB00\uDC28", 1);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7-75\uDB00\uDC0B\uDB00\uDC28\uDB00\uDC28", 1);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7-200\uDB00\uDC08 §f\uE001\uDAFF\uDFFF §7-200\uDB00\uDC04 §f\uE002 §7-200\uDB00\uDC04",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7-200\uDB00\uDC08 §f\uE004\uDAFF\uDFFF §7-200\uDB00\uDC04\uDB00\uDC2A", 2);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7+75\uDB00\uDC0D §f\uE001\uDAFF\uDFFF §7+225\uDB00\uDC04 §f\uE002 §7+116\uDB00\uDC06",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7+90\uDB00\uDC0C §f\uE004\uDAFF\uDFFF §7+185\uDB00\uDC04\uDB00\uDC2A", 2);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7-175\uDB00\uDC0A §f\uE001\uDAFF\uDFFF §7+85\uDB00\uDC09 §f\uE002 §7+278\uDB00\uDC04",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7-125\uDB00\uDC09 §f\uE004\uDAFF\uDFFF §7+150\uDB00\uDC04\uDB00\uDC2A", 2);
        p.shouldFind(
                "§f\uDB00\uDC02\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7+100\uDB00\uDC08 §f\uE001\uDAFF\uDFFF §7+50\uDB00\uDC08 §f\uE002 §7+100\uDB00\uDC04",
                3);
        p.shouldFind("§f\uDB00\uDC02\uE003 §7+75\uDB00\uDC0A §f\uE004\uDAFF\uDFFF §7+75\uDB00\uDC06\uDB00\uDC28", 2);
    }

    @Test
    public void WynnItemParser_LORE_PAGE_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "LORE_PAGE_PATTERN");
        p.shouldMatch("§7Elemental Defences");
        p.shouldMatch(
                "§f\uDAFF\uDFFF\uE000\uDAFF\uDFFF §7+70\uDB00\uDC0C §f\uE001\uDAFF\uDFFF §7+100\uDB00\uDC04 §f\uE002 §7-220\uDB00\uDC04");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC8C§796");
        p.shouldMatch("§f\uE001\uDAFF\uDFFF §7-175\uDB00\uDC09 §f\uE002 §7-23\uDB00\uDC09 §f\uE003 §7+195\uDB00\uDC04");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC94§7100");
    }

    @Test
    public void WynnItemParser_LORE_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "LORE_PATTERN");
        p.shouldMatch("§f\uDB00\uDC31§8§oWell well well if it isn't the");
        p.shouldMatch("§f\uDB00\uDC25§8§oconsequences of my own actions");
    }

    @Test
    public void WynnItemParser_MAJOR_ID_DESCRIPTION_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "MAJOR_ID_DESCRIPTION_PATTERN");
        p.shouldMatch("§7increased by 50%.");
        p.shouldMatch("§6+50%§7.");
        p.shouldMatch("§c\uE002-60%§7.");
        p.shouldMatch("§#00f000ffall elements§7.");
        p.shouldMatch("§2\uE001+10%§7, and §c\uE002+60%§7, but further");
        p.shouldNotMatch("");
        p.shouldNotMatch("§f\uDB00\uDC25§#e0b3e6ff\uE000");
        p.shouldNotMatch("§#ffea80ff\uE000");
    }

    @Test
    public void WynnItemParser_MAJOR_ID_HEADER_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "MAJOR_ID_HEADER_PATTERN");
        p.shouldMatch("§#f2c2c2ff\uE000\uDB00\uDC02Uncertainty Principle: ");
        p.shouldNotMatch("§#f2c2c2ff\uE000\uDB00\uDC02Missing colon");
        p.shouldNotMatch("§#f2c2c2ffEntropy: §7Description");
        p.shouldMatch("§#f2c2c2ff\uE000\uDB00\uDC02Entropy: §7Meteor's speed is");
        p.shouldMatch("§#f2c2c2ff\uE000\uDB00\uDC02Lockdown: §7Meteor will snap");
        p.shouldMatch("§#f2c2c2ff\uE000\uDB00\uDC02Self-sufficient: §7Powder");
        p.shouldMatch("§#c2f2f2ff\uE000\uDB00\uDC02Magnet: §7Pulls items dropped");
    }

    @Test
    public void WynnItemParser_MIN_LEVEL_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "MIN_LEVEL_PATTERN");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC96§798");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC91§7104");
        p.shouldMatch("§f\uE007\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC75§7120");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC8C§796");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Combat Level\uDAFF\uDFBB\uDB00\uDC94§7100");
    }

    @Test
    public void WynnItemParser_POWDER_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "POWDER_PATTERN");
        p.shouldMatch("§f\uE002\uDAFF\uDFFF §eThunder IV\uDB00\uDC0A §f\uE002\uDAFF\uDFFF §eThunder IV\uDB00\uDC06");
        p.shouldMatch("§f\uE002\uDAFF\uDFFF §eThunder IV\uDB00\uDC0A\uDB00\uDC46");
        p.shouldMatch("§f\uE003\uDAFF\uDFFF §bWater V\uDB00\uDC19 §f\uE003\uDAFF\uDFFF §bWater V\uDB00\uDC15");
        p.shouldMatch("§f\uE003\uDAFF\uDFFF §bWater V\uDB00\uDC19\uDB00\uDC46");
        p.shouldMatch("§f\uE002\uDAFF\uDFFF §eThunder V\uDB00\uDC0E §f\uE002\uDAFF\uDFFF §eThunder V\uDB00\uDC0A");
    }

    @Test
    public void WynnItemParser_POWDER_TITLE_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "POWDER_TITLE_PATTERN");
        p.shouldMatch(
                "§#e0b3e6ff\uE060\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03A\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE062\uDAFF\uDFAC§0\uE00F\uE00E\uE016\uE003\uE004\uE011 \uE012\uE00E\uE002\uE00A\uE004\uE013\uE012\uDB00\uDC02§f\uDAFF\uDFAA\uDB00\uDC7E§70/3");
        p.shouldMatch(
                "§#e0b3e6ff\uE060\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03A\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE062\uDAFF\uDFAC§0\uE00F\uE00E\uE016\uE003\uE004\uE011 \uE012\uE00E\uE002\uE00A\uE004\uE013\uE012\uDB00\uDC02§f\uDAFF\uDFAA\uDB00\uDC7E§70/2");
        p.shouldMatch(
                "§#e0b3e6ff\uE060\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03A\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE062\uDAFF\uDFAC§0\uE00F\uE00E\uE016\uE003\uE004\uE011 \uE012\uE00E\uE002\uE00A\uE004\uE013\uE012\uDB00\uDC02§f\uDAFF\uDFAA\uDB00\uDC7D§70/4");
        p.shouldMatch(
                "§#e0b3e6ff\uE060\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03A\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE062\uDAFF\uDFAC§0\uE00F\uE00E\uE016\uE003\uE004\uE011 \uE012\uE00E\uE002\uE00A\uE004\uE013\uE012\uDB00\uDC02§f\uDAFF\uDFAA\uDB00\uDC7E§70/5");
        p.shouldMatch(
                "§#e0b3e6ff\uE060\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE03A\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE062\uDAFF\uDFAC§0\uE00F\uE00E\uE016\uE003\uE004\uE011 \uE012\uE00E\uE002\uE00A\uE004\uE013\uE012\uDB00\uDC02§f\uDAFF\uDFAA\uDB00\uDC87§73/3");
    }

    @Test
    public void WynnItemParser_PROFESSION_TIER_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "PROFESSION_TIER_PATTERN");
        p.shouldMatch(
                "§f\uDB00\uDC26§8\uE060\uDB3F\uDFFF\uE001\uDB3F\uDFFF\uE001\uDB3F\uDFFF\uE001\uDB3F\uDFFF\uE062\uDB3F\uDFE9§0\uE000\uE000\uE000\uDB00\uDC02§8\uDB00\uDC01§#7dc97dff\uE060\uDB3F\uDFFF\uE038\uDB3F\uDFFF\uE03D\uDB3F\uDFFF\uE036\uDB3F\uDFFF\uE041\uDB3F\uDFFF\uE034\uDB3F\uDFFF\uE033\uDB3F\uDFFF\uE038\uDB3F\uDFFF\uE034\uDB3F\uDFFF\uE03D\uDB3F\uDFFF\uE043\uDB3F\uDFFF\uE062\uDB3F\uDFC6§0\uE008\uE00D\uE006\uE011\uE004\uE003\uE008\uE004\uE00D\uE013\uDB00\uDC02");
        p.shouldMatch("§f\uDB00\uDC26§#e6e647ff\uE000\uDB00\uDC02");
        p.shouldMatch("§f\uDB00\uDC26§#e647e6ff\uE000\uE000\uDB00\uDC02");
    }

    @Test
    public void WynnItemParser_QUEST_REQ_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "QUEST_REQ_PATTERN");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Quest\uDAFF\uDFDC\uDB00\uDC3F§7The Qira Hive §8(Lv. 80)");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Quest\uDAFF\uDFDC\uDB00\uDC32§7The Order...Grook §8(Lv. 59)");
        p.shouldMatch("§f\uE006\uDAFF\uDFFF Quest\uDAFF\uDFDC\uDB00\uDC2C§7Tower of Ascension §8(Lv. 40)");
    }

    @Test
    public void WynnItemParser_REROLL_EXTRACT_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "REROLL_EXTRACT_PATTERN");
        p.shouldFind("§d\uE060\uE051\uE062", 1);
        p.shouldFind("\uE060\uE051\uE052\uE062 \uE060\uE053\uE062", 2);
    }

    @Test
    public void WynnItemParser_REROLL_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "REROLL_PATTERN");
        p.shouldMatch(
                "§f\uDB00\uDC8F§#c2f2f2ff\uE060\uDAFF\uDFFF\uE053\uDAFF\uDFFF\uE062\uDAFF\uDFF8§0\uE023\uDB00\uDC02§#c2f2f2ff\uDAFF\uDFFF\uE005§f\uDAFF\uDFF6\uF005");
        p.shouldMatch(
                "§f\uDB00\uDC99§#f2c2c2ff\uE060\uDAFF\uDFFF\uE052\uDAFF\uDFFF\uE062\uDAFF\uDFF8§0\uE022\uDB00\uDC02§#f2c2c2ff\uDAFF\uDFFF\uE005§f\uDAFF\uDFF6\uF005");
        p.shouldMatch(
                "§f\uDB00\uDC83§#fff2b3ff\uE060\uDAFF\uDFFF\uE054\uDAFF\uDFFF\uE062\uDAFF\uDFF8§0\uE024\uDB00\uDC02§#fff2b3ff\uDAFF\uDFFF\uE005§f\uDAFF\uDFF6\uF005");
        p.shouldMatch(
                "§f\uDB00\uDCAD§#e0b3e6ff\uE060\uDAFF\uDFFF\uE055\uDAFF\uDFFF\uE062\uDAFF\uDFF8§0\uE025\uDB00\uDC02§#e0b3e6ff\uDAFF\uDFFF\uE005§f\uDAFF\uDFF6\uF005");
    }

    @Test
    public void WynnItemParser_SET_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "SET_PATTERN");
        p.shouldMatch(
                "§b\uE060\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE062\uDAFF\uDFEC§0\uE012\uE004\uE013\uDB00\uDC02§#cff9f9ff\uDAFF\uDFFF\uE060\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE037\uDAFF\uDFFF\uE062\uDAFF\uDFE0§0\uE00C\uE00E\uE011\uE00F\uE007\uDB00\uDC02§#cff9f9ff\uDAFF\uDFC9\uDB00\uDC89§70/8");
        p.shouldMatch(
                "§d\uE060\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE062\uDAFF\uDFEC§0\uE012\uE004\uE013\uDB00\uDC02§#f2c2f2ff\uDAFF\uDFFF\uE060\uDAFF\uDFFF\uE037\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE062\uDAFF\uDFE0§0\uE007\uE00E\uE011\uE012\uE004\uDB00\uDC02§#f2c2f2ff\uDAFF\uDFC9\uDB00\uDC8B§70/2");
    }

    @Test
    public void WynnItemParser_SHINY_STAT_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "SHINY_STAT_PATTERN");
        p.shouldMatch(
                "§f\uE04F\uDAFF\uDFFF§#e0b3e6ff Mobs Killed\uDAFF\uDFC4\uDB00\uDC75§f12,458§#e0b3e6ff\uDB00\uDC00");
        p.shouldMatch("§f\uE04F\uDAFF\uDFFF§#e0b3e6ff Wars Won\uDAFF\uDFCB\uDB00\uDCA3§f0§#e0b3e6ff\uDB00\uDC00");
        p.shouldMatch(
                "§f\uE04F\uDAFF\uDFFF§#c2f2f2ff Deaths\uDAFF\uDFD7\uDB00\uDC88§f0§#c2f2f2ff \uE060\uDAFF\uDFFF\uE051\uDAFF\uDFFF\uE062\uDAFF\uDFFA§0\uE021\uDB00\uDC02§#c2f2f2ff\uDAFF\uDFFF\uE005§f\uDAFF\uDFF6\uF005");
    }

    @Test
    public void WynnItemParser_SKILL_REQ_PART_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "SKILL_REQ_PART_PATTERN");
        p.shouldFind(
                "§f\uDB00\uDC00\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff40§f\uDB00\uDC04\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff70§f\uDB00\uDC04\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07",
                5);
        p.shouldFind(
                "§f\uDB00\uDC06\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC03\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff115§f\uDB00\uDC03\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07",
                5);
    }

    @Test
    public void WynnItemParser_SKILL_REQ_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "SKILL_REQ_PATTERN");
        p.shouldMatch(
                "§f\uDB00\uDC00\uDB00\uDC08\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC08\uDB00\uDC08\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC08\uDB00\uDC08\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC08\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff110§f\uDB00\uDC04\uDB00\uDC08\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC08");
        p.shouldMatch(
                "§f\uDB00\uDC00\uDB00\uDC05\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff45§f\uDB00\uDC05\uDB00\uDC05\uE007\uDAFF\uDFFF\uDB00\uDC03§#faacacff45§f\uDB00\uDC05\uDB00\uDC05\uE007\uDAFF\uDFFF\uDB00\uDC03§#faacacff45§f\uDB00\uDC05\uDB00\uDC05\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff45§f\uDB00\uDC05\uDB00\uDC05\uE007\uDAFF\uDFFF\uDB00\uDC03§#faacacff45§f\uDB00\uDC05");
        p.shouldMatch(
                "§f\uDB00\uDC00\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff40§f\uDB00\uDC04\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff70§f\uDB00\uDC04\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07");
        p.shouldMatch(
                "§f\uDB00\uDC06\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC03\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff115§f\uDB00\uDC03\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07");
        p.shouldMatch(
                "§f\uDB00\uDC00\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff40§f\uDB00\uDC04\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07\uDB00\uDC04\uE006\uDAFF\uDFFF\uDB00\uDC03§#acfac6ff40§f\uDB00\uDC04\uDB00\uDC07\uE005\uDAFF\uDFFF\uDB00\uDC03§80§f\uDB00\uDC07");
    }

    @Test
    public void WynnItemParser_SPECIAL_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "SPECIAL_PATTERN");
        p.shouldMatch("§f\uE001\uDAFF\uDFFF §eChain Lightning\uDAFF\uDFB2\uDB00\uDC7B§7Tier I");
        p.shouldMatch("§f\uE002 §bConcentration\uDAFF\uDFB6\uDB00\uDC75§7Tier III");
    }

    @Test
    public void WynnItemParser_TIER_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "TIER_PATTERN");
        p.shouldMatch(
                "§f\uDB00\uDC26§b\uE060\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE036\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE048\uDAFF\uDFFF\uE062\uDAFF\uDFF8§0\uE00B\uE004\uE006\uE004\uE00D\uE003\uE000\uE011\uE018\uDB00\uDC02§b\uDB00\uDC01§#cff9f9ff\uE060\uDAFF\uDFFF\uE031\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE062\uDAFF\uDFEC§0\uE001\uE00E\uE016\uDB00\uDC02§b\uDB00\uDC01");
        p.shouldMatch(
                "§f\uDB00\uDC26\uE060\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE03E\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFDA§0\uE00D\uE00E\uE011\uE00C\uE000\uE00B\uDB00\uDC02§f\uDB00\uDC01§#e0e0e0ff\uE060\uDAFF\uDFFF\uE046\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE062\uDAFF\uDFE6§0\uE016\uE000\uE00D\uE003\uDB00\uDC02§f\uDB00\uDC01");
        p.shouldMatch(
                "§f\uDB00\uDC26§d\uE060\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE062\uDAFF\uDFE6§0\uE011\uE000\uE011\uE004\uDB00\uDC02§d\uDB00\uDC01§#f2c2f2ff\uE060\uDAFF\uDFFF\uE037\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE062\uDAFF\uDFDA§0\uE007\uE004\uE00B\uE00C\uE004\uE013\uDB00\uDC02§d\uDB00\uDC01");
        p.shouldMatch(
                "§f\uDB00\uDC26§b\uE060\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE036\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE033\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE048\uDAFF\uDFFF\uE062\uDAFF\uDFC8§0\uE00B\uE004\uE006\uE004\uE00D\uE003\uE000\uE011\uE018\uDB00\uDC02§b\uDB00\uDC01§#cff9f9ff\uE060\uDAFF\uDFFF\uE032\uDAFF\uDFFF\uE037\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE03F\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE062\uDAFF\uDFC2§0\uE002\uE007\uE004\uE012\uE013\uE00F\uE00B\uE000\uE013\uE004\uDB00\uDC02§b\uDB00\uDC01");
        p.shouldMatch(
                "§f\uDB00\uDC26§d\uE060\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE062\uDAFF\uDFE6§0\uE011\uE000\uE011\uE004\uDB00\uDC02§d\uDB00\uDC01§#f2c2f2ff\uE060\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE036\uDAFF\uDFFF\uE036\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03D\uDAFF\uDFFF\uE036\uDAFF\uDFFF\uE042\uDAFF\uDFFF\uE062\uDAFF\uDFD0§0\uE00B\uE004\uE006\uE006\uE008\uE00D\uE006\uE012\uDB00\uDC02§d\uDB00\uDC01");
    }

    @Test
    public void WynnItemParser_TOOLTIP_PAGE_PATTERN() {
        PatternTester p = new PatternTester(WynnItemParser.class, "TOOLTIP_PAGE_PATTERN");
        p.shouldFind("§#ffea80ff\uE000", 1);
        p.shouldFind("§#455449ff\uE000\uDB00\uDC04§#ffea80ff\uE000", 2);
        // Page 1
        p.shouldFind(
                "§f\uDB00\uDC32\uDB00\uDC30\uF002\uDAFF\uDF93\uDB00\uDC44§#ffea80ff\uE000\uDB00\uDC04§#455449ff\uE000\uDB00\uDC04\uE000",
                3);
        // Page 2
        p.shouldFind(
                "§f\uDB00\uDC28\uDB00\uDC30\uF002\uDAFF\uDF9D\uDB00\uDC3A§#455449ff\uE000\uDB00\uDC04§#ffea80ff\uE000\uDB00\uDC04§#455449ff\uE000",
                3);
        // Page 3
        p.shouldFind(
                "§f\uDB00\uDC2B\uDB00\uDC30\uF002\uDAFF\uDF9A\uDB00\uDC3D§#455449ff\uE000\uDB00\uDC04\uE000\uDB00\uDC04§#ffea80ff\uE000",
                3);
    }

    @Test
    public void RaidModel_RAID_BUFF_PATTERN() {
        PatternTester p = new PatternTester(RaidModel.class, "RAID_CHOOSE_BUFF_PATTERN");
        p.shouldMatch(
                "§#d6401eff\uE009\uE002 §#fa7f63ffDanzxms§#d6401eff has chosen the §#fa7f63ffStonewalker III§#d6401eff buff!");
    }

    @Test
    public void WarTowerBar_TOWER_BAR_PATTERN() {
        PatternTester p = new PatternTester(WarTowerBar.class, "TOWER_BAR_PATTERN");
        p.shouldMatch("§3[SEPC] §bEfilim South Plains Tower§7 - §4❤ 390000§7 (§610.0%§7) - §c☠ 1300-1949§7 (§b0.5x§7)");
    }

    @Test
    public void GearModel_GEAR_PATTERN() {
        PatternTester p = new PatternTester(GearModel.class, "GEAR_PATTERN");

        // Unidentified
        p.shouldMatch("\uDAFC\uDC00§f\uE008\uDB00\uDC02§cRenda Langit\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§f\uE008\uDB00\uDC02§5Shiny Lament\uDAFC\uDC00");

        // Identified
        p.shouldMatch("\uDAFC\uDC00§5Warp\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§5Shiny Divzer\uDAFC\uDC00");
        p.shouldMatch("\uDAFC\uDC00§dAnamnesis\uDAFC\uDC00");
    }

    @Test
    public void CharacterAnnotator_CHARACTER_MENU_CLASS_PATTERN() {
        PatternTester p = new PatternTester(CharacterAnnotator.class, "CHARACTER_MENU_CLASS_PATTERN");

        p.shouldMatch("§6- §7Class: §fMage'"); // Mage
        p.shouldMatch("§6- §7Class: §fHunter"); // Hunter
        p.shouldMatch("§6- §7Class: §fSkyseer"); // Skyseer
        p.shouldMatch("§6- §7Class: §fKnight"); // Knight
        p.shouldMatch("§6- §7Class: §fNinja"); // Ninja
        p.shouldMatch("§6- §7Class: §b\uE083§7 §fArcher"); // Ultimate Ironman Archer
        p.shouldMatch("§6- §7Class: §5\uE028§7 §fDark Wizard"); // Hunted Dark Wizard
        p.shouldMatch("§6- §7Class: §6\uE029§7 §fShaman"); // Ironman Shaman
        p.shouldMatch("§6- §7Class: §c\uE027§7 §fAssassin"); // Hardcore Assassin
        p.shouldMatch("§6- §7Class: §3\uE026§7 §fWarrior"); // Craftsman Warrior
        p.shouldMatch("§6- §7Class: §c\uE027§b\uE083§3\uE026§5\uE028§7 §fArcher"); // HUICH Archer
    }

    @Test
    public void CharacterAnnotator_CHARACTER_MENU_LEVEL_PATTERN() {
        PatternTester p = new PatternTester(CharacterAnnotator.class, "CHARACTER_MENU_LEVEL_PATTERN");

        p.shouldMatch("§6- §7Level: §f106§7 §8(0%)");
        p.shouldMatch("§6- §7Level: §f105§7 §8(3.14%)");
        p.shouldMatch("§6- §7Level: §f12§7 §8(40.54%)");
        p.shouldMatch("§6- §7Level: §f1§7 §8(0.67%)");
    }

    @Test
    public void NpcLabelParser_NPC_LABEL_PATTERN() {
        PatternTester p = new PatternTester(NpcLabelParser.class, "NPC_LABEL_PATTERN");

        p.shouldMatch("§f\uE000\n§dArmour Merchant\n§7NPC");
        p.shouldMatch("§f\uE002\n§dBlacksmith\n§7Sell and repair items");
        p.shouldMatch("§f\uE001\n§dEmerald Merchant\n§7NPC");
        p.shouldMatch("§f\uE003\n§dItem Identifier\n§7NPC");
        p.shouldMatch("§f\uE000\n§dLiquid Merchant\n§7NPC");
        p.shouldMatch("§f\uE000\n§dPotion Merchant\n§7NPC");
        p.shouldMatch("§f\uE004\n§dPowder Master\n§7NPC");
        p.shouldMatch("§f\uE000\n§dScroll Merchant\n§7NPC");
        p.shouldMatch("§f\uE000\n§dTool Merchant\n§7NPC");
        p.shouldMatch("§f\uE000\n§dWeapon Merchant\n§7NPC");
        p.shouldMatch("§f\uE008\n§cTrade Market§f\n§7Buy & sell items\non the market");
    }

    @Test
    public void StyledTextUtils_NICKNAME_PATTERN() {
        PatternTester p = new PatternTester(StyledTextUtils.class, "NICKNAME_PATTERN");

        p.shouldMatch("§fbol§7's real username is §fbolyai");
        p.shouldMatch("§fbol's§7 real username is §fbolyai");
    }

    @Test
    public void TimeTrialLabelParser_TIME_TRIAL_LABEL_PATTERN() {
        PatternTester p = new PatternTester(TimeTrialLabelParser.class, "TIME_TRIAL_LABEL_PATTERN");

        p.shouldMatch(
                "§#1ebf97ff\uE060\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFC8§f\uE013\uE008\uE00C\uE004 \uE013\uE011\uE008\uE000\uE00B\uDB00\uDC02§#1ebf97ff\nAutumnal Athletics\n\n§7Recommended Level: §f107\n§7Available Mounts: §fHorses\n§7Approx. Length: §f2-3 Minutes");
        p.shouldMatch(
                "§#1ebf97ff\uE060\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFC8§f\uE013\uE008\uE00C\uE004 \uE013\uE011\uE008\uE000\uE00B\uDB00\uDC02§#1ebf97ff\nAutumnal Athletics\n\n§7Recommended Level: §f107\n§7Available Mounts: §fHorses\n§7Approx. Length: §f2-3 Minutes");
        p.shouldMatch(
                "§#1ebf97ff\uE060\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFC8§f\uE013\uE008\uE00C\uE004 \uE013\uE011\uE008\uE000\uE00B\uDB00\uDC02§#1ebf97ff\nFast-Paced Pilgrimage\n\n§7Recommended Level: §f23\n§7Available Mounts: §fHorses\n§7Approx. Length: §f1-2 Minutes");
        p.shouldMatch(
                "§#1ebf97ff\uE060\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFC8§f\uE013\uE008\uE00C\uE004 \uE013\uE011\uE008\uE000\uE00B\uDB00\uDC02§#1ebf97ff\nBlack Road Runaround\n\n§7Recommended Level: §f17\n§7Available Mounts: §fHorses\n§7Approx. Length: §f1-2 Minutes");
        p.shouldMatch(
                "§#1ebf97ff\uE060\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE03C\uDAFF\uDFFF\uE034\uDAFF\uDFFF\uE061\uDAFF\uDFFF\uE043\uDAFF\uDFFF\uE041\uDAFF\uDFFF\uE038\uDAFF\uDFFF\uE030\uDAFF\uDFFF\uE03B\uDAFF\uDFFF\uE062\uDAFF\uDFC8§f\uE013\uE008\uE00C\uE004 \uE013\uE011\uE008\uE000\uE00B\uDB00\uDC02§#1ebf97ff\nBremmyn Bustle\n\n§7Recommended Level: §f88\n§7Available Mounts: §fWyverns\n§7Approx. Length: §f1-2 Minutes");
    }

    @Test
    public void PartyModel_PARTY_LIST_ALL() {
        PatternTester p = new PatternTester(PartyModel.class, "PARTY_LIST_ALL");
        p.shouldMatch("§e\uE001 Party members: §bShadowCat118, and §fShadowCat117");
        p.shouldMatch("§e\uE005\uE002 Party members: §be_z_x, §fSaunt, Dopeul, IM_NoOne,§e §f6bccy, and ShadowCat117");
    }

    @Test
    public void PartyScoreboardPart_ONLINE_PLAYER() {
        PatternTester p = new PatternTester(PartyScoreboardPart.class, "ONLINE_PLAYER");
        p.shouldMatch("§e- §4[§8||0||§4] §7§mTM47§r§7 [120]");
        p.shouldMatch("§e- §4[§c|§8|2448||§4] §fDarkerG§7 [120]");
        p.shouldMatch("§e- §4[§c||17702§8||§4] §fuTa4u§7 [120]");
        p.shouldMatch("§e- §4[§c||3189|§8|§4] §fIkawanit§7 [65]");
    }

    @Test
    public void PartyScoreboardPart_OFFLINE_PLAYER() {
        PatternTester p = new PatternTester(PartyScoreboardPart.class, "OFFLINE_PLAYER");
        p.shouldMatch("§e- §7Bigblackman");
        p.shouldMatch("§e- §7uTa4u");
    }

    @Test
    public void LootrunScoreboardPart_MISSION_AND_TRIAL_NAME_PATTERN() {
        PatternTester p = new PatternTester(LootrunScoreboardPart.class, "MISSION_AND_TRIAL_NAME_PATTERN");
        p.shouldMatch("§6Orphion's Grace:");
        p.shouldMatch("§eOrphion's Grace:");
        p.shouldMatch("§cChronotrigger:");
        p.shouldMatch("§4Chronotrigger:");
    }

    @Test
    public void LootrunScoreboardPart_MISSION_AND_TRIAL_OBJECTIVE_PATTERN() {
        PatternTester p = new PatternTester(LootrunScoreboardPart.class, "MISSION_AND_TRIAL_OBJECTIVE_PATTERN");
        p.shouldMatch("§6- §7Get §f0/1§7 Boons");
        p.shouldMatch("§e- Get 0/1 Boons");
        p.shouldMatch("§4- §7Complete §f0/12§7 Challenges");
        p.shouldMatch("§c- Complete 0/12 Challenges");
        p.shouldMatch("§6- §fAdd §f6.5/8m§7 to your timer");
        p.shouldMatch("§e- Add 6.5/8m to your timer");
    }

    @Test
    public void WorldStateModel_HOUSING_NAME() {
        PatternTester p = new PatternTester(WorldStateModel.class, "HOUSING_NAME");
        p.shouldMatch("§f  §lChiefs Of Corkus' HQ");
        p.shouldMatch("§f  §lShadow's Home");
    }

    @Test
    public void GambitAnnotator_GAMBIT_NAME() {
        PatternTester p = new PatternTester(GambitAnnotator.class, "NAME_PATTERN");
        p.shouldMatch("§#54fffcff§lIngenuous Mage's Gambit");
        p.shouldMatch("§#ac2c01ff§lArcane Incontinent's Gambit");
    }

    @Test
    public void TradeMarketModel_PRICE_INPUT_PATTERN() {
        PatternTester p = new PatternTester(TradeMarketModel.class, "PRICE_INPUT_PATTERN");
        p.shouldMatch(
                "§5\uE00A\uE002 Type the price in emeralds or formatted (e.g '10eb', '10stx 5eb') or type 'cancel' to cancel:");
    }

    @Test
    public void WorldEventModel_ANNIHILATION_TIMER_PATTERN() {
        PatternTester p = new PatternTester(WorldEventModel.class, "ANNIHILATION_TIMER_PATTERN");
        p.shouldMatch("§#00bdbfff\uE001 §cPrepare to defend the province at the Corruption Portal in 39m 22s!");
        p.shouldMatch("§#00bdbfff\uE001 §cPrepare to defend the province at the Corruption Portal in 11h 30m!");
    }

    @Test
    public void WorldEventModel_WORLD_EVENT_PATTERN() {
        PatternTester p = new PatternTester(WorldEventModel.class, "WORLD_EVENT_PATTERN");
        p.shouldMatch(
                "§#00bdbfff\uE00D\uE002 The Shapes in the Dark World Event starts in 6m 59s! §7(509 blocks away) §d§nClick to track");
        p.shouldMatch(
                "§#00bdbfff\uE00D\uE002 The Corrupted Spring World Event starts in 2m 59s! §7(271 blocks away) §d§nClick to track");
    }
}
