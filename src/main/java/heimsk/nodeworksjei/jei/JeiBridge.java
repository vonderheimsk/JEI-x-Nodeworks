package heimsk.nodeworksjei.jei;

import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class JeiBridge {
	@Nullable
	private static IJeiRuntime runtime;

	private JeiBridge() {
	}

	static void setRuntime(@Nullable IJeiRuntime value) {
		runtime = value;
	}

	public static ItemStack overlayStackUnderMouse() {
		IJeiRuntime current = runtime;
		if (current == null) return ItemStack.EMPTY;
		ItemStack fromList = current.getIngredientListOverlay().getIngredientUnderMouse(mezz.jei.api.constants.VanillaTypes.ITEM_STACK);
		if (fromList != null && !fromList.isEmpty()) return fromList;
		ItemStack fromBookmarks = current.getBookmarkOverlay().getItemStackUnderMouse();
		return fromBookmarks != null ? fromBookmarks : ItemStack.EMPTY;
	}
}
