package heimsk.nodeworksjei.mixin;

import damien.nodeworks.screen.InventoryTerminalScreen;
import heimsk.nodeworksjei.NodeworksJeiIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InventoryTerminalScreen.class, remap = false)
public abstract class InventoryTerminalScreenMixin {
	@Inject(method = "setCraftError(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
	private void nodeworks_jei_integration$routeCraftError(String message, CallbackInfo ci) {
		if (NodeworksJeiIntegration.onCraftError((InventoryTerminalScreen) (Object) this, message)) ci.cancel();
	}
}
