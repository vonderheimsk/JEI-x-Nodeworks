package heimsk.nodeworksjei.mixin;

import damien.nodeworks.network.InvTerminalCraftPayload;
import heimsk.nodeworksjei.NodeworksJeiIntegration;
import net.minecraft.core.component.DataComponentPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InvTerminalCraftPayload.class, remap = false)
public abstract class InvTerminalCraftPayloadMixin {
	@Inject(method = "<init>(ILjava/lang/String;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("RETURN"))
	private void nodeworks_jei_integration$onCreated(int containerId, String itemId, int count, DataComponentPatch componentsPatch, CallbackInfo ci) {
		NodeworksJeiIntegration.onCraftPayloadCreated(containerId, itemId, count, componentsPatch);
	}
}
