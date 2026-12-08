package heimsk.nodeworksjei;

import damien.nodeworks.screen.InventoryTerminalScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = NodeworksJei.MOD_ID, dist = Dist.CLIENT)
public final class NodeworksJei {
	public static final String MOD_ID = "nodeworks_jei_integration";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public NodeworksJei(ModContainer container) {
		container.registerConfig(ModConfig.Type.CLIENT, NodeworksJeiConfig.SPEC);
		container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> NodeworksJeiIntegration.tick());
		NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen) {
				NodeworksJeiIntegration.renderPanel(screen, event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
			}
		});
		NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, event -> NodeworksJeiIntegration.appendTooltip(event.getItemStack(), event.getToolTip()));
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ScreenEvent.MouseButtonPressed.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen && NodeworksJeiIntegration.quickCraftPressed(screen, event.getButton())) {
				event.setCanceled(true);
			}
		});
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ScreenEvent.MouseButtonReleased.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen && NodeworksJeiIntegration.quickCraftReleased()) {
				event.setCanceled(true);
			}
		});
		NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen
				&& NodeworksJeiIntegration.panelClicked(screen, event.getMouseX(), event.getMouseY(), event.getButton())) {
				event.setCanceled(true);
			}
		});
		NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonReleased.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen
				&& NodeworksJeiIntegration.isOverPanel(screen, event.getMouseX(), event.getMouseY())) {
				event.setCanceled(true);
			}
		});
	}
}
