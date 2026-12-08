package heimsk.nodeworksjei.ui;

import damien.nodeworks.screen.Icons;
import damien.nodeworks.screen.InventoryTerminalScreen;
import damien.nodeworks.screen.NineSlice;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import heimsk.nodeworksjei.NodeworksJeiConfig;
import heimsk.nodeworksjei.craft.CraftDialogQueue;
import heimsk.nodeworksjei.craft.CraftDispatcher;
import heimsk.nodeworksjei.craft.CraftRequest;
import heimsk.nodeworksjei.craft.GridAutoFill;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CraftQueuePanel {
	private static final int WIDTH = 120;
	private static final int TITLE_H = 20;
	private static final int PAD = 5;
	private static final int ROW_H = 18;
	private static final int GAP_TO_WINDOW = 4;
	private static final int SIDE_BUTTONS_RESERVED = 180;
	private static final int ICON_SIZE = 10;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int TEXT_DIM = 0xFFAAAAAA;
	private static final int COUNT_DIM = 0xFF888888;
	private static final int PENDING_OVERLAY = 0x80000000;
	private static final int ROW_HOVER = 0x20FFFFFF;
	private static final int RIGHT_MOUSE = 1;

	private static final int CONFIRM_COLOR = 0xFF55CC55;
	private static final int NW_DIALOG_W = 160;
	private static final int NW_DIALOG_H = 70;
	private static final int HINT_GAP = 2;
	private static final int HINT_PAD = 6;
	private static final int LINE_H = 10;

	public enum State { CHOOSING, NEXT, SENDING, WAITING_CPU, FILL_GRID }

	private record HintLine(FormattedCharSequence text, int color) {
	}

	private record Hint(int x, int y, int width, int height, List<HintLine> lines) {
		boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
		}
	}

	public record Row(CraftRequest request, State state) {
	}

	private record Layout(int x, int y, int width, int height, List<Row> rows, int hidden) {
		Rect2i area() {
			return new Rect2i(x, y, width, height);
		}

		boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
		}

		int rowsTop() {
			return y + TITLE_H + 2;
		}

		@Nullable
		Row rowAt(double mouseX, double mouseY) {
			int slotX = x + PAD;
			if (mouseX < slotX || mouseX >= x + width - PAD || mouseY < rowsTop()) return null;
			int index = (int) ((mouseY - rowsTop()) / ROW_H);
			return index >= 0 && index < rows.size() ? rows.get(index) : null;
		}
	}

	private CraftQueuePanel() {
	}

	public static void render(InventoryTerminalScreen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		Font font = Minecraft.getInstance().font;
		Hint hint = hint(screen, font);
		if (hint != null) drawHint(graphics, font, hint);

		Layout layout = layout(screen);
		if (layout == null) return;

		NineSlice.Companion.getWINDOW_FRAME().draw(graphics, layout.x(), layout.y(), layout.width(), layout.height());
		NineSlice.Companion.drawTitleBar(graphics, font, Component.translatable("gui.nodeworks_jei_integration.queue.title"), layout.x(), layout.y(), layout.width(), TITLE_H, -1);

		int slotX = layout.x() + PAD;
		int top = layout.rowsTop();
		NineSlice.Companion.drawSlotGrid(graphics, slotX, top, 1, layout.rows().size());

		Row hovered = layout.rowAt(mouseX, mouseY);
		for (int i = 0; i < layout.rows().size(); i++) {
			Row row = layout.rows().get(i);
			int rowY = top + i * ROW_H;
			if (row == hovered) graphics.fill(slotX + ROW_H + 2, rowY, layout.x() + layout.width() - PAD, rowY + ROW_H, ROW_HOVER);
			drawRow(graphics, font, row, slotX, rowY, layout.x() + layout.width() - PAD);
		}

		if (layout.hidden() > 0) {
			String more = Component.translatable("gui.nodeworks_jei_integration.queue.more", layout.hidden()).getString();
			graphics.text(font, more, slotX, top + layout.rows().size() * ROW_H + 3, TEXT_DIM);
		}

		if (hovered != null) graphics.setTooltipForNextFrame(font, tooltip(hovered), Optional.empty(), mouseX, mouseY);
	}

	public static boolean mouseClicked(InventoryTerminalScreen screen, double mouseX, double mouseY, int button) {
		Hint hint = hint(screen, Minecraft.getInstance().font);
		if (hint != null && hint.contains(mouseX, mouseY)) return true;
		Layout layout = layout(screen);
		if (layout == null || !layout.contains(mouseX, mouseY)) return false;
		Row row = layout.rowAt(mouseX, mouseY);
		if (row != null && button == RIGHT_MOUSE) {
			if (row.state() == State.WAITING_CPU) CraftDispatcher.removeWaiting(row.request());
			if (row.state() == State.FILL_GRID) GridAutoFill.clear();
		}
		return true;
	}

	public static boolean isOver(InventoryTerminalScreen screen, double mouseX, double mouseY) {
		Hint hint = hint(screen, Minecraft.getInstance().font);
		if (hint != null && hint.contains(mouseX, mouseY)) return true;
		Layout layout = layout(screen);
		return layout != null && layout.contains(mouseX, mouseY);
	}

	@Nullable
	private static Hint hint(InventoryTerminalScreen screen, Font font) {
		int others = CraftDialogQueue.confirmAllCount(screen);
		if (others <= 0) return null;
		int textWidth = NW_DIALOG_W - 2 * HINT_PAD;
		List<HintLine> lines = new ArrayList<>();
		if (NodeworksJeiConfig.confirmAllByDefault()) {
			addLines(lines, font.split(Component.translatable("gui.nodeworks_jei_integration.hint.confirm_all", others), textWidth), CONFIRM_COLOR);
			addLines(lines, font.split(Component.translatable("gui.nodeworks_jei_integration.hint.only_this"), textWidth), TEXT_DIM);
		} else {
			addLines(lines, font.split(Component.translatable("gui.nodeworks_jei_integration.hint.only_this_default"), textWidth), TEXT_COLOR);
			addLines(lines, font.split(Component.translatable("gui.nodeworks_jei_integration.hint.confirm_all_shift", others), textWidth), CONFIRM_COLOR);
		}
		int height = HINT_PAD * 2 + lines.size() * LINE_H;
		int x = screen.getLeftPos() + (screen.getImageWidth() - NW_DIALOG_W) / 2;
		int y = screen.getTopPos() + (screen.getImageHeight() - NW_DIALOG_H) / 2 + NW_DIALOG_H + HINT_GAP;
		return new Hint(x, y, NW_DIALOG_W, height, List.copyOf(lines));
	}

	private static void addLines(List<HintLine> lines, List<FormattedCharSequence> texts, int color) {
		for (FormattedCharSequence text : texts) lines.add(new HintLine(text, color));
	}

	private static void drawHint(GuiGraphicsExtractor graphics, Font font, Hint hint) {
		NineSlice.Companion.getPANEL_INSET().draw(graphics, hint.x(), hint.y(), hint.width(), hint.height());
		NineSlice.Companion.getCONTENT_BORDER().draw(graphics, hint.x(), hint.y(), hint.width(), hint.height());
		int lineY = hint.y() + HINT_PAD;
		for (HintLine line : hint.lines()) {
			graphics.text(font, line.text(), hint.x() + HINT_PAD, lineY, line.color());
			lineY += LINE_H;
		}
	}

	@Nullable
	static TerminalHover.Hovered ingredientAt(InventoryTerminalScreen screen, double mouseX, double mouseY) {
		Layout layout = layout(screen);
		if (layout == null || !layout.contains(mouseX, mouseY)) return null;
		Row row = layout.rowAt(mouseX, mouseY);
		if (row == null) return null;
		ItemStack stack = stackOf(row.request());
		if (stack.isEmpty()) return null;
		int index = layout.rows().indexOf(row);
		return new TerminalHover.Hovered(stack, layout.x() + PAD + 1, layout.rowsTop() + index * ROW_H + 1);
	}

	public static List<Rect2i> exclusionAreas(InventoryTerminalScreen screen) {
		Layout layout = layout(screen);
		return layout == null ? List.of() : List.of(layout.area());
	}

	private static void drawRow(GuiGraphicsExtractor graphics, Font font, Row row, int slotX, int rowY, int right) {
		int itemX = slotX + 1;
		int itemY = rowY + 1;
		boolean waiting = row.state() == State.WAITING_CPU;
		ItemStack stack = stackOf(row.request());
		if (!stack.isEmpty()) graphics.item(stack, itemX, itemY);
		if (waiting) graphics.fill(itemX, itemY, itemX + 16, itemY + 16, PENDING_OVERLAY);

		drawCount(graphics, font, row.request().count(), itemX, itemY, waiting ? COUNT_DIM : TEXT_COLOR);
		if (waiting) Icons.Companion.getCRAFTING_IN_PROGRESS().draw(graphics, itemX + 17 - ICON_SIZE, itemY - 1, ICON_SIZE);

		int textX = slotX + ROW_H + 4;
		int color = row.state() == State.CHOOSING ? TEXT_COLOR : TEXT_DIM;
		String name = font.plainSubstrByWidth(row.request().name(), right - textX);
		graphics.text(font, name, textX, rowY + (ROW_H - font.lineHeight) / 2 + 1, color);
	}

	private static void drawCount(GuiGraphicsExtractor graphics, Font font, int count, int itemX, int itemY, int color) {
		if (count <= 1) return;
		String text = Integer.toString(count);
		float scale = 0.5f;
		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
		int x = (int) ((itemX + 16) / scale - font.width(text));
		int y = (int) ((itemY + 16) / scale - font.lineHeight);
		graphics.text(font, text, x, y, color, true);
		graphics.pose().popMatrix();
	}

	private static List<Component> tooltip(Row row) {
		List<Component> lines = new ArrayList<>(3);
		lines.add(Component.literal(row.request().count() + "x " + row.request().name()));
		String stateKey = switch (row.state()) {
			case CHOOSING -> "gui.nodeworks_jei_integration.queue.state.choosing";
			case NEXT -> NodeworksJeiConfig.confirmAllByDefault() ? "gui.nodeworks_jei_integration.queue.state.next" : "gui.nodeworks_jei_integration.queue.state.next_review";
			case SENDING -> "gui.nodeworks_jei_integration.queue.state.sending";
			case WAITING_CPU -> "gui.nodeworks_jei_integration.queue.state.waiting";
			case FILL_GRID -> "gui.nodeworks_jei_integration.queue.state.fill";
		};
		lines.add(Component.translatable(stateKey).withStyle(ChatFormatting.GRAY));
		if (row.state() == State.WAITING_CPU || row.state() == State.FILL_GRID) {
			lines.add(Component.translatable("gui.nodeworks_jei_integration.queue.remove").withStyle(ChatFormatting.DARK_GRAY));
		}
		return lines;
	}

	@Nullable
	private static Layout layout(InventoryTerminalScreen screen) {
		if (!NodeworksJeiConfig.showQueuePanel()) return null;
		List<Row> rows = rows(screen.getMenu().containerId);
		if (rows.isEmpty()) return null;

		int bottom = screen.getTopPos() + screen.getImageHeight();
		int minTop = screen.getTopPos() + SIDE_BUTTONS_RESERVED;
		int chrome = TITLE_H + 2 + PAD;
		int maxRows = Math.max(1, (bottom - minTop - chrome) / ROW_H);

		List<Row> visible = rows;
		int hidden = 0;
		if (rows.size() > maxRows) {
			visible = rows.subList(0, Math.max(1, maxRows - 1));
			hidden = rows.size() - visible.size();
		}
		int footer = hidden > 0 ? ROW_H : 0;
		int height = chrome + visible.size() * ROW_H + footer;
		int x = Math.max(2, screen.getLeftPos() - GAP_TO_WINDOW - WIDTH);
		int y = bottom - height;
		return new Layout(x, y, WIDTH, height, visible, hidden);
	}

	private static List<Row> rows(int containerId) {
		List<Row> rows = new ArrayList<>();
		CraftRequest current = CraftDialogQueue.current();
		for (CraftRequest request : CraftDialogQueue.entries(containerId)) {
			rows.add(new Row(request, request == current ? State.CHOOSING : State.NEXT));
		}
		for (CraftRequest request : CraftDispatcher.outbox(containerId)) {
			rows.add(new Row(request, State.SENDING));
		}
		for (CraftRequest request : CraftDispatcher.waiting(containerId)) {
			rows.add(new Row(request, State.WAITING_CPU));
		}
		CraftRequest fill = GridAutoFill.display(containerId);
		if (fill != null) rows.add(new Row(fill, State.FILL_GRID));
		return rows;
	}

	private static ItemStack stackOf(CraftRequest request) {
		return TerminalHover.stackOf(request.itemId(), request.patch());
	}
}
