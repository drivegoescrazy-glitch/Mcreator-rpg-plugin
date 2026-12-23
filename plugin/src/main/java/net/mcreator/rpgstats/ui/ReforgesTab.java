package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.ReforgeDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;
import net.mcreator.rpgstats.config.RpgDefaults;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reforges tab: list of custom reforges with their applicable categories, items and bonuses.
 */
final class ReforgesTab extends JPanel {

	private final RpgStatsWorkspacePanel panel;
	private final DefaultTableModel model;
	private final JTable table;
	private final JComboBox<String> statPicker = new JComboBox<>();
	private List<WorkspaceItems.Entry> workspaceItems = new ArrayList<>();

	ReforgesTab(RpgStatsWorkspacePanel panel) {
		super(new BorderLayout(0, 8));
		this.panel = panel;
		setOpaque(false);

		model = new DefaultTableModel(new String[] { "ID", "Name", "Colour", "Applies To", "Stat Bonuses",
				"Rarity Bonuses" }, 0) {
			@Override public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		table = new JTable(model);
		Ui.styleTable(table);
		table.getColumnModel().getColumn(0).setPreferredWidth(90);
		table.getColumnModel().getColumn(1).setPreferredWidth(100);
		table.getColumnModel().getColumn(2).setPreferredWidth(70);
		table.getColumnModel().getColumn(3).setPreferredWidth(170);
		table.getColumnModel().getColumn(4).setPreferredWidth(240);
		table.getColumnModel().getColumn(5).setPreferredWidth(300);
		Ui.doubleClick(table, this::editSelected);

		JPanel top = Ui.panel(new BorderLayout(0, 6));
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		buttons.setOpaque(false);
		JButton add = Ui.button("Add reforge");
		JButton edit = Ui.button("Edit reforge");
		JButton duplicate = Ui.button("Duplicate reforge");
		JButton remove = Ui.button("Remove reforge");
		JButton examples = Ui.button("Add default reforges");
		add.addActionListener(e -> addReforge());
		edit.addActionListener(e -> editSelected());
		duplicate.addActionListener(e -> duplicateSelected());
		remove.addActionListener(e -> removeSelected());
		examples.addActionListener(e -> addDefaultReforges());
		buttons.add(add);
		buttons.add(edit);
		buttons.add(duplicate);
		buttons.add(remove);
		buttons.add(examples);
		JPanel pickerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		pickerRow.setOpaque(false);
		statPicker.setPrototypeDisplayValue("crit_chance (Crit Chance)");
		statPicker.setToolTipText("Select the statistic to use in reforge bonuses");
		statPicker.addActionListener(e -> {
			Object selected = statPicker.getSelectedItem();
			if (selected != null)
				panel.selectFromReforges(idOf(selected));
		});
		pickerRow.add(Ui.label("Statistic to select:"));
		pickerRow.add(statPicker);
		top.add(buttons, BorderLayout.NORTH);
		JPanel south = Ui.panel(new GridLayout(2, 1, 0, 4));
		south.add(pickerRow);
		south.add(Ui.hint("Reforges are applied to items with procedures, or automatically through an item default reforge. "
				+ "Additive bonuses add flat values; multiplicative bonuses are percentages."));
		top.add(south, BorderLayout.SOUTH);

		add(top, BorderLayout.NORTH);
		add(Ui.scroll(table), BorderLayout.CENTER);
	}

	void setWorkspaceItems(List<WorkspaceItems.Entry> entries) {
		this.workspaceItems = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
	}

	private void refreshPicker() {
		statPicker.removeAllItems();
		RpgConfig config = panel.getConfig();
		if (config != null && config.stats != null) {
			for (RpgConfig.StatDefinition stat : config.sortedStats()) {
				if (stat.id != null && !stat.id.isEmpty())
					statPicker.addItem(stat.id + " (" + (stat.name == null ? "" : stat.name) + ")");
			}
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

	/** Selects the statistic with the given ID in the picker list of this tab. */
	void selectStat(String statId) {
		syncPicker(statId);
	}

	void refreshFromConfig() {
		refreshPicker();
		model.setRowCount(0);
		RpgConfig config = panel.getConfig();
		if (config == null || config.reforges == null)
			return;
		for (ReforgeDefinition reforge : config.reforges) {
			if (reforge == null)
				continue;
			model.addRow(new Object[] { reforge.id, reforge.name, reforge.color, describeAppliesTo(reforge),
					describeBonuses(reforge.bonuses), describeRarityBonuses(reforge) });
		}
	}

	private static String describeAppliesTo(ReforgeDefinition reforge) {
		List<String> parts = new ArrayList<>();
		if (reforge.categories != null)
			parts.addAll(reforge.categories);
		if (reforge.items != null)
			parts.addAll(reforge.items);
		if (parts.isEmpty())
			return "All items";
		return String.join(", ", parts);
	}

	private static String describeBonuses(List<StatBonus> bonuses) {
		if (bonuses == null || bonuses.isEmpty())
			return "(none)";
		List<String> parts = new ArrayList<>();
		for (StatBonus bonus : bonuses) {
			if (bonus == null)
				continue;
			String value = (bonus.value >= 0 ? "+" : "") + Ui.number(bonus.value);
			parts.add(bonus.stat + " " + value + ("MULTIPLICATIVE".equalsIgnoreCase(bonus.type) ? "% (mult)" : ""));
		}
		return parts.isEmpty() ? "(none)" : String.join(", ", parts);
	}

	private static String describeRarityBonuses(ReforgeDefinition reforge) {
		if (reforge.rarityBonuses == null || reforge.rarityBonuses.isEmpty())
			return "(none)";
		List<String> parts = new ArrayList<>();
		for (Map.Entry<String, List<StatBonus>> entry : reforge.rarityBonuses.entrySet())
			parts.add(entry.getKey() + ": " + describeBonuses(entry.getValue()));
		return String.join("; ", parts);
	}

	private String selectedId() {
		int row = table.getSelectedRow();
		if (row < 0)
			return null;
		return String.valueOf(model.getValueAt(row, 0));
	}

	private Set<String> takenIds(String exceptId) {
		Set<String> taken = new HashSet<>();
		RpgConfig config = panel.getConfig();
		if (config.reforges != null) {
			for (ReforgeDefinition reforge : config.reforges)
				if (reforge != null && reforge.id != null)
					taken.add(reforge.id);
		}
		if (exceptId != null)
			taken.remove(exceptId);
		return taken;
	}

	private void addReforge() {
		RpgConfig config = panel.getConfig();
		ReforgeDialog dialog = new ReforgeDialog(SwingUtilities.getWindowAncestor(this), config, workspaceItems,
				"Add reforge", null, takenIds(null), panel.getSelectedStat());
		dialog.setVisible(true);
		if (!dialog.isAccepted())
			return;
		config.reforges.add(dialog.getResult());
		panel.dataChanged();
		refreshFromConfig();
		selectRow(dialog.getResult().id);
	}

	private void editSelected() {
		String id = selectedId();
		if (id == null) {
			Ui.warning(this, "No selection", "Select a reforge to edit.");
			return;
		}
		RpgConfig config = panel.getConfig();
		ReforgeDefinition existing = config.findReforge(id);
		if (existing == null)
			return;
		ReforgeDialog dialog = new ReforgeDialog(SwingUtilities.getWindowAncestor(this), config, workspaceItems,
				"Edit reforge", existing.copy(), takenIds(id), null);
		dialog.setVisible(true);
		if (!dialog.isAccepted())
			return;
		ReforgeDefinition result = dialog.getResult();
		int index = config.reforges.indexOf(existing);
		if (index >= 0) {
			config.reforges.set(index, result);
		} else {
			config.reforges.remove(existing);
			config.reforges.add(result);
		}
		panel.dataChanged();
		refreshFromConfig();
		selectRow(result.id);
	}

	private void duplicateSelected() {
		String id = selectedId();
		if (id == null) {
			Ui.warning(this, "No selection", "Select a reforge to duplicate.");
			return;
		}
		RpgConfig config = panel.getConfig();
		ReforgeDefinition source = config.findReforge(id);
		if (source == null)
			return;
		ReforgeDefinition copy = source.copy();
		String newId = id + "_copy";
		int suffix = 2;
		while (takenIds(null).contains(newId))
			newId = id + "_copy_" + suffix++;
		copy.id = newId;
		copy.name = source.name + " Copy";
		config.reforges.add(copy);
		panel.dataChanged();
		refreshFromConfig();
		selectRow(newId);
	}

	private void removeSelected() {
		String id = selectedId();
		if (id == null) {
			Ui.warning(this, "No selection", "Select a reforge to remove.");
			return;
		}
		if (!Ui.confirm(this, "Remove reforge",
				"Remove the reforge '" + id + "'? Items with this default reforge will lose the default reforge bonus."))
			return;
		RpgConfig config = panel.getConfig();
		config.reforges.removeIf(reforge -> reforge != null && id.equals(reforge.id));
		panel.dataChanged();
		refreshFromConfig();
	}

	private void addDefaultReforges() {
		RpgConfig config = panel.getConfig();
		int added = 0;
		for (ReforgeDefinition reforge : RpgDefaults.create().reforges) {
			if (config.findReforge(reforge.id) == null) {
				config.reforges.add(reforge);
				added++;
			}
		}
		if (added > 0) {
			panel.dataChanged();
			refreshFromConfig();
			Ui.info(this, "Default reforges", "Added " + added + " default reforge(s).");
		} else {
			Ui.info(this, "Default reforges", "All default reforges are already defined.");
		}
	}

	private void selectRow(String id) {
		for (int row = 0; row < model.getRowCount(); row++) {
			if (id.equals(model.getValueAt(row, 0))) {
				table.setRowSelectionInterval(row, row);
				table.scrollRectToVisible(table.getCellRect(row, 0, true));
				return;
			}
		}
	}
}
