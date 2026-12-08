package heimsk.nodeworksjei.mixin;

import damien.nodeworks.integration.jei.InventoryTerminalTransferHandler;
import damien.nodeworks.screen.InventoryTerminalMenu;
import heimsk.nodeworksjei.NodeworksJeiIntegration;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = InventoryTerminalTransferHandler.class, remap = false)
public abstract class InventoryTerminalTransferHandlerMixin {
	@Inject(
		method = "transferRecipe(Ldamien/nodeworks/screen/InventoryTerminalMenu;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/world/entity/player/Player;ZZ)Lmezz/jei/api/recipe/transfer/IRecipeTransferError;",
		at = @At("RETURN"),
		cancellable = true
	)
	private void nodeworks_jei_integration$autoCraftMissing(
		InventoryTerminalMenu container,
		RecipeHolder<CraftingRecipe> recipe,
		IRecipeSlotsView recipeSlots,
		Player player,
		boolean maxTransfer,
		boolean doTransfer,
		CallbackInfoReturnable<IRecipeTransferError> cir
	) {
		if (doTransfer) NodeworksJeiIntegration.onGridTransfer();
		if (cir.getReturnValue() == null) return;
		IRecipeTransferError replacement = NodeworksJeiIntegration.onTransfer(container, recipe, player, recipeSlots, maxTransfer, doTransfer);
		if (replacement != null) cir.setReturnValue(replacement);
	}
}
