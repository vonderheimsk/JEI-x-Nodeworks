package heimsk.nodeworksjei.craft;

import damien.nodeworks.screen.InventoryTerminalScreen;
import heimsk.nodeworksjei.mixin.InventoryTerminalScreenAccessor;
import net.minecraft.client.gui.components.EditBox;
import org.jetbrains.annotations.Nullable;

final class TerminalDialog {
	private final InventoryTerminalScreenAccessor screen;

	private TerminalDialog(InventoryTerminalScreenAccessor screen) {
		this.screen = screen;
	}

	static TerminalDialog of(InventoryTerminalScreen screen) {
		return new TerminalDialog((InventoryTerminalScreenAccessor) (Object) screen);
	}

	boolean isOpen() {
		return screen.nodeworks_jei_integration$getDialogItemId() != null;
	}

	boolean isOpenFor(String itemId) {
		return itemId.equals(screen.nodeworks_jei_integration$getDialogItemId());
	}

	boolean hasError() {
		return screen.nodeworks_jei_integration$getCraftError() != null;
	}

	@Nullable
	String lastAttemptItemId() {
		return screen.nodeworks_jei_integration$getLastAttemptItemId();
	}

	int lastAttemptCount() {
		return screen.nodeworks_jei_integration$getLastAttemptCount();
	}

	void forgetLastAttempt() {
		screen.nodeworks_jei_integration$setLastAttemptItemId(null);
	}

	void showError(String message) {
		screen.nodeworks_jei_integration$setCraftError(message);
	}

	boolean open(CraftRequest request) {
		EditBox field = screen.nodeworks_jei_integration$getDialogField();
		if (field == null) return false;
		screen.nodeworks_jei_integration$setDialogItemId(request.itemId());
		screen.nodeworks_jei_integration$setDialogItemName(request.name());
		screen.nodeworks_jei_integration$setDialogComponentsPatch(request.patch());
		screen.nodeworks_jei_integration$setCraftError(null);
		screen.nodeworks_jei_integration$setCraftCloseAfterMs(0);
		screen.nodeworks_jei_integration$setLastAttemptItemId(null);
		field.setValue(Integer.toString(request.count()));
		field.setVisible(true);
		field.setFocused(true);
		return true;
	}
}
