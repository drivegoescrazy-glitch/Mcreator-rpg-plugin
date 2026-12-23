package __PACKAGE__.rpgstats;

import com.mojang.datafixers.util.Either;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Client side event handlers of the RPG statistics system.
 * <p>
 * The creative inventory adds the names of the creative inventory tabs that contain an item to the item tooltip
 * (blue lines such as "Combat" or "Tools &amp; Utilities") when the item is hovered in the search tab. This handler
 * removes those lines for items with RPG statistics, so RPG items show only the item name, the RPG lines and the
 * rarity line.
 */
@EventBusSubscriber(modid = RpgStatsData.MODID, value = Dist.CLIENT)
public final class RpgClientEvents {

	private RpgClientEvents() {
	}

	/** Removes the creative inventory tab name lines from the tooltip of items with RPG statistics. */
	@SubscribeEvent
	public static void onGatherTooltipComponents(RenderTooltipEvent.GatherComponents event) {
		ItemStack stack = event.getItemStack();
		if (stack == null || stack.isEmpty() || RpgStatsEngine.getItemDefinition(stack) == null)
			return;
		List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
		if (elements == null || elements.isEmpty())
			return;

		Set<String> tabNames;
		try {
			tabNames = CreativeModeTabs.allTabs().stream()
					.map(CreativeModeTab::getDisplayName)
					.map(Component::getString)
					.collect(Collectors.toSet());
		} catch (Throwable ignored) {
			return;
		}
		if (tabNames.isEmpty())
			return;

		TextColor blue = TextColor.fromLegacyFormat(ChatFormatting.BLUE);
		elements.removeIf(element -> element != null
				&& element.left().map(text -> isCreativeTabLine(text, blue, tabNames)).orElse(Boolean.FALSE));
	}

	/**
	 * Returns true for a tooltip line that the creative inventory adds for a creative inventory tab: a blue
	 * component with the display name of a creative tab.
	 */
	public static boolean isCreativeTabLine(FormattedText text, TextColor blue, Set<String> tabNames) {
		if (!(text instanceof Component component) || blue == null || tabNames == null || tabNames.isEmpty())
			return false;
		if (!tabNames.contains(component.getString()))
			return false;
		TextColor color = component.getStyle().getColor();
		return color != null && color.getValue() == blue.getValue();
	}
}
