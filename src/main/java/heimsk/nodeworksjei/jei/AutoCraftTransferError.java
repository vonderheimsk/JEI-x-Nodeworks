package heimsk.nodeworksjei.jei;

import heimsk.nodeworksjei.craft.CraftPlan;
import heimsk.nodeworksjei.craft.CraftRequest;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class AutoCraftTransferError implements IRecipeTransferError {
	private static final int MISSING_COLOR = 0x66FF0000;
	private static final int CRAFTABLE_COLOR = 0x664060FF;
	private static final int BUTTON_ALL_CRAFTABLE = 0x804060FF;
	private static final int BUTTON_SOME_MISSING = 0x80FFA500;

	private final CraftPlan plan;

	public AutoCraftTransferError(CraftPlan plan) {
		this.plan = plan;
	}

	@Override
	public Type getType() {
		return Type.COSMETIC;
	}

	@Override
	public int getButtonHighlightColor() {
		return plan.everythingMissingIsCraftable() ? BUTTON_ALL_CRAFTABLE : BUTTON_SOME_MISSING;
	}

	@Override
	public void showError(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, IRecipeSlotsView recipeSlotsView, int recipeX, int recipeY) {
		guiGraphics.pose().pushMatrix();
		guiGraphics.pose().translate(recipeX, recipeY);
		for (IRecipeSlotView slot : plan.craftableSlots()) slot.drawHighlight(guiGraphics, CRAFTABLE_COLOR);
		for (IRecipeSlotView slot : plan.missingSlots()) slot.drawHighlight(guiGraphics, MISSING_COLOR);
		for (CraftPlan.BlockedSlot blocked : plan.blockedSlots()) blocked.slot().drawHighlight(guiGraphics, MISSING_COLOR);
		guiGraphics.pose().popMatrix();
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip) {
		for (CraftRequest request : plan.requests()) {
			tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.will_craft", request.count(), request.name()).withStyle(ChatFormatting.BLUE));
		}
		for (IRecipeSlotView slot : plan.missingSlots()) {
			Component name = slot.getDisplayedItemStack().map(ItemStack::getHoverName).orElse(Component.literal("?"));
			tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.missing", name).withStyle(ChatFormatting.RED));
		}
		for (CraftPlan.BlockedSlot blocked : plan.blockedSlots()) {
			tooltip.add(Component.translatable("tooltip.nodeworks_jei_integration.cannot_craft", blocked.info().getName(), blocked.reason()).withStyle(ChatFormatting.RED));
		}
	}

	@Override
	public int getMissingCountHint() {
		return plan.missingSlots().size() + plan.craftableSlots().size() + plan.blockedSlots().size();
	}
}
