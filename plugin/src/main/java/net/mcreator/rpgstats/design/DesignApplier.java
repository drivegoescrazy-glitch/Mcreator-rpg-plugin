package net.mcreator.rpgstats.design;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.ItemDefinition;
import net.mcreator.rpgstats.config.RpgConfig.RarityDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatDefinition;
import net.mcreator.rpgstats.config.RpgConfigValidator;
import net.mcreator.rpgstats.design.WeaponDesign.ItemSpec;
import net.mcreator.rpgstats.design.WeaponDesign.RaritySpec;
import net.mcreator.rpgstats.design.WeaponDesign.StatSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Applies a {@link WeaponDesign} to an {@link RpgConfig}: adds missing statistics, rarities and categories, adds or
 * updates the item definitions (base statistics, rarity, category, default reforge) and returns the items for which
 * MCreator item elements should be created. Pure Java, no MCreator dependencies.
 */
public final class DesignApplier {

	private DesignApplier() {
	}

	/** One design item that was applied to the configuration. */
	public record ImportedItem(String itemId, String elementName, ItemSpec design) {
	}

	/** Result of applying a design. */
	public static final class Result {
		public final List<ImportedItem> items = new ArrayList<>();
		public final List<String> warnings = new ArrayList<>();
		public final List<String> errors = new ArrayList<>();
		public final List<String> addedStats = new ArrayList<>();
		public final List<String> addedRarities = new ArrayList<>();
		public final List<String> addedCategories = new ArrayList<>();
	}

	/**
	 * Applies the design to the configuration in place.
	 *
	 * @param config configuration to change
	 * @param design parsed design file
	 * @param modid  mod ID of the workspace, used to build the item IDs
	 */
	public static Result apply(RpgConfig config, WeaponDesign design, String modid) {
		Result result = new Result();
		if (config == null || design == null)
			return result;
		RpgConfigValidator.normalize(config);
		String namespace = modid == null || modid.isBlank() ? "mod" : modid.trim().toLowerCase(Locale.ROOT);

		// 1) new statistic definitions
		for (StatSpec spec : design.stats) {
			if (config.findStat(spec.id) != null)
				continue;
			String id = spec.id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
			if (!RpgConfigValidator.ID_PATTERN.matcher(id).matches()) {
				result.warnings.add("Statistic '" + spec.id + "' has an invalid ID and was skipped.");
				continue;
			}
			String name = spec.name == null || spec.name.isBlank() ? id : spec.name.trim();
			String color = normalizeColor(spec.color);
			StatDefinition stat = new StatDefinition(id, name, spec.symbol == null ? "" : spec.symbol.trim(), color,
					spec.percent, Math.max(0, Math.min(3, spec.decimals)), spec.order,
					spec.description == null ? "" : spec.description.trim());
			config.stats.add(stat);
			result.addedStats.add(id);
		}

		for (ItemSpec spec : design.items) {
			String registryName = normalizeRegistryName(spec.registryName, spec.name);
			if (registryName.isEmpty()) {
				result.errors.add("A weapon has neither a name nor an item ID.");
				continue;
			}
			String itemId = namespace + ":" + registryName;
			String label = spec.name == null || spec.name.isBlank() ? itemId : "'" + spec.name.trim() + "'";

			// 2) rarity
			String rarityId = normalizeRarityId(spec.rarity);
			if (rarityId.isEmpty()) {
				result.errors.add("Weapon " + label + ": rarity is missing.");
				continue;
			}
			RarityDefinition rarity = config.findRarity(rarityId);
			if (rarity == null) {
				int maxOrder = 0;
				for (RarityDefinition existing : config.rarities)
					maxOrder = Math.max(maxOrder, existing.order);
				String rarityName = spec.rarity.name == null || spec.rarity.name.isBlank() ? rarityId :
						spec.rarity.name.trim();
				rarity = new RarityDefinition(rarityId, rarityName, normalizeColor(spec.rarity.color),
						spec.rarity.order != 0 ? spec.rarity.order : maxOrder + 10);
				config.rarities.add(rarity);
				result.addedRarities.add(rarityId);
			}

			// 3) category
			String category = spec.category == null ? "" : spec.category.trim().toUpperCase(Locale.ROOT);
			if (category.isEmpty())
				category = "SWORD";
			if (!RpgConfigValidator.UPPER_ID_PATTERN.matcher(category).matches())
				category = "OTHER";
			if (!config.categories.contains(category)) {
				config.categories.add(category);
				result.addedCategories.add(category);
			}

			// 4) statistics of the weapon
			Map<String, Double> stats = new LinkedHashMap<>();
			boolean statProblem = false;
			for (Map.Entry<String, Double> entry : spec.stats.entrySet()) {
				String statId = entry.getKey() == null ? "" : entry.getKey().trim().toLowerCase(Locale.ROOT);
				if (statId.isEmpty())
					continue;
				if (config.findStat(statId) == null) {
					result.errors.add("Weapon " + label + ": unknown statistic '" + statId + "' was skipped.");
					statProblem = true;
					continue;
				}
				Double value = entry.getValue();
				if (value == null || !Double.isFinite(value))
					continue;
				stats.put(statId, value);
			}
			if (statProblem && stats.isEmpty())
				continue;

			// 5) item definition
			ItemDefinition definition = new ItemDefinition();
			definition.category = category;
			definition.rarity = rarityId;
			definition.stats = stats;
			String reforge = spec.defaultReforge == null ? "" : spec.defaultReforge.trim().toLowerCase(Locale.ROOT);
			if (!reforge.isEmpty()) {
				if (config.findReforge(reforge) == null)
					result.warnings.add("Weapon " + label + ": default reforge '" + reforge
							+ "' does not exist and was ignored.");
				else
					definition.defaultReforge = reforge;
			}
			boolean existed = config.items.containsKey(itemId);
			config.items.put(itemId, definition);
			if (existed)
				result.warnings.add("Weapon " + label + ": the existing definition of " + itemId + " was updated.");

			// 6) vanilla Minecraft texture (optional)
			String texture = WeaponDesign.normalizeTexture(spec.texture);
			if (!texture.isEmpty() && !texture.matches("[a-z0-9_]+")) {
				result.warnings.add("Weapon " + label + ": texture '" + spec.texture
						+ "' is not a vanilla Minecraft item texture name and was ignored. A generated icon is used instead.");
				texture = "";
			}

			definition.reforgeable = spec.reforgeable;
			definition.lore = new ArrayList<>();
			for (String line : spec.lore) {
				String value = line == null ? "" : line.trim();
				if (!value.isEmpty())
					definition.lore.add(value.length() > 200 ? value.substring(0, 200) : value);
			}
			definition.abilityName = trimTo(spec.abilityName, 64);
			definition.abilityActivation = trimTo(spec.abilityActivation, 32);
			definition.abilityDescription = new ArrayList<>();
			for (String line : spec.abilityDescription) {
				String value = line == null ? "" : line.trim();
				if (!value.isEmpty())
					definition.abilityDescription.add(value.length() > 200 ? value.substring(0, 200) : value);
			}
			definition.abilityCostLabel = trimTo(spec.abilityCostLabel, 48);
			definition.abilityCostValue = trimTo(spec.abilityCostValue, 48);
			definition.abilityCooldown = trimTo(spec.abilityCooldown, 32);

			ItemSpec normalized = copySpec(spec);
			normalized.registryName = registryName;
			normalized.name = spec.name == null || spec.name.isBlank() ? registryName : spec.name.trim();
			normalized.category = category;
			normalized.rarity.id = rarityId;
			normalized.rarity.name = rarity.name;
			normalized.rarity.color = rarity.color;
			normalized.texture = texture;
			result.items.add(new ImportedItem(itemId, elementName(registryName), normalized));
		}

		return result;
	}

	private static ItemSpec copySpec(ItemSpec source) {
		ItemSpec copy = new ItemSpec();
		copy.name = source.name;
		copy.registryName = source.registryName;
		copy.createItem = source.createItem;
		copy.category = source.category;
		copy.rarity = new RaritySpec();
		copy.rarity.id = source.rarity.id;
		copy.rarity.name = source.rarity.name;
		copy.rarity.color = source.rarity.color;
		copy.rarity.order = source.rarity.order;
		copy.attackDamage = source.attackDamage;
		copy.attackSpeed = source.attackSpeed;
		copy.durability = source.durability;
		copy.defaultReforge = source.defaultReforge;
		copy.texture = source.texture;
		copy.reforgeable = source.reforgeable;
		copy.lore.addAll(source.lore);
		copy.abilityName = source.abilityName;
		copy.abilityActivation = source.abilityActivation;
		copy.abilityDescription.addAll(source.abilityDescription);
		copy.abilityCostLabel = source.abilityCostLabel;
		copy.abilityCostValue = source.abilityCostValue;
		copy.abilityCooldown = source.abilityCooldown;
		copy.stats.putAll(source.stats);
		return copy;
	}

	private static String trimTo(String value, int maxLength) {
		String text = value == null ? "" : value.trim();
		return text.length() > maxLength ? text.substring(0, maxLength) : text;
	}

	private static String normalizeRarityId(RaritySpec rarity) {
		if (rarity == null)
			return "";
		String id = rarity.id == null ? "" : rarity.id.trim();
		if (id.isEmpty() && rarity.name != null)
			id = rarity.name.trim();
		id = id.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_]", "_").replaceAll("^_+|_+$", "");
		if (id.isEmpty())
			return "";
		if (!RpgConfigValidator.UPPER_ID_PATTERN.matcher(id).matches())
			id = "R_" + id;
		if (id.length() > 32)
			id = id.substring(0, 32);
		return id;
	}

	private static String normalizeColor(String color) {
		String value = color == null ? "" : color.trim().toUpperCase(Locale.ROOT);
		if (!value.startsWith("#"))
			value = "#" + value;
		return RpgConfigValidator.COLOR_PATTERN.matcher(value).matches() ? value : "#FFFFFF";
	}

	/**
	 * Normalizes a registry name: lowercase letters, digits and underscores, starting with a letter, at most
	 * 48 characters. When the registry name is empty, it is built from the weapon name.
	 */
	public static String normalizeRegistryName(String registryName, String name) {
		String value = registryName == null ? "" : registryName.trim().toLowerCase(Locale.ROOT);
		if (value.contains(":"))
			value = value.substring(value.indexOf(':') + 1);
		value = value.replaceAll("[^a-z0-9_]", "_").replaceAll("_+", "_").replaceAll("^_+|_+$", "");
		if (value.isEmpty() && name != null) {
			String ascii = java.text.Normalizer.normalize(name.trim().toLowerCase(Locale.ROOT),
					java.text.Normalizer.Form.NFD).replaceAll("[^a-z0-9]+", "_");
			value = ascii.replaceAll("_+", "_").replaceAll("^_+|_+$", "");
		}
		if (value.isEmpty())
			value = "rpg_weapon";
		if (Character.isDigit(value.charAt(0)))
			value = "item_" + value;
		if (value.length() > 48)
			value = value.substring(0, 48).replaceAll("_+$", "");
		return value;
	}

	/** Builds the MCreator mod element name (CamelCase) from a registry name, for example {@code EmberBlade}. */
	public static String elementName(String registryName) {
		String value = registryName == null ? "" : registryName.trim();
		StringBuilder builder = new StringBuilder();
		for (String part : value.split("[^A-Za-z0-9]+")) {
			if (part.isEmpty())
				continue;
			builder.append(Character.toUpperCase(part.charAt(0)));
			if (part.length() > 1)
				builder.append(part.substring(1).toLowerCase(Locale.ROOT));
		}
		if (builder.length() == 0)
			builder.append("RpgWeapon");
		if (Character.isDigit(builder.charAt(0)))
			builder.insert(0, "Item");
		if (builder.length() > 48)
			builder.setLength(48);
		return builder.toString();
	}
}
