package __PACKAGE__.rpgstats;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.function.Supplier;

/**
 * Registers the data attachment used to store persistent player stat modifiers.
 * <p>
 * Registration uses the mod event bus through {@link RegisterEvent}, so no change to the mod constructor is needed.
 */
@EventBusSubscriber(modid = RpgStatsData.MODID)
public final class RpgStatsRegistry {

	public static final String TAG_PLAYER_MODIFIERS = "rpgstats_modifiers";
	public static final String TAG_LIST = "modifiers";

	public static final AttachmentType<CompoundTag> PLAYER_MODIFIERS = AttachmentType
			.builder((Supplier<CompoundTag>) CompoundTag::new)
			.serialize(CompoundTag.CODEC)
			.copyOnDeath()
			.build();

	private RpgStatsRegistry() {
	}

	@SubscribeEvent
	public static void register(RegisterEvent event) {
		event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper -> helper.register(
				ResourceLocation.fromNamespaceAndPath(RpgStatsData.MODID, "player_modifiers"), PLAYER_MODIFIERS));
	}
}
