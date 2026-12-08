package heimsk.nodeworksjei.craft;

import damien.nodeworks.compat.GuiCompatKt;
import damien.nodeworks.platform.CraftWarning;
import damien.nodeworks.platform.ItemInfo;
import damien.nodeworks.screen.InventoryTerminalScreen;
import java.util.List;
import heimsk.nodeworksjei.NodeworksJeiConfig;
import heimsk.nodeworksjei.jei.JeiBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class QuickCraft {
	private static final int LEFT_MOUSE = 0;

	private static boolean swallowRelease;

	private QuickCraft() {
	}

	public static boolean mousePressed(InventoryTerminalScreen screen, int button) {
		if (button != LEFT_MOUSE || !NodeworksJeiConfig.altClickCraft() || !GuiCompatKt.hasAltDownCompat()) return false;
		ItemStack stack = JeiBridge.overlayStackUnderMouse();
		if (stack.isEmpty()) return false;
		ItemInfo info = CraftPlan.findCraftable(screen, stack);
		if (info == null) return false;

		swallowRelease = true;
		if (info.getCraftWarning() != CraftWarning.NONE) {
			String reason = CraftWarning.INSTANCE.message(info.getCraftWarning());
			Minecraft.getInstance().gui.setOverlayMessage(
				Component.translatable("tooltip.nodeworks_jei_integration.cannot_craft", info.getName(), reason != null ? reason : ""), false);
			return true;
		}
		int count = Minecraft.getInstance().hasShiftDown() ? Math.min(CraftPlan.MAX_CRAFT_COUNT, stack.getMaxStackSize()) : 1;
		CraftDialogQueue.start(screen.getMenu().containerId, List.of(new CraftRequest(info.getItemId(), info.getComponentsPatch(), info.getName(), count)));
		return true;
	}

	public static boolean mouseReleased() {
		if (!swallowRelease) return false;
		swallowRelease = false;
		return true;
	}
}
