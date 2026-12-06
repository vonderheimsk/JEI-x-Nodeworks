package jeinw.mixin;

import damien.nodeworks.screen.InventoryTerminalScreen;
import damien.nodeworks.screen.widget.VirtualSlotGrid;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.component.DataComponentPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = InventoryTerminalScreen.class, remap = false)
public interface InventoryTerminalScreenAccessor {
	@Accessor("craftDialogueItemId")
	String jeinw$getDialogItemId();

	@Accessor("craftDialogueItemId")
	void jeinw$setDialogItemId(String itemId);

	@Accessor("craftDialogueItemName")
	void jeinw$setDialogItemName(String name);

	@Accessor("craftDialogueComponentsPatch")
	void jeinw$setDialogComponentsPatch(DataComponentPatch patch);

	@Accessor("craftDialogueField")
	EditBox jeinw$getDialogField();

	@Accessor("craftError")
	String jeinw$getCraftError();

	@Accessor("craftError")
	void jeinw$setCraftError(String error);

	@Accessor("craftCloseAfterMs")
	void jeinw$setCraftCloseAfterMs(long deadline);

	@Accessor("lastAttemptItemId")
	String jeinw$getLastAttemptItemId();

	@Accessor("lastAttemptItemId")
	void jeinw$setLastAttemptItemId(String itemId);

	@Accessor("lastAttemptCount")
	int jeinw$getLastAttemptCount();

	@Accessor("networkGrid")
	VirtualSlotGrid jeinw$getNetworkGrid();

	@Accessor("layout")
	InventoryTerminalScreen.Layout jeinw$getLayout();

	@Accessor("scrollOffset")
	int jeinw$getScrollOffset();
}
