package heimsk.nodeworksjei.mixin;

import damien.nodeworks.screen.InventoryTerminalScreen;
import damien.nodeworks.screen.widget.VirtualSlotGrid;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.component.DataComponentPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = InventoryTerminalScreen.class, remap = false)
public interface InventoryTerminalScreenAccessor {
	@Accessor("craftDialogueItemId")
	String nodeworks_jei_integration$getDialogItemId();

	@Accessor("craftDialogueItemId")
	void nodeworks_jei_integration$setDialogItemId(String itemId);

	@Accessor("craftDialogueItemName")
	void nodeworks_jei_integration$setDialogItemName(String name);

	@Accessor("craftDialogueComponentsPatch")
	void nodeworks_jei_integration$setDialogComponentsPatch(DataComponentPatch patch);

	@Accessor("craftDialogueField")
	EditBox nodeworks_jei_integration$getDialogField();

	@Accessor("craftError")
	String nodeworks_jei_integration$getCraftError();

	@Accessor("craftError")
	void nodeworks_jei_integration$setCraftError(String error);

	@Accessor("craftCloseAfterMs")
	void nodeworks_jei_integration$setCraftCloseAfterMs(long deadline);

	@Accessor("lastAttemptItemId")
	String nodeworks_jei_integration$getLastAttemptItemId();

	@Accessor("lastAttemptItemId")
	void nodeworks_jei_integration$setLastAttemptItemId(String itemId);

	@Accessor("lastAttemptCount")
	int nodeworks_jei_integration$getLastAttemptCount();

	@Accessor("networkGrid")
	VirtualSlotGrid nodeworks_jei_integration$getNetworkGrid();

	@Accessor("layout")
	InventoryTerminalScreen.Layout nodeworks_jei_integration$getLayout();

	@Accessor("scrollOffset")
	int nodeworks_jei_integration$getScrollOffset();
}
