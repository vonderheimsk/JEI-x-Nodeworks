package heimsk.nodeworksjei.ui;

import damien.nodeworks.screen.InventoryRepo;
import damien.nodeworks.screen.InventoryTerminalScreen;
import damien.nodeworks.screen.widget.VirtualSlot;
import damien.nodeworks.screen.widget.VirtualSlotGrid;
import java.util.List;
import heimsk.nodeworksjei.mixin.InventoryTerminalScreenAccessor;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class TerminalHover {
	public static final int ITEM_SIZE = 16;

	public record Hovered(ItemStack stack, int x, int y) {
	}

	private static double lastMouseX = -1;
	private static double lastMouseY = -1;

	private TerminalHover() {
	}

	public static void trackMouse(double mouseX, double mouseY) {
		lastMouseX = mouseX;
		lastMouseY = mouseY;
	}

	public static boolean isMouseOverNetworkGrid(InventoryTerminalScreen screen) {
		return networkSlotAt(screen, lastMouseX, lastMouseY) != null;
	}

	@Nullable
	public static Hovered ingredientAt(InventoryTerminalScreen screen, double mouseX, double mouseY) {
		Hovered panel = CraftQueuePanel.ingredientAt(screen, mouseX, mouseY);
		if (panel != null) return panel;

		VirtualSlot slot = networkSlotAt(screen, mouseX, mouseY);
		if (slot == null) return null;
		InventoryTerminalScreenAccessor accessor = (InventoryTerminalScreenAccessor) (Object) screen;
		int cols = accessor.nodeworks_jei_integration$getLayout().getCols();
		ItemStack stack;
		if (slot.getIndex() < cols) {
			List<InventoryTerminalScreen.QueueSlot> queue = screen.getCraftQueue();
			int queueIndex = slot.getIndex();
			if (queueIndex >= queue.size()) return null;
			InventoryTerminalScreen.QueueSlot queued = queue.get(queueIndex);
			stack = stackOf(queued.getItemId(), queued.getComponentsPatch());
		} else {
			int viewIndex = accessor.nodeworks_jei_integration$getScrollOffset() * cols + (slot.getIndex() - cols);
			InventoryRepo.RepoEntry entry = screen.getRepo().getViewEntry(viewIndex);
			if (entry == null || entry.isFluid()) return null;
			stack = stackOf(entry.getInfo().getItemId(), entry.getInfo().getComponentsPatch());
		}
		return stack.isEmpty() ? null : new Hovered(stack, slot.getX(), slot.getY());
	}

	public static ItemStack stackOf(String itemId, DataComponentPatch patch) {
		Identifier id = Identifier.tryParse(itemId);
		if (id == null) return ItemStack.EMPTY;
		Item item = BuiltInRegistries.ITEM.getValue(id);
		ItemStack stack = new ItemStack(item);
		if (!stack.isEmpty()) stack.applyComponents(patch);
		return stack;
	}

	@Nullable
	private static VirtualSlot networkSlotAt(InventoryTerminalScreen screen, double mouseX, double mouseY) {
		VirtualSlotGrid grid = ((InventoryTerminalScreenAccessor) (Object) screen).nodeworks_jei_integration$getNetworkGrid();
		return grid == null ? null : grid.getSlotAt((int) mouseX, (int) mouseY, 0);
	}
}
