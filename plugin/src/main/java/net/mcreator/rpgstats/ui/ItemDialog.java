package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.ItemDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;
import net.mcreator.rpgstats.config.RpgConfigValidator;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Add/edit dialog for an item definition with base statistics, category, rarity and default reforge.
 */
final class ItemDialog extends JDialog {

	private final Set<String> takenIds;
	private final ItemPickerField itemPicker;
	private final JComboBox<String> categoryCombo = new JComboBox<>();
	private final JComboBox<String> rarityCombo = new JComboBox<>();
	private final JComboBox<String> reforgeCombo = new JComboBox<>();
	private final List<String> reforgeIds = new ArrayList<>();
	private final BonusTablePanel statsPanel;

	private boolean accepted = false;
	private String resultItemId;
	private ItemDefinition resultDefinition;

	ItemDialog(Window owner, RpgConfig config, List<WorkspaceItems.Entry> workspaceItems, String title,
			String initialItemId, ItemDefinition initial, Set<String> takenIds, String presetStat) {
		super(owner, title, ModalityType.APPLICATION_MODAL);
		this.takenIds = takenIds == null ? Set.of() : takenIds;

		List<String> statIds = new ArrayList<>();
		for (RpgConfig.StatDefinition stat : config.sortedStats())
			if (stat.id != null && !stat.id.isEmpty())
				statIds.add(stat.id);

		itemPicker = new ItemPickerField(workspaceItems);
		for (String category : config.categories)
			categoryCombo.addItem(category);
		for (RpgConfig.RarityDefinition rarity : config.sortedRarities())
			rarityCombo.addItem(rarity.id);

		reforgeCombo.addItem("(none)");
		reforgeIds.add("");
		for (RpgConfig.ReforgeDefinition reforge : config.reforges) {
			if (reforge.id != null && !reforge.id.isEmpty()) {
				reforgeCombo.addItem(reforge.id + " (" + reforge.name + ")");
				reforgeIds.add(reforge.id);
			}
		}
		statsPanel = new BonusTablePanel(statIds, false, false);

		JPanel form = Ui.form();
		int row = 0;
		Ui.addFormRow(form, row++, "Item ID", itemPicker);
		Ui.addFormComponent(form, row++, Ui.hint(
				"Type any item ID such as minecraft:diamond_sword, or pick a custom item of this workspace."));
		Ui.addFormRow(form, row++, "Category", categoryCombo);
		Ui.addFormRow(form, row++, "Rarity", rarityCombo);
		Ui.addFormRow(form, row++, "Default reforge", reforgeCombo);
		Ui.addFormComponent(form, row++, Ui.hint(
				"The default reforge is applied automatically while the item has no explicit reforge."));
		Ui.addFormComponent(form, row++, Ui.sectionLabel("Base statistics"));
		Ui.addFormComponent(form, row++, statsPanel);
		Ui.addFormComponent(form, row++, Ui.hint(
				"Base values never change. Reforges, upgrades and enchantments are added on top at runtime."));

		itemPicker.setItemId(initialItemId == null ? "" : initialItemId);
		if (initial != null) {
			if (initial.category != null && config.categories.contains(initial.category))
				categoryCombo.setSelectedItem(initial.category);
			if (initial.rarity != null)
				rarityCombo.setSelectedItem(initial.rarity);
			String reforge = initial.defaultReforge == null ? "" : initial.defaultReforge;
			int index = reforgeIds.indexOf(reforge);
			reforgeCombo.setSelectedIndex(Math.max(0, index));
			List<StatBonus> bonuses = new ArrayList<>();
			if (initial.stats != null) {
				for (Map.Entry<String, Double> entry : initial.stats.entrySet())
					bonuses.add(new StatBonus(entry.getKey(), entry.getValue(), "ADDITIVE"));
			}
			statsPanel.setBonuses(bonuses);
		} else if (presetStat != null && statIds.contains(presetStat)) {
			List<StatBonus> bonuses = new ArrayList<>();
			bonuses.add(new StatBonus(presetStat, 0, "ADDITIVE"));
			statsPanel.setBonuses(bonuses);
		}

		JButton ok = Ui.button("OK");
		JButton cancel = Ui.button("Cancel");
		ok.addActionListener(e -> onOk());
		cancel.addActionListener(e -> dispose());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		buttons.setOpaque(false);
		buttons.add(cancel);
		buttons.add(ok);

		JPanel content = Ui.panel(new BorderLayout(0, 8));
		content.setBorder(Ui.pad(12, 12, 12, 12));
		content.add(form, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);
		setContentPane(content);
		getRootPane().setDefaultButton(ok);
		pack();
		setLocationRelativeTo(owner);
		setMinimumSize(new Dimension(560, getHeight()));
	}

	private void onOk() {
		List<String> problems = new ArrayList<>();
		String itemId = RpgConfigValidator.normalizeResourceLocation(itemPicker.getItemId());
		if (itemId.isEmpty() || !RpgConfigValidator.RESOURCE_LOCATION_PATTERN.matcher(itemId).matches()) {
			Ui.error(this, "Invalid item ID",
					"Enter a valid item ID, for example minecraft:diamond_sword.");
			return;
		}
		if (takenIds.contains(itemId)) {
			Ui.error(this, "Duplicate item", "An item definition for '" + itemId + "' already exists.");
			return;
		}
		List<StatBonus> bonuses = statsPanel.getBonuses(problems, "Item '" + itemId + "'");
		if (!problems.isEmpty()) {
			Ui.error(this, "Check the base statistics", String.join("\n", problems));
			return;
		}

		ItemDefinition definition = new ItemDefinition();
		definition.category = Objects.requireNonNullElse((String) categoryCombo.getSelectedItem(), "OTHER");
		definition.rarity = Objects.requireNonNullElse((String) rarityCombo.getSelectedItem(), "COMMON");
		definition.stats = new LinkedHashMap<>();
		for (StatBonus bonus : bonuses)
			definition.stats.merge(bonus.stat, bonus.value, Double::sum);
		int reforgeIndex = reforgeCombo.getSelectedIndex();
		String reforgeId = reforgeIndex >= 0 && reforgeIndex < reforgeIds.size() ? reforgeIds.get(reforgeIndex) : "";
		definition.defaultReforge = reforgeId.isEmpty() ? null : reforgeId;

		resultItemId = itemId;
		resultDefinition = definition;
		accepted = true;
		dispose();
	}

	boolean isAccepted() {
		return accepted;
	}

	String getResultItemId() {
		return resultItemId;
	}

	ItemDefinition getResultDefinition() {
		return resultDefinition;
	}
}
