package com.example.testmod.probe;

import com.example.testmod.rpgstats.RpgClientEvents;
import com.example.testmod.rpgstats.RpgReforges;
import com.example.testmod.rpgstats.RpgStatsEngine;
import com.example.testmod.rpgstats.RpgStatsEvents;
import com.example.testmod.rpgstats.RpgStatsRegistry;
import com.example.testmod.rpgstats.RpgTooltips;
import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Server side verification of the generated RPG statistics runtime, used by the development verification setup
 * described in docs/TESTING.md. Writes the result to runtime-test-result.txt next to the run directory and stops the
 * server. This class is not part of the plugin itself.
 */
@EventBusSubscriber(modid = "testmod")
public final class RpgRuntimeTest {

	private static int checks = 0;
	private static final List<String> log = new ArrayList<>();

	private static void check(boolean ok, String message) {
		checks++;
		if (!ok)
			throw new AssertionError(message);
		log.add("ok: " + message);
	}

	private static void eq(double actual, double expected, String message) {
		check(Math.abs(actual - expected) < 1e-6, message + " expected=" + expected + " actual=" + actual);
	}

	private static void eqf(double actual, double expected, String message) {
		check(Math.abs(actual - expected) < 0.01, message + " expected=" + expected + " actual=" + actual);
	}

	@SubscribeEvent
	public static void onServerStarted(ServerStartedEvent event) {
		MinecraftServer server = event.getServer();
		try {
			runTests(server);
			log.add("RESULT: PASS (" + checks + " checks)");
		} catch (Throwable t) {
			log.add("RESULT: FAIL after " + checks + " checks: " + t);
			StringWriter sw = new StringWriter();
			t.printStackTrace(new PrintWriter(sw));
			log.add(sw.toString());
		} finally {
			try {
				Files.writeString(Path.of("runtime-test-result.txt"), String.join("\n", log));
			} catch (Exception ignored) {
			}
			server.halt(false);
		}
	}

	private static void runTests(MinecraftServer server) throws Exception {
		ServerLevel level = server.overworld();
		check(level != null, "overworld exists");

		// 1) attachment type registration
		ResourceLocation attachmentKey = server.registryAccess()
				.registryOrThrow(NeoForgeRegistries.Keys.ATTACHMENT_TYPES)
				.getKey(RpgStatsRegistry.PLAYER_MODIFIERS);
		check(attachmentKey != null && attachmentKey.toString().equals("testmod:player_modifiers"),
				"player modifier attachment registered: " + attachmentKey);

		// 2) item base stats and default reforge
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		eq(RpgStatsEngine.getItemStat(sword, "damage"), 143.0, "default sharp reforge applied to sword (120 + 8 + 15)");
		eq(RpgStatsEngine.getItemBaseStat(sword, "damage"), 120.0, "base stat unchanged by reforge");
		eq(RpgStatsEngine.getItemStat(sword, "strength"), 50.0, "strength stat");
		check("sharp".equals(RpgReforges.getReforgeId(sword)), "default reforge id is sharp");
		check("Sharp".equals(RpgReforges.getReforgeName(sword)), "default reforge name is Sharp");
		check(RpgReforges.canApplyReforge(sword, "sharp"), "sharp applicable to sword");
		check(!RpgReforges.canApplyReforge(sword, "heavy"), "heavy not applicable to sword");
		check(!RpgReforges.applyReforge(sword, "heavy"), "invalid reforge not applied");
		check("sharp".equals(RpgReforges.getReforgeId(sword)), "reforge unchanged after invalid apply");

		// 3) remove reforge -> explicit none, default not re-applied
		check(RpgReforges.removeReforge(sword), "remove reforge returns true");
		check("".equals(RpgReforges.getReforgeId(sword)), "no reforge after removal");
		eq(RpgStatsEngine.getItemStat(sword, "damage"), 120.0, "default reforge not re-applied after removal");

		// 4) apply fierce + enchantment + upgrades
		check(RpgReforges.applyReforge(sword, "fierce"), "fierce applied to sword");
		check("fierce".equals(RpgReforges.getReforgeId(sword)), "reforge id is fierce");
		eq(RpgStatsEngine.getItemStat(sword, "strength"), 68.0, "fierce strength bonus (50 + 6 + 12)");
		eq(RpgStatsEngine.getItemStat(sword, "crit_chance"), 12.0, "fierce crit chance (10 + 2)");
		eq(RpgStatsEngine.getItemStat(sword, "crit_damage"), 50.0, "fierce crit damage (35 + 5 + 10)");

		Holder<Enchantment> sharpness = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.SHARPNESS);
		sword.enchant(sharpness, 1);
		eq(RpgStatsEngine.getItemStat(sword, "damage"), 125.0, "sharpness I adds 5 damage (120 + 5)");
		check(RpgReforges.addUpgrade(sword, "damage", 10, false), "add additive upgrade");
		check(RpgReforges.addUpgrade(sword, "damage", 10, true), "add multiplicative upgrade");
		eqf(RpgStatsEngine.getItemStat(sword, "damage"), 148.5, "(120 + 5 + 10) * 1.1");
		eq(RpgStatsEngine.getItemStat(sword, "strength"), 68.0, "upgrades affect only their stat");
		eq(RpgStatsEngine.getItemBaseStat(sword, "damage"), 120.0, "base stat unchanged by upgrades and enchantments");
		CompoundTag custom = sword.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		check("fierce".equals(custom.getString("rpgstats_reforge")), "reforge stored in minecraft:custom_data");
		check(custom.getCompound("rpgstats_upgrades").getCompound("additive").getDouble("damage") == 10.0,
				"additive upgrade stored on stack");
		check(custom.getCompound("rpgstats_upgrades").getCompound("multiplicative").getDouble("damage") == 10.0,
				"multiplicative upgrade stored on stack");

		// 5) tooltip lines order, text, colours
		List<Component> lines = RpgTooltips.buildLines(sword);
		List<String> texts = new ArrayList<>();
		for (Component component : lines)
			texts.add(component.getString());
		check(lines.size() == 6, "6 tooltip lines (reforge, 4 stats, rarity): " + texts);
		check(texts.get(0).equals("\u2726 Fierce"), "reforge line first: " + texts.get(0));
		check(Boolean.TRUE.equals(lines.get(0).getStyle().isBold()), "reforge line bold");
		check(texts.get(1).equals("\u2741 Damage: 149"), "damage line rounded: " + texts.get(1));
		check(texts.get(2).equals("\u2741 Strength: 68"), "strength line: " + texts.get(2));
		check(texts.get(3).equals("\u2623 Crit Chance: 12%"), "crit chance percent line: " + texts.get(3));
		check(texts.get(4).equals("\u2620 Crit Damage: 50%"), "crit damage percent line: " + texts.get(4));
		check(texts.get(5).equals("LEGENDARY"), "rarity line last: " + texts.get(5));
		check(Boolean.TRUE.equals(lines.get(5).getStyle().isBold()), "rarity line bold");
		check(lines.get(5).getStyle().getColor() != null && lines.get(5).getStyle().getColor().getValue() == 0xFFAA00,
				"rarity line colour #FFAA00");
		check(lines.get(1).getStyle().getColor() != null && lines.get(1).getStyle().getColor().getValue() == 0xFF5555,
				"damage line colour #FF5555");
		check(lines.get(3).getStyle().getColor() != null && lines.get(3).getStyle().getColor().getValue() == 0x5555FF,
				"crit chance line colour #5555FF");
		check(Boolean.FALSE.equals(lines.get(1).getStyle().isItalic()), "stat lines not italic");

		// 5b) full item tooltip through the ItemTooltipEvent: stats at the top, vanilla attribute lines hidden,
		// rarity at the bottom
		FakePlayer tooltipPlayer = FakePlayerFactory.getMinecraft(level);
		List<Component> tooltip = sword.getTooltipLines(Item.TooltipContext.of(level), tooltipPlayer,
				TooltipFlag.NORMAL);
		List<String> tooltipTexts = new ArrayList<>();
		for (Component component : tooltip)
			tooltipTexts.add(component.getString());
		check(tooltipTexts.size() == 8, "full tooltip has 8 lines: " + tooltipTexts);
		check(tooltipTexts.get(0).equals("Diamond Sword"), "item name first: " + tooltipTexts.get(0));
		check(tooltipTexts.get(1).equals("\u2726 Fierce"), "reforge line below the item name: " + tooltipTexts.get(1));
		check(tooltipTexts.get(2).equals("\u2741 Damage: 149"), "stats at the top: " + tooltipTexts.get(2));
		check(tooltipTexts.get(3).equals("\u2741 Strength: 68"), "strength line below the name: " + tooltipTexts.get(3));
		check(tooltipTexts.get(4).equals("\u2623 Crit Chance: 12%"), "crit chance line at the top: " + tooltipTexts.get(4));
		check(tooltipTexts.get(5).equals("\u2620 Crit Damage: 50%"), "crit damage line at the top: " + tooltipTexts.get(5));
		check(tooltipTexts.get(6).equals("Sharpness I"), "enchantment line kept between stats and rarity: " + tooltipTexts.get(6));
		check(tooltipTexts.get(7).equals("LEGENDARY"), "rarity line at the bottom: " + tooltipTexts.get(7));
		boolean hasAttributeLine = false;
		for (String text : tooltipTexts) {
			if (text.contains("When in Main Hand") || text.contains("When in Off Hand")
					|| text.contains("Attack Damage") || text.contains("Attack Speed"))
				hasAttributeLine = true;
		}
		check(!hasAttributeLine, "vanilla attribute lines hidden: " + tooltipTexts);
		// the original stack keeps its attribute modifiers component
		check(sword.get(DataComponents.ATTRIBUTE_MODIFIERS) != null
				&& sword.get(DataComponents.ATTRIBUTE_MODIFIERS).showInTooltip(),
				"original item stack keeps visible attribute modifiers");
		// an item without RPG statistics keeps the normal tooltip with the attribute lines
		List<Component> plainTooltip = new ItemStack(Items.IRON_SWORD).getTooltipLines(Item.TooltipContext.of(level),
				tooltipPlayer, TooltipFlag.NORMAL);
		List<String> plainTexts = new ArrayList<>();
		for (Component component : plainTooltip)
			plainTexts.add(component.getString());
		boolean plainHasAttributeLine = false;
		for (String text : plainTexts)
			if (text.contains("When in Main Hand"))
				plainHasAttributeLine = true;
		check(plainHasAttributeLine, "items without RPG statistics keep vanilla attribute lines: " + plainTexts);

		// 5c) creative inventory tab name lines (blue, for example "Combat") are filtered from RPG item tooltips
		TextColor blue = TextColor.fromLegacyFormat(ChatFormatting.BLUE);
		Set<String> tabNames = Set.of("Combat", "Tools & Utilities", "Food & Drinks");
		Component tabLine = Component.literal("Combat").withStyle(ChatFormatting.BLUE);
		check(RpgClientEvents.isCreativeTabLine(tabLine, blue, tabNames), "blue creative tab line detected");
		check(!RpgClientEvents.isCreativeTabLine(Component.literal("Combat"), blue, tabNames),
				"unstyled line with a tab name kept");
		check(!RpgClientEvents.isCreativeTabLine(Component.literal("Tools & Utilities").withStyle(ChatFormatting.GRAY),
				blue, tabNames), "non-blue line kept");
		check(!RpgClientEvents.isCreativeTabLine(Component.literal("Ingredients").withStyle(ChatFormatting.BLUE),
				blue, tabNames), "blue line that is not a tab name kept");
		check(!RpgClientEvents.isCreativeTabLine(RpgTooltips.buildTopLines(sword).get(0), blue, tabNames),
				"RPG reforge line kept");
		check(!RpgClientEvents.isCreativeTabLine(RpgTooltips.buildRarityLine(sword), blue, tabNames),
				"RPG rarity line kept");

		// 6) clear upgrades
		check(RpgReforges.clearUpgrades(sword), "clear upgrades");
		eqf(RpgStatsEngine.getItemStat(sword, "damage"), 125.0, "upgrades removed: 120 + 5");

		// 7) armour reforge applicability and stats
		ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
		eq(RpgStatsEngine.getItemStat(helmet, "defense"), 25.0, "helmet base defense");
		check(RpgReforges.applyReforge(helmet, "heavy"), "heavy applicable to armor");
		eq(RpgStatsEngine.getItemStat(helmet, "defense"), 50.0, "heavy armor defense (25 + 10 + 15)");
		eq(RpgStatsEngine.getItemStat(helmet, "health"), 50.0, "heavy armor health (40 + 5 + 5)");

		// 8) player stats, modifiers, health attribute
		FakePlayer player = FakePlayerFactory.getMinecraft(level);
		player.getInventory().armor.set(3, new ItemStack(Items.DIAMOND_HELMET));
		player.getInventory().selected = 4;
		player.getInventory().items.set(4, new ItemStack(Items.DIAMOND_SWORD));
		player.getInventory().items.set(0, new ItemStack(Items.GOLDEN_APPLE));
		player.getInventory().items.set(8, new ItemStack(Items.GOLDEN_APPLE));
		eq(RpgStatsEngine.getPlayerStat(player, "damage"), 143.0, "player damage: sword with default sharp");
		eq(RpgStatsEngine.getPlayerStat(player, "strength"), 50.0, "player strength");
		eq(RpgStatsEngine.getPlayerStat(player, "crit_chance"), 20.0,
				"player crit chance: 10 sword + 5 + 5 accessories");
		eq(RpgStatsEngine.getPlayerStat(player, "crit_damage"), 55.0, "player crit damage: 35 + 10 + 10");
		eq(RpgStatsEngine.getPlayerStat(player, "defense"), 25.0, "player defense: helmet");
		eq(RpgStatsEngine.getPlayerStat(player, "health"), 40.0, "player health: helmet");
		eq(RpgStatsEngine.getPlayerStat(player, "intelligence"), 40.0,
				"player intelligence: helmet 10 + 15 + 15");
		eq(RpgStatsEngine.getPlayerStat(player, "unknown_stat"), 0.0, "unknown player stat is 0");

		check(RpgStatsEngine.addPlayerModifier(player, "damage", 10, false, "test"), "add additive player modifier");
		check(RpgStatsEngine.addPlayerModifier(player, "damage", 20, true, "test"),
				"add multiplicative player modifier");
		check(RpgStatsEngine.addPlayerModifier(player, "health", 15, false, "test2"), "add health modifier");
		check(!RpgStatsEngine.addPlayerModifier(player, "unknown_stat", 5, false, "test"),
				"unknown stat modifier rejected");
		check(RpgStatsEngine.addPlayerModifier(player, "strength", 5, true, "bad"),
				"positive multiplicative modifier accepted");
		check(!RpgStatsEngine.addPlayerModifier(player, "damage", -100, true, "bad2"),
				"multiplicative value -100 rejected");
		check(!RpgStatsEngine.addPlayerModifier(player, "damage", -150, true, "bad3"),
				"multiplicative value below -100 rejected");
		check(RpgStatsEngine.removePlayerModifiers(player, "bad") == 1, "clean up strength modifier");
		eqf(RpgStatsEngine.getPlayerStat(player, "damage"), 183.6, "(143 + 10) * 1.2 with player modifiers");
		eq(RpgStatsEngine.getPlayerStat(player, "health"), 55.0, "health with modifier");

		RpgStatsEvents.updateHealthModifier(player);
		eq(player.getAttributeValue(Attributes.MAX_HEALTH), 75.0, "max health attribute 20 + 55");
		check(RpgStatsEngine.removePlayerModifiers(player, "test") == 2, "remove modifiers by source returns 2");
		eq(RpgStatsEngine.getPlayerStat(player, "damage"), 143.0, "damage after removing source test");
		eq(RpgStatsEngine.getPlayerStat(player, "health"), 55.0, "health unchanged by removing source test");
		check(RpgStatsEngine.removePlayerModifiers(player, "test") == 0, "second removal removes nothing");
		check(RpgStatsEngine.removePlayerModifiers(player, "test2") == 1, "remove health modifier");
		eq(RpgStatsEngine.getPlayerStat(player, "health"), 40.0, "health after removing test2");
		RpgStatsEvents.updateHealthModifier(player);
		eq(player.getAttributeValue(Attributes.MAX_HEALTH), 60.0, "max health attribute 20 + 40");
		check(RpgStatsEngine.clearPlayerModifiers(player) == 0, "clear modifiers with none left");

		// 9) combat handler: damage stat + guaranteed crit
		FakePlayer attacker = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "TesterCrit"));
		attacker.getInventory().selected = 0;
		attacker.getInventory().items.set(0, new ItemStack(Items.DIAMOND_SWORD));
		check(RpgStatsEngine.addPlayerModifier(attacker, "crit_chance", 100, false, "test"),
				"crit chance modifier for guaranteed crit");
		LivingIncomingDamageEvent critHit = new LivingIncomingDamageEvent(new Zombie(level),
				new DamageContainer(level.damageSources().playerAttack(attacker), 100.0f));
		RpgStatsEvents.onIncomingDamage(critHit);
		eqf(critHit.getAmount(), 328.05, "(100 + 143 damage) * (1 + 0.35 crit damage)");

		// 10) combat handler: no crit
		FakePlayer noCritAttacker = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "TesterNoCrit"));
		noCritAttacker.getInventory().selected = 0;
		noCritAttacker.getInventory().items.set(0, new ItemStack(Items.DIAMOND_SWORD));
		RpgStatsEngine.addPlayerModifier(noCritAttacker, "crit_chance", -10, false, "test");
		LivingIncomingDamageEvent normalHit = new LivingIncomingDamageEvent(new Zombie(level),
				new DamageContainer(level.damageSources().playerAttack(noCritAttacker), 100.0f));
		RpgStatsEvents.onIncomingDamage(normalHit);
		eqf(normalHit.getAmount(), 243.0, "no crit: 100 + 143 damage");

		// 11) combat handler: defense reduction on a player target (helmet defense 25)
		Zombie zombie = new Zombie(level);
		LivingIncomingDamageEvent taken = new LivingIncomingDamageEvent(player,
				new DamageContainer(level.damageSources().mobAttack(zombie), 100.0f));
		RpgStatsEvents.onIncomingDamage(taken);
		eqf(taken.getAmount(), 80.0, "defense 25 reduces 100 damage to 80");

		FakePlayer bare = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "Bare"));
		LivingIncomingDamageEvent taken2 = new LivingIncomingDamageEvent(bare,
				new DamageContainer(level.damageSources().generic(), 10.0f));
		RpgStatsEvents.onIncomingDamage(taken2);
		eqf(taken2.getAmount(), 10.0, "no defense keeps damage");

		// 12) zero damage event stays zero
		LivingIncomingDamageEvent zero = new LivingIncomingDamageEvent(bare,
				new DamageContainer(level.damageSources().generic(), 0.0f));
		RpgStatsEvents.onIncomingDamage(zero);
		eqf(zero.getAmount(), 0.0, "zero damage stays zero");
	}
}
