package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig.StatBonus;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Editable table of rarity specific stat bonuses (rarity, stat, value, multiplicative).
 */
final class RarityBonusTablePanel extends JPanel {

	private final List<String> rarityIds;
	private final List<String> statIds;
	private final DefaultTableModel model;
	private final JTable table;
	private final JComboBox<String> statPicker = new JComboBox<>();

	RarityBonusTablePanel(List<String> rarityIds, List<String> statIds) {
		super(new BorderLayout(0, 6));
		this.rarityIds = new ArrayList<>(rarityIds);
		this.statIds = new ArrayList<>(statIds);
		setOpaque(false);

		model = new DefaultTableModel(new String[] { "Rarity", "Statistic", "Value", "Multiplicative" }, 0) {
			@Override public Class<?> getColumnClass(int columnIndex) {
				return columnIndex == 3 ? Boolean.class : String.class;
			}
		};
		table = new JTable(model);
		Ui.styleTable(table);
		table.setPreferredScrollableViewportSize(new Dimension(460, 130));
		table.getColumnModel().getColumn(0).setCellEditor(
				new DefaultCellEditor(new JComboBox<>(this.rarityIds.toArray(new String[0]))));
		table.getColumnModel().getColumn(1).setCellEditor(
				new DefaultCellEditor(new JComboBox<>(this.statIds.toArray(new String[0]))));

		for (String statId : this.statIds)
			statPicker.addItem(statId);
		statPicker.setPrototypeDisplayValue("crit_chance");
		JButton add = Ui.button("Add rarity bonus");
		JButton remove = Ui.button("Remove rarity bonus");
		add.addActionListener(e -> {
			Object selected = statPicker.getSelectedItem();
			String statId = selected == null ? (statIds.isEmpty() ? "" : statIds.get(0)) : String.valueOf(selected);
			model.addRow(new Object[] { rarityIds.isEmpty() ? "" : rarityIds.get(0), statId, "0", false });
			int row = model.getRowCount() - 1;
			table.setRowSelectionInterval(row, row);
			table.editCellAt(row, 0);
		});
		remove.addActionListener(e -> {
			int row = table.getSelectedRow();
			if (row >= 0)
				model.removeRow(row);
		});
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		buttons.setOpaque(false);
		buttons.add(Ui.label("Statistic to select:"));
		buttons.add(statPicker);
		buttons.add(add);
		buttons.add(remove);

		add(Ui.scroll(table), BorderLayout.CENTER);
		JPanel south = new JPanel(new BorderLayout(0, 4));
		south.setOpaque(false);
		south.add(buttons, BorderLayout.NORTH);
		south.add(Ui.hint("Multiplicative values are percentages: 10 adds 10%."), BorderLayout.SOUTH);
		add(south, BorderLayout.SOUTH);
	}

	void setBonuses(Map<String, List<StatBonus>> rarityBonuses) {
		stopEditing();
		model.setRowCount(0);
		if (rarityBonuses == null)
			return;
		for (Map.Entry<String, List<StatBonus>> entry : rarityBonuses.entrySet()) {
			if (entry.getValue() == null)
				continue;
			for (StatBonus bonus : entry.getValue()) {
				if (bonus == null)
					continue;
				model.addRow(new Object[] { entry.getKey(), bonus.stat == null ? "" : bonus.stat,
						Ui.number(bonus.value), "MULTIPLICATIVE".equalsIgnoreCase(bonus.type) });
			}
		}
	}

	/**
	 * Reads rarity bonuses from the table. Rows with problems are reported in {@code problems} and skipped.
	 */
	Map<String, List<StatBonus>> getBonuses(List<String> problems, String owner) {
		stopEditing();
		Map<String, List<StatBonus>> result = new LinkedHashMap<>();
		for (int row = 0; row < model.getRowCount(); row++) {
			String rarity = String.valueOf(model.getValueAt(row, 0)).trim();
			String stat = String.valueOf(model.getValueAt(row, 1)).trim();
			String valueText = String.valueOf(model.getValueAt(row, 2)).trim();
			if (rarity.isEmpty() && stat.isEmpty() && valueText.isEmpty())
				continue;
			if (!rarityIds.contains(rarity)) {
				problems.add(owner + ": rarity bonus row " + (row + 1) + " refers to unknown rarity '" + rarity
						+ "'.");
				continue;
			}
			if (!statIds.contains(stat)) {
				problems.add(owner + ": rarity bonus row " + (row + 1) + " refers to unknown statistic '" + stat
						+ "'.");
				continue;
			}
			double value;
			try {
				value = Double.parseDouble(valueText);
			} catch (NumberFormatException e) {
				problems.add(owner + ": rarity bonus row " + (row + 1) + " has an invalid numeric value '"
						+ valueText + "'.");
				continue;
			}
			if (!Double.isFinite(value)) {
				problems.add(owner + ": rarity bonus row " + (row + 1) + " has an invalid numeric value '"
						+ valueText + "'.");
				continue;
			}
			boolean multiplicative = Boolean.TRUE.equals(model.getValueAt(row, 3));
			if (multiplicative && value <= -100) {
				problems.add(owner + ": multiplicative bonus for '" + stat + "' must be greater than -100%.");
				continue;
			}
			result.computeIfAbsent(rarity, key -> new ArrayList<>())
					.add(new StatBonus(stat, value, multiplicative ? "MULTIPLICATIVE" : "ADDITIVE"));
		}
		return result;
	}

	void stopEditing() {
		if (table.isEditing() && table.getCellEditor() != null)
			table.getCellEditor().stopCellEditing();
	}

	JTable getTable() {
		return table;
	}

	/** Selects the statistic with the given ID in the stat chooser, used to add new rows. */
	void selectStat(String statId) {
		if (statId != null && statIds.contains(statId))
			statPicker.setSelectedItem(statId);
	}
}
