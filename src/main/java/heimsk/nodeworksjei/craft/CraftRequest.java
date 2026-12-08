package heimsk.nodeworksjei.craft;

import net.minecraft.core.component.DataComponentPatch;

public record CraftRequest(String itemId, DataComponentPatch patch, String name, int count) {
	public CraftRequest withCount(int newCount) {
		return new CraftRequest(itemId, patch, name, newCount);
	}
}
