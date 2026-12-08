package heimsk.nodeworksjei.jei;

import damien.nodeworks.screen.InventoryTerminalScreen;
import java.util.List;
import java.util.Optional;
import heimsk.nodeworksjei.NodeworksJei;
import heimsk.nodeworksjei.NodeworksJeiIntegration;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import heimsk.nodeworksjei.ui.TerminalHover;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;

@JeiPlugin
public final class NodeworksJeiPlugin implements IModPlugin {
	private static final Identifier UID = Identifier.fromNamespaceAndPath(NodeworksJei.MOD_ID, "jei_plugin");

	@Override
	public Identifier getPluginUid() {
		return UID;
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addGuiContainerHandler(InventoryTerminalScreen.class, new IGuiContainerHandler<>() {
			@Override
			public List<Rect2i> getGuiExtraAreas(InventoryTerminalScreen screen) {
				return NodeworksJeiIntegration.panelAreas(screen);
			}

			@Override
			public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
				IClickableIngredientFactory factory,
				InventoryTerminalScreen screen,
				double mouseX,
				double mouseY
			) {
				TerminalHover.Hovered hovered = NodeworksJeiIntegration.ingredientAt(screen, mouseX, mouseY);
				if (hovered == null) return Optional.empty();
				return factory.createBuilder(hovered.stack()).buildWithArea(hovered.x(), hovered.y(), TerminalHover.ITEM_SIZE, TerminalHover.ITEM_SIZE);
			}
		});
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime runtime) {
		JeiBridge.setRuntime(runtime);
	}

	@Override
	public void onRuntimeUnavailable() {
		JeiBridge.setRuntime(null);
	}
}
