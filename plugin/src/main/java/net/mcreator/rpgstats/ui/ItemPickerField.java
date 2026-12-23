package net.mcreator.rpgstats.ui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Item ID input with a free text field and a drop down of custom items in the current workspace.
 */
final class ItemPickerField extends JPanel {

	private static final WorkspaceItems.Entry PLACEHOLDER = new WorkspaceItems.Entry("",
			"— select a custom item —");

	private final JTextField field = new JTextField(24);
	private final JComboBox<WorkspaceItems.Entry> combo = new JComboBox<>();
	private boolean updating;

	ItemPickerField(List<WorkspaceItems.Entry> entries) {
		super(new BorderLayout(6, 0));
		setOpaque(false);
		for (WorkspaceItems.Entry entry : entries)
			combo.addItem(entry);
		combo.insertItemAt(PLACEHOLDER, 0);
		combo.setSelectedIndex(0);
		combo.setPrototypeDisplayValue(new WorkspaceItems.Entry("", "oooooooooooooooooooooooooooooooooooo"));
		combo.addActionListener(e -> {
			if (updating)
				return;
			WorkspaceItems.Entry selected = (WorkspaceItems.Entry) combo.getSelectedItem();
			if (selected != null && !selected.id().isEmpty()) {
				field.setText(selected.id());
				updating = true;
				combo.setSelectedIndex(0);
				updating = false;
			}
		});
		add(field, BorderLayout.CENTER);
		add(combo, BorderLayout.EAST);
	}

	String getItemId() {
		return field.getText() == null ? "" : field.getText().trim();
	}

	void setItemId(String itemId) {
		field.setText(itemId == null ? "" : itemId);
		updating = true;
		combo.setSelectedIndex(0);
		updating = false;
	}

	JTextField getField() {
		return field;
	}

	void setEnabledField(boolean enabled) {
		field.setEnabled(enabled);
		combo.setEnabled(enabled);
	}
}
