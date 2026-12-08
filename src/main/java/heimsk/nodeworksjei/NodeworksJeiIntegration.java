package heimsk.nodeworksjei;

import damien.nodeworks.screen.InventoryTerminalMenu;
import damien.nodeworks.screen.InventoryTerminalScreen;
import heimsk.nodeworksjei.craft.CraftDialogQueue;
import heimsk.nodeworksjei.craft.CraftDispatcher;
import heimsk.nodeworksjei.craft.CraftPlan;
import heimsk.nodeworksjei.craft.GridAutoFill;
import heimsk.nodeworksjei.craft.QuickCraft;
import heimsk.nodeworksjei.ui.NetworkTooltip;
import heimsk.nodeworksjei.ui.TerminalHover;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import heimsk.nodeworksjei.jei.AutoCraftTransferError;
import heimsk.nodeworksjei.ui.CraftQueuePanel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

public final class NodeworksJeiIntegration {
	private static boolean disabled;

	private NodeworksJeiIntegration() {
	}

	public static void onGridTransfer() {
		if (disabled) return;
		try {
			GridAutoFill.clear();
		} catch (Throwable t) {
			disable(t);
		}
	}

	@Nullable
	public static IRecipeTransferError onTransfer(InventoryTerminalMenu menu, RecipeHolder<?> recipe, Player player, IRecipeSlotsView recipeSlots, boolean maxTransfer, boolean doTransfer) {
		if (disabled || !NodeworksJeiConfig.autoCraftMissing()) return null;
		try {
			boolean maxCrafts = maxTransfer || (!doTransfer && Minecraft.getInstance().hasShiftDown());
			CraftPlan plan = CraftPlan.compute(menu, player, recipeSlots, maxCrafts);
			if (plan == null || !plan.hasAutoCraftInfo()) return null;
			if (doTransfer && NodeworksJeiConfig.autoFillGrid() && !plan.craftableSlots().isEmpty()) GridAutoFill.start(menu, recipe, recipeSlots);
			if (doTransfer && !plan.requests().isEmpty()) CraftDialogQueue.start(menu.containerId, plan.requests());
			return new AutoCraftTransferError(plan);
		} catch (Throwable t) {
			disable(t);
			return null;
		}
	}

	public static boolean onCraftError(InventoryTerminalScreen screen, String message) {
		if (disabled) return false;
		try {
			return CraftDispatcher.onCraftError(screen, message);
		} catch (Throwable t) {
			disable(t);
			return false;
		}
	}

	public static void onCraftPayloadCreated(int containerId, String itemId, int count, DataComponentPatch patch) {
		if (disabled) return;
		try {
			CraftDispatcher.onPayloadCreated(containerId, itemId, count, patch);
		} catch (Throwable t) {
			disable(t);
		}
	}

	@Nullable
	public static TerminalHover.Hovered ingredientAt(InventoryTerminalScreen screen, double mouseX, double mouseY) {
		if (disabled) return null;
		try {
			return TerminalHover.ingredientAt(screen, mouseX, mouseY);
		} catch (Throwable t) {
			disable(t);
			return null;
		}
	}

	public static boolean quickCraftPressed(InventoryTerminalScreen screen, int button) {
		if (disabled) return false;
		try {
			return QuickCraft.mousePressed(screen, button);
		} catch (Throwable t) {
			disable(t);
			return false;
		}
	}

	public static boolean quickCraftReleased() {
		if (disabled) return false;
		try {
			return QuickCraft.mouseReleased();
		} catch (Throwable t) {
			disable(t);
			return false;
		}
	}

	public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
		if (disabled) return;
		try {
			NetworkTooltip.append(stack, tooltip);
		} catch (Throwable t) {
			disable(t);
		}
	}

	public static void renderPanel(InventoryTerminalScreen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (disabled) return;
		try {
			TerminalHover.trackMouse(mouseX, mouseY);
			CraftQueuePanel.render(screen, graphics, mouseX, mouseY);
		} catch (Throwable t) {
			disable(t);
		}
	}

	public static boolean panelClicked(InventoryTerminalScreen screen, double mouseX, double mouseY, int button) {
		if (disabled) return false;
		try {
			return CraftQueuePanel.mouseClicked(screen, mouseX, mouseY, button);
		} catch (Throwable t) {
			disable(t);
			return false;
		}
	}

	public static boolean isOverPanel(InventoryTerminalScreen screen, double mouseX, double mouseY) {
		if (disabled) return false;
		try {
			return CraftQueuePanel.isOver(screen, mouseX, mouseY);
		} catch (Throwable t) {
			disable(t);
			return false;
		}
	}

	public static List<Rect2i> panelAreas(InventoryTerminalScreen screen) {
		if (disabled) return List.of();
		try {
			return CraftQueuePanel.exclusionAreas(screen);
		} catch (Throwable t) {
			disable(t);
			return List.of();
		}
	}

	public static void tick() {
		if (disabled) return;
		try {
			CraftDialogQueue.tick();
			CraftDispatcher.tick();
			GridAutoFill.tick();
		} catch (Throwable t) {
			disable(t);
		}
	}

	private static void disable(Throwable t) {
		disabled = true;
		CraftDialogQueue.clear();
		CraftDispatcher.clear();
		GridAutoFill.clear();
		NodeworksJei.LOGGER.warn("Nodeworks: JEI Integration disabled: integration with this Nodeworks version failed", t);
	}
}
