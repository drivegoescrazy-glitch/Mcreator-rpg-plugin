package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfigStore;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings and diagnostics tab: tooltip and combat toggles, configuration file location and validation output.
 */
final class SettingsTab extends JPanel {

	private final RpgStatsWorkspacePanel panel;
	private final JCheckBox showZeroStats = checkBox("Show statistics with a value of 0 in tooltips");
	private final JCheckBox showReforgeLine = checkBox("Show the active reforge name as the first additional tooltip line");
	private final JCheckBox showRarityLine = checkBox("Show the rarity line with the item type at the bottom (for example LEGENDARY BOW)");
	private final JCheckBox showReforgeableLine = checkBox("Show 'This item can be reforged!' above the rarity line for reforgeable items");
	private final JCheckBox combatEnabled = checkBox("Enable the built-in combat integration");
	private final JCheckBox critEnabled = checkBox("Apply Crit Chance and Crit Damage to player attacks");
	private final JCheckBox defenseEnabled = checkBox("Reduce incoming damage with the Defense formula");
	private final JCheckBox healthEnabled = checkBox("Add the Health stat to the player maximum health");
	private final JTextArea problemsArea = new JTextArea(8, 40);
	private boolean loading;

	SettingsTab(RpgStatsWorkspacePanel panel) {
		super(new BorderLayout(0, 8));
		this.panel = panel;
		setOpaque(false);

		showZeroStats.addActionListener(e -> apply());
		showReforgeLine.addActionListener(e -> apply());
		showRarityLine.addActionListener(e -> apply());
		showReforgeableLine.addActionListener(e -> apply());
		combatEnabled.addActionListener(e -> apply());
		critEnabled.addActionListener(e -> apply());
		defenseEnabled.addActionListener(e -> apply());
		healthEnabled.addActionListener(e -> apply());

		JPanel content = Ui.panel(null);
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

		content.add(left(Ui.sectionLabel("Tooltips")));
		content.add(left(showZeroStats));
		content.add(left(showReforgeLine));
		content.add(left(showRarityLine));
		content.add(left(showReforgeableLine));
		content.add(left(Ui.hint("<html>Tooltip lines follow the Hypixel SkyBlock style: item name in the rarity colour, "
				+ "statistics with a + sign (for example '❁ Damage: +310'), lore lines and the ability block of each item, "
				+ "automatic 'This item can be reforged!' and rarity lines.<br>Names, symbols, colours, order and "
				+ "percent settings come from the Statistics tab. Lore lines and the ability block are edited in the "
				+ "Items tab. Reforges show in the colour defined in the Reforges tab.</html>")));
		content.add(Box.createVerticalStrut(12));

		content.add(left(Ui.sectionLabel("Combat integration")));
		content.add(left(combatEnabled));
		content.add(left(critEnabled));
		content.add(left(defenseEnabled));
		content.add(left(healthEnabled));
		JLabel combatHint = Ui.hint("<html>Damage adds flat bonus damage to player attacks. Crit Chance is the chance "
				+ "in percent to land a critical hit and Crit Damage is the bonus damage in percent on a critical hit.<br>"
				+ "Defense reduces incoming damage with damage * 100 / (100 + defense). Health is added to the maximum "
				+ "health attribute (base 20 health, never below 1).</html>");
		combatHint.setAlignmentX(Component.LEFT_ALIGNMENT);
		content.add(combatHint);
		content.add(Box.createVerticalStrut(12));

		content.add(left(Ui.sectionLabel("Configuration file")));
		JLabel pathLabel = Ui.hint("Workspace file: " + RpgConfigStore.getConfigFile(
				panel.getWorkspaceFolder()).getPath());
		content.add(left(pathLabel));
		JButton reset = Ui.button("Reset to defaults");
		reset.setAlignmentX(Component.LEFT_ALIGNMENT);
		reset.addActionListener(e -> {
			if (Ui.confirm(this, "Reset configuration",
					"Reset all statistics, items, reforges, enchantments and settings to the defaults?"))
				panel.resetToDefaults();
		});
		JPanel resetRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		resetRow.setOpaque(false);
		resetRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		resetRow.add(reset);
		content.add(resetRow);
		content.add(Box.createVerticalStrut(12));

		content.add(left(Ui.sectionLabel("Validation")));
		problemsArea.setEditable(false);
		problemsArea.setLineWrap(true);
		problemsArea.setWrapStyleWord(true);
		problemsArea.setBackground(Ui.altBackground());
		problemsArea.setForeground(Ui.foreground());
		problemsArea.setBorder(Ui.pad(6, 6, 6, 6));
		problemsArea.setText("No problems. Changes are validated and saved automatically.");
		JScrollPane problemsScroll = Ui.scroll(problemsArea);
		problemsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
		problemsScroll.setPreferredSize(new Dimension(600, 180));
		problemsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
		content.add(problemsScroll);

		JScrollPane outer = Ui.scroll(content);
		outer.getViewport().setBackground(Ui.background());
		outer.setBorder(Ui.pad(10, 10, 10, 10));
		add(outer, BorderLayout.CENTER);
	}

	private static JCheckBox checkBox(String text) {
		JCheckBox box = new JCheckBox(text);
		box.setOpaque(false);
		box.setForeground(Ui.foreground());
		box.setAlignmentX(Component.LEFT_ALIGNMENT);
		return box;
	}

	private static JComponent left(JComponent component) {
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		return component;
	}

	private void apply() {
		if (loading)
			return;
		RpgConfig config = panel.getConfig();
		if (config == null || config.tooltips == null || config.combat == null)
			return;
		config.tooltips.showZeroStats = showZeroStats.isSelected();
		config.tooltips.showReforgeLine = showReforgeLine.isSelected();
		config.tooltips.showRarityLine = showRarityLine.isSelected();
		config.tooltips.showReforgeableLine = showReforgeableLine.isSelected();
		config.combat.enabled = combatEnabled.isSelected();
		config.combat.critEnabled = critEnabled.isSelected();
		config.combat.defenseEnabled = defenseEnabled.isSelected();
		config.combat.healthEnabled = healthEnabled.isSelected();
		panel.markDirty();
	}

	void refreshFromConfig() {
		loading = true;
		RpgConfig config = panel.getConfig();
		if (config != null && config.tooltips != null && config.combat != null) {
			showZeroStats.setSelected(config.tooltips.showZeroStats);
			showReforgeLine.setSelected(config.tooltips.showReforgeLine);
			showRarityLine.setSelected(config.tooltips.showRarityLine);
			showReforgeableLine.setSelected(config.tooltips.showReforgeableLine);
			combatEnabled.setSelected(config.combat.enabled);
			critEnabled.setSelected(config.combat.critEnabled);
			defenseEnabled.setSelected(config.combat.defenseEnabled);
			healthEnabled.setSelected(config.combat.healthEnabled);
		}
		loading = false;
	}

	void setProblems(List<String> errors, List<String> warnings) {
		List<String> lines = new ArrayList<>();
		if (errors != null)
			for (String error : errors)
				lines.add("ERROR: " + error);
		if (warnings != null)
			for (String warning : warnings)
				lines.add("Warning: " + warning);
		if (lines.isEmpty()) {
			problemsArea.setForeground(Ui.foreground());
			problemsArea.setText("No problems. The configuration is valid and saved.");
		} else {
			problemsArea.setForeground(errors != null && !errors.isEmpty() ? new Color(255, 120, 120) : Ui.foreground());
			problemsArea.setText(String.join("\n", lines));
		}
		problemsArea.setCaretPosition(0);
	}
}
