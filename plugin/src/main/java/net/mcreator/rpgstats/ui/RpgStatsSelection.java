package net.mcreator.rpgstats.ui;

/**
 * Holds the statistic that is currently selected in the stat selection list of the RPG Statistics editor. This is
 * only an editor selection (not saved in the configuration): it preselects the statistic in dialogs and stat choosers
 * of all tabs.
 */
final class RpgStatsSelection {

	static String selectedStat = "";

	private RpgStatsSelection() {
	}
}
