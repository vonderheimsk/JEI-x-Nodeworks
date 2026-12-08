package heimsk.nodeworksjei;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class NodeworksJeiConfig {
	public static final ModConfigSpec SPEC;

	private static final ModConfigSpec.BooleanValue AUTO_CRAFT_MISSING;
	private static final ModConfigSpec.BooleanValue CONFIRM_ALL_BY_DEFAULT;
	private static final ModConfigSpec.BooleanValue AUTO_FILL_GRID;
	private static final ModConfigSpec.BooleanValue WAIT_FOR_FREE_CPU;
	private static final ModConfigSpec.BooleanValue SHOW_QUEUE_PANEL;
	private static final ModConfigSpec.BooleanValue ALT_CLICK_CRAFT;
	private static final ModConfigSpec.BooleanValue NETWORK_TOOLTIP;

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

		builder.push("transfer");
		AUTO_CRAFT_MISSING = builder
			.comment("Clicking + on a JEI recipe opens the Nodeworks craft dialog for missing autocraftable ingredients.")
			.define("autoCraftMissing", true);
		CONFIRM_ALL_BY_DEFAULT = builder
			.comment("Craft / Enter requests the current item and every next one. When false, Craft / Enter requests only the current one and Shift requests all.")
			.define("confirmAllByDefault", true);
		AUTO_FILL_GRID = builder
			.comment("Fill the crafting grid with the recipe once the requested crafts finish.")
			.define("autoFillGrid", true);
		builder.pop();

		builder.push("queue");
		WAIT_FOR_FREE_CPU = builder
			.comment("When every Crafting CPU is busy with your crafts, keep the request and resend it when one finishes.")
			.define("waitForFreeCpu", true);
		SHOW_QUEUE_PANEL = builder
			.comment("Show the craft queue panel to the left of the Inventory Terminal.")
			.define("showQueuePanel", true);
		builder.pop();

		builder.push("jei");
		ALT_CLICK_CRAFT = builder
			.comment("Alt + click an item in the JEI ingredient list or bookmarks to request a craft.")
			.define("altClickCraft", true);
		NETWORK_TOOLTIP = builder
			.comment("Show the network stock and autocraft state in item tooltips while the Inventory Terminal is open.")
			.define("networkTooltip", true);
		builder.pop();

		SPEC = builder.build();
	}

	private NodeworksJeiConfig() {
	}

	public static boolean autoCraftMissing() {
		return read(AUTO_CRAFT_MISSING);
	}

	public static boolean confirmAllByDefault() {
		return read(CONFIRM_ALL_BY_DEFAULT);
	}

	public static boolean autoFillGrid() {
		return read(AUTO_FILL_GRID);
	}

	public static boolean waitForFreeCpu() {
		return read(WAIT_FOR_FREE_CPU);
	}

	public static boolean showQueuePanel() {
		return read(SHOW_QUEUE_PANEL);
	}

	public static boolean altClickCraft() {
		return read(ALT_CLICK_CRAFT);
	}

	public static boolean networkTooltip() {
		return read(NETWORK_TOOLTIP);
	}

	private static boolean read(ModConfigSpec.BooleanValue value) {
		try {
			return value.get();
		} catch (IllegalStateException notLoaded) {
			return value.getDefault();
		}
	}
}
