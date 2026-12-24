package net.mcreator.rpgstats.design;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A weapon design exported by the bundled HTML weapon designer ({@code weapon-designer.html}) and imported into
 * the plugin. The class is pure Java (only Gson) so it can be tested without MCreator.
 * <p>
 * File format ({@code "format": "rpgstats-designer"}, {@code "version": 1}):
 * <pre>
 * {
 *   "format": "rpgstats-designer",
 *   "version": 1,
 *   "stats": [ { "id": "damage", "name": "Damage", "symbol": "❁", "color": "#FF5555",
 *                "percent": false, "decimals": 0, "order": 10, "description": "" } ],
 *   "items": [ { "name": "Ember Blade", "registryName": "ember_blade", "createItem": true,
 *                "category": "SWORD", "rarity": { "id": "LEGENDARY", "name": "LEGENDARY",
 *                "color": "#FFAA00", "order": 40 }, "attackDamage": 8.0, "attackSpeed": 1.6,
 *                "durability": 1560, "defaultReforge": "sharp", "texture": "minecraft:diamond_sword",
 *                "reforgeable": true, "lore": [ "{dark_gray}Shot Cooldown: {green}0.5s" ],
 *                "ability": { "name": "Salvation", "activation": "LEFT CLICK",
 *                  "description": [ "Can be cast after landing {gold}3{gray} hits." ],
 *                  "costLabel": "Soulflow Cost", "costValue": "1⸎", "cooldown": "0.25s" },
 *                "stats": { "damage": 120, "strength": 50 } } ]
 * }
 * </pre>
 * {@code texture} is optional: an empty value or a missing field generates a 16x16 icon in the rarity colour. A
 * vanilla Minecraft item texture name (for example {@code diamond_sword} or {@code minecraft:diamond_sword}) makes
 * the MCreator item reference that vanilla texture instead of an imported texture file.
 * <p>
 * {@code lore}, {@code ability} and {@code reforgeable} are optional tooltip settings in the style of Hypixel
 * SkyBlock item tooltips (see {@link #parseLines(JsonElement)} for the accepted lore and description formats).
 */
public final class WeaponDesign {

	public static final String FORMAT = "rpgstats-designer";
	public static final int FORMAT_VERSION = 1;

	public String format = FORMAT;
	public int version = FORMAT_VERSION;
	public final List<StatSpec> stats = new ArrayList<>();
	public final List<ItemSpec> items = new ArrayList<>();

	/** Statistic definition used by the imported weapon. */
	public static final class StatSpec {
		public String id = "";
		public String name = "";
		public String symbol = "";
		public String color = "#FFFFFF";
		public boolean percent = false;
		public int decimals = 0;
		public int order = 100;
		public String description = "";
	}

	/** Rarity of the imported weapon. */
	public static final class RaritySpec {
		public String id = "";
		public String name = "";
		public String color = "#FFFFFF";
		public int order = 0;
	}

	/** One designed weapon. */
	public static final class ItemSpec {
		public String name = "";
		public String registryName = "";
		public boolean createItem = true;
		public String category = "SWORD";
		public RaritySpec rarity = new RaritySpec();
		public double attackDamage = 4.0;
		public double attackSpeed = 1.6;
		public int durability = 0;
		public String defaultReforge = "";
		/** Vanilla Minecraft item texture name (for example {@code diamond_sword}); empty means a generated icon. */
		public String texture = "";
		/** Show {@code This item can be reforged!} in the tooltip (default true). */
		public boolean reforgeable = true;
		/** Extra tooltip lines shown after the statistics, for example effects, cooldown lines and requirements. */
		public final List<String> lore = new ArrayList<>();
		/** Ability name of the tooltip ability block; empty means no ability block. */
		public String abilityName = "";
		/** Ability activation key, for example {@code LEFT CLICK}. */
		public String abilityActivation = "";
		/** Description lines of the ability block. */
		public final List<String> abilityDescription = new ArrayList<>();
		/** Label of the ability cost line, for example {@code Soulflow Cost}. */
		public String abilityCostLabel = "";
		/** Value of the ability cost line, for example {@code 1⸎}. */
		public String abilityCostValue = "";
		/** Ability cooldown text, for example {@code 0.25s}. */
		public String abilityCooldown = "";
		public final Map<String, Double> stats = new LinkedHashMap<>();
	}

	private WeaponDesign() {
	}

	/**
	 * Parses a design file exported by the HTML weapon designer.
	 *
	 * @throws IllegalArgumentException when the text is not a valid design file
	 */
	public static WeaponDesign parse(String json) {
		if (json == null || json.trim().isEmpty())
			throw new IllegalArgumentException("The design file is empty.");
		JsonElement rootElement;
		try {
			rootElement = JsonParser.parseString(json);
		} catch (JsonParseException e) {
			throw new IllegalArgumentException("The design file is not valid JSON: " + e.getMessage());
		}
		if (!rootElement.isJsonObject())
			throw new IllegalArgumentException("The design file must contain a JSON object.");
		JsonObject root = rootElement.getAsJsonObject();

		WeaponDesign design = new WeaponDesign();
		design.format = string(root, "format", FORMAT);
		design.version = (int) Math.round(number(root, "version", FORMAT_VERSION));
		if (!FORMAT.equals(design.format))
			throw new IllegalArgumentException("This is not an RPG Statistics designer file (format '" + design.format
					+ "', expected '" + FORMAT + "').");
		if (design.version > FORMAT_VERSION)
			throw new IllegalArgumentException("The design file uses format version " + design.version
					+ ", but this plugin supports version " + FORMAT_VERSION + ". Update the plugin.");

		JsonArray statsArray = array(root, "stats");
		if (statsArray != null) {
			for (JsonElement element : statsArray) {
				if (element == null || !element.isJsonObject())
					continue;
				JsonObject object = element.getAsJsonObject();
				StatSpec stat = new StatSpec();
				stat.id = string(object, "id", "").trim().toLowerCase(Locale.ROOT);
				stat.name = string(object, "name", "");
				stat.symbol = string(object, "symbol", "");
				stat.color = string(object, "color", "#FFFFFF");
				stat.percent = bool(object, "percent", false);
				stat.decimals = (int) Math.round(number(object, "decimals", 0));
				stat.order = (int) Math.round(number(object, "order", 100));
				stat.description = string(object, "description", "");
				if (stat.id.isEmpty())
					continue;
				design.stats.add(stat);
			}
		}

		JsonArray itemsArray = array(root, "items");
		if (itemsArray == null || itemsArray.isEmpty())
			throw new IllegalArgumentException("The design file contains no items. Export a weapon in the HTML designer first.");

		for (JsonElement element : itemsArray) {
			if (element == null || !element.isJsonObject())
				continue;
			JsonObject object = element.getAsJsonObject();
			ItemSpec item = new ItemSpec();
			item.name = string(object, "name", "").trim();
			item.registryName = string(object, "registryName", "").trim();
			item.createItem = bool(object, "createItem", true);
			item.category = string(object, "category", "SWORD").trim();
			item.attackDamage = number(object, "attackDamage", 4.0);
			item.attackSpeed = number(object, "attackSpeed", 1.6);
			item.durability = (int) Math.round(number(object, "durability", 0));
			item.defaultReforge = string(object, "defaultReforge", "").trim();
			item.texture = normalizeTexture(string(object, "texture", ""));
			item.reforgeable = bool(object, "reforgeable", true);
			item.lore.addAll(parseLines(object.get("lore")));

			JsonElement abilityElement = object.get("ability");
			if (abilityElement != null && abilityElement.isJsonObject()) {
				JsonObject abilityObject = abilityElement.getAsJsonObject();
				item.abilityName = string(abilityObject, "name", "").trim();
				item.abilityActivation = string(abilityObject, "activation", "").trim();
				item.abilityDescription.addAll(parseLines(abilityObject.get("description")));
				item.abilityCostLabel = string(abilityObject, "costLabel", "").trim();
				item.abilityCostValue = string(abilityObject, "costValue", "").trim();
				item.abilityCooldown = string(abilityObject, "cooldown", "").trim();
			}

			JsonElement rarityElement = object.get("rarity");
			if (rarityElement != null && rarityElement.isJsonPrimitive()) {
				item.rarity.id = rarityElement.getAsString().trim();
				item.rarity.name = item.rarity.id;
			} else if (rarityElement != null && rarityElement.isJsonObject()) {
				JsonObject rarityObject = rarityElement.getAsJsonObject();
				item.rarity.id = string(rarityObject, "id", "").trim();
				item.rarity.name = string(rarityObject, "name", "").trim();
				item.rarity.color = string(rarityObject, "color", "#FFFFFF").trim();
				item.rarity.order = (int) Math.round(number(rarityObject, "order", 0));
			}
			if (item.rarity.id.isEmpty())
				item.rarity.id = item.rarity.name;
			if (item.rarity.name.isEmpty())
				item.rarity.name = item.rarity.id;

			JsonElement statsElement = object.get("stats");
			if (statsElement != null && statsElement.isJsonObject()) {
				for (Map.Entry<String, JsonElement> entry : statsElement.getAsJsonObject().entrySet()) {
					String statId = entry.getKey() == null ? "" : entry.getKey().trim().toLowerCase(Locale.ROOT);
					if (statId.isEmpty())
						continue;
					Double value = doubleValue(entry.getValue());
					if (value != null && Double.isFinite(value))
						item.stats.put(statId, value);
				}
			}
			design.items.add(item);
		}

		if (design.items.isEmpty())
			throw new IllegalArgumentException("The design file contains no valid items.");
		return design;
	}

	/**
	 * Normalizes a vanilla Minecraft texture reference: lowercase, without the {@code minecraft:} namespace and
	 * without a leading {@code item/}. Returns an empty string when there is no texture.
	 */
	public static String normalizeTexture(String texture) {
		String value = texture == null ? "" : texture.trim().toLowerCase(Locale.ROOT);
		if (value.startsWith("minecraft:"))
			value = value.substring("minecraft:".length());
		if (value.startsWith("item/"))
			value = value.substring("item/".length());
		return value;
	}

	/**
	 * Parses a list of tooltip lines: either a JSON array of strings or a single string with one line per
	 * {@code \n} character. Empty lines are removed, each line is trimmed and limited to 200 characters, and at
	 * most 20 lines are kept.
	 */
	public static List<String> parseLines(JsonElement element) {
		List<String> lines = new ArrayList<>();
		if (element == null || element.isJsonNull())
			return lines;
		List<String> raw = new ArrayList<>();
		if (element.isJsonArray()) {
			for (JsonElement entry : element.getAsJsonArray()) {
				if (entry != null && entry.isJsonPrimitive())
					raw.add(entry.getAsString());
			}
		} else if (element.isJsonPrimitive()) {
			raw.addAll(List.of(element.getAsString().split("\\r?\\n")));
		}
		for (String value : raw) {
			if (value == null)
				continue;
			String line = value.trim();
			if (line.isEmpty())
				continue;
			if (line.length() > 200)
				line = line.substring(0, 200);
			lines.add(line);
			if (lines.size() >= 20)
				break;
		}
		return lines;
	}

	// ---------------------------------------------------------------------------------------------------------------
	// JSON helpers
	// ---------------------------------------------------------------------------------------------------------------

	private static JsonArray array(JsonObject object, String name) {
		JsonElement element = object.get(name);
		return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
	}

	private static String string(JsonObject object, String name, String fallback) {
		JsonElement element = object.get(name);
		if (element == null || element.isJsonNull() || !element.isJsonPrimitive())
			return fallback;
		return element.getAsString();
	}

	private static double number(JsonObject object, String name, double fallback) {
		Double value = object.has(name) ? doubleValue(object.get(name)) : null;
		return value == null ? fallback : value;
	}

	private static boolean bool(JsonObject object, String name, boolean fallback) {
		JsonElement element = object.get(name);
		if (element == null || element.isJsonNull() || !element.isJsonPrimitive())
			return fallback;
		try {
			return element.getAsBoolean();
		} catch (Exception e) {
			return fallback;
		}
	}

	private static Double doubleValue(JsonElement element) {
		if (element == null || element.isJsonNull() || !element.isJsonPrimitive())
			return null;
		try {
			if (element.getAsJsonPrimitive().isString())
				return Double.parseDouble(element.getAsString().trim());
			return element.getAsDouble();
		} catch (Exception e) {
			return null;
		}
	}
}
