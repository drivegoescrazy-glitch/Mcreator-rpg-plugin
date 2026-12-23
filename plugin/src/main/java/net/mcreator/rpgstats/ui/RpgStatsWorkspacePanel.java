package net.mcreator.rpgstats.ui;

import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfigStore;
import net.mcreator.rpgstats.config.RpgConfigValidator;
import net.mcreator.rpgstats.config.RpgDefaults;
import net.mcreator.rpgstats.design.DesignApplier;
import net.mcreator.rpgstats.design.McItemCreator;
import net.mcreator.rpgstats.design.WeaponDesign;
import net.mcreator.ui.MCreator;
import net.mcreator.ui.workspace.AbstractMainWorkspacePanel;
import net.mcreator.ui.workspace.AbstractWorkspacePanel;
import net.mcreator.workspace.Workspace;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The "RPG Statistics" workspace tab. Hosts the statistics, items, reforges, enchantments and settings editors and
 * persists the configuration in {@code <workspace>/rpgstats/config.json}.
 * <p>
 * Changes are committed to the configuration, validated and saved automatically (shortly after the last edit, when
 * the tab changes or when a dialog is confirmed). The Save button saves immediately and shows validation errors.
 */
public final class RpgStatsWorkspacePanel extends AbstractWorkspacePanel {

	private static final Logger LOG = LogManager.getLogger("RPG Stats Editor");
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final Workspace workspace;
	private final MCreator mcreator;
	private final File workspaceFolder;
	private final StatsTab statsTab;
	private final ItemsTab itemsTab;
	private final ReforgesTab reforgesTab;
	private final EnchantmentsTab enchantmentsTab;
	private final SettingsTab settingsTab;
	private final JTabbedPane tabs = new JTabbedPane();
	private final JLabel statusLabel = new JLabel(" ");
	private final Timer autoSaveTimer;

	private RpgConfig config;
	private String selectedStat = "";
	private boolean dirty = false;
	private boolean loading = false;
	private List<String> lastWarnings = new ArrayList<>();

	public RpgStatsWorkspacePanel(AbstractMainWorkspacePanel workspacePanel) {
		super(workspacePanel);
		this.mcreator = workspacePanel.getMCreator();
		this.workspace = workspacePanel.getMCreator().getWorkspace();
		this.workspaceFolder = workspace.getFolderManager().getWorkspaceFolder();

		RpgConfigStore.LoadResult loadResult = RpgConfigStore.load(workspaceFolder);
		this.config = loadResult.config();
		this.lastWarnings = new ArrayList<>(loadResult.warnings());
		List<String> loadErrors = new ArrayList<>();
		if (loadResult.error() != null)
			loadErrors.add("The configuration file could not be read (" + loadResult.error()
					+ "). Defaults were restored; the previous file was kept as rpgstats/config.json.bak.");

		setOpaque(true);
		setBackground(Ui.background());
		setBorder(Ui.pad(12, 12, 8, 12));

		statsTab = new StatsTab(this);
		itemsTab = new ItemsTab(this);
		reforgesTab = new ReforgesTab(this);
		enchantmentsTab = new EnchantmentsTab(this);
		settingsTab = new SettingsTab(this);

		autoSaveTimer = new Timer(1200, e -> {
			if (dirty)
				saveNow(false, false);
		});
		autoSaveTimer.setRepeats(false);

		tabs.addTab("Statistics", statsTab);
		tabs.addTab("Items", itemsTab);
		tabs.addTab("Reforges", reforgesTab);
		tabs.addTab("Enchantments", enchantmentsTab);
		tabs.addTab("Settings and validation", settingsTab);
		tabs.setBorder(Ui.pad(4, 0, 0, 0));
		tabs.addChangeListener(e -> {
			if (loading)
				return;
			if (dirty)
				saveNow(false, false);
		});

		add(buildHeader(), BorderLayout.NORTH);
		add(tabs, BorderLayout.CENTER);

		JPanel statusBar = Ui.panel(new BorderLayout());
		statusBar.setBorder(Ui.pad(6, 2, 0, 2));
		statusLabel.setForeground(Ui.altForeground());
		statusLabel.setFont(statusLabel.getFont().deriveFont(11f));
		statusBar.add(statusLabel, BorderLayout.WEST);
		add(statusBar, BorderLayout.SOUTH);

		refreshWorkspaceItems();
		refreshAll();
		showProblems(loadErrors);
		if (!loadErrors.isEmpty()) {
			setStatus("Configuration file was invalid - defaults restored.", new Color(255, 130, 130));
		} else if (loadResult.created()) {
			setStatus("Created default configuration in rpgstats/config.json", Ui.altForeground());
		} else {
			setStatus("Loaded rpgstats/config.json", Ui.altForeground());
		}
	}

	private JComponent buildHeader() {
		JPanel header = Ui.panel(new BorderLayout(12, 0));
		header.setBorder(Ui.pad(0, 0, 10, 0));

		JPanel titles = Ui.panel(new GridLayout(2, 1, 0, 2));
		titles.add(Ui.heading("RPG Statistics"));
		String modName = workspace.getWorkspaceSettings() == null ? "" :
				workspace.getWorkspaceSettings().getModName();
		String modId = workspace.getWorkspaceSettings() == null ? "" : workspace.getWorkspaceSettings().getModID();
		String workspaceText = "Workspace: " + (modName == null || modName.isEmpty() ? modId :
				modName + " (" + modId + ")") + "   |   Configuration: rpgstats/config.json";
		titles.add(Ui.hint(workspaceText + "   |   Generator: " + describeGenerator()));
		header.add(titles, BorderLayout.WEST);

		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		buttons.setOpaque(false);
		JButton save = Ui.button("Save");
		JButton reload = Ui.button("Reload");
		JButton validate = Ui.button("Validate");
		save.setToolTipText("Validate and save the configuration to rpgstats/config.json");
		reload.setToolTipText("Discard unsaved changes and reload the configuration from disk");
		validate.setToolTipText("Validate the configuration and show problems");
		save.addActionListener(e -> saveNow(true, true));
		reload.addActionListener(e -> {
			if (dirty && !Ui.confirm(this, "Reload configuration",
					"Discard unsaved changes and reload the configuration from rpgstats/config.json?"))
				return;
			reloadFromDisk();
		});
		validate.addActionListener(e -> validateNow());
		buttons.add(validate);
		buttons.add(reload);
		buttons.add(save);
		header.add(buttons, BorderLayout.EAST);
		return header;
	}

	private String describeGenerator() {
		try {
			return workspace.getGenerator() == null ? "unknown" : workspace.getGenerator().getGeneratorName();
		} catch (Throwable ignored) {
			return "unknown";
		}
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Accessors used by the tabs
	// ---------------------------------------------------------------------------------------------------------------

	RpgConfig getConfig() {
		return config;
	}

	File getWorkspaceFolder() {
		return workspaceFolder;
	}

	/** Must be called after a tab changed the configuration directly. */
	void dataChanged() {
		markDirty();
	}

	/**
	 * Selects a statistic in the stat selection list of every tab. The matching entry in the Statistics table is also
	 * selected for quick access.
	 */
	public void selectStat(String statId) {
		selectStat(statId, null);
	}

	private void selectStat(String statId, Component source) {
		if (statId == null || statId.isEmpty())
			return;
		selectedStat = statId;
		RpgConfig current = getConfig();
		if (current != null && current.findStat(statId) == null)
			selectedStat = "";
		RpgStatsSelection.selectedStat = selectedStat;
		if (selectedStat.isEmpty())
			return;
		if (source != statsTab)
			statsTab.setPicker(statId);
		if (source != itemsTab)
			itemsTab.syncPicker(statId);
		if (source != enchantmentsTab)
			enchantmentsTab.syncPicker(statId);
		if (source != reforgesTab)
			reforgesTab.selectStat(statId);
		statsTab.selectRow(statId);
		setStatus("Selected statistic: " + statId, Ui.altForeground());
	}

	void selectFromStatistics(String statId) {
		selectStat(statId, statsTab);
	}

	public String getSelectedStat() {
		return selectedStat;
	}

	void selectFromItems(String statId) {
		selectStat(statId, itemsTab);
	}

	void selectFromEnchantments(String statId) {
		selectStat(statId, enchantmentsTab);
	}

	void selectFromReforges(String statId) {
		selectStat(statId, reforgesTab);
	}

	void markDirty() {
		if (loading)
			return;
		dirty = true;
		setStatus("Unsaved changes - saving automatically...", Ui.altForeground());
		if (autoSaveTimer != null)
			autoSaveTimer.restart();
	}

	private void setStatus(String text, Color color) {
		statusLabel.setText(text == null ? " " : text);
		statusLabel.setForeground(color);
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Load, commit, validate and save
	// ---------------------------------------------------------------------------------------------------------------

	private void refreshWorkspaceItems() {
		List<WorkspaceItems.Entry> entries = WorkspaceItems.collect(workspace);
		itemsTab.setWorkspaceItems(entries);
		reforgesTab.setWorkspaceItems(entries);
	}

	private void refreshAll() {
		boolean previousLoading = loading;
		loading = true;
		if (config != null && config.findStat(selectedStat) == null) {
			selectedStat = "";
			List<RpgConfig.StatDefinition> sorted = config.sortedStats();
			if (!sorted.isEmpty() && sorted.get(0).id != null)
				selectedStat = sorted.get(0).id;
			RpgStatsSelection.selectedStat = selectedStat;
		}
		statsTab.refreshFromConfig();
		itemsTab.refreshFromConfig();
		reforgesTab.refreshFromConfig();
		enchantmentsTab.refreshFromConfig();
		settingsTab.refreshFromConfig();
		loading = previousLoading;
	}

	/**
	 * Reads the editable tables into the configuration, normalizes it and validates it.
	 *
	 * @return validation errors (empty when the configuration can be saved)
	 */
	private List<String> commitAll() {
		boolean previousLoading = loading;
		loading = true;
		List<String> errors = new ArrayList<>();
		statsTab.commitToConfig(errors);
		lastWarnings = RpgConfigValidator.normalize(config);
		errors.addAll(RpgConfigValidator.validate(config));
		settingsTab.setProblems(errors, lastWarnings);
		loading = previousLoading;
		return errors;
	}

	private void showProblems(List<String> extraErrors) {
		List<String> errors = new ArrayList<>(extraErrors);
		errors.addAll(RpgConfigValidator.validate(config));
		settingsTab.setProblems(errors, lastWarnings);
	}

	private boolean saveNow(boolean showErrors, boolean showSuccess) {
		if (autoSaveTimer != null)
			autoSaveTimer.stop();
		List<String> errors = commitAll();
		if (!errors.isEmpty()) {
			dirty = true;
			setStatus("Not saved: " + errors.size() + " validation problem(s). See the Settings and validation tab.",
					new Color(255, 130, 130));
			if (showErrors) {
				Ui.error(this, "Configuration not saved",
						"The configuration was not saved because of validation problems:\n\n" + bullets(errors));
				tabs.setSelectedComponent(settingsTab);
			}
			return false;
		}
		try {
			RpgConfigStore.save(workspaceFolder, config);
			dirty = false;
			String message = "Saved at " + LocalTime.now().format(TIME_FORMAT);
			if (!lastWarnings.isEmpty())
				message += " (" + lastWarnings.size() + " warning(s), see Settings and validation)";
			setStatus(message, Ui.altForeground());
			if (showSuccess && showErrors)
				Ui.info(this, "Configuration saved", "The configuration was validated and saved to rpgstats/config.json.");
			return true;
		} catch (IOException e) {
			LOG.error("Failed to save RPG statistics configuration", e);
			dirty = true;
			setStatus("Could not save the configuration: " + e.getMessage(), new Color(255, 130, 130));
			if (showErrors)
				Ui.error(this, "Save failed",
						"Could not write rpgstats/config.json:\n" + e.getMessage());
			return false;
		}
	}

	private void validateNow() {
		if (autoSaveTimer != null)
			autoSaveTimer.stop();
		List<String> errors = commitAll();
		if (errors.isEmpty()) {
			try {
				RpgConfigStore.save(workspaceFolder, config);
				dirty = false;
				setStatus("Validated and saved at " + LocalTime.now().format(TIME_FORMAT), Ui.altForeground());
			} catch (IOException e) {
				LOG.error("Failed to save RPG statistics configuration", e);
				setStatus("Could not save the configuration: " + e.getMessage(), new Color(255, 130, 130));
			}
		} else {
			setStatus("Not saved: " + errors.size() + " validation problem(s). See the Settings and validation tab.",
					new Color(255, 130, 130));
		}
		tabs.setSelectedComponent(settingsTab);
		if (errors.isEmpty() && lastWarnings.isEmpty()) {
			Ui.info(this, "Validation", "No problems found. The configuration is valid and saved.");
		} else {
			StringBuilder message = new StringBuilder();
			if (!errors.isEmpty())
				message.append("Errors:\n").append(bullets(errors));
			if (!lastWarnings.isEmpty()) {
				if (message.length() > 0)
					message.append("\n\n");
				message.append("Warnings (fixed automatically when saving):\n").append(bullets(lastWarnings));
			}
			if (errors.isEmpty())
				message.append("\n\nThe configuration was saved. " + "Warnings were fixed automatically.");
			Ui.info(this, "Validation", message.toString());
		}
	}

	private void reloadFromDisk() {
		if (autoSaveTimer != null)
			autoSaveTimer.stop();
		RpgConfigStore.LoadResult result = RpgConfigStore.load(workspaceFolder);
		config = result.config();
		dirty = false;
		lastWarnings = new ArrayList<>(result.warnings());
		List<String> errors = new ArrayList<>();
		if (result.error() != null)
			errors.add("The configuration file could not be read (" + result.error()
					+ "). Defaults were restored; the previous file was kept as rpgstats/config.json.bak.");
		refreshWorkspaceItems();
		refreshAll();
		showProblems(errors);
		if (!errors.isEmpty()) {
			setStatus("Configuration file was invalid - defaults restored.", new Color(255, 130, 130));
			Ui.warning(this, "Configuration restored", String.join("\n", errors));
		} else if (result.created()) {
			setStatus("Created default configuration in rpgstats/config.json", Ui.altForeground());
		} else {
			setStatus("Reloaded rpgstats/config.json", Ui.altForeground());
		}
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Weapon designer import
	// ---------------------------------------------------------------------------------------------------------------

	/**
	 * Imports a weapon design from the HTML weapon designer: adds the statistics, rarities and item definitions to the
	 * workspace configuration and creates the MCreator item elements, so the weapons show up in the MCreator item
	 * list and in the built mod.
	 */
	public void importDesign(WeaponDesign design) {
		List<String> problems = commitAll();
		if (!problems.isEmpty()) {
			tabs.setSelectedComponent(settingsTab);
			Ui.error(this, "Design not imported",
					"The configuration has validation problems. Fix them first:\n\n" + bullets(problems));
			return;
		}

		String modid = workspace.getWorkspaceSettings() == null ? "mod" : workspace.getWorkspaceSettings().getModID();
		DesignApplier.Result result = DesignApplier.apply(config, design, modid);
		refreshAll();
		if (!result.items.isEmpty() && !saveNow(false, false)) {
			Ui.error(this, "Design not imported",
					"The configuration could not be saved. See the Settings and validation tab for details.");
			return;
		}

		List<String> createdElements = new ArrayList<>();
		List<String> notes = new ArrayList<>(result.warnings);
		notes.addAll(result.errors);
		int createRequested = 0;
		for (DesignApplier.ImportedItem item : result.items) {
			if (!item.design().createItem)
				continue;
			createRequested++;
			try {
				McItemCreator.Created created = McItemCreator.create(mcreator, workspace, item);
				if (!created.textureName().isEmpty()) {
					createdElements.add(created.elementName() + " (" + created.itemId() + ")");
					if (created.generated() && created.note() != null && !created.note().isEmpty())
						notes.add(created.note());
				} else if (created.note() != null && !created.note().isEmpty()) {
					notes.add(created.note());
				}
				if (!created.generated() && created.note() != null && !created.note().isEmpty()
						&& created.textureName().isEmpty())
					notes.add(created.note());
			} catch (Throwable t) {
				LOG.error("Failed to create the MCreator item for {}", item.itemId(), t);
				String message = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
				notes.add("The MCreator item for " + item.itemId() + " was not created: " + message);
			}
		}

		refreshWorkspaceItems();
		refreshAll();
		try {
			if (mcreator != null)
				mcreator.reloadWorkspaceTabContents();
		} catch (Throwable t) {
			LOG.warn("The workspace tab could not be reloaded after the import", t);
		}

		StringBuilder message = new StringBuilder();
		if (result.items.isEmpty()) {
			message.append("No weapon was imported from the design file.");
		} else {
			message.append("Imported ").append(result.items.size()).append(" weapon(s) into rpgstats/config.json:");
			List<String> ids = new ArrayList<>();
			for (DesignApplier.ImportedItem item : result.items)
				ids.add(item.itemId());
			message.append("\n- ").append(String.join("\n- ", ids));
		}
		if (!result.addedStats.isEmpty())
			message.append("\n\nNew statistics: ").append(String.join(", ", result.addedStats));
		if (!result.addedRarities.isEmpty())
			message.append("\nNew rarities: ").append(String.join(", ", result.addedRarities));
		if (!result.addedCategories.isEmpty())
			message.append("\nNew categories: ").append(String.join(", ", result.addedCategories));
		if (!createdElements.isEmpty())
			message.append("\n\nMCreator items created: ").append(String.join(", ", createdElements))
					.append("\nThey are listed in the MCreator item list and in the build output.");
		else if (createRequested > 0)
			message.append("\n\nNo new MCreator item was created (see notes).");
		if (!notes.isEmpty())
			message.append("\n\nNotes:\n- ").append(String.join("\n- ", notes));
		setStatus("Imported weapon design: " + result.items.size() + " weapon(s), " + createdElements.size()
				+ " MCreator item(s) created", Ui.altForeground());
		if (result.errors.isEmpty() && notes.isEmpty())
			Ui.info(this, "Weapon design imported", message.toString());
		else
			Ui.warning(this, "Weapon design imported", message.toString());
	}

	/** Saves the HTML weapon designer page bundled with the plugin into the workspace folder. */
	public File exportDesignerHtml() throws IOException {
		File folder = new File(workspaceFolder, RpgConfigStore.CONFIG_FOLDER);
		if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory())
			throw new IOException("Could not create folder " + folder);
		File target = new File(folder, "weapon-designer.html");
		try (InputStream in = RpgStatsWorkspacePanel.class.getResourceAsStream("/designer/weapon-designer.html")) {
			if (in == null)
				throw new IOException("The weapon designer page is missing from the plugin archive.");
			Files.copy(in, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
		return target;
	}

	void resetToDefaults() {
		config = RpgDefaults.create();
		dirty = true;
		refreshWorkspaceItems();
		refreshAll();
		saveNow(false, false);
	}

	public void disposePanel() {
		if (autoSaveTimer != null)
			autoSaveTimer.stop();
		if (dirty)
			saveNow(false, false);
	}

	private static String bullets(List<String> items) {
		StringBuilder builder = new StringBuilder();
		for (String item : items) {
			if (builder.length() > 0)
				builder.append('\n');
			builder.append("- ").append(item);
		}
		return builder.toString();
	}

	// ---------------------------------------------------------------------------------------------------------------
	// IReloadableFilterable
	// ---------------------------------------------------------------------------------------------------------------

	@Override public void reloadElements() {
		refreshWorkspaceItems();
		if (!dirty) {
			reloadFromDisk();
			return;
		}
		// Save pending edits first. When the configuration is invalid it is kept in the editor so no work is lost.
		if (!saveNow(false, false))
			refreshAll();
	}

	@Override public void refilterElements() {
		// No search filter in this tab.
	}
}
