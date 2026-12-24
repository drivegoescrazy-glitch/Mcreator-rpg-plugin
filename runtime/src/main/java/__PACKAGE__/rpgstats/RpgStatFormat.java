package __PACKAGE__.rpgstats;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Formats statistic values for tooltips. Pure Java, no Minecraft dependencies.
 */
public final class RpgStatFormat {

	private RpgStatFormat() {
	}

	/** Formats a numeric value with the requested number of decimals (0 to 3), rounded half up. */
	public static String formatNumber(double value, int decimals) {
		if (!Double.isFinite(value))
			return "0";
		int scale = Math.max(0, Math.min(3, decimals));
		BigDecimal decimal = BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
		if (decimal.compareTo(BigDecimal.ZERO) == 0)
			decimal = BigDecimal.ZERO.setScale(scale);
		return decimal.toPlainString();
	}

	/** Formats a stat value, appending a percent sign when the stat is marked as percent. */
	public static String formatValue(RpgStatsData.RpgStat stat, double value) {
		if (stat == null)
			return formatNumber(value, 0);
		return formatNumber(value, stat.decimals) + (stat.percent ? "%" : "");
	}

	/**
	 * Formats a stat value with a leading plus sign for positive and zero values, like the Hypixel SkyBlock
	 * tooltips ({@code +310}, {@code +250%}). Negative values keep their minus sign ({@code -25}).
	 */
	public static String formatSignedValue(RpgStatsData.RpgStat stat, double value) {
		String text = formatValue(stat, value);
		if (text.startsWith("-"))
			return text;
		return "+" + text;
	}

	/** Builds the text of a stat tooltip line, for example {@code "❁ Damage: +120"}. */
	public static String buildStatLine(RpgStatsData.RpgStat stat, double value) {
		StringBuilder line = new StringBuilder();
		if (stat.symbol != null && !stat.symbol.isEmpty())
			line.append(stat.symbol).append(' ');
		line.append(stat.name).append(": ").append(formatSignedValue(stat, value));
		return line.toString();
	}
}
