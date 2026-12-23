<#--
  Fallback template for the RPG statistics data class.
  The RpgStatsPlugin replaces this output during generation with the data generated from the workspace
  configuration (rpgstats/config.json). This fallback only produces an empty but valid data class so that the
  generated mod still compiles if the plugin could not read the configuration.
-->
package ${package}.rpgstats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Generated RPG statistics data for mod ${modid}. Empty fallback data: configure statistics in the RPG Statistics tab. */
public final class RpgStatsData {

	public static final String MODID = "${modid}";

	public static final Map<String, RpgStat> STATS = Collections.unmodifiableMap(new LinkedHashMap<>());
	public static final List<String> STAT_ORDER = Collections.unmodifiableList(new ArrayList<>());
	public static final Map<String, RarityDef> RARITIES = Collections.unmodifiableMap(new LinkedHashMap<>());
	public static final List<String> CATEGORIES = Collections.emptyList();
	public static final Map<String, ItemDef> ITEMS = Collections.unmodifiableMap(new LinkedHashMap<>());
	public static final Map<String, ReforgeDef> REFORGES = Collections.unmodifiableMap(new LinkedHashMap<>());
	public static final List<EnchantmentBonus> ENCHANTMENT_BONUSES = Collections.emptyList();

	public static final boolean SHOW_ZERO_STATS = false;
	public static final boolean SHOW_REFORGE_LINE = true;
	public static final boolean SHOW_RARITY_LINE = false;
	public static final boolean COMBAT_ENABLED = true;
	public static final boolean COMBAT_CRIT_ENABLED = true;
	public static final boolean COMBAT_DEFENSE_ENABLED = true;
	public static final boolean COMBAT_HEALTH_ENABLED = true;

	public record RpgStat(String id, String name, String symbol, int color, boolean percent, int decimals, int order,
			String description) {
	}

	public record RarityDef(String id, String name, int color, int order) {
	}

	public record ItemDef(String itemId, String category, String rarity, Map<String, Double> stats,
			String defaultReforge) {
	}

	public record Bonus(String stat, double value, boolean multiplicative) {
	}

	public record ReforgeDef(String id, String name, int color, String description, List<String> categories,
			List<String> items, List<Bonus> bonuses, Map<String, List<Bonus>> rarityBonuses) {
	}

	public record EnchantmentBonus(String enchantment, String stat, double value, boolean multiplicative) {
	}
}
