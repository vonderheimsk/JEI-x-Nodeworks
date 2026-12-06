package jeinw.craft;

import damien.nodeworks.screen.InventoryTerminalScreen;
import jeinw.mixin.InventoryTerminalScreenAccessor;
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
		return screen.jeinw$getDialogItemId() != null;
	}

	boolean isOpenFor(String itemId) {
		return itemId.equals(screen.jeinw$getDialogItemId());
	}

	boolean hasError() {
		return screen.jeinw$getCraftError() != null;
	}

	@Nullable
	String lastAttemptItemId() {
		return screen.jeinw$getLastAttemptItemId();
	}

	int lastAttemptCount() {
		return screen.jeinw$getLastAttemptCount();
	}

	void forgetLastAttempt() {
		screen.jeinw$setLastAttemptItemId(null);
	}

	void showError(String message) {
		screen.jeinw$setCraftError(message);
	}

	boolean open(CraftRequest request) {
		EditBox field = screen.jeinw$getDialogField();
		if (field == null) return false;
		screen.jeinw$setDialogItemId(request.itemId());
		screen.jeinw$setDialogItemName(request.name());
		screen.jeinw$setDialogComponentsPatch(request.patch());
		screen.jeinw$setCraftError(null);
		screen.jeinw$setCraftCloseAfterMs(0);
		screen.jeinw$setLastAttemptItemId(null);
		field.setValue(Integer.toString(request.count()));
		field.setVisible(true);
		field.setFocused(true);
		return true;
	}
}
