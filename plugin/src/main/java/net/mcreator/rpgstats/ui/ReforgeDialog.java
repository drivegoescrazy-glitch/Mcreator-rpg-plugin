package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfig.ReforgeDefinition;
import net.mcreator.rpgstats.config.RpgConfig.StatBonus;
import net.mcreator.rpgstats.config.RpgConfigValidator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Add/edit dialog for a reforge with colour, applicable categories and items, stat bonuses and rarity bonuses.
 */
final class ReforgeDialog extends JDialog {

	private final Set<String> takenIds;
	private final List<String> categoryIds;
	private final JTextField idField = new JTextField(20);
	private final JTextField nameField = new JTextField(20);
	private final JTextField descriptionField = new JTextField(30);
	private final JTextField colorField = new JTextField(8);
	private final JLabel colorPreview = new JLabel("Reforge");
	private final Map<String, JCheckBox> categoryBoxes = new LinkedHashMap<>();
	private final DefaultListModel<String> itemModel = new DefaultListModel<>();
	private final JList<String> itemList = new JList<>(itemModel);
	private final ItemPickerField itemPicker;
	private final BonusTablePanel bonusPanel;
	private final RarityBonusTablePanel rarityBonusPanel;

	private boolean accepted = false;
	private ReforgeDefinition result;

	ReforgeDialog(Window owner, RpgConfig config, List<WorkspaceItems.Entry> workspaceItems, String title,
			ReforgeDefinition initial, Set<String> takenIds, String presetStat) {
		super(owner, title, ModalityType.APPLICATION_MODAL);
		this.takenIds = takenIds == null ? Set.of() : takenIds;
		this.categoryIds = new ArrayList<>(config.categories);

		List<String> statIds = new ArrayList<>();
		for (RpgConfig.StatDefinition stat : config.sortedStats())
			if (stat.id != null && !stat.id.isEmpty())
				statIds.add(stat.id);
		List<String> rarityIds = new ArrayList<>();
		for (RpgConfig.RarityDefinition rarity : config.sortedRarities())
			if (rarity.id != null && !rarity.id.isEmpty())
				rarityIds.add(rarity.id);

		itemPicker = new ItemPickerField(workspaceItems);
		bonusPanel = new BonusTablePanel(statIds, true, false);
		rarityBonusPanel = new RarityBonusTablePanel(rarityIds, statIds);

		// ---- general section
		JPanel general = Ui.form();
		int row = 0;
		Ui.addFormRow(general, row++, "Reforge ID", idField);
		Ui.addFormComponent(general, row++, Ui.hint(
				"Machine ID used in procedures, for example sharp. Lowercase letters, digits and underscores."));
		Ui.addFormRow(general, row++, "Display name", nameField);
		Ui.addFormRow(general, row++, "Description (optional)", descriptionField);
		Ui.addFormRow(general, row++, "Colour", colorField);
		JPanel colorRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		colorRow.setOpaque(false);
		JButton pickColor = Ui.button("Pick colour...");
		pickColor.addActionListener(e -> {
			Color chosen = JColorChooser.showDialog(this, "Reforge colour",
					Ui.parseColor(colorField.getText(), Color.WHITE));
			if (chosen != null)
				colorField.setText(Ui.toHex(chosen));
		});
		colorRow.add(pickColor);
		colorRow.add(colorPreview);
		Ui.addFormRow(general, row++, "Preview", colorRow);
		colorField.getDocument().addDocumentListener(new DocumentListener() {
			@Override public void insertUpdate(DocumentEvent e) {
				updatePreview();
			}

			@Override public void removeUpdate(DocumentEvent e) {
				updatePreview();
			}

			@Override public void changedUpdate(DocumentEvent e) {
				updatePreview();
			}
		});

		// ---- categories
		JPanel categories = Ui.panel(new GridLayout(0, 4, 6, 2));
		for (String category : categoryIds) {
			JCheckBox box = new JCheckBox(category);
			box.setOpaque(false);
			box.setForeground(Ui.foreground());
			categoryBoxes.put(category, box);
			categories.add(box);
		}
		JPanel categoryWrap = Ui.panel(new BorderLayout(0, 4));
		categoryWrap.add(categories, BorderLayout.CENTER);
		categoryWrap.add(Ui.hint("If no category and no specific item is selected, the reforge applies to all items."),
				BorderLayout.SOUTH);

		// ---- specific items
		itemList.setVisibleRowCount(3);
		itemList.setBackground(Ui.altBackground());
		itemList.setForeground(Ui.foreground());
		itemList.setSelectionBackground(Ui.accent());
		itemList.setSelectionForeground(Color.WHITE);
		JButton addItem = Ui.button("Add item");
		JButton removeItem = Ui.button("Remove item");
		addItem.addActionListener(e -> {
			String itemId = RpgConfigValidator.normalizeResourceLocation(itemPicker.getItemId());
			if (itemId.isEmpty() || !RpgConfigValidator.RESOURCE_LOCATION_PATTERN.matcher(itemId).matches()) {
				Ui.error(this, "Invalid item ID", "Enter a valid item ID, for example minecraft:diamond_sword.");
				return;
			}
			if (!itemModel.contains(itemId))
				itemModel.addElement(itemId);
			itemPicker.setItemId("");
		});
		removeItem.addActionListener(e -> {
			int index = itemList.getSelectedIndex();
			if (index >= 0)
				itemModel.remove(index);
		});
		JPanel itemButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		itemButtons.setOpaque(false);
		itemButtons.add(addItem);
		itemButtons.add(removeItem);
		JPanel itemsSection = Ui.panel(new BorderLayout(0, 4));
		JPanel itemInput = Ui.panel(new BorderLayout(0, 4));
		itemInput.add(itemPicker, BorderLayout.CENTER);
		itemInput.add(itemButtons, BorderLayout.SOUTH);
		itemsSection.add(itemInput, BorderLayout.NORTH);
		itemsSection.add(Ui.scroll(itemList), BorderLayout.CENTER);

		// ---- bonus sections
		JPanel bonusSection = Ui.panel(new BorderLayout(0, 6));
		bonusSection.add(Ui.sectionLabel("Stat bonuses (all applicable items)"), BorderLayout.NORTH);
		bonusSection.add(bonusPanel, BorderLayout.CENTER);

		JPanel raritySection = Ui.panel(new BorderLayout(0, 6));
		raritySection.add(Ui.sectionLabel("Rarity specific bonuses"), BorderLayout.NORTH);
		raritySection.add(rarityBonusPanel, BorderLayout.CENTER);

		JPanel contentBox = Ui.panel(null);
		contentBox.setLayout(new BoxLayout(contentBox, BoxLayout.Y_AXIS));
		contentBox.add(Ui.sectionLabel("General"));
		contentBox.add(general);
		contentBox.add(Box.createVerticalStrut(10));
		contentBox.add(Ui.sectionLabel("Applicable item categories"));
		contentBox.add(categoryWrap);
		contentBox.add(Box.createVerticalStrut(10));
		contentBox.add(Ui.sectionLabel("Specific applicable items"));
		contentBox.add(itemsSection);
		contentBox.add(Box.createVerticalStrut(10));
		contentBox.add(bonusSection);
		contentBox.add(Box.createVerticalStrut(10));
		contentBox.add(raritySection);

		JScrollPane scroll = Ui.scroll(contentBox);
		scroll.getViewport().setBackground(Ui.background());
		scroll.setPreferredSize(new Dimension(680, 520));
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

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
		content.add(scroll, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);
		setContentPane(content);
		getRootPane().setDefaultButton(ok);

		if (initial != null) {
			idField.setText(initial.id == null ? "" : initial.id);
			nameField.setText(initial.name == null ? "" : initial.name);
			descriptionField.setText(initial.description == null ? "" : initial.description);
			colorField.setText(initial.color == null ? "#FFFFFF" : initial.color);
			if (initial.categories != null) {
				for (String category : initial.categories) {
					JCheckBox box = categoryBoxes.get(category);
					if (box != null)
						box.setSelected(true);
				}
			}
			if (initial.items != null)
				for (String item : initial.items)
					itemModel.addElement(item);
			bonusPanel.setBonuses(initial.bonuses);
			rarityBonusPanel.setBonuses(initial.rarityBonuses);
		} else {
			colorField.setText("#FFFFFF");
		}
		if (initial == null && presetStat != null && statIds.contains(presetStat)) {
			bonusPanel.selectStat(presetStat);
			rarityBonusPanel.selectStat(presetStat);
			List<StatBonus> preset = new ArrayList<>();
			preset.add(new StatBonus(presetStat, 0, "ADDITIVE"));
			bonusPanel.setBonuses(preset);
		}
		updatePreview();

		pack();
		setLocationRelativeTo(owner);
	}

	private void updatePreview() {
		Color color = Ui.parseColor(colorField.getText(), Color.WHITE);
		String name = nameField.getText() == null || nameField.getText().trim().isEmpty() ?
				"Reforge preview" :
				"\u2726 " + nameField.getText().trim();
		colorPreview.setText(name);
		colorPreview.setForeground(color);
		colorPreview.setFont(colorPreview.getFont().deriveFont(Font.BOLD));
	}

	private void onOk() {
		List<String> problems = new ArrayList<>();
		String id = idField.getText() == null ? "" : idField.getText().trim().toLowerCase(Locale.ROOT);
		if (!RpgConfigValidator.ID_PATTERN.matcher(id).matches()) {
			Ui.error(this, "Invalid reforge ID",
					"The ID must start with a lowercase letter and use only lowercase letters, digits and underscores "
							+ "(max 48 characters).");
			return;
		}
		if (takenIds.contains(id)) {
			Ui.error(this, "Duplicate reforge", "A reforge with the ID '" + id + "' already exists.");
			return;
		}
		String name = nameField.getText() == null ? "" : nameField.getText().trim();
		if (name.isEmpty()) {
			Ui.error(this, "Missing name", "Enter a display name for the reforge.");
			return;
		}
		String color = colorField.getText() == null ? "" : colorField.getText().trim().toUpperCase(Locale.ROOT);
		if (!color.startsWith("#"))
			color = "#" + color;
		if (!RpgConfigValidator.COLOR_PATTERN.matcher(color).matches()) {
			Ui.error(this, "Invalid colour", "Use a colour in the #RRGGBB format, for example #FFAA00.");
			return;
		}

		String owner = "Reforge '" + id + "'";
		List<StatBonus> bonuses = bonusPanel.getBonuses(problems, owner);
		Map<String, List<StatBonus>> rarityBonuses = rarityBonusPanel.getBonuses(problems, owner);
		if (!problems.isEmpty()) {
			Ui.error(this, "Check the reforge bonuses", String.join("\n", problems));
			return;
		}

		ReforgeDefinition reforge = new ReforgeDefinition();
		reforge.id = id;
		reforge.name = name;
		reforge.color = color;
		reforge.description = descriptionField.getText() == null ? "" : descriptionField.getText().trim();
		reforge.categories = new ArrayList<>();
		for (Map.Entry<String, JCheckBox> entry : categoryBoxes.entrySet())
			if (entry.getValue().isSelected())
				reforge.categories.add(entry.getKey());
		reforge.items = new ArrayList<>();
		for (int i = 0; i < itemModel.size(); i++)
			reforge.items.add(itemModel.get(i));
		reforge.bonuses = bonuses;
		reforge.rarityBonuses = rarityBonuses;

		result = reforge;
		accepted = true;
		dispose();
	}

	boolean isAccepted() {
		return accepted;
	}

	ReforgeDefinition getResult() {
		return result;
	}
}
