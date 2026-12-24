package net.mcreator.rpgstats.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent configuration of the RPG Statistics system for one MCreator workspace.
 * <p>
 * The configuration is stored in {@code <workspace>/rpgstats/config.json}. All fields are public so Gson can
 * serialize them directly. Use {@link RpgDefaults#create()} to get a valid default configuration.
 */
public class RpgConfig {

	public int schemaVersion = 1;

	public TooltipSettings tooltips = new TooltipSettings();
	public CombatSettings combat = new CombatSettings();

	public List<RarityDefinition> rarities = new ArrayList<>();
	public List<String> categories = new ArrayList<>();
	public List<StatDefinition> stats = new ArrayList<>();
	public Map<String, ItemDefinition> items = new LinkedHashMap<>();
	public List<ReforgeDefinition> reforges = new ArrayList<>();
	public List<EnchantmentBonus> enchantmentBonuses = new ArrayList<>();

	// ---------------------------------------------------------------------------------------------------------------
	// Settings
	// ---------------------------------------------------------------------------------------------------------------

	public static class TooltipSettings {
		/** Also show stats whose final value is 0. */
		public boolean showZeroStats = false;
		/** Show the active reforge as the first added tooltip line. */
		public boolean showReforgeLine = true;
		/** Show the rarity line with the item type (for example {@code LEGENDARY BOW}) as the last tooltip line. */
		public boolean showRarityLine = true;
		/** Show {@code This item can be reforged!} above the rarity line for reforgeable items. */
		public boolean showReforgeableLine = true;
	}

	public static class CombatSettings {
		/** Master switch for the built-in combat integration. */
		public boolean enabled = true;
		/** Apply crit chance and crit damage to player attacks. */
		public boolean critEnabled = true;
		/** Reduce damage taken by players with the defense formula. */
		public boolean defenseEnabled = true;
		/** Add the health stat to the player maximum health. */
		public boolean healthEnabled = true;
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Definitions
	// ---------------------------------------------------------------------------------------------------------------

	public static class StatDefinition {
		/** Machine ID used in configs and procedures, for example {@code crit_chance}. */
		public String id = "";
		/** Display name shown in tooltips and in the editor. */
		public String name = "";
		/** Optional symbol placed before the name in tooltips, for example {@code ❁}. */
		public String symbol = "";
		/** Tooltip colour in {@code #RRGGBB} format. */
		public String color = "#FFFFFF";
		/** If true, values are shown with a percent sign (the value 30 is shown as 30%). */
		public boolean percent = false;
		/** Number of decimal places (0 to 3). */
		public int decimals = 0;
		/** Sort order in tooltips; lower values are shown first. */
		public int order = 100;
		/** Optional description shown in the editor only. */
		public String description = "";

		public StatDefinition() {
		}

		public StatDefinition(String id, String name, String symbol, String color, boolean percent, int decimals,
				int order, String description) {
			this.id = id;
			this.name = name;
			this.symbol = symbol;
			this.color = color;
			this.percent = percent;
			this.decimals = decimals;
			this.order = order;
			this.description = description;
		}

		public StatDefinition copy() {
			return new StatDefinition(id, name, symbol, color, percent, decimals, order, description);
		}
	}

	public static class ItemDefinition {
		/** Category from {@link RpgConfig#categories}, for example {@code SWORD} or {@code ARMOR}. */
		public String category = "OTHER";
		/** Rarity ID from {@link RpgConfig#rarities}, for example {@code RARE}. */
		public String rarity = "COMMON";
		/** Base statistics of the item. */
		public Map<String, Double> stats = new LinkedHashMap<>();
		/** Reforge applied automatically while the item has no explicit reforge. May be null. */
		public String defaultReforge;
		/** Extra tooltip lines shown after the statistics (effects, cooldown lines, requirements and similar). */
		public List<String> lore = new ArrayList<>();
		/** Ability name shown as {@code Ability: <name>} in the tooltip. Empty means no ability block. */
		public String abilityName = "";
		/** Ability activation key shown in bold yellow after the ability name, for example {@code LEFT CLICK}. */
		public String abilityActivation = "";
		/** Gray description lines of the ability block. */
		public List<String> abilityDescription = new ArrayList<>();
		/** Label of the ability cost line, for example {@code Soulflow Cost}. */
		public String abilityCostLabel = "";
		/** Value of the ability cost line, for example {@code 1⸎}. */
		public String abilityCostValue = "";
		/** Cooldown of the ability, for example {@code 0.25s}. Empty means no cooldown line. */
		public String abilityCooldown = "";
		/** Show {@code This item can be reforged!} when the tooltip setting is enabled. */
		public boolean reforgeable = true;

		public ItemDefinition copy() {
			ItemDefinition copy = new ItemDefinition();
			copy.category = category;
			copy.rarity = rarity;
			copy.stats = new LinkedHashMap<>(stats);
			copy.defaultReforge = defaultReforge;
			copy.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
			copy.abilityName = abilityName;
			copy.abilityActivation = abilityActivation;
			copy.abilityDescription = abilityDescription == null ? new ArrayList<>() : new ArrayList<>(abilityDescription);
			copy.abilityCostLabel = abilityCostLabel;
			copy.abilityCostValue = abilityCostValue;
			copy.abilityCooldown = abilityCooldown;
			copy.reforgeable = reforgeable;
			return copy;
		}
	}

	public static class StatBonus {
		/** Stat ID. */
		public String stat = "";
		/** Value. For {@code MULTIPLICATIVE} bonuses this is a percentage (10 means +10%). */
		public double value = 0;
		/** {@code ADDITIVE} or {@code MULTIPLICATIVE}. */
		public String type = "ADDITIVE";

		public StatBonus() {
		}

		public StatBonus(String stat, double value, String type) {
			this.stat = stat;
			this.value = value;
			this.type = type;
		}

		public StatBonus copy() {
			return new StatBonus(stat, value, type);
		}
	}

	public static class ReforgeDefinition {
		/** Machine ID used in configs and procedures, for example {@code sharp}. */
		public String id = "";
		/** Display name, for example {@code Sharp}. */
		public String name = "";
		/** Tooltip colour in {@code #RRGGBB} format. */
		public String color = "#FFFFFF";
		/** Optional description shown in the editor only. */
		public String description = "";
		/** Applicable item categories. If both categories and items are empty, the reforge applies to all items. */
		public List<String> categories = new ArrayList<>();
		/** Applicable item IDs, for example {@code minecraft:diamond_sword}. */
		public List<String> items = new ArrayList<>();
		/** Bonuses granted to every applicable item. */
		public List<StatBonus> bonuses = new ArrayList<>();
		/** Additional bonuses per item rarity ID. */
		public Map<String, List<StatBonus>> rarityBonuses = new LinkedHashMap<>();

		public ReforgeDefinition copy() {
			ReforgeDefinition copy = new ReforgeDefinition();
			copy.id = id;
			copy.name = name;
			copy.color = color;
			copy.description = description;
			copy.categories = new ArrayList<>(categories);
			copy.items = new ArrayList<>(items);
			copy.bonuses = new ArrayList<>();
			for (StatBonus bonus : bonuses)
				copy.bonuses.add(bonus.copy());
			copy.rarityBonuses = new LinkedHashMap<>();
			for (Map.Entry<String, List<StatBonus>> entry : rarityBonuses.entrySet()) {
				List<StatBonus> copied = new ArrayList<>();
				for (StatBonus bonus : entry.getValue())
					copied.add(bonus.copy());
				copy.rarityBonuses.put(entry.getKey(), copied);
			}
			return copy;
		}
	}

	public static class EnchantmentBonus {
		/** Enchantment ID, for example {@code minecraft:sharpness}. */
		public String enchantment = "";
		/** Stat ID. */
		public String stat = "";
		/** Value per enchantment level. For {@code MULTIPLICATIVE} this is a percentage (10 means +10%). */
		public double value = 0;
		/** {@code ADDITIVE} or {@code MULTIPLICATIVE}. */
		public String type = "ADDITIVE";

		public EnchantmentBonus() {
		}

		public EnchantmentBonus(String enchantment, String stat, double value, String type) {
			this.enchantment = enchantment;
			this.stat = stat;
			this.value = value;
			this.type = type;
		}

		public EnchantmentBonus copy() {
			return new EnchantmentBonus(enchantment, stat, value, type);
		}
	}

	public static class RarityDefinition {
		/** Rarity ID, for example {@code LEGENDARY}. */
		public String id = "";
		/** Display name shown in tooltips when the rarity line is enabled. */
		public String name = "";
		/** Colour in {@code #RRGGBB} format. */
		public String color = "#FFFFFF";
		/** Sort order in the editor. */
		public int order = 0;

		public RarityDefinition() {
		}

		public RarityDefinition(String id, String name, String color, int order) {
			this.id = id;
			this.name = name;
			this.color = color;
			this.order = order;
		}

		public RarityDefinition copy() {
			return new RarityDefinition(id, name, color, order);
		}
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------------------------------------------------

	public StatDefinition findStat(String id) {
		if (id == null)
			return null;
		for (StatDefinition stat : stats)
			if (stat != null && stat.id != null && stat.id.equals(id))
				return stat;
		return null;
	}

	public ReforgeDefinition findReforge(String id) {
		if (id == null)
			return null;
		for (ReforgeDefinition reforge : reforges)
			if (reforge != null && reforge.id != null && reforge.id.equals(id))
				return reforge;
		return null;
	}

	public RarityDefinition findRarity(String id) {
		if (id == null)
			return null;
		for (RarityDefinition rarity : rarities)
			if (rarity != null && rarity.id != null && rarity.id.equals(id))
				return rarity;
		return null;
	}

	public List<StatDefinition> sortedStats() {
		List<StatDefinition> sorted = new ArrayList<>();
		for (StatDefinition stat : stats)
			if (stat != null)
				sorted.add(stat);
		sorted.sort((a, b) -> {
			int cmp = Integer.compare(a.order, b.order);
			if (cmp != 0)
				return cmp;
			return String.valueOf(a.id).compareTo(String.valueOf(b.id));
		});
		return sorted;
	}

	public List<RarityDefinition> sortedRarities() {
		List<RarityDefinition> sorted = new ArrayList<>();
		for (RarityDefinition rarity : rarities)
			if (rarity != null)
				sorted.add(rarity);
		sorted.sort((a, b) -> {
			int cmp = Integer.compare(a.order, b.order);
			if (cmp != 0)
				return cmp;
			return String.valueOf(a.id).compareTo(String.valueOf(b.id));
		});
		return sorted;
	}
}
