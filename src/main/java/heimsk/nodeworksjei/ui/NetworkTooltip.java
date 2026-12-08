package heimsk.nodeworksjei.ui;

import damien.nodeworks.platform.CraftWarning;
import damien.nodeworks.platform.ItemInfo;
import damien.nodeworks.screen.InventoryTerminalScreen;
import java.text.NumberFormat;
import java.util.List;
import heimsk.nodeworksjei.NodeworksJeiConfig;
import heimsk.nodeworksjei.craft.CraftPlan;
import heimsk.nodeworksjei.jei.JeiBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class NetworkTooltip {
	private NetworkTooltip() {
	}

	public static void append(ItemStack stack, List<Component> tooltip) {
		if (stack.isEmpty() || !NodeworksJeiConfig.networkTooltip()) return;
		InventoryTerminalScreen screen = InventoryTerminalScreen.Companion.liveScreen();
		if (screen == null) return;
		boolean terminalInFront = Minecraft.getInstance().screen == screen;
		if (terminalInFront && TerminalHover.isMouseOverNetworkGrid(screen)) return;

		long count = CraftPlan.networkCount(screen, stack);
		tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.network_count", NumberFormat.getIntegerInstance().format(count)).withStyle(ChatFormatting.GRAY));

		ItemInfo craftable = CraftPlan.findCraftable(screen, stack);
		if (craftable == null) return;
		if (craftable.getCraftWarning() != CraftWarning.NONE) {
			String reason = CraftWarning.INSTANCE.message(craftable.getCraftWarning());
			tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.network_craft_blocked", reason != null ? reason : "").withStyle(ChatFormatting.RED));
			return;
		}
		tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.network_craftable").withStyle(ChatFormatting.BLUE));
		if (terminalInFront && NodeworksJeiConfig.altClickCraft() && ItemStack.isSameItem(JeiBridge.overlayStackUnderMouse(), stack)) {
			tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.alt_click_craft").withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
