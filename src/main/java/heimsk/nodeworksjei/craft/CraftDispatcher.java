package heimsk.nodeworksjei.craft;

import damien.nodeworks.network.InvTerminalCraftPayload;
import damien.nodeworks.platform.PlatformServices;
import damien.nodeworks.screen.InventoryTerminalScreen;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import heimsk.nodeworksjei.NodeworksJeiConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class CraftDispatcher {
	private static final int INACTIVE = -1;
	private static final long IN_FLIGHT_TIMEOUT_MS = 5000;

	private record InFlight(CraftRequest request, boolean fromDialog, Set<Integer> baselineIds, long sentAt) {
	}

	private static int containerId = INACTIVE;
	private static final Deque<CraftRequest> outbox = new ArrayDeque<>();
	private static final Deque<CraftRequest> waiting = new ArrayDeque<>();
	@Nullable
	private static InFlight inFlight;
	private static Set<Integer> runningIds = Set.of();
	private static boolean slotFreed;
	private static boolean sendingOurs;

	private CraftDispatcher() {
	}

	public static boolean isIdle() {
		return inFlight == null;
	}

	public static boolean hasWork() {
		return inFlight != null || !outbox.isEmpty() || !waiting.isEmpty();
	}

	public static void enqueue(int menuContainerId, List<CraftRequest> requests) {
		containerId = menuContainerId;
		outbox.addAll(requests);
	}

	static void clearOutbox() {
		outbox.clear();
	}

	public static List<CraftRequest> outbox(int menuContainerId) {
		if (containerId != menuContainerId) return List.of();
		return List.copyOf(outbox);
	}

	public static List<CraftRequest> waiting(int menuContainerId) {
		if (containerId != menuContainerId) return List.of();
		return List.copyOf(waiting);
	}

	public static void removeWaiting(CraftRequest request) {
		waiting.removeFirstOccurrence(request);
	}

	public static void clear() {
		containerId = INACTIVE;
		outbox.clear();
		waiting.clear();
		inFlight = null;
		runningIds = Set.of();
		slotFreed = false;
	}

	public static void onPayloadCreated(int menuContainerId, String itemId, int count, DataComponentPatch patch) {
		if (sendingOurs || !Minecraft.getInstance().isSameThread()) return;
		InventoryTerminalScreen screen = InventoryTerminalScreen.Companion.liveScreen();
		if (screen == null || screen.getMenu().containerId != menuContainerId) return;

		CraftRequest dialogRequest = CraftDialogQueue.currentDialogRequest(screen, itemId);
		if (dialogRequest == null) {
			inFlight = null;
			return;
		}
		CraftRequest sent = new CraftRequest(itemId, patch, dialogRequest.name(), count);
		inFlight = new InFlight(sent, true, queueIds(screen), System.currentTimeMillis());
		if (containerId == INACTIVE) containerId = menuContainerId;
		boolean shift = Minecraft.getInstance().hasShiftDown();
		CraftDialogQueue.onDialogSent(NodeworksJeiConfig.confirmAllByDefault() == shift);
	}

	public static boolean onCraftError(InventoryTerminalScreen screen, String message) {
		InFlight failed = inFlight;
		if (failed == null) return false;
		inFlight = null;

		if (NodeworksJeiConfig.waitForFreeCpu() && hasRunningJob(screen)) {
			containerId = screen.getMenu().containerId;
			waiting.add(failed.request());
			slotFreed = false;
			overlay(Component.translatable("message.nodeworks_jei_integration.waiting_cpu", failed.request().count(), failed.request().name()));
			return true;
		}
		if (failed.fromDialog()) return CraftDialogQueue.onCraftError(screen, message);
		CraftDialogQueue.showError(screen, failed.request(), message);
		return true;
	}

	public static void tick() {
		if (containerId == INACTIVE && inFlight == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || (containerId != INACTIVE && mc.player.containerMenu.containerId != containerId)) {
			int dropped = outbox.size() + waiting.size();
			if (mc.player != null && dropped > 0) {
				overlay(Component.translatable("message.nodeworks_jei_integration.waiting_dropped", dropped));
			}
			clear();
			return;
		}
		InventoryTerminalScreen screen = InventoryTerminalScreen.Companion.liveScreen();
		if (screen == null) return;

		Set<Integer> running = runningIds(screen);
		if (!running.containsAll(runningIds)) slotFreed = true;
		runningIds = running;

		if (inFlight != null) {
			boolean expired = System.currentTimeMillis() - inFlight.sentAt() > IN_FLIGHT_TIMEOUT_MS;
			if (!expired && !acknowledged(screen, inFlight)) return;
			inFlight = null;
		}

		boolean canSend = mc.screen == screen && !CraftDialogQueue.hasOpenDialog(screen) && !TerminalDialog.of(screen).isOpen();
		if (!outbox.isEmpty()) {
			if (canSend) send(screen, outbox.poll());
			return;
		}
		if (waiting.isEmpty()) {
			if (!CraftDialogQueue.isActive()) containerId = INACTIVE;
			return;
		}
		if (!slotFreed && !running.isEmpty()) return;
		if (!canSend) return;

		slotFreed = false;
		send(screen, waiting.poll());
	}

	private static void send(InventoryTerminalScreen screen, CraftRequest request) {
		inFlight = new InFlight(request, false, queueIds(screen), System.currentTimeMillis());
		sendingOurs = true;
		try {
			PlatformServices.clientNetworking.sendToServer(
				new InvTerminalCraftPayload(screen.getMenu().containerId, request.itemId(), request.count(), request.patch()));
		} finally {
			sendingOurs = false;
		}
	}

	private static boolean acknowledged(InventoryTerminalScreen screen, InFlight pending) {
		for (InventoryTerminalScreen.QueueSlot slot : screen.getCraftQueue()) {
			if (!pending.baselineIds().contains(slot.getId()) && slot.getItemId().equals(pending.request().itemId())) return true;
		}
		return false;
	}

	private static boolean hasRunningJob(InventoryTerminalScreen screen) {
		return !runningIds(screen).isEmpty();
	}

	private static Set<Integer> runningIds(InventoryTerminalScreen screen) {
		Set<Integer> ids = new HashSet<>();
		for (InventoryTerminalScreen.QueueSlot slot : screen.getCraftQueue()) {
			if (!slot.isComplete()) ids.add(slot.getId());
		}
		return ids;
	}

	private static Set<Integer> queueIds(InventoryTerminalScreen screen) {
		Set<Integer> ids = new HashSet<>();
		for (InventoryTerminalScreen.QueueSlot slot : screen.getCraftQueue()) ids.add(slot.getId());
		return ids;
	}

	private static void overlay(Component message) {
		Minecraft.getInstance().gui.setOverlayMessage(message, false);
	}
}
