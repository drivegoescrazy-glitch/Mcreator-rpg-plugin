package net.mcreator.rpgstats.gen;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.EnchantmentBonus;
import net.mcreator.rpgstats.config.RpgConfig.ItemDefinition;
import net.mcreator.rpgstats.config.RpgConfig.RarityDefinition;
import net.mcreator.rpgstats.config.RpgConfig.ReforgeDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;
import net.mcreator.rpgstats.config.RpgConfig.StatDefinition;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Generates the Java source of {@code RpgStatsData} embedded into mods built with MCreator. The generated class has
 * no Minecraft dependencies; it only contains the statistics, items, reforges, rarities and settings from the
 * workspace configuration.
 * <p>
 * This class is pure Java so it can be tested without MCreator, Minecraft or NeoForge on the classpath.
 */
public final class RpgDataGenerator {

	private static final String INDENT = "    ";

	private RpgDataGenerator() {
	}

	/**
	 * Generates the complete {@code RpgStatsData.java} source.
	 *
	 * @param config      normalized configuration
	 * @param packageName base package of the generated mod
	 * @param modid       mod ID of the generated mod
	 */
	public static String generate(RpgConfig config, String packageName, String modid) {
		StringBuilder out = new StringBuilder(32768);

		out.append("package ").append(packageName).append(".rpgstats;\n\n");
		out.append("import java.util.ArrayList;\n");
		out.append("import java.util.Collections;\n");
		out.append("import java.util.LinkedHashMap;\n");
		out.append("import java.util.List;\n");
		out.append("import java.util.Map;\n\n");
		out.append("/**\n");
		out.append(" * Generated RPG statistics data for mod ").append(escapeComment(modid)).append(".\n");
		out.append(" * <p>\n");
		out.append(" * This file is generated from the RPG Statistics tab of MCreator. Do not edit it manually:\n");
		out.append(" * changes are overwritten on the next build. Edit the statistics in MCreator instead.\n");
		out.append(" */\n");
		out.append("public final class RpgStatsData {\n\n");

		out.append(INDENT).append("public static final String MODID = ").append(quote(modid)).append(";\n\n");

		out.append(INDENT).append("public static final Map<String, RpgStat> STATS;\n");
		out.append(INDENT).append("public static final List<String> STAT_ORDER;\n");
		out.append(INDENT).append("public static final Map<String, RarityDef> RARITIES;\n");
		out.append(INDENT).append("public static final List<String> CATEGORIES;\n");
		out.append(INDENT).append("public static final Map<String, ItemDef> ITEMS;\n");
		out.append(INDENT).append("public static final Map<String, ReforgeDef> REFORGES;\n");
		out.append(INDENT).append("public static final List<EnchantmentBonus> ENCHANTMENT_BONUSES;\n\n");

		out.append(INDENT).append("public static final boolean SHOW_ZERO_STATS = ")
				.append(config.tooltips.showZeroStats).append(";\n");
		out.append(INDENT).append("public static final boolean SHOW_REFORGE_LINE = ")
				.append(config.tooltips.showReforgeLine).append(";\n");
		out.append(INDENT).append("public static final boolean SHOW_RARITY_LINE = ")
				.append(config.tooltips.showRarityLine).append(";\n");
		out.append(INDENT).append("public static final boolean SHOW_REFORGEABLE_LINE = ")
				.append(config.tooltips.showReforgeableLine).append(";\n");
		out.append(INDENT).append("public static final boolean COMBAT_ENABLED = ")
				.append(config.combat.enabled).append(";\n");
		out.append(INDENT).append("public static final boolean COMBAT_CRIT_ENABLED = ")
				.append(config.combat.critEnabled).append(";\n");
		out.append(INDENT).append("public static final boolean COMBAT_DEFENSE_ENABLED = ")
				.append(config.combat.defenseEnabled).append(";\n");
		out.append(INDENT).append("public static final boolean COMBAT_HEALTH_ENABLED = ")
				.append(config.combat.healthEnabled).append(";\n\n");

		out.append(INDENT).append("static {\n");

		// stats
		out.append(INDENT).append(INDENT).append("Map<String, RpgStat> stats = new LinkedHashMap<>();\n");
		for (StatDefinition stat : config.sortedStats()) {
			out.append(INDENT).append(INDENT).append("stats.put(").append(quote(stat.id)).append(", new RpgStat(")
					.append(quote(stat.id)).append(", ").append(quote(stat.name)).append(", ")
					.append(quote(stat.symbol)).append(", ").append(hexColor(stat.color)).append(", ")
					.append(stat.percent).append(", ").append(stat.decimals).append(", ").append(stat.order)
					.append(", ").append(quote(stat.description)).append("));\n");
		}
		out.append(INDENT).append(INDENT).append("STATS = Collections.unmodifiableMap(stats);\n");
		out.append(INDENT).append(INDENT).append("STAT_ORDER = List.copyOf(stats.keySet());\n\n");

		// rarities
		out.append(INDENT).append(INDENT).append("Map<String, RarityDef> rarities = new LinkedHashMap<>();\n");
		for (RarityDefinition rarity : config.sortedRarities()) {
			out.append(INDENT).append(INDENT).append("rarities.put(").append(quote(rarity.id))
					.append(", new RarityDef(").append(quote(rarity.id)).append(", ").append(quote(rarity.name))
					.append(", ").append(hexColor(rarity.color)).append(", ").append(rarity.order).append("));\n");
		}
		out.append(INDENT).append(INDENT).append("RARITIES = Collections.unmodifiableMap(rarities);\n\n");

		// categories
		out.append(INDENT).append(INDENT).append("List<String> categories = new ArrayList<>();\n");
		for (String category : config.categories)
			out.append(INDENT).append(INDENT).append("categories.add(").append(quote(category)).append(");\n");
		out.append(INDENT).append(INDENT).append("CATEGORIES = Collections.unmodifiableList(categories);\n\n");

		// items
		out.append(INDENT).append(INDENT).append("Map<String, ItemDef> items = new LinkedHashMap<>();\n");
		int itemIndex = 0;
		for (Map.Entry<String, ItemDefinition> entry : config.items.entrySet()) {
			ItemDefinition definition = entry.getValue();
			String var = "item" + itemIndex++;
			out.append(INDENT).append(INDENT).append("ItemDef ").append(var).append(" = new ItemDef(")
					.append(quote(entry.getKey())).append(", ").append(quote(definition.category)).append(", ")
					.append(quote(definition.rarity)).append(");\n");
			for (Map.Entry<String, Double> stat : definition.stats.entrySet()) {
				out.append(INDENT).append(INDENT).append(var).append(".stats.put(").append(quote(stat.getKey()))
						.append(", ").append(number(stat.getValue())).append(");\n");
			}
			if (definition.defaultReforge != null && !definition.defaultReforge.isEmpty())
				out.append(INDENT).append(INDENT).append(var).append(".defaultReforge = ")
						.append(quote(definition.defaultReforge)).append(";\n");
			if (definition.lore != null) {
				for (String line : definition.lore) {
					if (line != null && !line.trim().isEmpty())
						out.append(INDENT).append(INDENT).append(var).append(".lore.add(")
								.append(quote(line.trim())).append(");\n");
				}
			}
			if (definition.abilityName != null && !definition.abilityName.trim().isEmpty()) {
				out.append(INDENT).append(INDENT).append(var).append(".abilityName = ")
						.append(quote(definition.abilityName.trim())).append(";\n");
				if (definition.abilityActivation != null && !definition.abilityActivation.trim().isEmpty())
					out.append(INDENT).append(INDENT).append(var).append(".abilityActivation = ")
							.append(quote(definition.abilityActivation.trim())).append(";\n");
				if (definition.abilityDescription != null) {
					for (String line : definition.abilityDescription) {
						if (line != null && !line.trim().isEmpty())
							out.append(INDENT).append(INDENT).append(var).append(".abilityDescription.add(")
									.append(quote(line.trim())).append(");\n");
					}
				}
				if (definition.abilityCostLabel != null && !definition.abilityCostLabel.trim().isEmpty()
						&& definition.abilityCostValue != null && !definition.abilityCostValue.trim().isEmpty()) {
					out.append(INDENT).append(INDENT).append(var).append(".abilityCostLabel = ")
							.append(quote(definition.abilityCostLabel.trim())).append(";\n");
					out.append(INDENT).append(INDENT).append(var).append(".abilityCostValue = ")
							.append(quote(definition.abilityCostValue.trim())).append(";\n");
				}
				if (definition.abilityCooldown != null && !definition.abilityCooldown.trim().isEmpty())
					out.append(INDENT).append(INDENT).append(var).append(".abilityCooldown = ")
							.append(quote(definition.abilityCooldown.trim())).append(";\n");
			}
			if (!definition.reforgeable)
				out.append(INDENT).append(INDENT).append(var).append(".reforgeable = false;\n");
			out.append(INDENT).append(INDENT).append("items.put(").append(var).append(".itemId, ").append(var)
					.append(");\n");
		}
		out.append(INDENT).append(INDENT).append("ITEMS = Collections.unmodifiableMap(items);\n\n");

		// reforges
		out.append(INDENT).append(INDENT).append("Map<String, ReforgeDef> reforges = new LinkedHashMap<>();\n");
		int reforgeIndex = 0;
		for (ReforgeDefinition reforge : config.reforges) {
			String var = "reforge" + reforgeIndex++;
			out.append(INDENT).append(INDENT).append("ReforgeDef ").append(var).append(" = new ReforgeDef(")
					.append(quote(reforge.id)).append(", ").append(quote(reforge.name)).append(", ")
					.append(hexColor(reforge.color)).append(", ").append(quote(reforge.description)).append(");\n");
			for (String category : reforge.categories)
				out.append(INDENT).append(INDENT).append(var).append(".categories.add(").append(quote(category))
						.append(");\n");
			for (String item : reforge.items)
				out.append(INDENT).append(INDENT).append(var).append(".items.add(").append(quote(item))
						.append(");\n");
			for (StatBonus bonus : reforge.bonuses)
				out.append(INDENT).append(INDENT).append(var).append(".bonuses.add(").append(bonusLiteral(bonus))
						.append(");\n");
			for (Map.Entry<String, List<StatBonus>> rarityEntry : reforge.rarityBonuses.entrySet()) {
				out.append(INDENT).append(INDENT).append(var).append(".rarityBonuses.put(")
						.append(quote(rarityEntry.getKey())).append(", List.of(");
				boolean first = true;
				for (StatBonus bonus : rarityEntry.getValue()) {
					if (!first)
						out.append(", ");
					out.append(bonusLiteral(bonus));
					first = false;
				}
				out.append("));\n");
			}
			out.append(INDENT).append(INDENT).append("reforges.put(").append(var).append(".id, ").append(var)
					.append(");\n");
		}
		out.append(INDENT).append(INDENT).append("REFORGES = Collections.unmodifiableMap(reforges);\n\n");

		// enchantment bonuses
		out.append(INDENT).append(INDENT).append("List<EnchantmentBonus> enchantmentBonuses = new ArrayList<>();\n");
		for (EnchantmentBonus bonus : config.enchantmentBonuses) {
			out.append(INDENT).append(INDENT).append("enchantmentBonuses.add(new EnchantmentBonus(")
					.append(quote(bonus.enchantment)).append(", ").append(quote(bonus.stat)).append(", ")
					.append(number(bonus.value)).append(", ").append("MULTIPLICATIVE".equals(bonus.type))
					.append("));\n");
		}
		out.append(INDENT).append(INDENT).append("ENCHANTMENT_BONUSES = Collections.unmodifiableList(enchantmentBonuses);\n");
		out.append(INDENT).append("}\n\n");

		out.append(INDENT).append("private RpgStatsData() {\n").append(INDENT).append("}\n\n");

		appendDataClasses(out);

		out.append("}\n");
		return out.toString();
	}

	private static void appendDataClasses(StringBuilder out) {
		String i = INDENT;
		String i2 = INDENT + INDENT;
		String i3 = INDENT + INDENT + INDENT;

		// RpgStat
		out.append(i).append("/** Definition of one statistic. */\n");
		out.append(i).append("public static final class RpgStat {\n");
		out.append(i2).append("public final String id;\n");
		out.append(i2).append("public final String name;\n");
		out.append(i2).append("public final String symbol;\n");
		out.append(i2).append("public final int color;\n");
		out.append(i2).append("public final boolean percent;\n");
		out.append(i2).append("public final int decimals;\n");
		out.append(i2).append("public final int order;\n");
		out.append(i2).append("public final String description;\n\n");
		out.append(i2).append("RpgStat(String id, String name, String symbol, int color, boolean percent, int decimals,\n");
		out.append(i2).append(i).append("int order, String description) {\n");
		out.append(i3).append("this.id = id;\n");
		out.append(i3).append("this.name = name;\n");
		out.append(i3).append("this.symbol = symbol;\n");
		out.append(i3).append("this.color = color;\n");
		out.append(i3).append("this.percent = percent;\n");
		out.append(i3).append("this.decimals = decimals;\n");
		out.append(i3).append("this.order = order;\n");
		out.append(i3).append("this.description = description;\n");
		out.append(i2).append("}\n");
		out.append(i).append("}\n\n");

		// RarityDef
		out.append(i).append("/** Definition of an item rarity. */\n");
		out.append(i).append("public static final class RarityDef {\n");
		out.append(i2).append("public final String id;\n");
		out.append(i2).append("public final String name;\n");
		out.append(i2).append("public final int color;\n");
		out.append(i2).append("public final int order;\n\n");
		out.append(i2).append("RarityDef(String id, String name, int color, int order) {\n");
		out.append(i3).append("this.id = id;\n");
		out.append(i3).append("this.name = name;\n");
		out.append(i3).append("this.color = color;\n");
		out.append(i3).append("this.order = order;\n");
		out.append(i2).append("}\n");
		out.append(i).append("}\n\n");

		// ItemDef
		out.append(i).append("/** Base definition of an item with RPG statistics. */\n");
		out.append(i).append("public static final class ItemDef {\n");
		out.append(i2).append("public final String itemId;\n");
		out.append(i2).append("public final String category;\n");
		out.append(i2).append("public final String rarity;\n");
		out.append(i2).append("public final Map<String, Double> stats = new LinkedHashMap<>();\n");
		out.append(i2).append("public String defaultReforge;\n");
		out.append(i2).append("public final List<String> lore = new ArrayList<>();\n");
		out.append(i2).append("public String abilityName = \"\";\n");
		out.append(i2).append("public String abilityActivation = \"\";\n");
		out.append(i2).append("public final List<String> abilityDescription = new ArrayList<>();\n");
		out.append(i2).append("public String abilityCostLabel = \"\";\n");
		out.append(i2).append("public String abilityCostValue = \"\";\n");
		out.append(i2).append("public String abilityCooldown = \"\";\n");
		out.append(i2).append("public boolean reforgeable = true;\n\n");
		out.append(i2).append("ItemDef(String itemId, String category, String rarity) {\n");
		out.append(i3).append("this.itemId = itemId;\n");
		out.append(i3).append("this.category = category;\n");
		out.append(i3).append("this.rarity = rarity;\n");
		out.append(i2).append("}\n");
		out.append(i).append("}\n\n");

		// Bonus
		out.append(i).append("/** A stat bonus. Multiplicative bonuses hold values in percent (10 = +10%). */\n");
		out.append(i).append("public static final class Bonus {\n");
		out.append(i2).append("public final String stat;\n");
		out.append(i2).append("public final double value;\n");
		out.append(i2).append("public final boolean multiplicative;\n\n");
		out.append(i2).append("Bonus(String stat, double value, boolean multiplicative) {\n");
		out.append(i3).append("this.stat = stat;\n");
		out.append(i3).append("this.value = value;\n");
		out.append(i3).append("this.multiplicative = multiplicative;\n");
		out.append(i2).append("}\n");
		out.append(i).append("}\n\n");

		// ReforgeDef
		out.append(i).append("/** Definition of a reforge. */\n");
		out.append(i).append("public static final class ReforgeDef {\n");
		out.append(i2).append("public final String id;\n");
		out.append(i2).append("public final String name;\n");
		out.append(i2).append("public final int color;\n");
		out.append(i2).append("public final String description;\n");
		out.append(i2).append("public final List<String> categories = new ArrayList<>();\n");
		out.append(i2).append("public final List<String> items = new ArrayList<>();\n");
		out.append(i2).append("public final List<Bonus> bonuses = new ArrayList<>();\n");
		out.append(i2).append("public final Map<String, List<Bonus>> rarityBonuses = new LinkedHashMap<>();\n\n");
		out.append(i2).append("ReforgeDef(String id, String name, int color, String description) {\n");
		out.append(i3).append("this.id = id;\n");
		out.append(i3).append("this.name = name;\n");
		out.append(i3).append("this.color = color;\n");
		out.append(i3).append("this.description = description;\n");
		out.append(i2).append("}\n");
		out.append(i).append("}\n\n");

		// EnchantmentBonus
		out.append(i).append("/** A per-level stat bonus granted by an enchantment. */\n");
		out.append(i).append("public static final class EnchantmentBonus {\n");
		out.append(i2).append("public final String enchantment;\n");
		out.append(i2).append("public final String stat;\n");
		out.append(i2).append("public final double value;\n");
		out.append(i2).append("public final boolean multiplicative;\n\n");
		out.append(i2).append("EnchantmentBonus(String enchantment, String stat, double value, boolean multiplicative) {\n");
		out.append(i3).append("this.enchantment = enchantment;\n");
		out.append(i3).append("this.stat = stat;\n");
		out.append(i3).append("this.value = value;\n");
		out.append(i3).append("this.multiplicative = multiplicative;\n");
		out.append(i2).append("}\n");
		out.append(i).append("}\n");
	}

	private static String bonusLiteral(StatBonus bonus) {
		return "new Bonus(" + quote(bonus.stat) + ", " + number(bonus.value) + ", "
				+ "MULTIPLICATIVE".equals(bonus.type) + ")";
	}

	private static String hexColor(String color) {
		try {
			return "0x" + color.substring(1).toUpperCase(Locale.ROOT);
		} catch (Exception e) {
			return "0xFFFFFF";
		}
	}

	private static String number(double value) {
		if (!Double.isFinite(value))
			return "0.0";
		if (value == 0)
			return "0.0";
		String text = Double.toString(value);
		if (text.indexOf('.') < 0 && text.indexOf('e') < 0 && text.indexOf('E') < 0)
			text = text + ".0";
		return text;
	}

	private static String escapeComment(String text) {
		return text == null ? "" : text.replace("*/", "* /");
	}

	/**
	 * Escapes a string as a Java string literal. Non-ASCII characters are emitted as unicode escapes so the
	 * generated source is independent of the file encoding used by the build.
	 */
	public static String quote(String text) {
		if (text == null)
			return "\"\"";
		StringBuilder sb = new StringBuilder(text.length() + 16);
		sb.append('"');
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
				case '\\' -> sb.append("\\\\");
				case '"' -> sb.append("\\\"");
				case '\n' -> sb.append("\\n");
				case '\r' -> sb.append("\\r");
				case '\t' -> sb.append("\\t");
				case '\b' -> sb.append("\\b");
				case '\f' -> sb.append("\\f");
				default -> {
					if (c < 0x20 || c > 0x7e)
						sb.append(String.format("\\u%04x", (int) c));
					else
						sb.append(c);
				}
			}
		}
		sb.append('"');
		return sb.toString();
	}
}
