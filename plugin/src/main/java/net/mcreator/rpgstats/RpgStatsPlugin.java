package net.mcreator.rpgstats;

import net.mcreator.plugin.JavaPlugin;
import net.mcreator.plugin.Plugin;
import net.mcreator.plugin.events.ModifyTemplateResultEvent;
import net.mcreator.plugin.events.workspace.MCreatorClosedEvent;
import net.mcreator.plugin.events.workspace.MCreatorLoadedEvent;
import net.mcreator.rpgstats.config.RpgConfig;
import net.mcreator.rpgstats.config.RpgConfigStore;
import net.mcreator.rpgstats.config.RpgConfigValidator;
import net.mcreator.rpgstats.gen.RpgDataGenerator;
import net.mcreator.rpgstats.ui.RpgStatsWorkspacePanel;
import net.mcreator.ui.MCreator;
import net.mcreator.ui.init.L10N;
import net.mcreator.ui.workspace.AbstractMainWorkspacePanel;
import net.mcreator.workspace.Workspace;
import net.mcreator.workspace.misc.WorkspaceInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Main class of the Hypixel SkyBlock style RPG Statistics plugin for MCreator.
 * <p>
 * The plugin has three responsibilities:
 * <ul>
 *     <li>adds the {@link RpgStatsWorkspacePanel} vertical workspace tab when a workspace is opened</li>
 *     <li>replaces the generated {@code rpgstats/rpgstats_data.java} base template output with the data generated
 *     from the workspace configuration during mod generation</li>
 *     <li>keeps the workspace configuration file in sync through the editor</li>
 * </ul>
 */
public class RpgStatsPlugin extends JavaPlugin {

	private static final Logger LOG = LogManager.getLogger("RPG Stats Plugin");

	/** Template name of the generated data class, as declared in the bundled neoforge-1.21.1 generator.yaml. */
	public static final String DATA_TEMPLATE_SUFFIX = "rpgstats/rpgstats_data.java.ftl";

	public RpgStatsPlugin(Plugin plugin) {
		super(plugin);

		// Add the vertical workspace tab once the MCreator window (and with it its workspace panel) exists.
		addListener(MCreatorLoadedEvent.class, event -> {
			MCreator mcreator = event.getMCreator();
			// The event is dispatched on the plugin event queue while the UI thread may wait for it,
			// so the Swing work is scheduled without blocking the event listener.
			SwingUtilities.invokeLater(() -> {
				try {
					AbstractMainWorkspacePanel workspacePanel = mcreator.getWorkspacePanel();
					if (workspacePanel == null || workspacePanel.getVerticalTab(RpgStatsWorkspacePanel.class) != null)
						return;
					RpgStatsWorkspacePanel panel = new RpgStatsWorkspacePanel(workspacePanel);
					workspacePanel.addVerticalTab(L10N.t("rpgstats.tab.title"), panel);
				} catch (Throwable t) {
					LOG.error("Failed to add the RPG Statistics workspace tab", t);
				}
			});
		});

		addListener(MCreatorClosedEvent.class, event -> {
			try {
				AbstractMainWorkspacePanel workspacePanel = event.getMCreator().getWorkspacePanel();
				if (workspacePanel == null)
					return;
				RpgStatsWorkspacePanel panel = workspacePanel.getVerticalTab(RpgStatsWorkspacePanel.class);
				if (panel != null)
					panel.disposePanel();
			} catch (Throwable t) {
				LOG.warn("Failed to close the RPG Statistics workspace tab", t);
			}
		});

		addListener(ModifyTemplateResultEvent.class, event -> {
			String templateName = event.getTemplateName();
			if (templateName == null || !templateName.endsWith(DATA_TEMPLATE_SUFFIX))
				return;
			replaceDataTemplate(event);
		});

		LOG.info("RPG Statistics plugin was loaded");
	}

	private void replaceDataTemplate(ModifyTemplateResultEvent event) {
		try {
			Map<String, Object> dataModel = event.getDataModel();
			Object workspaceInfo = dataModel.get("w");
			if (!(workspaceInfo instanceof WorkspaceInfo info)) {
				LOG.warn("Cannot generate RPG statistics data: workspace data is missing from the template data model");
				return;
			}
			Workspace workspace = info.workspace();
			if (workspace == null || workspace.getFolderManager() == null)
				return;

			String packageName = String.valueOf(dataModel.getOrDefault("package", "com.example.mod"));
			String modid = String.valueOf(dataModel.getOrDefault("modid", "mod"));
			File workspaceFolder = workspace.getFolderManager().getWorkspaceFolder();

			RpgConfig config;
			List<String> problems = new ArrayList<>();
			try {
				RpgConfigStore.LoadResult loadResult = RpgConfigStore.load(workspaceFolder);
				config = loadResult.config();
				problems.addAll(loadResult.warnings());
				if (loadResult.error() != null)
					problems.add("Configuration file could not be read (" + loadResult.error()
							+ "), defaults were used.");
			} catch (Throwable t) {
				LOG.warn("Failed to load RPG statistics configuration, using defaults", t);
				config = net.mcreator.rpgstats.config.RpgDefaults.create();
				problems.add("Configuration could not be loaded, defaults were used: " + t.getMessage());
			}

			problems.addAll(RpgConfigValidator.normalize(config));
			List<String> errors = RpgConfigValidator.validate(config);
			for (String problem : problems)
				LOG.warn("RPG statistics configuration warning: {}", problem);
			for (String error : errors)
				LOG.error("RPG statistics configuration error: {}", error);

			String source = RpgDataGenerator.generate(config, packageName, modid);
			event.setTemplateOutput(source);
			LOG.info("Generated RPG statistics data for {} ({} statistics, {} items, {} reforges)",
					modid, config.stats.size(), config.items.size(), config.reforges.size());
		} catch (Throwable t) {
			LOG.error("Failed to generate RPG statistics data", t);
		}
	}
}
