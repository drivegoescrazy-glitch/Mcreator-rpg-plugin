package net.mcreator.rpgstats.ui;

import net.mcreator.minecraft.MCItem;
import net.mcreator.workspace.Workspace;
import net.mcreator.workspace.elements.ModElement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects the item registry IDs of the custom items, tools, armor pieces and other item providing elements of a
 * workspace so that the RPG Statistics editor can offer them in item pickers.
 */
final class WorkspaceItems {

	record Entry(String id, String label) {
		@Override public String toString() {
			return label;
		}
	}

	private WorkspaceItems() {
	}

	static List<Entry> collect(Workspace workspace) {
		Map<String, Entry> result = new LinkedHashMap<>();
		if (workspace == null)
			return new ArrayList<>();

		String modid = workspace.getWorkspaceSettings() == null ? null :
				workspace.getWorkspaceSettings().getModID();
		if (modid == null || modid.isEmpty())
			modid = "mod";

		for (ModElement element : workspace.getModElements()) {
			try {
				List<MCItem> items = element.getMCItems();
				if (items == null || items.isEmpty())
					continue;
				String registryName = element.getRegistryName();
				if (registryName == null || registryName.isEmpty())
					continue;
				String elementName = element.getName() == null ? "" : element.getName();
				for (MCItem item : items) {
					String name = item.getName();
					if (name == null || name.isEmpty())
						continue;
					// MCItem.Custom names are the element name with an optional suffix such as "_helmet".
					String suffix = name.startsWith(elementName) ? name.substring(elementName.length()) : "";
					String id = modid + ":" + registryName + suffix;
					String readable = item.getReadableName();
					if (readable == null || readable.isEmpty())
						readable = item.getName();
					result.putIfAbsent(id, new Entry(id, readable + " (" + id + ")"));
				}
			} catch (Throwable ignored) {
				// Elements that cannot be loaded right now are skipped; manual item IDs are still possible.
			}
		}

		List<Entry> entries = new ArrayList<>(result.values());
		entries.sort(Comparator.comparing(Entry::id));
		return entries;
	}
}
