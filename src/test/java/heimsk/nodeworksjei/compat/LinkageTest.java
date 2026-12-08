package heimsk.nodeworksjei.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class LinkageTest {
	@BeforeAll
	static void report() {
		System.out.println("Checking against Nodeworks " + Targets.nodeworksVersion() + " and JEI " + Targets.jeiVersion());
	}

	@Test
	void everyNodeworksAndJeiReferenceStillExists() {
		ClassIndex external = Targets.external();
		Set<String> missing = new TreeSet<>();
		Set<String> unknown = new TreeSet<>();
		int checked = 0;

		for (ClassNode node : Targets.own().classes()) {
			String where = node.name;
			checkType(external, Type.getObjectType(node.name), where, missing);
			if (node.superName != null) checkClass(external, node.superName, where, missing);
			for (String parent : node.interfaces) checkClass(external, parent, where, missing);
			for (FieldNode field : node.fields) checkType(external, Type.getType(field.desc), where + "." + field.name, missing);

			for (MethodNode method : node.methods) {
				String at = where + "." + method.name;
				checkDescriptor(external, method.desc, at, missing);
				for (AbstractInsnNode insn : method.instructions) {
					checked += checkInstruction(external, insn, at, missing, unknown);
				}
			}
		}

		System.out.println("Checked " + checked + " references to Nodeworks/JEI members");
		unknown.forEach(u -> System.out.println("  not verifiable (inherited from Minecraft/NeoForge): " + u));
		assertTrue(checked > 0, "No Nodeworks/JEI reference found: the own classes directory is probably wrong");
		if (!missing.isEmpty()) fail("Missing in the target versions:\n  " + String.join("\n  ", missing));
	}

	private static int checkInstruction(ClassIndex external, AbstractInsnNode insn, String at, Set<String> missing, Set<String> unknown) {
		if (insn instanceof MethodInsnNode call) {
			return checkMethod(external, call.owner, call.name, call.desc, at, missing, unknown);
		}
		if (insn instanceof FieldInsnNode access) {
			if (!isExternalOwner(access.owner)) return 0;
			if (!checkClass(external, access.owner, at, missing)) return 1;
			record(external.field(access.owner, access.name, access.desc), "field " + access.owner + "." + access.name + " " + access.desc, at, missing, unknown);
			return 1;
		}
		if (insn instanceof TypeInsnNode type) {
			checkType(external, Type.getObjectType(type.desc), at, missing);
			return 0;
		}
		if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof Type type) {
			checkType(external, type, at, missing);
			return 0;
		}
		if (insn instanceof InvokeDynamicInsnNode indy) {
			int count = 0;
			for (Object arg : indy.bsmArgs) {
				if (arg instanceof Handle handle && handle.getTag() >= Opcodes.H_INVOKEVIRTUAL) {
					count += checkMethod(external, handle.getOwner(), handle.getName(), handle.getDesc(), at, missing, unknown);
				}
			}
			return count;
		}
		return 0;
	}

	private static int checkMethod(ClassIndex external, String owner, String name, String desc, String at, Set<String> missing, Set<String> unknown) {
		checkDescriptor(external, desc, at, missing);
		if (!isExternalOwner(owner)) return 0;
		if (!checkClass(external, owner, at, missing)) return 1;
		String what = "method " + owner + "." + name + desc;
		if (name.equals("<init>")) {
			if (external.declaredMethod(owner, name, desc).isEmpty()) missing.add(what + "  (used in " + at + ")");
			return 1;
		}
		record(external.method(owner, name, desc), what, at, missing, unknown);
		return 1;
	}

	private static void record(ClassIndex.Lookup result, String what, String at, Set<String> missing, Set<String> unknown) {
		if (result == ClassIndex.Lookup.MISSING) missing.add(what + "  (used in " + at + ")");
		if (result == ClassIndex.Lookup.UNKNOWN) unknown.add(what);
	}

	private static void checkDescriptor(ClassIndex external, String desc, String at, Set<String> missing) {
		checkType(external, Type.getReturnType(desc), at, missing);
		for (Type arg : Type.getArgumentTypes(desc)) checkType(external, arg, at, missing);
	}

	private static void checkType(ClassIndex external, Type type, String at, Set<String> missing) {
		Type element = type.getSort() == Type.ARRAY ? type.getElementType() : type;
		if (element.getSort() == Type.OBJECT) checkClass(external, element.getInternalName(), at, missing);
	}

	private static boolean checkClass(ClassIndex external, String internalName, String at, Set<String> missing) {
		if (!Targets.isExternal(internalName)) return true;
		if (external.has(internalName)) return true;
		missing.add("class " + internalName + "  (used in " + at + ")");
		return false;
	}

	private static boolean isExternalOwner(String owner) {
		return !owner.startsWith("[") && Targets.isExternal(owner);
	}

	@Test
	void everyOverriddenNodeworksOrJeiMethodStillExists() {
		ClassIndex external = Targets.external();
		List<String> orphans = new ArrayList<>();
		int checked = 0;
		for (ClassNode node : Targets.own().classes()) {
			List<String> externalParents = new ArrayList<>();
			if (node.superName != null && Targets.isExternal(node.superName)) externalParents.add(node.superName);
			for (String parent : node.interfaces) if (Targets.isExternal(parent)) externalParents.add(parent);
			if (externalParents.isEmpty()) continue;

			for (MethodNode method : node.methods) {
				boolean skip = method.name.startsWith("<")
					|| (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0;
				if (skip) continue;
				int arity = Type.getArgumentTypes(method.desc).length;
				boolean found = false;
				for (String parent : externalParents) {
					if (external.methodByArity(parent, method.name, arity) != ClassIndex.Lookup.MISSING) {
						found = true;
						break;
					}
				}
				checked++;
				if (!found) orphans.add(node.name + "." + method.name + method.desc + " no longer overrides anything in " + externalParents);
			}
		}
		System.out.println("Checked " + checked + " overrides of Nodeworks/JEI methods");
		if (!orphans.isEmpty()) fail("Overrides that would silently stop being called:\n  " + String.join("\n  ", orphans));
	}
}
