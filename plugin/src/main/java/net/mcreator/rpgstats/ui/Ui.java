package net.mcreator.rpgstats.ui;

import net.mcreator.ui.laf.themes.Theme;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;

/**
 * Small Swing helpers shared by the RPG Statistics editor. Colours are derived from the active MCreator theme with
 * safe fallbacks so the editor also works when the theme is not available (for example in tests).
 */
final class Ui {

	private Ui() {
	}

	static Color background() {
		try {
			return Theme.current().getBackgroundColor();
		} catch (Throwable ignored) {
			return new Color(43, 45, 48);
		}
	}

	static Color altBackground() {
		try {
			return Theme.current().getAltBackgroundColor();
		} catch (Throwable ignored) {
			return new Color(60, 63, 65);
		}
	}

	static Color foreground() {
		try {
			return Theme.current().getForegroundColor();
		} catch (Throwable ignored) {
			return new Color(220, 220, 220);
		}
	}

	static Color altForeground() {
		try {
			return Theme.current().getAltForegroundColor();
		} catch (Throwable ignored) {
			return new Color(160, 160, 160);
		}
	}

	static Color accent() {
		try {
			return Theme.current().getInterfaceAccentColor();
		} catch (Throwable ignored) {
			return new Color(80, 140, 220);
		}
	}

	static Color parseColor(String value, Color fallback) {
		if (value == null)
			return fallback;
		String hex = value.trim();
		if (hex.startsWith("#"))
			hex = hex.substring(1);
		if (hex.length() != 6)
			return fallback;
		try {
			return new Color(Integer.parseInt(hex, 16));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	static String toHex(Color color) {
		return String.format("#%06X", color.getRGB() & 0xFFFFFF);
	}

	static Color contrasting(Color color) {
		double luminance = (0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue()) / 255.0;
		return luminance > 0.55 ? Color.BLACK : Color.WHITE;
	}

	static String number(double value) {
		if (!Double.isFinite(value))
			return "0";
		if (value == Math.rint(value) && Math.abs(value) < 1.0e15)
			return String.valueOf((long) value);
		return String.valueOf(value);
	}

	static JLabel heading(String text) {
		JLabel label = new JLabel(text);
		label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
		label.setForeground(foreground());
		return label;
	}

	static JLabel sectionLabel(String text) {
		JLabel label = new JLabel(text);
		label.setFont(label.getFont().deriveFont(Font.BOLD, 13f));
		label.setForeground(foreground());
		return label;
	}

	static JLabel hint(String text) {
		JLabel label = new JLabel(text);
		label.setFont(label.getFont().deriveFont(11f));
		label.setForeground(altForeground());
		return label;
	}

	static JLabel label(String text) {
		JLabel label = new JLabel(text);
		label.setForeground(foreground());
		return label;
	}

	static JPanel panel(LayoutManager layout) {
		JPanel panel = new JPanel(layout);
		panel.setOpaque(true);
		panel.setBackground(background());
		return panel;
	}

	static JPanel card(LayoutManager layout) {
		JPanel panel = panel(layout);
		panel.setBackground(altBackground());
		panel.setBorder(new EmptyBorder(10, 10, 10, 10));
		return panel;
	}

	static JButton button(String text) {
		JButton button = new JButton(text);
		button.setFocusable(false);
		return button;
	}

	static Border pad(int top, int left, int bottom, int right) {
		return new EmptyBorder(top, left, bottom, right);
	}

	static JScrollPane scroll(Component component) {
		JScrollPane scroll = new JScrollPane(component);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getViewport().setBackground(altBackground());
		return scroll;
	}

	static void styleTable(JTable table) {
		table.setRowHeight(24);
		table.setFillsViewportHeight(true);
		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setBackground(altBackground());
		table.setForeground(foreground());
		table.setGridColor(background());
		table.setSelectionBackground(accent());
		table.setSelectionForeground(Color.WHITE);
		table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
		JTableHeader header = table.getTableHeader();
		header.setReorderingAllowed(false);
		header.setBackground(background());
		header.setForeground(foreground());
		header.setFont(header.getFont().deriveFont(Font.BOLD));
	}

	static void addFormRow(JPanel form, int row, String labelText, JComponent field) {
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.insets = new Insets(4, 4, 4, 4);
		constraints.anchor = GridBagConstraints.WEST;
		constraints.gridx = 0;
		constraints.gridy = row;
		form.add(label(labelText), constraints);
		constraints.gridx = 1;
		constraints.weightx = 1;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		form.add(field, constraints);
	}

	static void addFormComponent(JPanel form, int row, JComponent component) {
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.insets = new Insets(6, 4, 6, 4);
		constraints.anchor = GridBagConstraints.WEST;
		constraints.gridx = 0;
		constraints.gridy = row;
		constraints.gridwidth = 2;
		constraints.weightx = 1;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		form.add(component, constraints);
	}

	static JPanel form() {
		JPanel form = new JPanel(new GridBagLayout());
		form.setOpaque(false);
		return form;
	}

	static void error(Component parent, String title, String message) {
		JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
	}

	static void warning(Component parent, String title, String message) {
		JOptionPane.showMessageDialog(parent, message, title, JOptionPane.WARNING_MESSAGE);
	}

	static void info(Component parent, String title, String message) {
		JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
	}

	static boolean confirm(Component parent, String title, String message) {
		return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
	}

	static void doubleClick(JTable table, Runnable action) {
		table.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0)
					action.run();
			}
		});
	}
}
