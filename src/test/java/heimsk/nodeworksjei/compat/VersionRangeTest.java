package heimsk.nodeworksjei.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class VersionRangeTest {
	@Test
	void declaredNodeworksRangeAcceptsTheTargetVersion() {
		String version = Targets.nodeworksVersion();
		String range = Targets.required("nodeworks_jei_integration.compat.nodeworksRange");
		assertTrue(inRange(version, range), "Nodeworks " + version + " is outside nodeworks_version_range " + range + ": NeoForge would refuse to load the addon");
	}

	@Test
	void declaredJeiRangeAcceptsTheTargetVersion() {
		String version = Targets.jeiVersion();
		String range = Targets.required("nodeworks_jei_integration.compat.jeiRange");
		assertTrue(inRange(version, range), "JEI " + version + " is outside jei_version_range " + range + ": NeoForge would refuse to load the addon");
	}

	static boolean inRange(String version, String range) {
		String trimmed = range.trim();
		boolean lowInclusive = trimmed.startsWith("[");
		boolean highInclusive = trimmed.endsWith("]");
		String[] bounds = trimmed.substring(1, trimmed.length() - 1).split(",", -1);
		String low = bounds[0].trim();
		String high = bounds.length > 1 ? bounds[1].trim() : low;
		if (!low.isEmpty()) {
			int c = compare(version, low);
			if (c < 0 || (c == 0 && !lowInclusive)) return false;
		}
		if (!high.isEmpty()) {
			int c = compare(version, high);
			if (c > 0 || (c == 0 && !highInclusive)) return false;
		}
		return true;
	}

	static int compare(String a, String b) {
		List<String> left = parts(a);
		List<String> right = parts(b);
		for (int i = 0; i < Math.max(left.size(), right.size()); i++) {
			String x = i < left.size() ? left.get(i) : "0";
			String y = i < right.size() ? right.get(i) : "0";
			int c = x.chars().allMatch(Character::isDigit) && y.chars().allMatch(Character::isDigit)
				? Long.compare(Long.parseLong(x), Long.parseLong(y))
				: x.compareTo(y);
			if (c != 0) return c;
		}
		return 0;
	}

	private static List<String> parts(String version) {
		List<String> result = new ArrayList<>();
		for (String part : version.split("[.\\-+]")) if (!part.isEmpty()) result.add(part);
		return result;
	}
}
