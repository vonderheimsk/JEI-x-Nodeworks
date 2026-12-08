package heimsk.nodeworksjei.craft;

import damien.nodeworks.screen.InventoryTerminalScreen;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

public final class CraftDialogQueue {
	private static final int INACTIVE = -1;

	private static int containerId = INACTIVE;
	private static final Deque<CraftRequest> pending = new ArrayDeque<>();
	@Nullable
	private static CraftRequest current;
	@Nullable
	private static CraftRequest lastConfirmed;
	private static boolean onlyThisOne;

	private CraftDialogQueue() {
	}

	public static void start(int menuContainerId, List<CraftRequest> requests) {
		clear();
		containerId = menuContainerId;
		pending.addAll(requests);
	}

	public static void clear() {
		containerId = INACTIVE;
		pending.clear();
		current = null;
		lastConfirmed = null;
	}

	public static boolean isActive() {
		return containerId != INACTIVE;
	}

	public static List<CraftRequest> entries(int menuContainerId) {
		if (!isActive() || containerId != menuContainerId) return List.of();
		List<CraftRequest> result = new ArrayList<>(pending.size() + 1);
		if (current != null) result.add(current);
		result.addAll(pending);
		return result;
	}

	@Nullable
	public static CraftRequest current() {
		return current;
	}

	public static int confirmAllCount(InventoryTerminalScreen screen) {
		if (!hasOpenDialog(screen) || pending.isEmpty()) return 0;
		TerminalDialog dialog = TerminalDialog.of(screen);
		return dialog.isOpenFor(current.itemId()) && !dialog.hasError() ? pending.size() : 0;
	}

	static void onDialogSent(boolean onlyThis) {
		onlyThisOne = onlyThis;
	}

	public static boolean hasOpenDialog(InventoryTerminalScreen screen) {
		return isActive() && current != null && screen.getMenu().containerId == containerId;
	}

	@Nullable
	public static CraftRequest currentDialogRequest(InventoryTerminalScreen screen, String itemId) {
		if (!hasOpenDialog(screen) || !current.itemId().equals(itemId)) return null;
		return TerminalDialog.of(screen).isOpenFor(itemId) ? current : null;
	}

	public static void showError(InventoryTerminalScreen screen, CraftRequest request, String message) {
		TerminalDialog dialog = TerminalDialog.of(screen);
		if (!isActive()) containerId = screen.getMenu().containerId;
		if (current != null || dialog.isOpen()) {
			pending.addFirst(request);
			return;
		}
		lastConfirmed = null;
		if (open(dialog, request)) dialog.showError(message);
	}

	public static boolean onCraftError(InventoryTerminalScreen screen, String message) {
		if (!isActive() || current == null || lastConfirmed == null) return false;
		if (screen.getMenu().containerId != containerId) return false;
		TerminalDialog dialog = TerminalDialog.of(screen);
		if (!dialog.isOpenFor(current.itemId()) || dialog.lastAttemptItemId() != null) return false;

		CraftRequest failed = lastConfirmed.withCount(dialog.lastAttemptCount());
		pending.addFirst(current);
		lastConfirmed = null;
		if (open(dialog, failed)) dialog.showError(message);
		return true;
	}

	public static void tick() {
		if (!isActive()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.player.containerMenu.containerId != containerId) {
			clear();
			return;
		}
		if (!(mc.screen instanceof InventoryTerminalScreen screen) || screen.getMenu() != mc.player.containerMenu) return;
		TerminalDialog dialog = TerminalDialog.of(screen);

		if (current != null) {
			if (dialog.hasError()) dialog.forgetLastAttempt();
			if (dialog.isOpen()) return;
			if (current.itemId().equals(dialog.lastAttemptItemId())) {
				lastConfirmed = current;
				current = null;
				if (!onlyThisOne && !pending.isEmpty()) {
					CraftDispatcher.enqueue(containerId, List.copyOf(pending));
					pending.clear();
				}
			} else {
				CraftDispatcher.clearOutbox();
				GridAutoFill.clear();
				clear();
			}
			return;
		}

		if (!CraftDispatcher.isIdle()) return;
		if (dialog.isOpen()) {
			if (lastConfirmed != null && dialog.hasError() && dialog.isOpenFor(lastConfirmed.itemId())) {
				current = lastConfirmed;
				dialog.forgetLastAttempt();
			}
			return;
		}

		CraftRequest next = pending.poll();
		if (next == null) {
			clear();
			return;
		}
		open(dialog, next);
	}

	private static boolean open(TerminalDialog dialog, CraftRequest request) {
		if (!dialog.open(request)) {
			clear();
			return false;
		}
		current = request;
		onlyThisOne = false;
		return true;
	}
}
