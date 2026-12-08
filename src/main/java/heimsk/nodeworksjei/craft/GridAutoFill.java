package heimsk.nodeworksjei.craft;

import damien.nodeworks.network.InvTerminalCraftGridPayload;
import damien.nodeworks.platform.PlatformServices;
import damien.nodeworks.screen.InventoryTerminalMenu;
import damien.nodeworks.screen.InventoryTerminalScreen;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

public final class GridAutoFill {
	private static final int CHECK_INTERVAL_TICKS = 5;
	private static final int GRID_SIZE = 9;

	private record Pending(
		int containerId,
		@Nullable Identifier recipeId,
		List<String> fallback,
		List<List<ItemStack>> slots,
		Set<String> ingredientIds,
		@Nullable CraftRequest display
	) {
	}

	@Nullable
	private static Pending pending;
	private static int cooldown;

	private GridAutoFill() {
	}

	public static void start(InventoryTerminalMenu menu, RecipeHolder<?> recipe, IRecipeSlotsView recipeSlots) {
		List<IRecipeSlotView> inputs = recipeSlots.getSlotViews(RecipeIngredientRole.INPUT);
		List<List<ItemStack>> slots = CraftPlan.candidatesOf(inputs);
		List<String> fallback = new ArrayList<>(GRID_SIZE);
		for (int i = 0; i < GRID_SIZE; i++) {
			ItemStack displayed = i < inputs.size() ? inputs.get(i).getDisplayedItemStack().orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
			fallback.add(displayed.isEmpty() ? "" : CraftPlan.idOf(displayed));
		}
		Set<String> ids = new HashSet<>();
		for (List<ItemStack> candidates : slots) {
			for (ItemStack stack : candidates) ids.add(CraftPlan.idOf(stack));
		}
		pending = new Pending(menu.containerId, recipe.id().identifier(), List.copyOf(fallback), slots, Set.copyOf(ids), displayOf(recipeSlots));
		cooldown = CHECK_INTERVAL_TICKS;
	}

	public static void clear() {
		pending = null;
	}

	@Nullable
	public static CraftRequest display(int menuContainerId) {
		Pending current = pending;
		return current != null && current.containerId() == menuContainerId ? current.display() : null;
	}

	public static void tick() {
		Pending current = pending;
		if (current == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.player.containerMenu.containerId != current.containerId()) {
			clear();
			return;
		}
		if (--cooldown > 0) return;
		cooldown = CHECK_INTERVAL_TICKS;

		InventoryTerminalScreen screen = InventoryTerminalScreen.Companion.liveScreen();
		if (screen == null || screen.getMenu().containerId != current.containerId()) return;
		InventoryTerminalMenu menu = screen.getMenu();

		if (!gridHoldsOnlyRecipeItems(menu, current)) {
			overlay(Component.translatable("message.nodeworks_jei_integration.fill_grid_changed"));
			clear();
			return;
		}
		if (CraftDialogQueue.isActive() || CraftDispatcher.hasWork() || ingredientStillCrafting(screen, current)) return;

		clear();
		if (!CraftPlan.allReady(menu, mc.player, screen, current.slots())) {
			overlay(Component.translatable("message.nodeworks_jei_integration.fill_missing"));
			return;
		}
		PlatformServices.clientNetworking.sendToServer(new InvTerminalCraftGridPayload(current.containerId(), current.recipeId(), current.fallback()));
	}

	private static boolean gridHoldsOnlyRecipeItems(InventoryTerminalMenu menu, Pending current) {
		int size = Math.min(GRID_SIZE, menu.getCraftingContainer().getContainerSize());
		for (int i = 0; i < size; i++) {
			ItemStack inGrid = menu.getCraftingContainer().getItem(i);
			if (inGrid.isEmpty()) continue;
			if (i >= current.slots().size()) return false;
			boolean accepted = false;
			for (ItemStack candidate : current.slots().get(i)) {
				if (candidate.is(inGrid.getItem())) {
					accepted = true;
					break;
				}
			}
			if (!accepted) return false;
		}
		return true;
	}

	private static boolean ingredientStillCrafting(InventoryTerminalScreen screen, Pending current) {
		for (InventoryTerminalScreen.QueueSlot slot : screen.getCraftQueue()) {
			if (!slot.isComplete() && current.ingredientIds().contains(slot.getItemId())) return true;
		}
		return false;
	}

	@Nullable
	private static CraftRequest displayOf(IRecipeSlotsView recipeSlots) {
		for (IRecipeSlotView output : recipeSlots.getSlotViews(RecipeIngredientRole.OUTPUT)) {
			ItemStack result = output.getDisplayedItemStack().orElse(ItemStack.EMPTY);
			if (!result.isEmpty()) {
				return new CraftRequest(CraftPlan.idOf(result), result.getComponentsPatch(), result.getHoverName().getString(), result.getCount());
			}
		}
		return new CraftRequest("minecraft:crafting_table", DataComponentPatch.EMPTY, "", 1);
	}

	private static void overlay(Component message) {
		Minecraft.getInstance().gui.setOverlayMessage(message, false);
	}
}
