package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.ItemDefinition;
import net.mcreator.rpgstats.config.RpgDefaults;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Items tab: list of item definitions with base statistics, category, rarity and default reforge.
 */
final class ItemsTab extends JPanel {

	private final RpgStatsWorkspacePanel panel;
	private final DefaultTableModel model;
	private final JTable table;
	private final JLabel workspaceHint = Ui.hint("Custom items found in this workspace: 0");
	private List<WorkspaceItems.Entry> workspaceItems = new ArrayList<>();

	ItemsTab(RpgStatsWorkspacePanel panel) {
		super(new BorderLayout(0, 8));
		this.panel = panel;
		setOpaque(false);

		model = new DefaultTableModel(
				new String[] { "Item ID", "Category", "Rarity", "Default Reforge", "Base Statistics" }, 0) {
			@Override public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		table = new JTable(model);
		Ui.styleTable(table);
		table.getColumnModel().getColumn(0).setPreferredWidth(220);
		table.getColumnModel().getColumn(1).setPreferredWidth(90);
		table.getColumnModel().getColumn(2).setPreferredWidth(90);
		table.getColumnModel().getColumn(3).setPreferredWidth(120);
		table.getColumnModel().getColumn(4).setPreferredWidth(340);
		Ui.doubleClick(table, this::editSelected);

		JPanel top = Ui.panel(new BorderLayout(0, 6));
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		buttons.setOpaque(false);
		JButton add = Ui.button("Add item");
		JButton edit = Ui.button("Edit item");
		JButton duplicate = Ui.button("Duplicate item");
		JButton remove = Ui.button("Remove item");
		JButton examples = Ui.button("Add example items");
		add.addActionListener(e -> addItem());
		edit.addActionListener(e -> editSelected());
		duplicate.addActionListener(e -> duplicateSelected());
		remove.addActionListener(e -> removeSelected());
		examples.addActionListener(e -> addExampleItems());
		buttons.add(add);
		buttons.add(edit);
		buttons.add(duplicate);
		buttons.add(remove);
		buttons.add(examples);
		top.add(buttons, BorderLayout.NORTH);
		top.add(workspaceHint, BorderLayout.SOUTH);

		add(top, BorderLayout.NORTH);
		add(Ui.scroll(table), BorderLayout.CENTER);
	}

	void setWorkspaceItems(List<WorkspaceItems.Entry> entries) {
		this.workspaceItems = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
		workspaceHint.setText("Custom items found in this workspace: " + workspaceItems.size()
				+ ". Any other item can be entered by its ID, for example minecraft:diamond_sword.");
	}

	void refreshFromConfig() {
		model.setRowCount(0);
		RpgConfig config = panel.getConfig();
		if (config == null || config.items == null)
			return;
		for (Map.Entry<String, ItemDefinition> entry : config.items.entrySet()) {
			ItemDefinition definition = entry.getValue();
			if (definition == null)
				continue;
			model.addRow(new Object[] { entry.getKey(), definition.category, definition.rarity,
					definition.defaultReforge == null || definition.defaultReforge.isEmpty() ?
							"(none)" :
							definition.defaultReforge, describeStats(definition) });
		}
	}

	private static String describeStats(ItemDefinition definition) {
		if (definition.stats == null || definition.stats.isEmpty())
			return "(no base stats)";
		List<String> parts = new ArrayList<>();
		for (Map.Entry<String, Double> stat : definition.stats.entrySet())
			parts.add(stat.getKey() + " " + Ui.number(stat.getValue()));
		return String.join(", ", parts);
	}

	private String selectedId() {
		int row = table.getSelectedRow();
		if (row < 0)
			return null;
		return String.valueOf(model.getValueAt(row, 0));
	}

	private Set<String> takenIds(String exceptId) {
		Set<String> taken = new HashSet<>(panel.getConfig().items.keySet());
		if (exceptId != null)
			taken.remove(exceptId);
		return taken;
	}

	private void addItem() {
		RpgConfig config = panel.getConfig();
		ItemDialog dialog = new ItemDialog(SwingUtilities.getWindowAncestor(this), config, workspaceItems,
				"Add item", "", null, takenIds(null));
		dialog.setVisible(true);
		if (!dialog.isAccepted())
			return;
		config.items.put(dialog.getResultItemId(), dialog.getResultDefinition());
		panel.dataChanged();
		refreshFromConfig();
		selectRow(dialog.getResultItemId());
	}

	private void editSelected() {
		String id = selectedId();
		if (id == null) {
			Ui.warning(this, "No selection", "Select an item definition to edit.");
			return;
		}
		RpgConfig config = panel.getConfig();
		ItemDefinition existing = config.items.get(id);
		if (existing == null)
			return;
		ItemDialog dialog = new ItemDialog(SwingUtilities.getWindowAncestor(this), config, workspaceItems,
				"Edit item", id, existing.copy(), takenIds(id));
		dialog.setVisible(true);
		if (!dialog.isAccepted())
			return;
		String newId = dialog.getResultItemId();
		ItemDefinition definition = dialog.getResultDefinition();
		if (newId.equals(id)) {
			config.items.put(id, definition);
		} else {
			Map<String, ItemDefinition> rebuilt = new LinkedHashMap<>();
			for (Map.Entry<String, ItemDefinition> entry : config.items.entrySet()) {
				if (entry.getKey().equals(id))
					rebuilt.put(newId, definition);
				else
					rebuilt.put(entry.getKey(), entry.getValue());
			}
			config.items = rebuilt;
		}
		panel.dataChanged();
		refreshFromConfig();
		selectRow(newId);
	}

	private void duplicateSelected() {
		String id = selectedId();
		if (id == null) {
			Ui.warning(this, "No selection", "Select an item definition to duplicate.");
			return;
		}
		RpgConfig config = panel.getConfig();
		ItemDefinition source = config.items.get(id);
		if (source == null)
			return;
		String namespace = id.contains(":") ? id.substring(0, id.indexOf(':') + 1) : "";
		String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
		String newId = namespace + path + "_copy";
		int suffix = 2;
		while (config.items.containsKey(newId))
			newId = namespace + path + "_copy_" + suffix++;
		config.items.put(newId, source.copy());
		panel.dataChanged();
		refreshFromConfig();
		selectRow(newId);
	}

	private void removeSelected() {
		String id = selectedId();
		if (id == null) {
			Ui.warning(this, "No selection", "Select an item definition to remove.");
			return;
		}
		if (!Ui.confirm(this, "Remove item", "Remove the item definition for '" + id + "'?"))
			return;
		panel.getConfig().items.remove(id);
		panel.dataChanged();
		refreshFromConfig();
	}

	private void addExampleItems() {
		RpgConfig config = panel.getConfig();
		int added = 0;
		for (Map.Entry<String, ItemDefinition> entry : RpgDefaults.exampleItems().entrySet()) {
			if (!config.items.containsKey(entry.getKey())) {
				config.items.put(entry.getKey(), entry.getValue());
				added++;
			}
		}
		if (added > 0) {
			panel.dataChanged();
			refreshFromConfig();
			Ui.info(this, "Example items", "Added " + added + " example item(s) with base statistics and default reforges.");
		} else {
			Ui.info(this, "Example items", "All example items are already defined.");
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
