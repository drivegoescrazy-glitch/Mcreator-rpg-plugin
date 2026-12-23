package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

/**
 * Editable table of stat bonuses (stat, value and optionally additive/multiplicative type).
 */
final class BonusTablePanel extends JPanel {

	private final List<String> statIds;
	private final boolean withMultiplicative;
	private final DefaultTableModel model;
	private final JTable table;
	private final JComboBox<String> statPicker = new JComboBox<>();
	private final JLabel pickerHint = Ui.hint("Statistic to select:");

	BonusTablePanel(List<String> statIds, boolean withMultiplicative, boolean percentHint) {
		super(new BorderLayout(0, 6));
		this.statIds = new ArrayList<>(statIds);
		this.withMultiplicative = withMultiplicative;
		setOpaque(false);

		String[] columns = withMultiplicative ?
				new String[] { "Statistic", "Value", "Multiplicative" } :
				new String[] { "Statistic", "Value" };
		model = new DefaultTableModel(columns, 0) {
			@Override public Class<?> getColumnClass(int columnIndex) {
				return withMultiplicative && columnIndex == 2 ? Boolean.class : String.class;
			}
		};
		table = new JTable(model);
		Ui.styleTable(table);
		table.setPreferredScrollableViewportSize(new Dimension(380, 120));
		JComboBox<String> statEditor = new JComboBox<>(this.statIds.toArray(new String[0]));
		table.getColumnModel().getColumn(0).setCellEditor(new DefaultCellEditor(statEditor));

		statPicker.addItem("");
		for (String statId : this.statIds)
			statPicker.addItem(statId);
		statPicker.setPrototypeDisplayValue("crit_chance");
		JButton add = Ui.button("Add bonus");
		JButton remove = Ui.button("Remove bonus");
		add.addActionListener(e -> {
			Object selected = statPicker.getSelectedItem();
			addRow(selected == null ? "" : String.valueOf(selected), "0", false);
		});
		remove.addActionListener(e -> removeSelected());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		buttons.setOpaque(false);
		buttons.add(pickerHint);
		buttons.add(statPicker);
		buttons.add(add);
		buttons.add(remove);

		add(Ui.scroll(table), BorderLayout.CENTER);
		JPanel south = new JPanel(new BorderLayout(0, 4));
		south.setOpaque(false);
		south.add(buttons, BorderLayout.NORTH);
		if (withMultiplicative) {
			JLabel hint = Ui.hint(percentHint ?
					"Multiplicative values are percentages: 10 adds 10% of the total after additive bonuses." :
					"Multiplicative values are percentages: 10 adds 10%.");
			south.add(hint, BorderLayout.SOUTH);
		}
		add(south, BorderLayout.SOUTH);
	}

	private void addRow(String stat, String value, boolean multiplicative) {
		model.addRow(withMultiplicative ? new Object[] { stat, value, multiplicative } : new Object[] { stat, value });
		int row = model.getRowCount() - 1;
		table.setRowSelectionInterval(row, row);
		table.editCellAt(row, 0);
	}

	private void removeSelected() {
		int row = table.getSelectedRow();
		if (row >= 0)
			model.removeRow(row);
	}

	void setBonuses(List<StatBonus> bonuses) {
		stopEditing();
		model.setRowCount(0);
		if (bonuses == null)
			return;
		for (StatBonus bonus : bonuses) {
			if (bonus == null)
				continue;
			boolean multiplicative = "MULTIPLICATIVE".equalsIgnoreCase(bonus.type);
			model.addRow(withMultiplicative ?
					new Object[] { bonus.stat == null ? "" : bonus.stat, Ui.number(bonus.value), multiplicative } :
					new Object[] { bonus.stat == null ? "" : bonus.stat, Ui.number(bonus.value) });
		}
	}

	/**
	 * Reads the bonuses from the table. Rows with problems are reported in {@code problems} and skipped.
	 */
	List<StatBonus> getBonuses(List<String> problems, String owner) {
		stopEditing();
		List<StatBonus> bonuses = new ArrayList<>();
		for (int row = 0; row < model.getRowCount(); row++) {
			String stat = String.valueOf(model.getValueAt(row, 0)).trim();
			String valueText = String.valueOf(model.getValueAt(row, 1)).trim();
			if (stat.isEmpty() && valueText.isEmpty())
				continue;
			if (!statIds.contains(stat)) {
				problems.add(owner + ": row " + (row + 1) + " refers to unknown statistic '" + stat + "'.");
				continue;
			}
			double value;
			try {
				value = Double.parseDouble(valueText);
			} catch (NumberFormatException e) {
				problems.add(owner + ": row " + (row + 1) + " has an invalid numeric value '" + valueText + "'.");
				continue;
			}
			if (!Double.isFinite(value)) {
				problems.add(owner + ": row " + (row + 1) + " has an invalid numeric value '" + valueText + "'.");
				continue;
			}
			boolean multiplicative = withMultiplicative && Boolean.TRUE.equals(model.getValueAt(row, 2));
			if (multiplicative && value <= -100) {
				problems.add(owner + ": multiplicative bonus for '" + stat + "' must be greater than -100%.");
				continue;
			}
			bonuses.add(new StatBonus(stat, value, multiplicative ? "MULTIPLICATIVE" : "ADDITIVE"));
		}
		return bonuses;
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

	void setPickerVisible(boolean visible) {
		pickerHint.setVisible(visible);
		statPicker.setVisible(visible);
	}
}
