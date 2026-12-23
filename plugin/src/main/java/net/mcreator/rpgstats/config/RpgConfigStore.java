package net.mcreator.rpgstats.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and saves {@link RpgConfig} in the workspace folder ({@code rpgstats/config.json}).
 */
public final class RpgConfigStore {

	private static final Logger LOG = LogManager.getLogger("RPG Stats Config");

	public static final String CONFIG_FOLDER = "rpgstats";
	public static final String CONFIG_FILE = "config.json";

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private RpgConfigStore() {
	}

	public static File getConfigFolder(File workspaceFolder) {
		return new File(workspaceFolder, CONFIG_FOLDER);
	}

	public static File getConfigFile(File workspaceFolder) {
		return new File(getConfigFolder(workspaceFolder), CONFIG_FILE);
	}

	/**
	 * Result of loading a configuration file.
	 */
	public record LoadResult(RpgConfig config, boolean created, boolean recovered, String error,
			List<String> warnings) {
	}

	/**
	 * Loads the configuration of a workspace. Creates the file with defaults when it does not exist and recovers
	 * from corrupted files by backing them up.
	 */
	public static LoadResult load(File workspaceFolder) {
		List<String> warnings = new ArrayList<>();
		File file = getConfigFile(workspaceFolder);

		if (!file.isFile()) {
			RpgConfig defaults = RpgDefaults.create();
			try {
				save(workspaceFolder, defaults);
			} catch (IOException e) {
				LOG.warn("Failed to write default RPG stats configuration to {}", file, e);
				warnings.add("Could not write the default configuration file: " + e.getMessage());
			}
			return new LoadResult(defaults, true, false, null, warnings);
		}

		try {
			String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
			RpgConfig config = GSON.fromJson(json, RpgConfig.class);
			if (config == null)
				throw new JsonParseException("Empty configuration file");
			warnings.addAll(RpgConfigValidator.normalize(config));
			return new LoadResult(config, false, false, null, warnings);
		} catch (Exception e) {
			LOG.error("Failed to read RPG stats configuration {}, restoring defaults", file, e);
			File backup = new File(file.getParentFile(), CONFIG_FILE + ".bak");
			try {
				Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
				warnings.add("The configuration file was not valid JSON. A backup was saved to " + backup.getName()
						+ " and defaults were restored.");
			} catch (IOException backupError) {
				LOG.warn("Failed to back up corrupted configuration file", backupError);
				warnings.add("The configuration file was not valid JSON and could not be backed up.");
			}
			RpgConfig defaults = RpgDefaults.create();
			try {
				save(workspaceFolder, defaults);
			} catch (IOException saveError) {
				LOG.warn("Failed to write recovered configuration", saveError);
			}
			return new LoadResult(defaults, false, true,
					e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), warnings);
		}
	}

	/**
	 * Saves the configuration using an atomic replace when supported by the file system.
	 */
	public static void save(File workspaceFolder, RpgConfig config) throws IOException {
		File folder = getConfigFolder(workspaceFolder);
		if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory())
			throw new IOException("Could not create folder " + folder);

		Path target = getConfigFile(workspaceFolder).toPath();
		Path temp = new File(folder, CONFIG_FILE + ".tmp").toPath();
		Files.writeString(temp, GSON.toJson(config) + System.lineSeparator(), StandardCharsets.UTF_8);
		try {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
