package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.StatDefinition;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Statistics tab: defines the statistics of the workspace (ID, display name, symbol, colour, percent flag, decimals,
 * tooltip order and description) in an editable table.
 */
final class StatsTab extends JPanel {

	private final RpgStatsWorkspacePanel panel;
	private final DefaultTableModel model;
	private final JTable table;
	private boolean loading;

	StatsTab(RpgStatsWorkspacePanel panel) {
		super(new BorderLayout(0, 8));
		this.panel = panel;
		setOpaque(false);

		model = new DefaultTableModel(
				new String[] { "ID", "Name", "Symbol", "Colour", "Percent", "Decimals", "Order", "Description" }, 0) {
			@Override public Class<?> getColumnClass(int columnIndex) {
				return columnIndex == 4 ? Boolean.class : String.class;
			}
		};
		table = new JTable(model);
		Ui.styleTable(table);
		table.getColumnModel().getColumn(0).setPreferredWidth(120);
		table.getColumnModel().getColumn(1).setPreferredWidth(120);
		table.getColumnModel().getColumn(2).setPreferredWidth(55);
		table.getColumnModel().getColumn(3).setPreferredWidth(80);
		table.getColumnModel().getColumn(4).setPreferredWidth(60);
		table.getColumnModel().getColumn(5).setPreferredWidth(65);
		table.getColumnModel().getColumn(6).setPreferredWidth(55);
		table.getColumnModel().getColumn(7).setPreferredWidth(320);
		table.getColumnModel().getColumn(3).setCellRenderer(new ColorCellRenderer());
		model.addTableModelListener(e -> {
			if (!loading)
				panel.markDirty();
		});

		JPanel top = Ui.panel(new BorderLayout(0, 6));
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		buttons.setOpaque(false);
		JButton add = Ui.button("Add statistic");
		JButton remove = Ui.button("Remove statistic");
		JButton up = Ui.button("Move up");
		JButton down = Ui.button("Move down");
		add.addActionListener(e -> addStatistic());
		remove.addActionListener(e -> removeStatistic());
		up.addActionListener(e -> move(-1));
		down.addActionListener(e -> move(1));
		buttons.add(add);
		buttons.add(remove);
		buttons.add(up);
		buttons.add(down);
		top.add(buttons, BorderLayout.NORTH);
		top.add(Ui.hint("Order controls the tooltip line order (lower values are shown first). Percent appends a % sign. "
				+ "Colours use the #RRGGBB format. Edit cells directly in the table."), BorderLayout.SOUTH);

		add(top, BorderLayout.NORTH);
		add(Ui.scroll(table), BorderLayout.CENTER);
	}

	private static String value(String text) {
		return text == null ? "" : text;
	}

	void refreshFromConfig() {
		loading = true;
		stopEditing();
		model.setRowCount(0);
		RpgConfig config = panel.getConfig();
		if (config != null && config.stats != null) {
			for (StatDefinition stat : config.stats) {
				if (stat == null)
					continue;
				model.addRow(new Object[] { value(stat.id), value(stat.name), value(stat.symbol), value(stat.color),
						stat.percent, String.valueOf(stat.decimals), String.valueOf(stat.order),
						value(stat.description) });
			}
		}
		loading = false;
	}

	private void addStatistic() {
		stopEditing();
		Set<String> existing = new HashSet<>();
		int maxOrder = 0;
		for (int row = 0; row < model.getRowCount(); row++) {
			existing.add(String.valueOf(model.getValueAt(row, 0)).trim().toLowerCase(Locale.ROOT));
			Integer order = parseInt(String.valueOf(model.getValueAt(row, 6)), 0);
			if (order != null && order > maxOrder)
				maxOrder = order;
		}
		String id = "custom_stat";
		int suffix = 2;
		while (existing.contains(id))
			id = "custom_stat_" + suffix++;
		model.addRow(new Object[] { id, "Custom Stat", "", "#FFFFFF", false, "0", String.valueOf(maxOrder + 10), "" });
		int row = model.getRowCount() - 1;
		table.setRowSelectionInterval(row, row);
		table.scrollRectToVisible(table.getCellRect(row, 0, true));
		table.editCellAt(row, 1);
	}

	private void removeStatistic() {
		stopEditing();
		if (model.getRowCount() <= 1) {
			Ui.warning(this, "Cannot remove statistic", "At least one statistic must be defined.");
			return;
		}
		int row = table.getSelectedRow();
		if (row < 0) {
			Ui.warning(this, "No selection", "Select the statistic you want to remove.");
			return;
		}
		model.removeRow(row);
		if (model.getRowCount() > 0)
			table.setRowSelectionInterval(Math.min(row, model.getRowCount() - 1),
					Math.min(row, model.getRowCount() - 1));
	}

	private void move(int delta) {
		stopEditing();
		int row = table.getSelectedRow();
		if (row < 0)
			return;
		int target = row + delta;
		if (target < 0 || target >= model.getRowCount())
			return;
		Object[] moving = new Object[model.getColumnCount()];
		Object[] other = new Object[model.getColumnCount()];
		for (int column = 0; column < model.getColumnCount(); column++) {
			moving[column] = model.getValueAt(row, column);
			other[column] = model.getValueAt(target, column);
		}
		for (int column = 0; column < model.getColumnCount(); column++) {
			model.setValueAt(other[column], row, column);
			model.setValueAt(moving[column], target, column);
		}
		table.setRowSelectionInterval(target, target);
		table.scrollRectToVisible(table.getCellRect(target, 0, true));
		panel.markDirty();
	}

	void stopEditing() {
		if (table.isEditing() && table.getCellEditor() != null)
			table.getCellEditor().stopCellEditing();
	}

	/** Reads the table back into the configuration. Problems are reported and invalid rows are skipped. */
	void commitToConfig(List<String> problems) {
		stopEditing();
		RpgConfig config = panel.getConfig();
		List<StatDefinition> stats = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (int row = 0; row < model.getRowCount(); row++) {
			String id = String.valueOf(model.getValueAt(row, 0)).trim().toLowerCase(Locale.ROOT);
			String name = String.valueOf(model.getValueAt(row, 1)).trim();
			String symbol = String.valueOf(model.getValueAt(row, 2));
			String color = String.valueOf(model.getValueAt(row, 3)).trim();
			boolean percent = Boolean.TRUE.equals(model.getValueAt(row, 4));
			String decimalsText = String.valueOf(model.getValueAt(row, 5)).trim();
			String orderText = String.valueOf(model.getValueAt(row, 6)).trim();
			String description = String.valueOf(model.getValueAt(row, 7)).trim();

			if (id.isEmpty()) {
				if (!name.isEmpty() || !color.isEmpty() || !orderText.isEmpty() || !description.isEmpty())
					problems.add("Statistics: row " + (row + 1) + " has no ID and was skipped.");
				continue;
			}
			if (!seen.add(id)) {
				problems.add("Statistics: duplicate ID '" + id + "' was skipped.");
				continue;
			}
			int decimals = 0;
			try {
				decimals = Integer.parseInt(decimalsText);
			} catch (NumberFormatException e) {
				problems.add("Statistics: '" + id + "' has invalid decimals '" + decimalsText + "'.");
			}
			int order = 100;
			try {
				order = Integer.parseInt(orderText);
			} catch (NumberFormatException e) {
				problems.add("Statistics: '" + id + "' has invalid order '" + orderText + "'.");
			}
			stats.add(new StatDefinition(id, name, symbol, color, percent, Math.max(0, Math.min(3, decimals)), order,
					description));
		}
		if (stats.isEmpty())
			problems.add("Statistics: at least one statistic is required.");
		else
			config.stats = stats;
	}

	private static Integer parseInt(String text, Integer fallback) {
		try {
			return Integer.parseInt(text);
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	/** Renders the colour column as a colour swatch with readable text. */
	private static final class ColorCellRenderer extends DefaultTableCellRenderer {
		@Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
				boolean hasFocus, int row, int column) {
			super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			Color color = Ui.parseColor(String.valueOf(value), Ui.altBackground());
			setBackground(isSelected ? table.getSelectionBackground() : color);
			setForeground(isSelected ? table.getSelectionForeground() : Ui.contrasting(color));
			return this;
		}
	}
}
