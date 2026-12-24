package __PACKAGE__.rpgstats;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the tooltip lines of items with RPG statistics in the style of Hypixel SkyBlock item tooltips.
 * <p>
 * Line order: active reforge line, statistic lines ({@code ❁ Damage: +310}), extra lore lines, the ability
 * block ({@code Ability: Salvation LEFT CLICK}, description, cost and cooldown), the
 * {@code This item can be reforged!} line, a blank spacer and the rarity line with the item type
 * ({@code LEGENDARY BOW}). Lines are created as components with literal text, so tooltips do not depend on
 * language files and update immediately when the item stack changes.
 */
public final class RpgTooltips {

	public static final int WHITE = 0xFFFFFF;
	public static final int BLACK = 0x000000;
	public static final int DARK_BLUE = 0x0000AA;
	public static final int DARK_GREEN = 0x00AA00;
	public static final int DARK_AQUA = 0x00AAAA;
	public static final int DARK_RED = 0xAA0000;
	public static final int DARK_PURPLE = 0xAA00AA;
	public static final int GOLD = 0xFFAA00;
	public static final int GRAY = 0xAAAAAA;
	public static final int DARK_GRAY = 0x555555;
	public static final int BLUE = 0x5555FF;
	public static final int GREEN = 0x55FF55;
	public static final int AQUA = 0x55FFFF;
	public static final int RED = 0xFF5555;
	public static final int LIGHT_PURPLE = 0xFF55FF;
	public static final int YELLOW = 0xFFFF55;

	private RpgTooltips() {
	}

	/**
	 * Builds the tooltip lines that are shown above the vanilla lines: the reforge line (when enabled), the
	 * statistic lines, the extra lore lines and the ability block. Returns an empty list for items without RPG
	 * statistics.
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
			lines.add(buildStatLine(stat, value));
		}

		// Extra lore lines of the item (effects, requirements, cooldown lines and similar), with colour markup.
		for (String loreLine : definition.lore) {
			if (loreLine == null || loreLine.trim().isEmpty())
				continue;
			lines.add(parseMarkup(loreLine, GRAY));
		}

		// Ability block: gold header with a bold yellow activation key, gray description, cost and cooldown.
		String abilityName = definition.abilityName == null ? "" : definition.abilityName.trim();
		if (!abilityName.isEmpty()) {
			MutableComponent header = Component.literal("Ability: " + abilityName)
					.withStyle(style(GOLD, false, false));
			String activation = definition.abilityActivation == null ? "" : definition.abilityActivation.trim();
			if (!activation.isEmpty()) {
				header.append(Component.literal(" " + activation.toUpperCase(Locale.ROOT))
						.withStyle(style(YELLOW, true, false)));
			}
			lines.add(header);
			for (String descriptionLine : definition.abilityDescription) {
				if (descriptionLine == null || descriptionLine.trim().isEmpty())
					continue;
				lines.add(parseMarkup(descriptionLine, GRAY));
			}
			String costLabel = definition.abilityCostLabel == null ? "" : definition.abilityCostLabel.trim();
			String costValue = definition.abilityCostValue == null ? "" : definition.abilityCostValue.trim();
			if (!costLabel.isEmpty() && !costValue.isEmpty())
				lines.add(labelValue(costLabel, costValue, DARK_AQUA));
			String cooldown = definition.abilityCooldown == null ? "" : definition.abilityCooldown.trim();
			if (!cooldown.isEmpty())
				lines.add(labelValue("Cooldown", cooldown, GREEN));
		}

		return lines;
	}

	/**
	 * Builds the lines that are shown at the bottom of the tooltip: the {@code This item can be reforged!} line
	 * (when enabled and the item is reforgeable), an empty spacer line and the rarity line with the item type
	 * (for example {@code LEGENDARY BOW}). Returns an empty list for items without RPG statistics.
	 */
	public static List<Component> buildFooterLines(ItemStack stack) {
		List<Component> lines = new ArrayList<>();
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		if (definition == null)
			return lines;

		if (RpgStatsData.SHOW_REFORGEABLE_LINE && definition.reforgeable)
			lines.add(colored("This item can be reforged!", DARK_GRAY, false));

		Component rarity = buildRarityLine(stack);
		if (rarity != null) {
			if (!lines.isEmpty())
				lines.add(Component.empty().withStyle(style(GRAY, false, false)));
			lines.add(rarity);
		}
		return lines;
	}

	/**
	 * Builds the rarity line that is shown at the bottom of the item tooltip ({@code LEGENDARY BOW}): bold in
	 * the rarity colour, with the item type after the rarity name. Returns null when it is disabled or when the
	 * item has no RPG statistics.
	 */
	public static Component buildRarityLine(ItemStack stack) {
		if (!RpgStatsData.SHOW_RARITY_LINE)
			return null;
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		if (definition == null)
			return null;
		RpgStatsData.RarityDef rarity = RpgStatsData.RARITIES.get(definition.rarity);
		if (rarity == null)
			return null;
		String text = rarity.name;
		String category = definition.category == null ? "" : definition.category.trim();
		if (!category.isEmpty() && !"OTHER".equalsIgnoreCase(category))
			text = text + " " + category.toUpperCase(Locale.ROOT);
		return colored(text, rarity.color, true);
	}

	/** Builds a statistic tooltip line: stat-coloured symbol and value, gray name, for example {@code ❁ Damage: +310}. */
	public static Component buildStatLine(RpgStatsData.RpgStat stat, double value) {
		MutableComponent line = Component.empty().withStyle(style(GRAY, false, false));
		if (stat.symbol != null && !stat.symbol.isEmpty())
			line.append(Component.literal(stat.symbol + " ").withStyle(style(stat.color, false, false)));
		line.append(Component.literal(stat.name + ": "));
		line.append(Component.literal(RpgStatFormat.formatSignedValue(stat, value))
				.withStyle(style(stat.color, false, false)));
		return line;
	}

	/**
	 * Builds all added tooltip lines in display order: reforge line, statistic lines, lore lines, ability block,
	 * the reforgeable line and the rarity line at the bottom. Returns an empty list for items without RPG statistics.
	 */
	public static List<Component> buildLines(ItemStack stack) {
		List<Component> lines = buildTopLines(stack);
		lines.addAll(buildFooterLines(stack));
		return lines;
	}

	/** Appends the RPG tooltip lines to a tooltip list. */
	public static void append(ItemStack stack, List<Component> tooltip) {
		if (stack == null || stack.isEmpty() || tooltip == null)
			return;
		tooltip.addAll(buildLines(stack));
	}

	/** Returns the tooltip colour of the RPG rarity of an item stack, or white when it has no rarity. */
	public static int getRarityColor(ItemStack stack) {
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		if (definition == null)
			return WHITE;
		RpgStatsData.RarityDef rarity = RpgStatsData.RARITIES.get(definition.rarity);
		return rarity == null ? WHITE : rarity.color;
	}

	/**
	 * Parses a lore line with optional colour markup: {@code {gold}}, {@code {gray}}, {@code {red}}, {@code {green}},
	 * {@code {aqua}}, {@code {dark_aqua}}, {@code {dark_gray}}, {@code {yellow}}, {@code {blue}}, {@code {white}},
	 * {@code {light_purple}}, {@code {dark_purple}}, {@code {black}}, {@code {dark_red}}, {@code {dark_green}},
	 * {@code {dark_blue}}, a hex colour such as {@code {#ff5555}}, {@code {bold}}, {@code {italic}} and
	 * {@code {reset}}. Unknown tags stay as plain text. The base colour is used for text without a tag.
	 */
	public static Component parseMarkup(String text, int baseColor) {
		MutableComponent root = Component.empty().withStyle(style(baseColor, false, false));
		if (text == null || text.isEmpty())
			return root;

		int color = baseColor;
		boolean bold = false;
		boolean italic = false;
		StringBuilder buffer = new StringBuilder();
		int index = 0;
		while (index < text.length()) {
			char current = text.charAt(index);
			if (current == '{') {
				int close = text.indexOf('}', index + 1);
				if (close > index + 1) {
					String tag = text.substring(index + 1, close).trim().toLowerCase(Locale.ROOT);
					Integer named = markupColor(tag);
					if (named != null) {
						flush(root, buffer, color, bold, italic);
						color = named;
						index = close + 1;
						continue;
					}
					if ("reset".equals(tag)) {
						flush(root, buffer, color, bold, italic);
						color = baseColor;
						bold = false;
						italic = false;
						index = close + 1;
						continue;
					}
					if ("bold".equals(tag) || "b".equals(tag) || "italic".equals(tag) || "i".equals(tag)) {
						flush(root, buffer, color, bold, italic);
						if (tag.startsWith("b"))
							bold = true;
						else
							italic = true;
						index = close + 1;
						continue;
					}
				}
			}
			buffer.append(current);
			index++;
		}
		flush(root, buffer, color, bold, italic);
		return root;
	}

	private static Integer markupColor(String tag) {
		if (tag.startsWith("#") && tag.length() == 7) {
			try {
				return Integer.parseInt(tag.substring(1), 16) & 0xFFFFFF;
			} catch (NumberFormatException ignored) {
				return null;
			}
		}
		return switch (tag) {
			case "black" -> BLACK;
			case "dark_blue" -> DARK_BLUE;
			case "dark_green" -> DARK_GREEN;
			case "dark_aqua", "cyan" -> DARK_AQUA;
			case "dark_red" -> DARK_RED;
			case "dark_purple", "purple" -> DARK_PURPLE;
			case "gold", "orange" -> GOLD;
			case "gray", "grey" -> GRAY;
			case "dark_gray", "dark_grey" -> DARK_GRAY;
			case "blue" -> BLUE;
			case "green" -> GREEN;
			case "aqua" -> AQUA;
			case "red" -> RED;
			case "light_purple", "pink" -> LIGHT_PURPLE;
			case "yellow" -> YELLOW;
			case "white" -> WHITE;
			default -> null;
		};
	}

	private static void flush(MutableComponent root, StringBuilder buffer, int color, boolean bold, boolean italic) {
		if (buffer.length() == 0)
			return;
		root.append(Component.literal(buffer.toString()).withStyle(style(color, bold, italic)));
		buffer.setLength(0);
	}

	/** Builds a label and value line, for example {@code Cooldown: 0.25s}. */
	private static Component labelValue(String label, String value, int valueColor) {
		MutableComponent line = Component.literal(label + ": ").withStyle(style(DARK_GRAY, false, false));
		line.append(Component.literal(value).withStyle(style(valueColor, false, false)));
		return line;
	}

	/** Builds a non-italic component with the given RGB colour. */
	public static Component colored(String text, int rgb, boolean bold) {
		return Component.literal(text).withStyle(style(rgb, bold, false));
	}

	/** Builds a non-italic text style with the given RGB colour and optional bold flag. */
	public static Style style(int rgb, boolean bold, boolean italic) {
		Style style = Style.EMPTY.withColor(TextColor.fromRgb(rgb & 0xFFFFFF)).withItalic(italic);
		if (bold)
			style = style.withBold(true);
		return style;
	}
}
