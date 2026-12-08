package heimsk.nodeworksjei.craft;

import damien.nodeworks.platform.CraftWarning;
import damien.nodeworks.platform.ItemInfo;
import damien.nodeworks.screen.InventoryRepo;
import damien.nodeworks.screen.InventoryTerminalMenu;
import damien.nodeworks.screen.InventoryTerminalScreen;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import heimsk.nodeworksjei.mixin.InventoryRepoAccessor;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CraftPlan {
	public static final int MAX_CRAFT_COUNT = 999;

	public record BlockedSlot(IRecipeSlotView slot, ItemInfo info) {
		public String reason() {
			String message = CraftWarning.INSTANCE.message(info.getCraftWarning());
			return message != null ? message : "";
		}
	}

	private record VariantKey(String itemId, DataComponentPatch patch) {
	}

	private static final class Deficit {
		private final ItemInfo info;
		private final boolean anyVariant;
		private long need;

		private Deficit(ItemInfo info, boolean anyVariant) {
			this.info = info;
			this.anyVariant = anyVariant;
		}
	}

	private final List<IRecipeSlotView> missingSlots = new ArrayList<>();
	private final List<IRecipeSlotView> craftableSlots = new ArrayList<>();
	private final List<BlockedSlot> blockedSlots = new ArrayList<>();
	private final List<CraftRequest> requests = new ArrayList<>();

	private CraftPlan() {
	}

	public List<IRecipeSlotView> missingSlots() {
		return Collections.unmodifiableList(missingSlots);
	}

	public List<IRecipeSlotView> craftableSlots() {
		return Collections.unmodifiableList(craftableSlots);
	}

	public List<BlockedSlot> blockedSlots() {
		return Collections.unmodifiableList(blockedSlots);
	}

	public List<CraftRequest> requests() {
		return Collections.unmodifiableList(requests);
	}

	public boolean hasAutoCraftInfo() {
		return !requests.isEmpty() || !blockedSlots.isEmpty();
	}

	public boolean everythingMissingIsCraftable() {
		return missingSlots.isEmpty() && blockedSlots.isEmpty();
	}

	@Nullable
	public static CraftPlan compute(InventoryTerminalMenu menu, Player player, IRecipeSlotsView recipeSlots, boolean maxCrafts) {
		InventoryTerminalScreen screen = InventoryTerminalScreen.Companion.getActiveScreen();
		if (screen == null || screen.getMenu() != menu) return null;
		InventoryRepoAccessor repo = (InventoryRepoAccessor) (Object) screen.getRepo();

		List<IRecipeSlotView> inputs = recipeSlots.getSlotViews(RecipeIngredientRole.INPUT);
		CraftPlan plan = new CraftPlan();
		if (inputs.isEmpty()) return plan;

		Map<VariantKey, Long> available = collectAvailable(menu, player, screen, repo, candidatesOf(inputs), true);
		int crafts = maxCrafts ? craftsForOneStack(recipeSlots) : 1;
		Map<VariantKey, Deficit> deficits = new LinkedHashMap<>();

		for (IRecipeSlotView slot : inputs) {
			List<ItemStack> candidates = slot.getItemStacks().toList();
			if (candidates.isEmpty() || takeAny(available, candidates, crafts)) continue;

			ItemStack chosen = null;
			ItemInfo craftable = null;
			ItemInfo warned = null;
			for (ItemStack stack : candidates) {
				ItemInfo info = findCraftable(repo, idOf(stack), stack.getComponentsPatch());
				if (info == null) continue;
				if (info.getCraftWarning() == CraftWarning.NONE) {
					chosen = stack;
					craftable = info;
					break;
				}
				if (warned == null) warned = info;
			}

			if (craftable == null) {
				if (warned != null) plan.blockedSlots.add(new BlockedSlot(slot, warned));
				else plan.missingSlots.add(slot);
				continue;
			}

			plan.craftableSlots.add(slot);
			boolean anyVariant = chosen.getComponentsPatch().isEmpty();
			VariantKey key = new VariantKey(craftable.getItemId(), anyVariant ? DataComponentPatch.EMPTY : chosen.getComponentsPatch());
			ItemInfo info = craftable;
			deficits.computeIfAbsent(key, k -> new Deficit(info, anyVariant)).need += (long) chosen.getCount() * crafts;
		}

		for (Map.Entry<VariantKey, Deficit> entry : deficits.entrySet()) {
			Deficit deficit = entry.getValue();
			long leftover = deficit.anyVariant ? totalOf(available, entry.getKey().itemId()) : available.getOrDefault(entry.getKey(), 0L);
			long toCraft = deficit.need - leftover;
			if (toCraft <= 0) continue;
			ItemInfo info = deficit.info;
			plan.requests.add(new CraftRequest(info.getItemId(), info.getComponentsPatch(), info.getName(), (int) Math.min(MAX_CRAFT_COUNT, toCraft)));
		}
		return plan;
	}

	public static List<List<ItemStack>> candidatesOf(List<IRecipeSlotView> inputs) {
		List<List<ItemStack>> result = new ArrayList<>(inputs.size());
		for (IRecipeSlotView slot : inputs) {
			List<ItemStack> copies = new ArrayList<>();
			slot.getItemStacks().forEach(stack -> copies.add(stack.copy()));
			result.add(List.copyOf(copies));
		}
		return List.copyOf(result);
	}

	public static boolean allReady(InventoryTerminalMenu menu, Player player, InventoryTerminalScreen screen, List<List<ItemStack>> slots) {
		InventoryRepoAccessor repo = (InventoryRepoAccessor) (Object) screen.getRepo();
		Map<VariantKey, Long> available = collectAvailable(menu, player, screen, repo, slots, false);
		for (List<ItemStack> candidates : slots) {
			if (!candidates.isEmpty() && !takeAny(available, candidates, 1)) return false;
		}
		return true;
	}

	private static Map<VariantKey, Long> collectAvailable(
		InventoryTerminalMenu menu,
		Player player,
		InventoryTerminalScreen screen,
		InventoryRepoAccessor repo,
		List<List<ItemStack>> slots,
		boolean includeInProgress
	) {
		Map<VariantKey, Long> available = new HashMap<>();
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) add(available, player.getInventory().getItem(i));
		for (int i = 0; i < menu.getCraftingContainer().getContainerSize(); i++) add(available, menu.getCraftingContainer().getItem(i));
		for (InventoryTerminalScreen.QueueSlot queued : screen.getCraftQueue()) {
			long stillCrafting = !includeInProgress || queued.isComplete() ? 0 : Math.max(0, queued.getTotalRequested() - queued.getReadyCount());
			add(available, queued.getItemId(), queued.getComponentsPatch(), queued.getAvailableCount() + stillCrafting);
		}
		Set<String> sampled = new HashSet<>();
		for (List<ItemStack> candidates : slots) {
			for (ItemStack stack : candidates) {
				String id = idOf(stack);
				if (!sampled.add(id)) continue;
				for (InventoryRepo.RepoEntry entry : entriesOf(repo, id)) {
					if (!entry.isFluid() && entry.getInfo().getCount() > 0) {
						add(available, id, entry.getInfo().getComponentsPatch(), entry.getInfo().getCount());
					}
				}
			}
		}
		return available;
	}

	private static boolean takeAny(Map<VariantKey, Long> available, List<ItemStack> candidates, int crafts) {
		for (ItemStack stack : candidates) {
			if (take(available, idOf(stack), stack.getComponentsPatch(), (long) stack.getCount() * crafts)) return true;
		}
		return false;
	}

	private static int craftsForOneStack(IRecipeSlotsView recipeSlots) {
		for (IRecipeSlotView output : recipeSlots.getSlotViews(RecipeIngredientRole.OUTPUT)) {
			ItemStack result = output.getDisplayedItemStack().orElse(ItemStack.EMPTY);
			if (!result.isEmpty()) return Math.max(1, result.getMaxStackSize() / Math.max(1, result.getCount()));
		}
		return 1;
	}

	@Nullable
	public static ItemInfo findCraftable(InventoryTerminalScreen screen, ItemStack stack) {
		InventoryRepoAccessor repo = (InventoryRepoAccessor) (Object) screen.getRepo();
		String id = idOf(stack);
		ItemInfo best = findCraftable(repo, id, stack.getComponentsPatch());
		if (best != null && best.getCraftWarning() == CraftWarning.NONE) return best;
		for (InventoryRepo.RepoEntry entry : entriesOf(repo, id)) {
			ItemInfo info = entry.getInfo();
			if (entry.isFluid() || !info.isCraftable() || info.getCraftWarning() != CraftWarning.NONE) continue;
			if (stack.getComponentsPatch().isEmpty() || stack.getComponentsPatch().equals(info.getComponentsPatch())) return info;
		}
		return best;
	}

	public static long networkCount(InventoryTerminalScreen screen, ItemStack stack) {
		InventoryRepoAccessor repo = (InventoryRepoAccessor) (Object) screen.getRepo();
		DataComponentPatch patch = stack.getComponentsPatch();
		long total = 0;
		for (InventoryRepo.RepoEntry entry : entriesOf(repo, idOf(stack))) {
			if (entry.isFluid()) continue;
			if (patch.isEmpty() || patch.equals(entry.getInfo().getComponentsPatch())) total += entry.getInfo().getCount();
		}
		return total;
	}

	@Nullable
	private static ItemInfo findCraftable(InventoryRepoAccessor repo, String itemId, DataComponentPatch patch) {
		ItemInfo best = null;
		for (InventoryRepo.RepoEntry entry : entriesOf(repo, itemId)) {
			ItemInfo info = entry.getInfo();
			if (entry.isFluid() || !info.isCraftable()) continue;
			if (!patch.isEmpty()) {
				if (patch.equals(info.getComponentsPatch())) return info;
			} else if (best == null || (info.getComponentsPatch().isEmpty() && !best.getComponentsPatch().isEmpty())) {
				best = info;
			}
		}
		return best;
	}

	private static List<InventoryRepo.RepoEntry> entriesOf(InventoryRepoAccessor repo, String itemId) {
		HashSet<Long> serials = repo.nodeworks_jei_integration$getSerialsByItem().get(itemId);
		if (serials == null) return List.of();
		LinkedHashMap<Long, InventoryRepo.RepoEntry> entries = repo.nodeworks_jei_integration$getEntries();
		List<InventoryRepo.RepoEntry> result = new ArrayList<>(serials.size());
		for (Long serial : serials) {
			InventoryRepo.RepoEntry entry = entries.get(serial);
			if (entry != null) result.add(entry);
		}
		return result;
	}

	public static String idOf(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	private static void add(Map<VariantKey, Long> available, ItemStack stack) {
		if (!stack.isEmpty()) add(available, idOf(stack), stack.getComponentsPatch(), stack.getCount());
	}

	private static void add(Map<VariantKey, Long> available, String itemId, DataComponentPatch patch, long count) {
		if (count > 0) available.merge(new VariantKey(itemId, patch), count, Long::sum);
	}

	private static long totalOf(Map<VariantKey, Long> available, String itemId) {
		long total = 0;
		for (Map.Entry<VariantKey, Long> entry : available.entrySet()) {
			if (entry.getKey().itemId().equals(itemId)) total += entry.getValue();
		}
		return total;
	}

	private static boolean take(Map<VariantKey, Long> available, String itemId, DataComponentPatch patch, long need) {
		if (!patch.isEmpty()) {
			VariantKey key = new VariantKey(itemId, patch);
			long have = available.getOrDefault(key, 0L);
			if (have < need) return false;
			available.put(key, have - need);
			return true;
		}
		List<VariantKey> keys = new ArrayList<>();
		long total = 0;
		for (Map.Entry<VariantKey, Long> entry : available.entrySet()) {
			if (entry.getKey().itemId().equals(itemId) && entry.getValue() > 0) {
				keys.add(entry.getKey());
				total += entry.getValue();
			}
		}
		if (total < need) return false;
		keys.sort((a, b) -> Boolean.compare(!a.patch().isEmpty(), !b.patch().isEmpty()));
		long left = need;
		for (VariantKey key : keys) {
			if (left <= 0) break;
			long have = available.get(key);
			long taken = Math.min(have, left);
			available.put(key, have - taken);
			left -= taken;
		}
		return true;
	}
}
