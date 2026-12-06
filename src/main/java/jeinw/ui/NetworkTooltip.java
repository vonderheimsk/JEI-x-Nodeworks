package jeinw.ui;

import damien.nodeworks.platform.CraftWarning;
import damien.nodeworks.platform.ItemInfo;
import damien.nodeworks.screen.InventoryTerminalScreen;
import java.text.NumberFormat;
import java.util.List;
import jeinw.JeiNwConfig;
import jeinw.craft.CraftPlan;
import jeinw.jei.JeiBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class NetworkTooltip {
	private NetworkTooltip() {
	}

	public static void append(ItemStack stack, List<Component> tooltip) {
		if (stack.isEmpty() || !JeiNwConfig.networkTooltip()) return;
		InventoryTerminalScreen screen = InventoryTerminalScreen.Companion.liveScreen();
		if (screen == null) return;
		boolean terminalInFront = Minecraft.getInstance().screen == screen;
		if (terminalInFront && TerminalHover.isMouseOverNetworkGrid(screen)) return;

		long count = CraftPlan.networkCount(screen, stack);
		tooltip.add(Component.translatable("tooltip.jeinw.network_count", NumberFormat.getIntegerInstance().format(count)).withStyle(ChatFormatting.GRAY));

		ItemInfo craftable = CraftPlan.findCraftable(screen, stack);
		if (craftable == null) return;
		if (craftable.getCraftWarning() != CraftWarning.NONE) {
			String reason = CraftWarning.INSTANCE.message(craftable.getCraftWarning());
			tooltip.add(Component.translatable("tooltip.jeinw.network_craft_blocked", reason != null ? reason : "").withStyle(ChatFormatting.RED));
			return;
		}
		tooltip.add(Component.translatable("tooltip.jeinw.network_craftable").withStyle(ChatFormatting.BLUE));
		if (terminalInFront && JeiNwConfig.altClickCraft() && ItemStack.isSameItem(JeiBridge.overlayStackUnderMouse(), stack)) {
			tooltip.add(Component.translatable("tooltip.jeinw.alt_click_craft").withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
