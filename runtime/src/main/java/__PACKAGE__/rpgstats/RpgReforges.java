package __PACKAGE__.rpgstats;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * Reforge and item upgrade operations. Refores and upgrades are stored on the item stack, so they travel with the
 * item, survive saving and are synchronized to clients. Base statistics are never changed.
 */
public final class RpgReforges {

	private RpgReforges() {
	}

	/** Returns true when a reforge can be applied to an item definition. Empty lists match all items. */
	public static boolean appliesTo(RpgStatsData.ReforgeDef reforge, RpgStatsData.ItemDef item) {
		if (reforge == null || item == null)
			return false;
		if (reforge.categories.isEmpty() && reforge.items.isEmpty())
			return true;
		return reforge.categories.contains(item.category) || reforge.items.contains(item.itemId);
	}

	/** Returns true when the reforge exists and can be applied to the item stack. */
	public static boolean canApplyReforge(ItemStack stack, String reforgeId) {
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		RpgStatsData.ReforgeDef reforge = reforgeId == null ? null : RpgStatsData.REFORGES.get(reforgeId);
		return definition != null && reforge != null && appliesTo(reforge, definition);
	}

	/**
	 * Applies a reforge to an item stack. Does nothing and returns false when the reforge does not exist or is not
	 * applicable to the item.
	 */
	public static boolean applyReforge(ItemStack stack, String reforgeId) {
		if (!canApplyReforge(stack, reforgeId))
			return false;
		CustomData.update(DataComponents.CUSTOM_DATA, stack,
				tag -> tag.putString(RpgStatsEngine.TAG_REFORGE, reforgeId));
		return true;
	}

	/**
	 * Removes the reforge of an item stack. The item keeps an explicit "no reforge" marker, so the default reforge
	 * of the item definition is not applied again.
	 */
	public static boolean removeReforge(ItemStack stack) {
		if (stack == null || stack.isEmpty() || RpgStatsEngine.getItemDefinition(stack) == null)
			return false;
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(RpgStatsEngine.TAG_REFORGE, ""));
		return true;
	}

	/**
	 * Returns the active reforge ID of an item stack, or an empty string. An explicit reforge stored on the stack
	 * overrides the default reforge of the item definition.
	 */
	public static String getReforgeId(ItemStack stack) {
		RpgStatsData.ItemDef definition = RpgStatsEngine.getItemDefinition(stack);
		if (definition == null)
			return "";
		CompoundTag tag = RpgStatsEngine.copyCustomTag(stack);
		String reforgeId;
		if (tag.contains(RpgStatsEngine.TAG_REFORGE, Tag.TAG_STRING))
			reforgeId = tag.getString(RpgStatsEngine.TAG_REFORGE);
		else
			reforgeId = definition.defaultReforge == null ? "" : definition.defaultReforge;
		if (reforgeId.isEmpty())
			return "";
		RpgStatsData.ReforgeDef reforge = RpgStatsData.REFORGES.get(reforgeId);
		return reforge != null && appliesTo(reforge, definition) ? reforgeId : "";
	}

	/** Returns the display name of the active reforge of an item stack, or an empty string. */
	public static String getReforgeName(ItemStack stack) {
		String reforgeId = getReforgeId(stack);
		if (reforgeId.isEmpty())
			return "";
		RpgStatsData.ReforgeDef reforge = RpgStatsData.REFORGES.get(reforgeId);
		return reforge == null ? "" : reforge.name;
	}

	/** Adds the bonuses and rarity bonuses of the active reforge to an accumulator. */
	static void addReforgeBonuses(RpgStatAccumulator accumulator, ItemStack stack, RpgStatsData.ItemDef definition) {
		String reforgeId = getReforgeId(stack);
		if (reforgeId.isEmpty())
			return;
		RpgStatsData.ReforgeDef reforge = RpgStatsData.REFORGES.get(reforgeId);
		if (reforge == null)
			return;
		addBonuses(accumulator, reforge.bonuses);
		addBonuses(accumulator, reforge.rarityBonuses.get(definition.rarity));
	}

	static void addBonuses(RpgStatAccumulator accumulator, List<RpgStatsData.Bonus> bonuses) {
		if (bonuses == null)
			return;
		for (RpgStatsData.Bonus bonus : bonuses) {
			if (!RpgStatsData.STATS.containsKey(bonus.stat))
				continue;
			if (bonus.multiplicative)
				accumulator.addMultiplicative(bonus.stat, bonus.value / 100.0);
			else
				accumulator.addAdditive(bonus.stat, bonus.value);
		}
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Item upgrades
	// ---------------------------------------------------------------------------------------------------------------

	/**
	 * Adds a stat upgrade to an item stack (additive, or multiplicative when {@code multiplicative} is true; for
	 * multiplicative upgrades the amount is a percentage, 10 means +10%). Upgrades stack with each other.
	 *
	 * @return true when the upgrade was added
	 */
	public static boolean addUpgrade(ItemStack stack, String statId, double amount, boolean multiplicative) {
		if (stack == null || stack.isEmpty() || statId == null || !RpgStatsData.STATS.containsKey(statId)
				|| !Double.isFinite(amount))
			return false;
		if (RpgStatsEngine.getItemDefinition(stack) == null)
			return false;
		if (multiplicative && amount <= -100)
			return false;
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			CompoundTag upgrades = tag.contains(RpgStatsEngine.TAG_UPGRADES, Tag.TAG_COMPOUND) ?
					tag.getCompound(RpgStatsEngine.TAG_UPGRADES) :
					new CompoundTag();
			String bucketName = multiplicative ?
					RpgStatsEngine.TAG_UPGRADE_MULTIPLICATIVE :
					RpgStatsEngine.TAG_UPGRADE_ADDITIVE;
			CompoundTag bucket = upgrades.contains(bucketName, Tag.TAG_COMPOUND) ?
					upgrades.getCompound(bucketName) :
					new CompoundTag();
			bucket.putDouble(statId, bucket.getDouble(statId) + amount);
			upgrades.put(bucketName, bucket);
			tag.put(RpgStatsEngine.TAG_UPGRADES, upgrades);
		});
		return true;
	}

	/** Removes all upgrades from an item stack. */
	public static boolean clearUpgrades(ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return false;
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(RpgStatsEngine.TAG_UPGRADES));
		return true;
	}
}
