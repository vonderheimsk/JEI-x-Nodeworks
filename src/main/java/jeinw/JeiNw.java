package jeinw;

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

@Mod(value = JeiNw.MOD_ID, dist = Dist.CLIENT)
public final class JeiNw {
	public static final String MOD_ID = "jeinw";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public JeiNw(ModContainer container) {
		container.registerConfig(ModConfig.Type.CLIENT, JeiNwConfig.SPEC);
		container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> JeiNwIntegration.tick());
		NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen) {
				JeiNwIntegration.renderPanel(screen, event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
			}
		});
		NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, event -> JeiNwIntegration.appendTooltip(event.getItemStack(), event.getToolTip()));
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ScreenEvent.MouseButtonPressed.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen && JeiNwIntegration.quickCraftPressed(screen, event.getButton())) {
				event.setCanceled(true);
			}
		});
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ScreenEvent.MouseButtonReleased.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen && JeiNwIntegration.quickCraftReleased()) {
				event.setCanceled(true);
			}
		});
		NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen
				&& JeiNwIntegration.panelClicked(screen, event.getMouseX(), event.getMouseY(), event.getButton())) {
				event.setCanceled(true);
			}
		});
		NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonReleased.Pre.class, event -> {
			if (event.getScreen() instanceof InventoryTerminalScreen screen
				&& JeiNwIntegration.isOverPanel(screen, event.getMouseX(), event.getMouseY())) {
				event.setCanceled(true);
			}
		});
	}
}
