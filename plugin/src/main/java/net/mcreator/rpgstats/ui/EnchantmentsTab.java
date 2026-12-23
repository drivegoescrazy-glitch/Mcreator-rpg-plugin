package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.EnchantmentBonus;
import net.mcreator.rpgstats.config.RpgConfigValidator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Enchantments tab: stat bonuses granted per enchantment level.
 */
final class EnchantmentsTab extends JPanel {

	private final RpgStatsWorkspacePanel panel;
	private final DefaultTableModel model;
	private final JTable table;
	private final JComboBox<String> statPicker = new JComboBox<>();

	EnchantmentsTab(RpgStatsWorkspacePanel panel) {
		super(new BorderLayout(0, 8));
		this.panel = panel;
		setOpaque(false);

		model = new DefaultTableModel(new String[] { "Enchantment", "Statistic", "Value per level", "Type" }, 0) {
			@Override public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		table = new JTable(model);
		Ui.styleTable(table);
		table.getColumnModel().getColumn(0).setPreferredWidth(230);
		table.getColumnModel().getColumn(1).setPreferredWidth(140);
		table.getColumnModel().getColumn(2).setPreferredWidth(110);
		table.getColumnModel().getColumn(3).setPreferredWidth(130);
		Ui.doubleClick(table, this::editSelected);

		JPanel top = Ui.panel(new BorderLayout(0, 6));
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		buttons.setOpaque(false);
		JButton add = Ui.button("Add enchantment bonus");
		JButton edit = Ui.button("Edit enchantment bonus");
		JButton remove = Ui.button("Remove enchantment bonus");
		add.addActionListener(e -> addBonus());
		edit.addActionListener(e -> editSelected());
		remove.addActionListener(e -> removeSelected());
		buttons.add(add);
		buttons.add(edit);
		buttons.add(remove);
		JPanel pickerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		pickerRow.setOpaque(false);
		statPicker.setPrototypeDisplayValue("crit_chance (Crit Chance)");
		statPicker.setToolTipText("Select the statistic to use in enchantment bonuses");
		statPicker.addActionListener(e -> {
			Object selected = statPicker.getSelectedItem();
			if (selected != null)
				panel.selectFromEnchantments(idOf(selected));
		});
		pickerRow.add(Ui.label("Statistic to select:"));
		pickerRow.add(statPicker);
		top.add(buttons, BorderLayout.NORTH);
		JPanel south = Ui.panel(new GridLayout(2, 1, 0, 4));
		south.add(pickerRow);
		south.add(Ui.hint("Each bonus applies per enchantment level to items that carry the enchantment, for example "
				+ "minecraft:sharpness with +5 damage per level. Multiplicative values are percentages."));
		top.add(south, BorderLayout.SOUTH);

		add(top, BorderLayout.NORTH);
		add(Ui.scroll(table), BorderLayout.CENTER);
	}

	void refreshFromConfig() {
		refreshPicker();
		model.setRowCount(0);
		RpgConfig config = panel.getConfig();
		if (config == null || config.enchantmentBonuses == null)
			return;
		for (EnchantmentBonus bonus : config.enchantmentBonuses) {
			if (bonus == null)
				continue;
			model.addRow(new Object[] { bonus.enchantment, bonus.stat, Ui.number(bonus.value),
					"MULTIPLICATIVE".equalsIgnoreCase(bonus.type) ? "MULTIPLICATIVE (%)" : "ADDITIVE" });
		}
	}

	private void refreshPicker() {
		statPicker.removeAllItems();
		for (String id : statIds()) {
			RpgConfig.StatDefinition stat = panel.getConfig().findStat(id);
			statPicker.addItem(id + " (" + (stat == null || stat.name == null ? "" : stat.name) + ")");
		}
		syncPicker(panel.getSelectedStat());
	}

	/** Selects the statistic with the given ID in the picker list. */
	void syncPicker(String statId) {
		if (statId == null)
			return;
		for (int index = 0; index < statPicker.getItemCount(); index++) {
			if (statId.equals(idOf(statPicker.getItemAt(index)))) {
				statPicker.setSelectedIndex(index);
				return;
			}
		}
	}

	private static String idOf(Object item) {
		String text = String.valueOf(item);
		int index = text.indexOf(" (");
		return index > 0 ? text.substring(0, index) : text;
	}

	private List<String> statIds() {
		List<String> ids = new ArrayList<>();
		RpgConfig config = panel.getConfig();
		if (config != null) {
			for (RpgConfig.StatDefinition stat : config.sortedStats())
				if (stat.id != null && !stat.id.isEmpty())
					ids.add(stat.id);
		}
		return ids;
	}

	private void addBonus() {
		EnchantmentBonus created = showDialog("Add enchantment bonus", null);
		if (created == null)
			return;
		panel.getConfig().enchantmentBonuses.add(created);
		panel.dataChanged();
		refreshFromConfig();
	}

	private void editSelected() {
		int row = table.getSelectedRow();
		if (row < 0) {
			Ui.warning(this, "No selection", "Select an enchantment bonus to edit.");
			return;
		}
		RpgConfig config = panel.getConfig();
		if (row >= config.enchantmentBonuses.size())
			return;
		EnchantmentBonus existing = config.enchantmentBonuses.get(row);
		EnchantmentBonus updated = showDialog("Edit enchantment bonus", existing);
		if (updated == null)
			return;
		config.enchantmentBonuses.set(row, updated);
		panel.dataChanged();
		refreshFromConfig();
		table.setRowSelectionInterval(row, row);
	}

	private void removeSelected() {
		int row = table.getSelectedRow();
		if (row < 0) {
			Ui.warning(this, "No selection", "Select an enchantment bonus to remove.");
			return;
		}
		RpgConfig config = panel.getConfig();
		if (row >= config.enchantmentBonuses.size())
			return;
		if (!Ui.confirm(this, "Remove enchantment bonus",
				"Remove the enchantment bonus for '" + config.enchantmentBonuses.get(row).enchantment + "'?"))
			return;
		config.enchantmentBonuses.remove(row);
		panel.dataChanged();
		refreshFromConfig();
	}

	private EnchantmentBonus showDialog(String title, EnchantmentBonus existing) {
		List<String> statIds = statIds();
		if (existing == null && panel.getSelectedStat() != null && statIds.contains(panel.getSelectedStat()))
			existing = new EnchantmentBonus("minecraft:sharpness", panel.getSelectedStat(), 5, "ADDITIVE");
		JTextField enchantmentField = new JTextField(existing == null ? "minecraft:sharpness" : existing.enchantment, 24);
		JComboBox<String> statCombo = new JComboBox<>(statIds.toArray(new String[0]));
		JTextField valueField = new JTextField(existing == null ? "5" : Ui.number(existing.value), 10);
		JCheckBox multiplicativeBox = new JCheckBox("Multiplicative (value is a percentage)");
		multiplicativeBox.setOpaque(false);
		multiplicativeBox.setForeground(Ui.foreground());
		multiplicativeBox.setSelected(existing != null && "MULTIPLICATIVE".equalsIgnoreCase(existing.type));
		if (existing != null && existing.stat != null)
			statCombo.setSelectedItem(existing.stat);
		else if (!statIds.isEmpty())
			statCombo.setSelectedIndex(0);

		JPanel form = Ui.form();
		Ui.addFormRow(form, 0, "Enchantment ID", enchantmentField);
		Ui.addFormRow(form, 1, "Statistic", statCombo);
		Ui.addFormRow(form, 2, "Value per level", valueField);
		Ui.addFormComponent(form, 3, multiplicativeBox);
		Ui.addFormComponent(form, 4, Ui.hint("Example enchantment ID: minecraft:sharpness"));

		while (true) {
			int result = JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
					JOptionPane.PLAIN_MESSAGE);
			if (result != JOptionPane.OK_OPTION)
				return null;
			String enchantment = RpgConfigValidator.normalizeResourceLocation(enchantmentField.getText());
			if (enchantment.isEmpty() || !RpgConfigValidator.RESOURCE_LOCATION_PATTERN.matcher(enchantment).matches()) {
				Ui.error(this, "Invalid enchantment ID",
						"Enter a valid enchantment ID, for example minecraft:sharpness.");
				continue;
			}
			String stat = statCombo.getSelectedItem() == null ? "" : String.valueOf(statCombo.getSelectedItem());
			if (!statIds.contains(stat)) {
				Ui.error(this, "Missing statistic", "Define at least one statistic in the Statistics tab first.");
				continue;
			}
			double value;
			try {
				value = Double.parseDouble(valueField.getText().trim());
			} catch (NumberFormatException e) {
				Ui.error(this, "Invalid value", "Enter a numeric value, for example 5 or 2.5.");
				continue;
			}
			if (!Double.isFinite(value)) {
				Ui.error(this, "Invalid value", "Enter a finite numeric value, for example 5 or 2.5.");
				continue;
			}
			boolean multiplicative = multiplicativeBox.isSelected();
			if (multiplicative && value <= -100) {
				Ui.error(this, "Invalid value", "A multiplicative value must be greater than -100.");
				continue;
			}
			return new EnchantmentBonus(enchantment.toLowerCase(Locale.ROOT), stat, value,
					multiplicative ? "MULTIPLICATIVE" : "ADDITIVE");
		}
	}
}
