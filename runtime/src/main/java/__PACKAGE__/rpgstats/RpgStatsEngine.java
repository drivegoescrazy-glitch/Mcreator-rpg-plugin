package __PACKAGE__.rpgstats;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Map;

/**
 * Core statistics engine of the generated mod. It calculates item and player statistics from base values,
 * reforge bonuses, item upgrades, enchantment bonuses and player modifiers. Base values are never modified.
 * <p>
 * Custom data stored on item stacks (inside the vanilla {@code minecraft:custom_data} component):
 * <ul>
 *     <li>{@code rpgstats_reforge} - active reforge ID; an empty string means "explicitly no reforge"</li>
 *     <li>{@code rpgstats_upgrades} - compound with {@code additive} and {@code multiplicative} stat maps</li>
 * </ul>
 */
public final class RpgStatsEngine {

	public static final String TAG_REFORGE = "rpgstats_reforge";
	public static final String TAG_UPGRADES = "rpgstats_upgrades";
	public static final String TAG_UPGRADE_ADDITIVE = "additive";
	public static final String TAG_UPGRADE_MULTIPLICATIVE = "multiplicative";

	public static final String MOD_TAG_STAT = "stat";
	public static final String MOD_TAG_VALUE = "value";
	public static final String MOD_TAG_MULTIPLICATIVE = "multiplicative";
	public static final String MOD_TAG_SOURCE = "source";

	private RpgStatsEngine() {
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Item helpers
	// ---------------------------------------------------------------------------------------------------------------

	/** Returns the registry ID of an item stack, or an empty string for an empty stack. */
	public static String getItemId(ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return "";
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** Returns the configured definition of an item stack, or null when the item has no RPG statistics. */
	public static RpgStatsData.ItemDef getItemDefinition(ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return null;
		return RpgStatsData.ITEMS.get(getItemId(stack));
	}

	/** Returns a copy of the {@code minecraft:custom_data} tag of an item stack. */
	public static CompoundTag copyCustomTag(ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return new CompoundTag();
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	/**
	 * Calculates the final statistics of one item stack, including reforge, upgrades and enchantment bonuses.
	 */
	public static RpgStatAccumulator getItemAccumulator(ItemStack stack) {
		RpgStatAccumulator accumulator = new RpgStatAccumulator();
		addItem(accumulator, stack);
		return accumulator;
	}

	/** Returns the final value of one stat of an item stack, or 0 when the stat is unknown. */
	public static double getItemStat(ItemStack stack, String statId) {
		if (statId == null || !RpgStatsData.STATS.containsKey(statId))
			return 0.0;
		return getItemAccumulator(stack).getFinal(statId);
	}

	/** Returns the base value of one stat of an item stack, without any modifiers. */
	public static double getItemBaseStat(ItemStack stack, String statId) {
		RpgStatsData.ItemDef definition = getItemDefinition(stack);
		if (definition == null || statId == null)
			return 0.0;
		return definition.stats.getOrDefault(statId, 0.0);
	}

	/** Adds all contributions of an item stack to an accumulator. */
	public static void addItem(RpgStatAccumulator accumulator, ItemStack stack) {
		RpgStatsData.ItemDef definition = getItemDefinition(stack);
		if (definition == null || accumulator == null)
			return;

		// 1) base statistics
		for (Map.Entry<String, Double> stat : definition.stats.entrySet())
			accumulator.addBase(stat.getKey(), stat.getValue());

		// 2) upgrades stored on the stack
		CompoundTag tag = copyCustomTag(stack);
		if (tag.contains(TAG_UPGRADES, Tag.TAG_COMPOUND)) {
			CompoundTag upgrades = tag.getCompound(TAG_UPGRADES);
			addUpgradeBucket(accumulator, upgrades, TAG_UPGRADE_ADDITIVE, false);
			addUpgradeBucket(accumulator, upgrades, TAG_UPGRADE_MULTIPLICATIVE, true);
		}

		// 3) active reforge (explicit or default)
		RpgReforges.addReforgeBonuses(accumulator, stack, definition);

		// 4) enchantment bonuses
		addEnchantmentBonuses(accumulator, stack);
	}

	private static void addUpgradeBucket(RpgStatAccumulator accumulator, CompoundTag upgrades, String bucket,
			boolean multiplicative) {
		if (!upgrades.contains(bucket, Tag.TAG_COMPOUND))
			return;
		CompoundTag values = upgrades.getCompound(bucket);
		for (String statId : values.getAllKeys()) {
			if (!RpgStatsData.STATS.containsKey(statId))
				continue;
			double value = values.getDouble(statId);
			if (!Double.isFinite(value))
				continue;
			if (multiplicative)
				accumulator.addMultiplicative(statId, value / 100.0);
			else
				accumulator.addAdditive(statId, value);
		}
	}

	private static void addEnchantmentBonuses(RpgStatAccumulator accumulator, ItemStack stack) {
		if (RpgStatsData.ENCHANTMENT_BONUSES.isEmpty())
			return;
		ItemEnchantments enchantments = stack.getEnchantments();
		if (enchantments.isEmpty())
			return;
		for (Map.Entry<Holder<Enchantment>, Integer> entry : enchantments.entrySet()) {
			int level = entry.getValue() == null ? 0 : entry.getValue();
			if (level <= 0)
				continue;
			Holder<Enchantment> holder = entry.getKey();
			var key = holder.unwrapKey();
			if (key.isEmpty())
				continue;
			String enchantmentId = key.get().location().toString();
			for (RpgStatsData.EnchantmentBonus bonus : RpgStatsData.ENCHANTMENT_BONUSES) {
				if (!bonus.enchantment.equals(enchantmentId))
					continue;
				double value = bonus.value * level;
				if (bonus.multiplicative)
					accumulator.addMultiplicative(bonus.stat, value / 100.0);
				else
					accumulator.addAdditive(bonus.stat, value);
			}
		}
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Player statistics
	// ---------------------------------------------------------------------------------------------------------------

	/**
	 * Calculates the combined statistics of a player.
	 * <p>
	 * Contributions: all armor slots, the main hand item, the off hand item, every other inventory item whose
	 * configured category is {@code ACCESSORY}, and persistent player modifiers.
	 */
	public static RpgStatAccumulator getPlayerAccumulator(Player player) {
		RpgStatAccumulator accumulator = new RpgStatAccumulator();
		if (player == null)
			return accumulator;

		for (ItemStack armorStack : player.getInventory().armor)
			addItem(accumulator, armorStack);
		addItem(accumulator, player.getMainHandItem());
		addItem(accumulator, player.getOffhandItem());

		// Accessories in the inventory. The selected hotbar slot is already counted as main hand item.
		for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
			if (slot == player.getInventory().selected)
				continue;
			ItemStack stack = player.getInventory().items.get(slot);
			RpgStatsData.ItemDef definition = getItemDefinition(stack);
			if (definition != null && "ACCESSORY".equals(definition.category))
				addItem(accumulator, stack);
		}

		addPlayerModifiers(accumulator, player);
		return accumulator;
	}

	/** Returns the final value of one combined player stat, or 0 when the stat is unknown. */
	public static double getPlayerStat(Player player, String statId) {
		if (player == null || statId == null || !RpgStatsData.STATS.containsKey(statId))
			return 0.0;
		return getPlayerAccumulator(player).getFinal(statId);
	}

	private static void addPlayerModifiers(RpgStatAccumulator accumulator, Player player) {
		CompoundTag root = player.getData(RpgStatsRegistry.PLAYER_MODIFIERS);
		if (root == null || !root.contains(RpgStatsRegistry.TAG_LIST, Tag.TAG_LIST))
			return;
		ListTag list = root.getList(RpgStatsRegistry.TAG_LIST, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag entry = list.getCompound(i);
			String statId = entry.getString(MOD_TAG_STAT);
			if (!RpgStatsData.STATS.containsKey(statId))
				continue;
			double value = entry.getDouble(MOD_TAG_VALUE);
			if (!Double.isFinite(value))
				continue;
			if (entry.getBoolean(MOD_TAG_MULTIPLICATIVE))
				accumulator.addMultiplicative(statId, value / 100.0);
			else
				accumulator.addAdditive(statId, value);
		}
	}

	// ---------------------------------------------------------------------------------------------------------------
	// Persistent player modifiers
	// ---------------------------------------------------------------------------------------------------------------

	/**
	 * Adds a persistent stat modifier to a player.
	 *
	 * @param multiplicative if true, the amount is a percentage (10 means +10%)
	 * @param source         source identifier used to remove the modifier later
	 * @return true when the modifier was added
	 */
	public static boolean addPlayerModifier(Player player, String statId, double amount, boolean multiplicative,
			String source) {
		if (player == null || statId == null || !RpgStatsData.STATS.containsKey(statId) || !Double.isFinite(amount))
			return false;
		if (multiplicative && amount <= -100)
			return false;
		CompoundTag root = player.getData(RpgStatsRegistry.PLAYER_MODIFIERS);
		ListTag list = root.getList(RpgStatsRegistry.TAG_LIST, Tag.TAG_COMPOUND);
		CompoundTag entry = new CompoundTag();
		entry.putString(MOD_TAG_STAT, statId);
		entry.putDouble(MOD_TAG_VALUE, amount);
		entry.putBoolean(MOD_TAG_MULTIPLICATIVE, multiplicative);
		entry.putString(MOD_TAG_SOURCE, source == null ? "" : source);
		list.add(entry);
		root.put(RpgStatsRegistry.TAG_LIST, list);
		return true;
	}

	/** Removes all persistent modifiers of a player that were added with the given source identifier. */
	public static int removePlayerModifiers(Player player, String source) {
		if (player == null)
			return 0;
		String wanted = source == null ? "" : source;
		CompoundTag root = player.getData(RpgStatsRegistry.PLAYER_MODIFIERS);
		ListTag list = root.getList(RpgStatsRegistry.TAG_LIST, Tag.TAG_COMPOUND);
		ListTag kept = new ListTag();
		int removed = 0;
		for (int i = 0; i < list.size(); i++) {
			CompoundTag entry = list.getCompound(i);
			if (wanted.equals(entry.getString(MOD_TAG_SOURCE)))
				removed++;
			else
				kept.add(entry);
		}
		if (removed > 0)
			root.put(RpgStatsRegistry.TAG_LIST, kept);
		return removed;
	}

	/** Removes every persistent modifier of a player. */
	public static int clearPlayerModifiers(Player player) {
		if (player == null)
			return 0;
		CompoundTag root = player.getData(RpgStatsRegistry.PLAYER_MODIFIERS);
		int removed = root.getList(RpgStatsRegistry.TAG_LIST, Tag.TAG_COMPOUND).size();
		root.remove(RpgStatsRegistry.TAG_LIST);
		return removed;
	}
}
