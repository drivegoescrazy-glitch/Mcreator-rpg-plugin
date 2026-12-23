package net.mcreator.rpgstats.design;

import net.mcreator.element.ModElementTypeLoader;
import net.mcreator.element.parts.ItemUseAnimation;
import net.mcreator.element.parts.TabEntry;
import net.mcreator.element.parts.TextureHolder;
import net.mcreator.element.types.Item;
import net.mcreator.rpgstats.design.DesignApplier.ImportedItem;
import net.mcreator.rpgstats.design.WeaponDesign.ItemSpec;
import net.mcreator.ui.MCreator;
import net.mcreator.ui.workspace.resources.TextureType;
import net.mcreator.workspace.Workspace;
import net.mcreator.workspace.elements.ModElement;
import net.mcreator.workspace.resources.Model;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Creates a real MCreator item mod element for an imported weapon design, so the weapon appears in the MCreator
 * item list, in the creative inventory and in the built mod. Uses the real MCreator APIs
 * ({@code Workspace#addModElement}, {@code ModElementManager#storeModElement}, {@code Generator#generateElement}).
 */
public final class McItemCreator {

	private static final Logger LOG = LogManager.getLogger("RPG Stats Item Import");

	/** Outcome of the MCreator item creation. */
	public record Created(String elementName, String itemId, String textureName, boolean generated, String note) {
	}

	private McItemCreator() {
	}

	/**
	 * Creates the item mod element of one imported weapon. When an element with the same name already exists in the
	 * workspace, nothing is changed and a note is returned.
	 */
	public static Created create(MCreator mcreator, Workspace workspace, ImportedItem imported) throws Exception {
		ItemSpec spec = imported.design();
		String elementName = imported.elementName();
		String label = spec.name == null || spec.name.isBlank() ? elementName : spec.name;

		ModElement existing = workspace.getModElementByName(elementName);
		if (existing != null)
			return new Created(elementName, imported.itemId(), "", false,
					"An item named " + elementName + " already exists in MCreator and was not created again.");

		// 1) item texture: a selected vanilla Minecraft texture is referenced directly, otherwise a 16x16 PNG
		// icon in the rarity colour is generated in the workspace
		String vanillaTexture = WeaponDesign.normalizeTexture(spec.texture);
		String textureName;
		if (!vanillaTexture.isEmpty()) {
			textureName = "minecraft:" + vanillaTexture;
		} else {
			File textureFolder = workspace.getFolderManager().getTexturesFolder(TextureType.ITEM);
			if (textureFolder == null)
				throw new IllegalStateException("The workspace has no item texture folder.");
			if (!textureFolder.isDirectory() && !textureFolder.mkdirs() && !textureFolder.isDirectory())
				throw new IllegalStateException("Could not create the item texture folder " + textureFolder);
			textureName = uniqueTextureName(textureFolder, spec.registryName);
			ItemTexture.writePng(new File(textureFolder, textureName + ".png"), spec.rarity.color);
		}

		// 2) mod element and item definition
		ModElement modElement = new ModElement(workspace, elementName, ModElementTypeLoader.getModElementType("item"));
		Item element = new Item(modElement);
		element.name = label;
		element.rarity = mcreatorRarity(spec.rarity.id);
		element.creativeTabs = new ArrayList<>();
		element.creativeTabs.add(new TabEntry(workspace, creativeTab(spec.category)));
		element.stackSize = 1;
		element.enableMeleeDamage = spec.attackDamage > 0;
		element.damageVsEntity = spec.attackDamage > 0 ? Math.min(spec.attackDamage, 128000.0) : 4.0;
		element.attackSpeed = Math.max(0.1, Math.min(spec.attackSpeed, 100.0));
		element.damageCount = Math.max(0, Math.min(spec.durability, 128000));
		element.texture = new TextureHolder(workspace, textureName);
		element.renderType = Item.encodeModelType(Model.Type.BUILTIN);
		element.customModelName = useHandheldModel(spec.category, vanillaTexture) ? "Tool" : "Normal";
		element.animation = new ItemUseAnimation(workspace, "none");
		element.repairItems = new ArrayList<>();

		// 3) add to workspace and store
		workspace.addModElement(modElement);
		workspace.getModElementManager().storeModElement(element);
		workspace.getFileManager().saveWorkspaceDirectlyAndWait();
		workspace.markDirty();

		// 4) generate the files of the item now; the Save or Build action in MCreator regenerates them too
		boolean generated = false;
		String note = "";
		try {
			net.mcreator.generator.Generator generator = mcreator != null && mcreator.getGenerator() != null
					? mcreator.getGenerator() : workspace.getGenerator();
			if (generator != null && generator.getGeneratorConfiguration() != null) {
				generator.generateBase(true);
				generator.generateElement(element, true);
				// generateElement adds the name of the item to the workspace language map, so rewrite the language
				// files now to make the item name available without another regenerate
				net.mcreator.generator.LocalizationUtils.generateLanguageFiles(generator, workspace,
						generator.getGeneratorConfiguration().getLanguageFileSpecification());
				generated = true;
			}
		} catch (Throwable t) {
			LOG.warn("The item {} was created but its files could not be generated now", elementName, t);
			note = "Saved in MCreator, files are generated on the next Build (" + shortMessage(t) + ").";
		}
		try {
			workspace.getModElementManager().storeModElementPicture(element);
			modElement.reloadElementIcon();
			modElement.reinit(workspace);
		} catch (Throwable t) {
			LOG.warn("Could not create the icon of the item {}", elementName, t);
			if (note.isEmpty())
				note = "The item icon could not be prepared (" + shortMessage(t) + ").";
		}
		workspace.markDirty();
		return new Created(elementName, imported.itemId(), textureName, generated, note);
	}

	/** Vanilla sword, axe and tool textures look correct only with the handheld item model. */
	private static boolean useHandheldModel(String category, String vanillaTexture) {
		if (vanillaTexture == null || vanillaTexture.isEmpty())
			return false;
		String value = category == null ? "" : category.toUpperCase(Locale.ROOT);
		return switch (value) {
			case "SWORD", "AXE", "TOOL" -> true;
			default -> false;
		};
	}

	private static String uniqueTextureName(File textureFolder, String base) {
		String baseName = base == null || base.isBlank() ? "rpg_weapon" : base;
		String candidate = baseName;
		int suffix = 2;
		while (new File(textureFolder, candidate + ".png").exists()) {
			candidate = baseName + "_rpg" + (suffix == 2 ? "" : String.valueOf(suffix));
			suffix++;
		}
		return candidate;
	}

	private static String mcreatorRarity(String rarityId) {
		String id = rarityId == null ? "" : rarityId.toUpperCase(Locale.ROOT);
		if (id.contains("UNCOMMON"))
			return "UNCOMMON";
		if (id.contains("RARE"))
			return "RARE";
		if (id.equals("COMMON") || id.startsWith("COMMON_"))
			return "COMMON";
		return "EPIC";
	}

	private static String creativeTab(String category) {
		String value = category == null ? "" : category.toUpperCase(Locale.ROOT);
		return switch (value) {
			case "SWORD", "AXE", "BOW", "CROSSBOW", "ARMOR" -> "COMBAT";
			default -> "TOOLS";
		};
	}

	private static String shortMessage(Throwable t) {
		String message = t.getMessage();
		if (message == null || message.isBlank())
			message = t.getClass().getSimpleName();
		return message.length() > 140 ? message.substring(0, 140) + "..." : message;
	}
}
