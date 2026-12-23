package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.ItemDefinition;
import net.mcreator.rpgstats.config.RpgDefaults;
import net.mcreator.rpgstats.design.WeaponDesign;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
	private final JComboBox<String> statPicker = new JComboBox<>();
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
		JButton importDesign = Ui.button("Import weapon design...");
		JButton saveDesigner = Ui.button("Save weapon designer HTML...");
		importDesign.setToolTipText("Import a weapon design file exported by the HTML weapon designer and create the items");
		saveDesigner.setToolTipText("Save the HTML weapon designer page into the workspace folder so it can be opened in a browser");
		add.addActionListener(e -> addItem());
		edit.addActionListener(e -> editSelected());
		duplicate.addActionListener(e -> duplicateSelected());
		remove.addActionListener(e -> removeSelected());
		examples.addActionListener(e -> addExampleItems());
		importDesign.addActionListener(e -> importDesignFile());
		saveDesigner.addActionListener(e -> saveDesignerHtml());
		buttons.add(add);
		buttons.add(edit);
		buttons.add(duplicate);
		buttons.add(remove);
		buttons.add(examples);
		buttons.add(importDesign);
		buttons.add(saveDesigner);
		JPanel pickerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		pickerRow.setOpaque(false);
		statPicker.setPrototypeDisplayValue("crit_chance (Crit Chance)");
		statPicker.setToolTipText("Select the statistic to add to an item");
		statPicker.addActionListener(e -> {
			Object selected = statPicker.getSelectedItem();
			if (selected == null)
				return;
			String id = idOf(selected);
			if (!id.equals(panel.getSelectedStat()))
				panel.selectFromItems(id);
		});
		JButton useStat = Ui.button("Add stat to selected item...");
		useStat.setToolTipText("Add the selected statistic to the selected item. Create an item first if the list is empty.");
		useStat.addActionListener(e -> {
			Object selected = statPicker.getSelectedItem();
			if (selected == null) {
				Ui.warning(this, "No statistic", "Define at least one statistic in the Statistics tab first.");
				return;
			}
			if (selectedId() == null) {
				Ui.warning(this, "No item selected", "Select an item in the list first, or click Add item.");
				return;
			}
			editSelectedForStat(idOf(selected));
		});
		pickerRow.add(Ui.label("Statistic to select:"));
		pickerRow.add(statPicker);
		pickerRow.add(useStat);
		top.add(buttons, BorderLayout.NORTH);
		JPanel south = Ui.panel(new GridLayout(2, 1, 0, 4));
		south.add(pickerRow);
		south.add(workspaceHint);
		top.add(south, BorderLayout.SOUTH);

		add(top, BorderLayout.NORTH);
		add(Ui.scroll(table), BorderLayout.CENTER);
	}

	void setWorkspaceItems(List<WorkspaceItems.Entry> entries) {
		this.workspaceItems = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
		workspaceHint.setText("Custom items found in this workspace: " + workspaceItems.size()
				+ ". Any other item can be entered by its ID, for example minecraft:diamond_sword.");
	}

	void refreshFromConfig() {
		refreshPicker();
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

	/** Opens the item dialog with the selected statistic added as a new base-statistic row. */
	private void editSelectedForStat(String statId) {
		String id = selectedId();
		if (id == null)
			return;
		RpgConfig config = panel.getConfig();
		ItemDefinition existing = config.items.get(id);
		if (existing == null)
			return;
		ItemDefinition copy = existing.copy();
		if (statId != null && !statId.isEmpty() && !copy.stats.containsKey(statId))
			copy.stats.put(statId, 0.0);
		ItemDialog dialog = new ItemDialog(SwingUtilities.getWindowAncestor(this), config, workspaceItems,
				"Edit item", id, copy, takenIds(id), statId);
		dialog.setVisible(true);
		if (!dialog.isAccepted())
			return;
		config.items.put(id, dialog.getResultDefinition());
		panel.dataChanged();
		refreshFromConfig();
		selectRow(id);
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
				"Add item", "", null, takenIds(null), panel.getSelectedStat());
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
				"Edit item", id, existing.copy(), takenIds(id), null);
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

	private void importDesignFile() {
		JFileChooser chooser = new JFileChooser();
		chooser.setDialogTitle("Import weapon design");
		chooser.setFileFilter(new FileNameExtensionFilter("Weapon design files (*.json)", "json"));
		if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
			return;
		File file = chooser.getSelectedFile();
		if (file == null || !file.isFile())
			return;
		try {
			String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
			WeaponDesign design = WeaponDesign.parse(json);
			panel.importDesign(design);
		} catch (IOException e) {
			Ui.error(this, "Could not read the design file", "The file '" + file.getName() + "' could not be read:\n"
					+ e.getMessage());
		} catch (IllegalArgumentException e) {
			Ui.error(this, "Invalid design file", e.getMessage());
		} catch (Throwable t) {
			Ui.error(this, "Import failed", "The design file could not be imported:\n" + t);
		}
	}

	private void saveDesignerHtml() {
		try {
			File target = panel.exportDesignerHtml();
			Ui.info(this, "Weapon designer saved",
					"The HTML weapon designer was saved to:\n" + target.getAbsolutePath()
							+ "\n\nOpen the file in a web browser, design a weapon and click Export. Then use"
							+ " 'Import weapon design...' to add it to this workspace.");
		} catch (IOException e) {
			Ui.error(this, "Could not save the weapon designer", e.getMessage());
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
