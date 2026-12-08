package heimsk.nodeworksjei.compat;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Targets {
	static final String NODEWORKS_PREFIX = "damien/nodeworks/";
	static final String JEI_PREFIX = "mezz/jei/";

	private static ClassIndex nodeworks;
	private static ClassIndex jei;
	private static ClassIndex external;
	private static ClassIndex own;

	private Targets() {
	}

	static synchronized ClassIndex nodeworks() {
		if (nodeworks == null) nodeworks = ClassIndex.of(paths("nodeworks_jei_integration.compat.nodeworks"));
		return nodeworks;
	}

	static synchronized ClassIndex jei() {
		if (jei == null) jei = ClassIndex.of(paths("nodeworks_jei_integration.compat.jei"));
		return jei;
	}

	static synchronized ClassIndex external() {
		if (external == null) {
			List<Path> all = new ArrayList<>(paths("nodeworks_jei_integration.compat.nodeworks"));
			all.addAll(paths("nodeworks_jei_integration.compat.jei"));
			external = ClassIndex.of(all);
		}
		return external;
	}

	static synchronized ClassIndex own() {
		if (own == null) own = ClassIndex.of(paths("nodeworks_jei_integration.compat.own"));
		return own;
	}

	static Path resources() {
		return Path.of(required("nodeworks_jei_integration.compat.resources"));
	}

	static boolean isExternal(String internalName) {
		return internalName.startsWith(NODEWORKS_PREFIX) || internalName.startsWith(JEI_PREFIX);
	}

	static String nodeworksVersion() {
		return modVersion(nodeworks(), "nodeworks");
	}

	static String jeiVersion() {
		return modVersion(jei(), "jei");
	}

	private static String modVersion(ClassIndex index, String modId) {
		String toml = index.textFile("META-INF/neoforge.mods.toml").orElse("");
		Matcher mod = Pattern.compile("modId\\s*=\\s*\"" + Pattern.quote(modId) + "\"").matcher(toml);
		if (!mod.find()) return "?";
		Matcher version = Pattern.compile("version\\s*=\\s*\"([^\"]+)\"").matcher(toml);
		return version.find(mod.end()) ? version.group(1) : "?";
	}

	static String required(String property) {
		String value = System.getProperty(property);
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("System property " + property + " is missing: run the tests through Gradle (gradlew test)");
		}
		return value;
	}

	private static List<Path> paths(String property) {
		List<Path> result = new ArrayList<>();
		for (String part : required(property).split(File.pathSeparator)) {
			if (part.isBlank()) continue;
			Path path = Path.of(part);
			if (Files.exists(path)) result.add(path);
		}
		if (result.isEmpty()) throw new IllegalStateException("No files for " + property);
		return result;
	}
}
