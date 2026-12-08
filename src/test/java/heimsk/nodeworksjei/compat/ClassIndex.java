package heimsk.nodeworksjei.compat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

final class ClassIndex {
	enum Lookup { FOUND, MISSING, UNKNOWN }

	private final Map<String, ClassNode> classes = new HashMap<>();
	private final Map<String, String> textFiles = new HashMap<>();

	static ClassIndex of(Collection<Path> roots) {
		ClassIndex index = new ClassIndex();
		for (Path root : roots) index.add(root);
		return index;
	}

	private void add(Path root) {
		try {
			if (Files.isDirectory(root)) {
				try (Stream<Path> files = Files.walk(root)) {
					for (Path file : (Iterable<Path>) files::iterator) {
						if (file.toString().endsWith(".class")) {
							try (InputStream in = Files.newInputStream(file)) {
								put(in);
							}
						}
					}
				}
				return;
			}
			try (ZipFile zip = new ZipFile(root.toFile())) {
				for (ZipEntry entry : java.util.Collections.list(zip.entries())) {
					if (entry.getName().endsWith(".class") && !entry.getName().startsWith("META-INF/")) {
						try (InputStream in = zip.getInputStream(entry)) {
							put(in);
						}
					} else if (entry.getName().endsWith(".toml")) {
						try (InputStream in = zip.getInputStream(entry)) {
							textFiles.putIfAbsent(entry.getName(), new String(in.readAllBytes()));
						}
					}
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot read " + root, e);
		}
	}

	private void put(InputStream in) throws IOException {
		ClassNode node = new ClassNode();
		new ClassReader(in).accept(node, ClassReader.SKIP_FRAMES);
		classes.putIfAbsent(node.name, node);
	}

	Collection<ClassNode> classes() {
		return classes.values();
	}

	boolean has(String internalName) {
		return classes.containsKey(internalName);
	}

	Optional<ClassNode> get(String internalName) {
		return Optional.ofNullable(classes.get(internalName));
	}

	Optional<String> textFile(String path) {
		return Optional.ofNullable(textFiles.get(path));
	}

	Optional<MethodNode> declaredMethod(String owner, String name, String desc) {
		return get(owner).flatMap(node -> node.methods.stream()
			.filter(m -> m.name.equals(name) && (desc == null || m.desc.equals(desc)))
			.findFirst());
	}

	Optional<FieldNode> declaredField(String owner, String name) {
		return get(owner).flatMap(node -> node.fields.stream().filter(f -> f.name.equals(name)).findFirst());
	}

	Lookup method(String owner, String name, String desc) {
		return walk(owner,
			node -> node.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.equals(desc)),
			type -> reflectMethod(type, name, desc));
	}

	Lookup methodByArity(String owner, String name, int arity) {
		return walk(owner,
			node -> node.methods.stream().anyMatch(m -> m.name.equals(name) && Type.getArgumentTypes(m.desc).length == arity),
			type -> {
				for (Method m : type.getDeclaredMethods()) {
					if (m.getName().equals(name) && m.getParameterCount() == arity) return true;
				}
				return false;
			});
	}

	Lookup field(String owner, String name, String desc) {
		return walk(owner,
			node -> node.fields.stream().anyMatch(f -> f.name.equals(name) && f.desc.equals(desc)),
			type -> {
				for (Field f : type.getDeclaredFields()) {
					if (f.getName().equals(name) && Type.getDescriptor(f.getType()).equals(desc)) return true;
				}
				return false;
			});
	}

	private interface ReflectCheck {
		boolean test(Class<?> type) throws Throwable;
	}

	private Lookup walk(String start, Predicate<ClassNode> declares, ReflectCheck reflect) {
		Deque<String> queue = new ArrayDeque<>();
		Set<String> seen = new HashSet<>();
		queue.add(start);
		boolean unknown = false;
		while (!queue.isEmpty()) {
			String name = queue.poll();
			if (!seen.add(name)) continue;
			ClassNode node = classes.get(name);
			if (node != null) {
				if (declares.test(node)) return Lookup.FOUND;
				if (node.superName != null) queue.add(node.superName);
				queue.addAll(node.interfaces);
				continue;
			}
			Lookup outside = reflectLookup(name, reflect);
			if (outside == Lookup.FOUND) return Lookup.FOUND;
			if (outside == Lookup.UNKNOWN) unknown = true;
		}
		return unknown ? Lookup.UNKNOWN : Lookup.MISSING;
	}

	private static Lookup reflectLookup(String internalName, ReflectCheck check) {
		Class<?> type;
		try {
			type = Class.forName(internalName.replace('/', '.'), false, ClassIndex.class.getClassLoader());
		} catch (Throwable notOnClasspath) {
			return Lookup.UNKNOWN;
		}
		try {
			Deque<Class<?>> queue = new ArrayDeque<>();
			Set<Class<?>> seen = new HashSet<>();
			queue.add(type);
			while (!queue.isEmpty()) {
				Class<?> current = queue.poll();
				if (!seen.add(current)) continue;
				if (check.test(current)) return Lookup.FOUND;
				if (current.getSuperclass() != null) queue.add(current.getSuperclass());
				queue.addAll(java.util.List.of(current.getInterfaces()));
			}
			return internalName.startsWith("java/") ? Lookup.MISSING : Lookup.UNKNOWN;
		} catch (Throwable unresolvable) {
			return Lookup.UNKNOWN;
		}
	}

	private static boolean reflectMethod(Class<?> type, String name, String desc) {
		if (name.equals("<init>")) {
			for (Constructor<?> c : type.getDeclaredConstructors()) {
				if (Type.getConstructorDescriptor(c).equals(desc)) return true;
			}
			return false;
		}
		for (Method m : type.getDeclaredMethods()) {
			if (m.getName().equals(name) && Type.getMethodDescriptor(m).equals(desc)) return true;
		}
		return false;
	}
}
