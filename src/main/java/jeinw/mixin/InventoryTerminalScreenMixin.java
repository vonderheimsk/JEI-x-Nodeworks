package jeinw.mixin;

import damien.nodeworks.screen.InventoryTerminalScreen;
import jeinw.JeiNwIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InventoryTerminalScreen.class, remap = false)
public abstract class InventoryTerminalScreenMixin {
	@Inject(method = "setCraftError(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
	private void jeinw$routeCraftError(String message, CallbackInfo ci) {
		if (JeiNwIntegration.onCraftError((InventoryTerminalScreen) (Object) this, message)) ci.cancel();
	}
}
