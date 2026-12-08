package heimsk.nodeworksjei.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import heimsk.nodeworksjei.craft.CraftPlan;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class BehaviorTest {
	private static final String SCREEN = "damien/nodeworks/screen/InventoryTerminalScreen";
	private static final String MENU = "damien/nodeworks/screen/InventoryTerminalMenu";
	private static final String CRAFT_PAYLOAD = "damien/nodeworks/network/InvTerminalCraftPayload";
	private static final String GRID_PAYLOAD = "damien/nodeworks/network/InvTerminalCraftGridPayload";
	private static final String JEI_PLUGIN = "damien/nodeworks/integration/jei/NodeworksJeiPlugin";
	private static final String TRANSFER_HANDLER = "damien/nodeworks/integration/jei/InventoryTerminalTransferHandler";
	private static final String TRANSFER_DESC = "(Ldamien/nodeworks/screen/InventoryTerminalMenu;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/world/entity/player/Player;ZZ)Lmezz/jei/api/recipe/transfer/IRecipeTransferError;";
	private static final String JEI_SCREEN_HELPER = "mezz/jei/library/gui/helpers/ScreenHelper";

	@Test
	void nodeworksRecordsTheConfirmedItemBeforeSendingACraft() {
		ClassNode screen = Targets.nodeworks().get(SCREEN).orElseThrow();
		List<MethodNode> senders = methodsThat(screen, insn -> insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(CRAFT_PAYLOAD));
		assertFalse(senders.isEmpty(), "InventoryTerminalScreen no longer sends InvTerminalCraftPayload: the confirm detection (lastAttemptItemId) needs a review");
		for (MethodNode method : senders) {
			int write = indexOf(method, insn -> insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTFIELD && f.owner.equals(SCREEN) && f.name.equals("lastAttemptItemId"));
			int send = indexOf(method, insn -> insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(CRAFT_PAYLOAD));
			assertTrue(write >= 0 && write < send,
				"InventoryTerminalScreen." + method.name + " sends a craft without first writing lastAttemptItemId: the dialog queue would treat confirms as cancels");
		}
	}

	@Test
	void nodeworksDeliversServerCraftErrorsThroughSetCraftError() {
		boolean called = Targets.nodeworks().classes().stream().anyMatch(node -> node.methods.stream().anyMatch(method ->
			indexOf(method, insn -> insn instanceof MethodInsnNode m && m.owner.equals(SCREEN) && m.name.equals("setCraftError") && m.desc.equals("(Ljava/lang/String;)V")) >= 0));
		assertTrue(called, "Nothing in Nodeworks calls InventoryTerminalScreen.setCraftError anymore: late errors and the CPU waiting queue would stop working");
	}

	@Test
	void nodeworksServerStillAcceptsUpTo999() {
		ClassNode menu = Targets.nodeworks().get(MENU).orElseThrow();
		Optional<MethodNode> handler = menu.methods.stream().filter(m -> m.name.equals("handleCraftRequest")).findFirst();
		assertTrue(handler.isPresent(), "InventoryTerminalMenu.handleCraftRequest no longer exists");
		boolean has999 = indexOf(handler.get(), insn ->
			(insn instanceof IntInsnNode i && i.operand == 999) || (insn instanceof LdcInsnNode l && Integer.valueOf(999).equals(l.cst))) >= 0;
		assertTrue(has999, "handleCraftRequest no longer checks 999: update CraftPlan.MAX_CRAFT_COUNT to the new limit");
		assertEquals(999, CraftPlan.MAX_CRAFT_COUNT);
	}

	@Test
	void nodeworksStillRegistersTheTerminalTransferHandler() {
		ClassNode plugin = Targets.nodeworks().get(JEI_PLUGIN).orElseThrow();
		boolean registers = plugin.methods.stream().filter(m -> m.name.equals("registerRecipeTransferHandlers")).anyMatch(m ->
			indexOf(m, insn -> insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(TRANSFER_HANDLER)) >= 0);
		assertTrue(registers, "NodeworksJeiPlugin no longer registers InventoryTerminalTransferHandler: the + hook (mixin) would never run");
	}

	@Test
	void nodeworksTransferStillFillsTheGridWithTheSamePayload() {
		MethodNode transfer = Targets.nodeworks().declaredMethod(TRANSFER_HANDLER, "transferRecipe", TRANSFER_DESC).orElseThrow(
			() -> new AssertionError("InventoryTerminalTransferHandler.transferRecipe changed signature"));
		int fill = indexOf(transfer, insn -> insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(GRID_PAYLOAD));
		assertTrue(fill >= 0, "The + no longer sends InvTerminalCraftGridPayload: GridAutoFill sends the old payload and must follow the new one");
	}

	@Test
	void jeiAsksPluginHandlersBeforeTheHoveredSlot() {
		ClassNode helper = Targets.jei().get(JEI_SCREEN_HELPER).orElseThrow(
			() -> new AssertionError("JEI ScreenHelper moved: check by hand that R/U/A on terminal items still use the variant (TerminalHover)"));
		List<MethodNode> lookups = helper.methods.stream().filter(m -> m.name.equals("getClickableIngredientUnderMouse")).toList();
		assertFalse(lookups.isEmpty(), "JEI ScreenHelper.getClickableIngredientUnderMouse is gone: check R/U/A on terminal items by hand");
		boolean pluginsFirst = lookups.stream().anyMatch(lookup -> {
			int plugins = indexOf(lookup, insn -> insn instanceof MethodInsnNode m && m.name.equals("getPluginsIngredientUnderMouse"));
			int slot = indexOf(lookup, insn -> insn instanceof MethodInsnNode m && m.owner.equals(JEI_SCREEN_HELPER) && m.name.contains("Slot"));
			return plugins >= 0 && slot >= 0 && plugins < slot;
		});
		assertTrue(pluginsFirst,
			"JEI no longer asks plugin handlers before the hovered slot: Nodeworks' plain-item slot could win over TerminalHover");
	}

	private interface InsnMatcher {
		boolean matches(AbstractInsnNode insn);
	}

	private static List<MethodNode> methodsThat(ClassNode node, InsnMatcher matcher) {
		List<MethodNode> result = new ArrayList<>();
		for (MethodNode method : node.methods) if (indexOf(method, matcher) >= 0) result.add(method);
		return result;
	}

	private static int indexOf(MethodNode method, InsnMatcher matcher) {
		int index = 0;
		for (AbstractInsnNode insn : method.instructions) {
			if (matcher.matches(insn)) return index;
			index++;
		}
		return -1;
	}
}
