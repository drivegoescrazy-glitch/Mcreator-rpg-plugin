package __PACKAGE__.rpgstats;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * NeoForge event handlers of the RPG statistics system:
 * <ul>
 *     <li>appends RPG tooltips to items with configured statistics</li>
 *     <li>applies the health stat to the player maximum health attribute</li>
 *     <li>applies the damage stat, critical hits and the defense formula to combat</li>
 * </ul>
 */
@EventBusSubscriber(modid = RpgStatsData.MODID)
public final class RpgStatsEvents {

	private static final ResourceLocation HEALTH_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(
			RpgStatsData.MODID, "rpg_health");

	private RpgStatsEvents() {
	}

	@SubscribeEvent
	public static void onItemTooltip(ItemTooltipEvent event) {
		RpgTooltips.append(event.getItemStack(), event.getToolTip());
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if (player.level().isClientSide())
			return;
		if (player.tickCount % 20 != 0)
			return;
		updateHealthModifier(player);
	}

	/** Synchronizes the maximum health attribute modifier of a player with the current health stat. */
	public static void updateHealthModifier(Player player) {
		AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null)
			return;

		double target = 0.0;
		if (RpgStatsData.COMBAT_ENABLED && RpgStatsData.COMBAT_HEALTH_ENABLED) {
			target = RpgStatsEngine.getPlayerStat(player, "health");
			if (!Double.isFinite(target))
				target = 0.0;
			// Never reduce the player maximum health below one health point (base value is 20).
			target = Math.max(-19.0, target);
		}

		AttributeModifier existing = maxHealth.getModifier(HEALTH_MODIFIER_ID);
		if (existing != null && Math.abs(existing.amount() - target) < 1e-6)
			return;

		if (existing != null)
			maxHealth.removeModifier(HEALTH_MODIFIER_ID);
		if (Math.abs(target) > 1e-6) {
			maxHealth.addTransientModifier(
					new AttributeModifier(HEALTH_MODIFIER_ID, target, AttributeModifier.Operation.ADD_VALUE));
		}

		if (player.getHealth() > maxHealth.getValue())
			player.setHealth((float) maxHealth.getValue());
	}

	@SubscribeEvent
	public static void onIncomingDamage(LivingIncomingDamageEvent event) {
		if (!RpgStatsData.COMBAT_ENABLED)
			return;
		float amount = event.getAmount();
		if (!(amount > 0.0f) || !Float.isFinite(amount))
			return;
		LivingEntity target = event.getEntity();

		// 1) Attacker damage stat and critical hits
		if (event.getSource().getEntity() instanceof Player attacker && attacker != target) {
			RpgStatAccumulator attackerStats = RpgStatsEngine.getPlayerAccumulator(attacker);

			double bonus = attackerStats.getFinal("damage");
			if (Double.isFinite(bonus) && bonus != 0.0)
				amount += (float) bonus;

			if (RpgStatsData.COMBAT_CRIT_ENABLED) {
				double critChance = attackerStats.getFinal("crit_chance");
				if (critChance > 0.0 && attacker.getRandom().nextDouble() * 100.0 < Math.min(critChance, 100.0)) {
					double critDamage = Math.max(0.0, attackerStats.getFinal("crit_damage"));
					amount *= (float) (1.0 + critDamage / 100.0);
				}
			}
		}

		// 2) Defender defense reduction: damage * 100 / (100 + defense)
		if (target instanceof Player defender && RpgStatsData.COMBAT_DEFENSE_ENABLED) {
			double defense = RpgStatsEngine.getPlayerStat(defender, "defense");
			if (defense > 0.0 && Double.isFinite(defense))
				amount *= (float) (100.0 / (100.0 + defense));
		}

		if (Float.isFinite(amount) && amount >= 0.0f)
			event.setAmount(amount);
	}
}
