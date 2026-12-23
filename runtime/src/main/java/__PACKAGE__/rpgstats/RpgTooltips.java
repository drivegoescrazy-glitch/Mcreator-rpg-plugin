package __PACKAGE__.rpgstats;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the additional tooltip lines of items with RPG statistics. Lines are created as components with literal
 * text, so tooltips do not depend on language files and update immediately when the item stack changes.
 */
public final class RpgTooltips {

	private RpgTooltips() {
	}

	/**
	 * Builds the tooltip lines that are shown at the top of the item tooltip: the reforge line (when enabled) and
	 * the statistic lines. Returns an empty list for items without RPG statistics.
	 */
	public static List<Component> buildTopLines(ItemStack stack) {
		List<Component> lines = new ArrayList<>();
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		if (definition == null)
			return lines;

		if (RpgStatsData.SHOW_REFORGE_LINE) {
			String reforgeId = RpgReforges.getReforgeId(stack);
			RpgStatsData.ReforgeDef reforge = reforgeId.isEmpty() ? null : RpgStatsData.REFORGES.get(reforgeId);
			if (reforge != null)
				lines.add(colored("\u2726 " + reforge.name, reforge.color, true));
		}

		RpgStatAccumulator accumulator = RpgStatsEngine.getItemAccumulator(stack);
		for (String statId : RpgStatsData.STAT_ORDER) {
			RpgStatsData.RpgStat stat = RpgStatsData.STATS.get(statId);
			if (stat == null)
				continue;
			double value = accumulator.getFinal(statId);
			if (!RpgStatsData.SHOW_ZERO_STATS && Math.abs(value) < 1e-9)
				continue;
			lines.add(colored(RpgStatFormat.buildStatLine(stat, value), stat.color, false));
		}

		return lines;
	}

	/** Builds the rarity line that is shown at the bottom of the item tooltip, or null when it is disabled. */
	public static Component buildRarityLine(ItemStack stack) {
		if (!RpgStatsData.SHOW_RARITY_LINE)
			return null;
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		if (definition == null)
			return null;
		RpgStatsData.RarityDef rarity = RpgStatsData.RARITIES.get(definition.rarity);
		if (rarity == null)
			return null;
		return colored(rarity.name, rarity.color, true);
	}

	/**
	 * Builds all tooltip lines in display order: reforge line, statistic lines and the rarity line at the bottom.
	 * Returns an empty list for items without RPG statistics.
	 */
	public static List<Component> buildLines(ItemStack stack) {
		List<Component> lines = buildTopLines(stack);
		Component rarity = buildRarityLine(stack);
		if (rarity != null)
			lines.add(rarity);
		return lines;
	}

	/** Appends the RPG tooltip lines to a tooltip list (reforge line, stats, rarity line at the bottom). */
	public static void append(ItemStack stack, List<Component> tooltip) {
		if (stack == null || stack.isEmpty() || tooltip == null)
			return;
		tooltip.addAll(buildLines(stack));
	}

	/** Builds a non-italic component with the given RGB colour. */
	public static Component colored(String text, int rgb, boolean bold) {
		Style style = Style.EMPTY.withColor(TextColor.fromRgb(rgb & 0xFFFFFF)).withItalic(false);
		if (bold)
			style = style.withBold(true);
		return Component.literal(text).withStyle(style);
	}
}
