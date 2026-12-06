package jeinw.mixin;

import damien.nodeworks.screen.InventoryRepo;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = InventoryRepo.class, remap = false)
public interface InventoryRepoAccessor {
	@Accessor("entries")
	LinkedHashMap<Long, InventoryRepo.RepoEntry> jeinw$getEntries();

	@Accessor("serialsByItem")
	HashMap<String, HashSet<Long>> jeinw$getSerialsByItem();
}
