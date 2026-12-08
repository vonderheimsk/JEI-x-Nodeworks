package heimsk.nodeworksjei.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

class MixinContractTest {
	private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
	private static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
	private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

	@Test
	void everyMixinTargetFieldAndMethodExists() throws IOException {
		ClassIndex external = Targets.external();
		ClassIndex own = Targets.own();
		List<String> problems = new ArrayList<>();
		List<String> mixins = mixinClasses();
		assertFalse(mixins.isEmpty(), "nodeworks_jei_integration.mixins.json lists no mixin");

		for (String mixinName : mixins) {
			Optional<ClassNode> found = own.get(mixinName);
			if (found.isEmpty()) {
				problems.add(mixinName + ": listed in nodeworks_jei_integration.mixins.json but not compiled");
				continue;
			}
			ClassNode mixin = found.get();
			List<String> targets = targetsOf(mixin);
			if (targets.isEmpty()) problems.add(mixinName + ": no @Mixin target");

			for (String target : targets) {
				if (!external.has(target)) {
					problems.add(mixinName + ": target class " + target + " no longer exists");
					continue;
				}
				for (MethodNode method : mixin.methods) {
					AnnotationNode accessor = annotation(method.visibleAnnotations, method.invisibleAnnotations, ACCESSOR);
					if (accessor != null) checkAccessor(external, mixinName, target, method, accessor, problems);
					AnnotationNode inject = annotation(method.visibleAnnotations, method.invisibleAnnotations, INJECT);
					if (inject != null) checkInject(external, mixinName, target, inject, problems);
				}
			}
		}
		if (!problems.isEmpty()) fail("Mixin contracts broken:\n  " + String.join("\n  ", problems));
	}

	private static void checkAccessor(ClassIndex external, String mixin, String target, MethodNode method, AnnotationNode accessor, List<String> problems) {
		String fieldName = (String) value(accessor, "value");
		if (fieldName == null || fieldName.isEmpty()) {
			problems.add(mixin + "." + method.name + ": @Accessor needs an explicit field name");
			return;
		}
		Optional<FieldNode> field = external.declaredField(target, fieldName);
		if (field.isEmpty()) {
			problems.add(mixin + "." + method.name + ": field " + target + "." + fieldName + " no longer exists");
			return;
		}
		Type[] args = Type.getArgumentTypes(method.desc);
		String expected = args.length == 1 ? args[0].getDescriptor() : Type.getReturnType(method.desc).getDescriptor();
		if (!field.get().desc.equals(expected)) {
			problems.add(mixin + "." + method.name + ": field " + target + "." + fieldName + " changed type from " + expected + " to " + field.get().desc);
		}
	}

	@SuppressWarnings("unchecked")
	private static void checkInject(ClassIndex external, String mixin, String target, AnnotationNode inject, List<String> problems) {
		List<String> selectors = (List<String>) value(inject, "method");
		if (selectors == null) return;
		for (String selector : selectors) {
			int paren = selector.indexOf('(');
			String name = paren < 0 ? selector : selector.substring(0, paren);
			String desc = paren < 0 ? null : selector.substring(paren);
			if (external.declaredMethod(target, name, desc).isEmpty()) {
				problems.add(mixin + ": injected method " + target + "." + selector + " no longer exists");
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static List<String> targetsOf(ClassNode mixin) {
		AnnotationNode annotation = annotation(mixin.visibleAnnotations, mixin.invisibleAnnotations, MIXIN);
		List<String> targets = new ArrayList<>();
		if (annotation == null) return targets;
		List<Type> types = (List<Type>) value(annotation, "value");
		if (types != null) types.forEach(t -> targets.add(t.getInternalName()));
		List<String> names = (List<String>) value(annotation, "targets");
		if (names != null) names.forEach(n -> targets.add(n.replace('.', '/')));
		return targets;
	}

	private static List<String> mixinClasses() throws IOException {
		String json = Files.readString(Targets.resources().resolve("nodeworks_jei_integration.mixins.json"));
		Matcher pkg = Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
		String prefix = pkg.find() ? pkg.group(1).replace('.', '/') + "/" : "";
		List<String> result = new ArrayList<>();
		Matcher lists = Pattern.compile("\"(?:mixins|client|server)\"\\s*:\\s*\\[([^\\]]*)]").matcher(json);
		while (lists.find()) {
			Matcher names = Pattern.compile("\"([^\"]+)\"").matcher(lists.group(1));
			while (names.find()) result.add(prefix + names.group(1).replace('.', '/'));
		}
		return result;
	}

	private static AnnotationNode annotation(List<AnnotationNode> visible, List<AnnotationNode> invisible, String desc) {
		for (List<AnnotationNode> list : List.of(visible == null ? List.<AnnotationNode>of() : visible, invisible == null ? List.<AnnotationNode>of() : invisible)) {
			for (AnnotationNode node : list) if (node.desc.equals(desc)) return node;
		}
		return null;
	}

	private static Object value(AnnotationNode annotation, String key) {
		if (annotation.values == null) return null;
		for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
			if (annotation.values.get(i).equals(key)) return annotation.values.get(i + 1);
		}
		return null;
	}
}
