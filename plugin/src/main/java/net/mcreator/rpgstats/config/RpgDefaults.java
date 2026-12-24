package net.mcreator.rpgstats.config;

import net.mcreator.rpgstats.config.RpgConfig.EnchantmentBonus;
import net.mcreator.rpgstats.config.RpgConfig.RarityDefinition;
import net.mcreator.rpgstats.config.RpgConfig.ReforgeDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;
import net.mcreator.rpgstats.config.RpgConfig.StatDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default configuration of the RPG Statistics system. The defaults follow Hypixel SkyBlock conventions for the
 * standard statistics (names, symbols, colours, order and percent display).
 */
public final class RpgDefaults {

	private RpgDefaults() {
	}

	public static RpgConfig create() {
		RpgConfig config = new RpgConfig();
		config.schemaVersion = 1;
		config.tooltips.showZeroStats = false;
		config.tooltips.showReforgeLine = true;
		config.tooltips.showRarityLine = true;
		config.tooltips.showReforgeableLine = true;

		config.rarities.add(new RarityDefinition("COMMON", "COMMON", "#FFFFFF", 0));
		config.rarities.add(new RarityDefinition("UNCOMMON", "UNCOMMON", "#55FF55", 10));
		config.rarities.add(new RarityDefinition("RARE", "RARE", "#5555FF", 20));
		config.rarities.add(new RarityDefinition("EPIC", "EPIC", "#AA00AA", 30));
		config.rarities.add(new RarityDefinition("LEGENDARY", "LEGENDARY", "#FFAA00", 40));
		config.rarities.add(new RarityDefinition("MYTHIC", "MYTHIC", "#FF55FF", 50));
		config.rarities.add(new RarityDefinition("DIVINE", "DIVINE", "#55FFFF", 60));
		config.rarities.add(new RarityDefinition("SPECIAL", "SPECIAL", "#FF5555", 70));

		config.categories.addAll(List.of("SWORD", "AXE", "BOW", "CROSSBOW", "TOOL", "ARMOR", "ACCESSORY", "OTHER"));

		config.stats.add(new StatDefinition("damage", "Damage", "❁", "#FF5555", false, 0, 10,
				"Flat damage added to attacks (used by combat integration)."));
		config.stats.add(new StatDefinition("strength", "Strength", "❁", "#FF5555", false, 0, 20,
				"Offensive stat. Available to procedures and custom abilities."));
		config.stats.add(new StatDefinition("crit_chance", "Crit Chance", "☣", "#5555FF", true, 0, 30,
				"Chance in percent to land a critical hit (used by combat integration)."));
		config.stats.add(new StatDefinition("crit_damage", "Crit Damage", "☠", "#5555FF", true, 0, 40,
				"Bonus damage in percent on critical hits (used by combat integration)."));
		config.stats.add(new StatDefinition("attack_speed", "Attack Speed", "⚔", "#FFFF55", true, 0, 45,
				"Bonus attack speed in percent. Available to procedures and custom abilities."));
		config.stats.add(new StatDefinition("defense", "Defense", "❈", "#55FF55", false, 0, 50,
				"Reduces incoming damage using the formula 100 / (100 + defense) (used by combat integration)."));
		config.stats.add(new StatDefinition("health", "Health", "❤", "#FF5555", false, 0, 60,
				"Added to the player maximum health (used by combat integration)."));
		config.stats.add(new StatDefinition("intelligence", "Intelligence", "✎", "#55FFFF", false, 0, 70,
				"Mana related stat. Available to procedures and custom abilities."));
		config.stats.add(new StatDefinition("ferocity", "Ferocity", "⫽", "#FF5555", false, 0, 80,
				"Extra hit stat. Available to procedures and custom abilities."));

		config.reforges.add(sharpReforge());
		config.reforges.add(fierceReforge());
		config.reforges.add(heavyReforge());
		config.reforges.add(wiseReforge());
		config.reforges.add(rapidReforge());

		config.enchantmentBonuses.add(new EnchantmentBonus("minecraft:sharpness", "damage", 5, "ADDITIVE"));
		config.enchantmentBonuses.add(new EnchantmentBonus("minecraft:power", "damage", 4, "ADDITIVE"));
		config.enchantmentBonuses.add(new EnchantmentBonus("minecraft:protection", "defense", 4, "ADDITIVE"));
		config.enchantmentBonuses.add(new EnchantmentBonus("minecraft:density", "damage", 3, "ADDITIVE"));

		return config;
	}

	private static ReforgeDefinition sharpReforge() {
		ReforgeDefinition reforge = new ReforgeDefinition();
		reforge.id = "sharp";
		reforge.name = "Sharp";
		reforge.color = "#FFFFFF";
		reforge.description = "Example sword reforge with rarity scaling.";
		reforge.categories.add("SWORD");
		reforge.bonuses.add(new StatBonus("damage", 8, "ADDITIVE"));
		reforge.rarityBonuses.put("COMMON", List.of(new StatBonus("damage", 2, "ADDITIVE")));
		reforge.rarityBonuses.put("UNCOMMON", List.of(new StatBonus("damage", 4, "ADDITIVE")));
		reforge.rarityBonuses.put("RARE", List.of(new StatBonus("damage", 7, "ADDITIVE")));
		reforge.rarityBonuses.put("EPIC", List.of(new StatBonus("damage", 10, "ADDITIVE")));
		reforge.rarityBonuses.put("LEGENDARY", List.of(new StatBonus("damage", 15, "ADDITIVE")));
		reforge.rarityBonuses.put("MYTHIC", List.of(new StatBonus("damage", 20, "ADDITIVE")));
		return reforge;
	}

	private static ReforgeDefinition fierceReforge() {
		ReforgeDefinition reforge = new ReforgeDefinition();
		reforge.id = "fierce";
		reforge.name = "Fierce";
		reforge.color = "#FF5555";
		reforge.description = "Example crit focused sword reforge.";
		reforge.categories.add("SWORD");
		reforge.bonuses.add(new StatBonus("strength", 6, "ADDITIVE"));
		reforge.bonuses.add(new StatBonus("crit_chance", 2, "ADDITIVE"));
		reforge.bonuses.add(new StatBonus("crit_damage", 5, "ADDITIVE"));
		reforge.rarityBonuses.put("COMMON", List.of(new StatBonus("strength", 2, "ADDITIVE")));
		reforge.rarityBonuses.put("UNCOMMON", List.of(new StatBonus("strength", 4, "ADDITIVE")));
		reforge.rarityBonuses.put("RARE", List.of(new StatBonus("strength", 6, "ADDITIVE"),
				new StatBonus("crit_chance", 1, "ADDITIVE")));
		reforge.rarityBonuses.put("EPIC", List.of(new StatBonus("strength", 9, "ADDITIVE"),
				new StatBonus("crit_damage", 5, "ADDITIVE")));
		reforge.rarityBonuses.put("LEGENDARY", List.of(new StatBonus("strength", 12, "ADDITIVE"),
				new StatBonus("crit_damage", 10, "ADDITIVE")));
		reforge.rarityBonuses.put("MYTHIC", List.of(new StatBonus("strength", 12, "ADDITIVE"),
				new StatBonus("crit_chance", 4, "ADDITIVE"), new StatBonus("crit_damage", 5, "MULTIPLICATIVE")));
		return reforge;
	}

	private static ReforgeDefinition heavyReforge() {
		ReforgeDefinition reforge = new ReforgeDefinition();
		reforge.id = "heavy";
		reforge.name = "Heavy";
		reforge.color = "#55FF55";
		reforge.description = "Example armor reforge with defensive bonuses.";
		reforge.categories.add("ARMOR");
		reforge.bonuses.add(new StatBonus("defense", 10, "ADDITIVE"));
		reforge.bonuses.add(new StatBonus("health", 5, "ADDITIVE"));
		reforge.rarityBonuses.put("COMMON", List.of(new StatBonus("defense", 3, "ADDITIVE")));
		reforge.rarityBonuses.put("UNCOMMON", List.of(new StatBonus("defense", 6, "ADDITIVE")));
		reforge.rarityBonuses.put("RARE", List.of(new StatBonus("defense", 10, "ADDITIVE")));
		reforge.rarityBonuses.put("EPIC", List.of(new StatBonus("defense", 15, "ADDITIVE"),
				new StatBonus("health", 5, "ADDITIVE")));
		reforge.rarityBonuses.put("LEGENDARY", List.of(new StatBonus("defense", 20, "ADDITIVE"),
				new StatBonus("health", 10, "ADDITIVE")));
		return reforge;
	}

	private static ReforgeDefinition wiseReforge() {
		ReforgeDefinition reforge = new ReforgeDefinition();
		reforge.id = "wise";
		reforge.name = "Wise";
		reforge.color = "#55FFFF";
		reforge.description = "Example armor reforge for intelligence.";
		reforge.categories.add("ARMOR");
		reforge.bonuses.add(new StatBonus("intelligence", 20, "ADDITIVE"));
		reforge.rarityBonuses.put("COMMON", List.of(new StatBonus("intelligence", 5, "ADDITIVE")));
		reforge.rarityBonuses.put("UNCOMMON", List.of(new StatBonus("intelligence", 10, "ADDITIVE")));
		reforge.rarityBonuses.put("RARE", List.of(new StatBonus("intelligence", 15, "ADDITIVE")));
		reforge.rarityBonuses.put("EPIC", List.of(new StatBonus("intelligence", 25, "ADDITIVE")));
		reforge.rarityBonuses.put("LEGENDARY", List.of(new StatBonus("intelligence", 35, "ADDITIVE")));
		return reforge;
	}

	private static ReforgeDefinition rapidReforge() {
		ReforgeDefinition reforge = new ReforgeDefinition();
		reforge.id = "rapid";
		reforge.name = "Rapid";
		reforge.color = "#FFAA00";
		reforge.description = "Example bow reforge.";
		reforge.categories.add("BOW");
		reforge.categories.add("CROSSBOW");
		reforge.bonuses.add(new StatBonus("damage", 6, "ADDITIVE"));
		reforge.bonuses.add(new StatBonus("crit_damage", 10, "ADDITIVE"));
		reforge.rarityBonuses.put("COMMON", List.of(new StatBonus("damage", 2, "ADDITIVE")));
		reforge.rarityBonuses.put("UNCOMMON", List.of(new StatBonus("damage", 4, "ADDITIVE")));
		reforge.rarityBonuses.put("RARE", List.of(new StatBonus("damage", 6, "ADDITIVE"),
				new StatBonus("crit_damage", 5, "ADDITIVE")));
		reforge.rarityBonuses.put("EPIC", List.of(new StatBonus("damage", 9, "ADDITIVE"),
				new StatBonus("crit_damage", 10, "ADDITIVE")));
		reforge.rarityBonuses.put("LEGENDARY", List.of(new StatBonus("damage", 12, "ADDITIVE"),
				new StatBonus("crit_damage", 15, "ADDITIVE")));
		return reforge;
	}

	/**
	 * Example item configuration returned by the "Add example items" button. Demonstrates weapons, armor,
	 * tools and accessories with base stats, default reforges and rarity.
	 */
	public static Map<String, RpgConfig.ItemDefinition> exampleItems() {
		Map<String, RpgConfig.ItemDefinition> items = new LinkedHashMap<>();

		RpgConfig.ItemDefinition sword = new RpgConfig.ItemDefinition();
		sword.category = "SWORD";
		sword.rarity = "LEGENDARY";
		sword.stats = new LinkedHashMap<>();
		sword.stats.put("damage", 120.0);
		sword.stats.put("strength", 50.0);
		sword.stats.put("crit_chance", 10.0);
		sword.stats.put("crit_damage", 35.0);
		sword.defaultReforge = "sharp";
		items.put("minecraft:diamond_sword", sword);

		RpgConfig.ItemDefinition helmet = new RpgConfig.ItemDefinition();
		helmet.category = "ARMOR";
		helmet.rarity = "EPIC";
		helmet.stats = new LinkedHashMap<>();
		helmet.stats.put("defense", 25.0);
		helmet.stats.put("health", 40.0);
		helmet.stats.put("intelligence", 10.0);
		items.put("minecraft:diamond_helmet", helmet);

		RpgConfig.ItemDefinition pickaxe = new RpgConfig.ItemDefinition();
		pickaxe.category = "TOOL";
		pickaxe.rarity = "RARE";
		pickaxe.stats = new LinkedHashMap<>();
		pickaxe.stats.put("strength", 15.0);
		pickaxe.stats.put("ferocity", 5.0);
		items.put("minecraft:diamond_pickaxe", pickaxe);

		RpgConfig.ItemDefinition accessory = new RpgConfig.ItemDefinition();
		accessory.category = "ACCESSORY";
		accessory.rarity = "RARE";
		accessory.stats = new LinkedHashMap<>();
		accessory.stats.put("crit_chance", 5.0);
		accessory.stats.put("crit_damage", 10.0);
		accessory.stats.put("intelligence", 15.0);
		items.put("minecraft:golden_apple", accessory);

		// Terminator-style example bow: a full Hypixel SkyBlock tooltip with lore lines and an ability block.
		RpgConfig.ItemDefinition bow = new RpgConfig.ItemDefinition();
		bow.category = "BOW";
		bow.rarity = "LEGENDARY";
		bow.stats = new LinkedHashMap<>();
		bow.stats.put("damage", 310.0);
		bow.stats.put("strength", 50.0);
		bow.stats.put("crit_damage", 250.0);
		bow.stats.put("attack_speed", 40.0);
		bow.lore.add("{dark_gray}Shot Cooldown: {green}0.5s");
		bow.lore.add("{gray}Shoots {aqua}3{gray} arrows at once.");
		bow.lore.add("{gray}Can damage endermen.");
		bow.lore.add("{red}Divides your Crit Chance by 4!");
		bow.lore.add("{gold}Shortbow: Instantly shoots!");
		bow.lore.add("{red}☠ Requires Enderman Slayer 7.");
		bow.abilityName = "Salvation";
		bow.abilityActivation = "LEFT CLICK";
		bow.abilityDescription.add("Can be cast after landing {gold}3{gray} hits.");
		bow.abilityDescription.add("Shoot a beam, penetrating up to {yellow}5{gray} enemies.");
		bow.abilityDescription.add("The beam always crits.");
		bow.abilityCostLabel = "Soulflow Cost";
		bow.abilityCostValue = "1⸎";
		bow.abilityCooldown = "0.25s";
		items.put("minecraft:bow", bow);

		// Non-reforgeable accessory example: hides the "This item can be reforged!" line.
		RpgConfig.ItemDefinition star = new RpgConfig.ItemDefinition();
		star.category = "ACCESSORY";
		star.rarity = "SPECIAL";
		star.stats = new LinkedHashMap<>();
		star.stats.put("strength", 5.0);
		star.reforgeable = false;
		items.put("minecraft:nether_star", star);

		return items;
	}

	/** Returns a copy of the default statistics list. */
	public static List<StatDefinition> defaultStats() {
		List<StatDefinition> copy = new ArrayList<>();
		for (StatDefinition stat : create().stats)
			copy.add(stat.copy());
		return copy;
	}

	/** Returns a copy of the default rarity list. */
	public static List<RarityDefinition> defaultRarities() {
		List<RarityDefinition> copy = new ArrayList<>();
		for (RarityDefinition rarity : create().rarities)
			copy.add(rarity.copy());
		return copy;
	}

	/** Returns a copy of the default category list. */
	public static List<String> defaultCategories() {
		return new ArrayList<>(create().categories);
	}
}
