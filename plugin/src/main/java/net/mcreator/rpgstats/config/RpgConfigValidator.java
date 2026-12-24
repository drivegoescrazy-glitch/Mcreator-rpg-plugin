package net.mcreator.rpgstats.config;

import net.mcreator.rpgstats.config.RpgConfig.EnchantmentBonus;
import net.mcreator.rpgstats.config.RpgConfig.ItemDefinition;
import net.mcreator.rpgstats.config.RpgConfig.RarityDefinition;
import net.mcreator.rpgstats.config.RpgConfig.ReforgeDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;
import net.mcreator.rpgstats.config.RpgConfig.StatDefinition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Normalizes and validates {@link RpgConfig} objects. Normalization fixes harmless formatting issues (whitespace,
 * missing namespaces, upper/lower case of enumerated values) and returns a list of warnings. Validation reports
 * problems that would make the generated mod data inconsistent; the editor does not save a configuration that has
 * validation errors.
 */
public final class RpgConfigValidator {

	public static final Pattern ID_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,47}$");
	public static final Pattern UPPER_ID_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{0,31}$");
	public static final Pattern RESOURCE_LOCATION_PATTERN = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");
	public static final Pattern COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");

	private RpgConfigValidator() {
	}

	/**
	 * Normalizes the configuration in place.
	 *
	 * @return list of human readable warnings about values that were adjusted
	 */
	public static List<String> normalize(RpgConfig config) {
		List<String> warnings = new ArrayList<>();
		if (config == null)
			return warnings;

		if (config.schemaVersion <= 0)
			config.schemaVersion = 1;
		if (config.tooltips == null)
			config.tooltips = new RpgConfig.TooltipSettings();
		if (config.combat == null)
			config.combat = new RpgConfig.CombatSettings();
		if (config.rarities == null)
			config.rarities = new ArrayList<>();
		if (config.categories == null)
			config.categories = new ArrayList<>();
		if (config.stats == null)
			config.stats = new ArrayList<>();
		if (config.items == null)
			config.items = new java.util.LinkedHashMap<>();
		if (config.reforges == null)
			config.reforges = new ArrayList<>();
		if (config.enchantmentBonuses == null)
			config.enchantmentBonuses = new ArrayList<>();

		// categories
		List<String> categories = new ArrayList<>();
		Set<String> seenCategories = new HashSet<>();
		for (String category : config.categories) {
			if (category == null)
				continue;
			String normalized = category.trim().toUpperCase(Locale.ROOT);
			if (normalized.isEmpty())
				continue;
			if (!seenCategories.add(normalized)) {
				warnings.add("Duplicate category removed: " + normalized);
				continue;
			}
			categories.add(normalized);
		}
		config.categories = categories;

		// rarities
		config.rarities.removeIf(java.util.Objects::isNull);
		Set<String> seenRarities = new HashSet<>();
		for (RarityDefinition rarity : config.rarities) {
			rarity.id = upper(rarity.id);
			rarity.name = trim(rarity.name);
			rarity.color = normalizeColor(rarity.color, warnings, "Rarity " + rarity.id);
			if (rarity.name.isEmpty())
				rarity.name = rarity.id;
			if (!rarity.id.isEmpty() && !seenRarities.add(rarity.id))
				warnings.add("Duplicate rarity ID: " + rarity.id);
		}

		// stats
		config.stats.removeIf(java.util.Objects::isNull);
		Set<String> seenStats = new HashSet<>();
		for (StatDefinition stat : config.stats) {
			stat.id = lower(stat.id);
			stat.name = trim(stat.name);
			stat.symbol = trim(stat.symbol);
			stat.color = normalizeColor(stat.color, warnings, "Stat " + stat.id);
			stat.description = trim(stat.description);
			stat.decimals = Math.max(0, Math.min(3, stat.decimals));
			if (stat.name.isEmpty())
				stat.name = stat.id;
			if (!stat.id.isEmpty() && !seenStats.add(stat.id))
				warnings.add("Duplicate stat ID: " + stat.id);
		}

		// items
		Map<String, ItemDefinition> normalizedItems = new java.util.LinkedHashMap<>();
		for (Map.Entry<String, ItemDefinition> entry : config.items.entrySet()) {
			ItemDefinition definition = entry.getValue();
			if (definition == null)
				continue;
			String itemId = normalizeResourceLocation(entry.getKey());
			if (itemId.isEmpty())
				continue;
			if (normalizedItems.containsKey(itemId))
				warnings.add("Duplicate item entry merged: " + itemId);
			definition.category = upper(definition.category);
			definition.rarity = upper(definition.rarity);
			if (definition.stats == null)
				definition.stats = new java.util.LinkedHashMap<>();
			Map<String, Double> stats = new java.util.LinkedHashMap<>();
			for (Map.Entry<String, Double> statEntry : definition.stats.entrySet()) {
				String statId = lower(statEntry.getKey());
				Double value = statEntry.getValue();
				if (statId.isEmpty() || value == null || !Double.isFinite(value))
					continue;
				stats.put(statId, value);
			}
			definition.stats = stats;
			definition.defaultReforge = definition.defaultReforge == null || definition.defaultReforge.trim().isEmpty() ?
					null :
					lower(definition.defaultReforge);
			definition.lore = normalizeLines(definition.lore, 20, 200);
			definition.abilityName = cap(trim(definition.abilityName), 64);
			definition.abilityActivation = cap(trim(definition.abilityActivation), 32);
			definition.abilityDescription = normalizeLines(definition.abilityDescription, 20, 200);
			definition.abilityCostLabel = cap(trim(definition.abilityCostLabel), 48);
			definition.abilityCostValue = cap(trim(definition.abilityCostValue), 48);
			definition.abilityCooldown = cap(trim(definition.abilityCooldown), 32);
			normalizedItems.put(itemId, definition);
		}
		config.items = normalizedItems;

		// reforges
		config.reforges.removeIf(java.util.Objects::isNull);
		Set<String> seenReforges = new HashSet<>();
		for (ReforgeDefinition reforge : config.reforges) {
			reforge.id = lower(reforge.id);
			reforge.name = trim(reforge.name);
			reforge.description = trim(reforge.description);
			reforge.color = normalizeColor(reforge.color, warnings, "Reforge " + reforge.id);
			if (reforge.name.isEmpty())
				reforge.name = reforge.id;
			if (reforge.categories == null)
				reforge.categories = new ArrayList<>();
			List<String> reforgeCategories = new ArrayList<>();
			Set<String> seen = new HashSet<>();
			for (String category : reforge.categories) {
				String normalized = upper(category);
				if (!normalized.isEmpty() && seen.add(normalized))
					reforgeCategories.add(normalized);
			}
			reforge.categories = reforgeCategories;
			if (reforge.items == null)
				reforge.items = new ArrayList<>();
			List<String> reforgeItems = new ArrayList<>();
			Set<String> seenItems = new HashSet<>();
			for (String item : reforge.items) {
				String normalized = normalizeResourceLocation(item);
				if (!normalized.isEmpty() && seenItems.add(normalized))
					reforgeItems.add(normalized);
			}
			reforge.items = reforgeItems;
			reforge.bonuses = normalizeBonuses(reforge.bonuses);
			Map<String, List<StatBonus>> rarityBonuses = new java.util.LinkedHashMap<>();
			if (reforge.rarityBonuses != null) {
				for (Map.Entry<String, List<StatBonus>> entry : reforge.rarityBonuses.entrySet()) {
					String rarity = upper(entry.getKey());
					if (rarity.isEmpty())
						continue;
					List<StatBonus> bonuses = normalizeBonuses(entry.getValue());
					if (!bonuses.isEmpty())
						rarityBonuses.put(rarity, bonuses);
				}
			}
			reforge.rarityBonuses = rarityBonuses;
			if (!reforge.id.isEmpty() && !seenReforges.add(reforge.id))
				warnings.add("Duplicate reforge ID: " + reforge.id);
		}

		// enchantment bonuses
		config.enchantmentBonuses.removeIf(java.util.Objects::isNull);
		for (EnchantmentBonus bonus : config.enchantmentBonuses) {
			bonus.enchantment = normalizeResourceLocation(bonus.enchantment);
			bonus.stat = lower(bonus.stat);
			bonus.type = normalizeType(bonus.type);
		}

		return warnings;
	}

	private static List<String> normalizeLines(List<String> lines, int maxLines, int maxLength) {
		List<String> normalized = new ArrayList<>();
		if (lines == null)
			return normalized;
		for (String line : lines) {
			String value = cap(trim(line), maxLength);
			if (value.isEmpty())
				continue;
			normalized.add(value);
			if (normalized.size() >= maxLines)
				break;
		}
		return normalized;
	}

	private static String cap(String value, int maxLength) {
		if (value == null)
			return "";
		return value.length() > maxLength ? value.substring(0, maxLength) : value;
	}

	private static List<StatBonus> normalizeBonuses(List<StatBonus> bonuses) {
		List<StatBonus> normalized = new ArrayList<>();
		if (bonuses == null)
			return normalized;
		for (StatBonus bonus : bonuses) {
			if (bonus == null)
				continue;
			bonus.stat = lower(bonus.stat);
			bonus.type = normalizeType(bonus.type);
			if (bonus.stat.isEmpty())
				continue;
			normalized.add(bonus);
		}
		return normalized;
	}

	private static String normalizeType(String type) {
		String normalized = upper(type);
		return "MULTIPLICATIVE".equals(normalized) ? "MULTIPLICATIVE" : "ADDITIVE";
	}

	private static String normalizeColor(String color, List<String> warnings, String owner) {
		String normalized = trim(color).toUpperCase(Locale.ROOT);
		if (!normalized.startsWith("#"))
			normalized = "#" + normalized;
		if (!COLOR_PATTERN.matcher(normalized).matches()) {
			if (!normalized.isEmpty() && !"#".equals(normalized))
				warnings.add(owner + ": invalid colour '" + color + "', using #FFFFFF.");
			return "#FFFFFF";
		}
		return normalized;
	}

	/** Normalizes a resource location. Adds the minecraft namespace when no namespace is present. */
	public static String normalizeResourceLocation(String input) {
		String value = trim(input).toLowerCase(Locale.ROOT);
		if (value.isEmpty())
			return "";
		if (!value.contains(":"))
			value = "minecraft:" + value;
		return value;
	}

	private static String trim(String value) {
		return value == null ? "" : value.trim();
	}

	private static String upper(String value) {
		return trim(value).toUpperCase(Locale.ROOT);
	}

	private static String lower(String value) {
		return trim(value).toLowerCase(Locale.ROOT);
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Validation
	// ---------------------------------------------------------------------------------------------------------------

	/**
	 * Validates the configuration.
	 *
	 * @return list of validation errors; empty when the configuration is valid
	 */
	public static List<String> validate(RpgConfig config) {
		List<String> errors = new ArrayList<>();
		if (config == null) {
			errors.add("Configuration is missing.");
			return errors;
		}

		if (config.stats == null || config.stats.isEmpty())
			errors.add("At least one statistic must be defined.");

		Set<String> statIds = new HashSet<>();
		if (config.stats != null) {
			for (StatDefinition stat : config.stats) {
				if (stat == null) {
					errors.add("Statistics list contains an empty entry.");
					continue;
				}
				String label = "Statistic '" + stat.id + "'";
				if (stat.id == null || !ID_PATTERN.matcher(stat.id).matches())
					errors.add(label + ": ID must start with a lowercase letter and use only lowercase letters, digits and underscores (max 48 characters).");
				else if (!statIds.add(stat.id))
					errors.add(label + ": duplicate ID.");
				if (stat.name == null || stat.name.trim().isEmpty())
					errors.add(label + ": display name is required.");
				if (stat.color == null || !COLOR_PATTERN.matcher(stat.color).matches())
					errors.add(label + ": colour must use the #RRGGBB format.");
				if (stat.decimals < 0 || stat.decimals > 3)
					errors.add(label + ": decimals must be between 0 and 3.");
				if (stat.symbol == null)
					errors.add(label + ": symbol must not be null.");
			}
		}

		Set<String> rarityIds = new HashSet<>();
		if (config.rarities != null) {
			for (RarityDefinition rarity : config.rarities) {
				if (rarity == null)
					continue;
				String label = "Rarity '" + rarity.id + "'";
				if (rarity.id == null || !UPPER_ID_PATTERN.matcher(rarity.id).matches())
					errors.add(label + ": ID must use uppercase letters, digits and underscores (max 32 characters).");
				else if (!rarityIds.add(rarity.id))
					errors.add(label + ": duplicate ID.");
				if (rarity.name == null || rarity.name.trim().isEmpty())
					errors.add(label + ": display name is required.");
				if (rarity.color == null || !COLOR_PATTERN.matcher(rarity.color).matches())
					errors.add(label + ": colour must use the #RRGGBB format.");
			}
		}

		Set<String> categoryIds = new HashSet<>();
		if (config.categories != null) {
			for (String category : config.categories) {
				if (category == null || !UPPER_ID_PATTERN.matcher(category).matches())
					errors.add("Category '" + category + "': ID must use uppercase letters, digits and underscores.");
				else if (!categoryIds.add(category))
					errors.add("Category '" + category + "': duplicate ID.");
			}
		}

		if (config.items != null) {
			for (Map.Entry<String, ItemDefinition> entry : config.items.entrySet()) {
				String itemId = entry.getKey();
				ItemDefinition definition = entry.getValue();
				String label = "Item '" + itemId + "'";
				if (itemId == null || !RESOURCE_LOCATION_PATTERN.matcher(itemId).matches())
					errors.add(label + ": item ID must be a resource location such as minecraft:diamond_sword.");
				if (definition == null) {
					errors.add(label + ": definition is empty.");
					continue;
				}
				if (definition.category == null || !categoryIds.contains(definition.category))
					errors.add(label + ": unknown category '" + definition.category + "'.");
				if (definition.rarity == null || (config.rarities != null && !config.rarities.isEmpty()
						&& !rarityIds.contains(definition.rarity)))
					errors.add(label + ": unknown rarity '" + definition.rarity + "'.");
				if (definition.stats != null) {
					for (Map.Entry<String, Double> stat : definition.stats.entrySet()) {
						if (!statIds.contains(stat.getKey()))
							errors.add(label + ": unknown stat '" + stat.getKey() + "'.");
						if (stat.getValue() == null || !Double.isFinite(stat.getValue()))
							errors.add(label + ": stat '" + stat.getKey() + "' has an invalid value.");
					}
				}
				if (definition.defaultReforge != null && !definition.defaultReforge.isEmpty()
						&& config.findReforge(definition.defaultReforge) == null)
					errors.add(label + ": unknown default reforge '" + definition.defaultReforge + "'.");
			}
		}

		Set<String> reforgeIds = new HashSet<>();
		if (config.reforges != null) {
			for (ReforgeDefinition reforge : config.reforges) {
				if (reforge == null) {
					errors.add("Reforge list contains an empty entry.");
					continue;
				}
				String label = "Reforge '" + reforge.id + "'";
				if (reforge.id == null || !ID_PATTERN.matcher(reforge.id).matches())
					errors.add(label + ": ID must start with a lowercase letter and use only lowercase letters, digits and underscores (max 48 characters).");
				else if (!reforgeIds.add(reforge.id))
					errors.add(label + ": duplicate ID.");
				if (reforge.name == null || reforge.name.trim().isEmpty())
					errors.add(label + ": display name is required.");
				if (reforge.color == null || !COLOR_PATTERN.matcher(reforge.color).matches())
					errors.add(label + ": colour must use the #RRGGBB format.");
				if (reforge.categories != null) {
					for (String category : reforge.categories)
						if (!categoryIds.contains(category))
							errors.add(label + ": unknown category '" + category + "'.");
				}
				if (reforge.items != null) {
					for (String item : reforge.items)
						if (item == null || !RESOURCE_LOCATION_PATTERN.matcher(item).matches())
							errors.add(label + ": invalid item ID '" + item + "'.");
				}
				validateBonuses(errors, label, reforge.bonuses, statIds);
				if (reforge.rarityBonuses != null) {
					for (Map.Entry<String, List<StatBonus>> rarityEntry : reforge.rarityBonuses.entrySet()) {
						if (!rarityIds.contains(rarityEntry.getKey()))
							errors.add(label + ": rarity bonus for unknown rarity '" + rarityEntry.getKey() + "'.");
						validateBonuses(errors, label + " (" + rarityEntry.getKey() + ")", rarityEntry.getValue(),
								statIds);
					}
				}
			}
		}

		if (config.enchantmentBonuses != null) {
			for (EnchantmentBonus bonus : config.enchantmentBonuses) {
				if (bonus == null)
					continue;
				String label = "Enchantment bonus '" + bonus.enchantment + "'";
				if (bonus.enchantment == null || !RESOURCE_LOCATION_PATTERN.matcher(bonus.enchantment).matches())
					errors.add(label + ": enchantment must be a resource location such as minecraft:sharpness.");
				if (!statIds.contains(bonus.stat))
					errors.add(label + ": unknown stat '" + bonus.stat + "'.");
				if (!"ADDITIVE".equals(bonus.type) && !"MULTIPLICATIVE".equals(bonus.type))
					errors.add(label + ": type must be ADDITIVE or MULTIPLICATIVE.");
				if (!Double.isFinite(bonus.value))
					errors.add(label + ": value must be a finite number.");
			}
		}

		return errors;
	}

	private static void validateBonuses(List<String> errors, String label, List<StatBonus> bonuses,
			Set<String> statIds) {
		if (bonuses == null)
			return;
		for (StatBonus bonus : bonuses) {
			if (bonus == null)
				continue;
			if (!statIds.contains(bonus.stat))
				errors.add(label + ": bonus refers to unknown stat '" + bonus.stat + "'.");
			if (!"ADDITIVE".equals(bonus.type) && !"MULTIPLICATIVE".equals(bonus.type))
				errors.add(label + ": bonus type must be ADDITIVE or MULTIPLICATIVE.");
			if (!Double.isFinite(bonus.value))
				errors.add(label + ": bonus value must be a finite number.");
			if ("MULTIPLICATIVE".equals(bonus.type) && bonus.value <= -100)
				errors.add(label + ": multiplicative bonus for stat '" + bonus.stat + "' must be greater than -100%.");
		}
	}
}
