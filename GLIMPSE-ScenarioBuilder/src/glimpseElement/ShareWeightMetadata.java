package glimpseElement;

import glimpseElement.ShareWeightSpecifierWidget.ShareWeightSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

/**
 * Versioned dialog settings for {@link ShareWeightSpecifierWidget} stored in a
 * leading XML comment, ignored by GCAM.
 */
public final class ShareWeightMetadata {
    public static final String MARKER = "GLIMPSE ShareWeightSpecifierWidget metadata";
    private static final String HEADER = "########## Scenario Component Metadata ##########";
    private static final String VERSION = "v1";

    private static final List<String> SCALAR_KEYS = List.of(
            "globalDb", "sectorName", "subsectorName", "techName",
            "startYear", "endYear", "startValue", "endValue",
            "interpolationFunction", "overwritePolicy", "deleteExisting",
            "sectorClass", "technologyClass");

    private static final List<String> OPTIONAL_EMPTY_KEYS = List.of(
            "sectorName", "subsectorName", "techName", "startValue", "endValue");

    private ShareWeightMetadata() {
    }

    public static String encode(ShareWeightSpec s) {
        Properties p = new Properties();
        p.setProperty("version", "1");
        put(p, "globalDb", s.globalDb);
        put(p, "sectorName", s.sectorName);
        put(p, "subsectorName", s.subsectorName);
        put(p, "techName", s.techName);
        put(p, "startYear", s.startYear);
        put(p, "endYear", s.endYear);
        put(p, "startValue", s.startValue);
        put(p, "endValue", s.endValue);
        put(p, "interpolationFunction", s.interpolationFunction);
        put(p, "overwritePolicy", s.overwritePolicy);
        put(p, "deleteExisting", s.deleteExisting);
        put(p, "sectorClass", s.sectorClass);
        put(p, "technologyClass", s.technologyClass);

        List<String> regions = s.regions == null ? List.of() : s.regions;
        put(p, "regions.count", regions.size());
        for (int i = 0; i < regions.size(); i++) {
            put(p, "regions." + i, regions.get(i));
        }

        StringBuilder text = new StringBuilder("\n" + HEADER + "\n#" + MARKER + " " + VERSION + "\n"
                + "#Scenario component type: Tech Share Weight\n");
        for (String key : new TreeSet<>(p.stringPropertyNames())) {
            if (!key.contains(".") && !key.equals("version")) {
                String value = p.getProperty(key);
                if (value.isEmpty() && OPTIONAL_EMPTY_KEYS.contains(key)) {
                    continue;
                }
                text.append('#').append(label(key)).append(": ").append(escape(value)).append('\n');
            }
        }
        if (!regions.isEmpty()) {
            List<String> escaped = new ArrayList<>();
            for (String region : regions) {
                escaped.add(escape(region == null ? "" : region));
            }
            text.append("#Regions: ").append(String.join(" , ", escaped)).append('\n');
        }
        return text.append("#################################################\n").toString();
    }

    /** Returns null for ordinary XML; restores recognizable metadata using defaults where needed. */
    public static ShareWeightSpec decode(String xml) {
        return decode(xml, new ArrayList<>());
    }

    /** Adds recovery/version warnings to the supplied list for presentation by the caller. */
    public static ShareWeightSpec decode(String xml, List<String> warnings) {
        if (xml == null) {
            return null;
        }
        int start = xml.indexOf("<!--");
        while (start >= 0) {
            int end = xml.indexOf("-->", start + 4);
            if (end < 0) {
                throw new IllegalArgumentException("Unclosed XML comment.");
            }
            String comment = xml.substring(start + 4, end);
            if (comment.trim().startsWith("#" + MARKER)
                    || (comment.trim().startsWith(HEADER) && comment.contains("#" + MARKER))) {
                return read(comment, warnings);
            }
            start = xml.indexOf("<!--", end + 3);
        }
        return null;
    }

    private static ShareWeightSpec read(String comment, List<String> warnings) {
        boolean currentVersion = comment.lines().anyMatch(line -> line.trim().equals("#" + MARKER + " " + VERSION));
        if (!currentVersion) {
            warnings.add("Metadata version differs from the current version (" + VERSION
                    + "), or is missing. Recognizable settings were loaded on a best-effort basis.");
        }
        Properties p = readReadable(comment, warnings);
        ShareWeightSpec s = new ShareWeightSpec();
        Properties defaults = readReadable(encode(s), new ArrayList<>());
        for (String key : OPTIONAL_EMPTY_KEYS) {
            put(defaults, key, "");
        }

        for (String key : SCALAR_KEYS) {
            if (!p.containsKey(key)) {
                if (!OPTIONAL_EMPTY_KEYS.contains(key)) {
                    warnings.add("Missing setting " + label(key) + "; used the dialog default.");
                }
                put(p, key, defaults.getProperty(key, ""));
            }
        }

        s.globalDb = recoverBoolean(p, "globalDb", s.globalDb, warnings);
        s.deleteExisting = recoverBoolean(p, "deleteExisting", s.deleteExisting, warnings);
        s.sectorName = p.getProperty("sectorName", "");
        s.subsectorName = p.getProperty("subsectorName", "");
        s.techName = p.getProperty("techName", "");
        s.startYear = recoverIntString(p, "startYear", s.startYear, warnings);
        s.endYear = recoverIntString(p, "endYear", s.endYear, warnings);
        s.startValue = p.getProperty("startValue", "");
        s.endValue = p.getProperty("endValue", "");
        s.interpolationFunction = p.getProperty("interpolationFunction", s.interpolationFunction);
        String policy = p.getProperty("overwritePolicy", s.overwritePolicy).trim();
        if (!List.of("ALWAYS", "NEVER", "INTERPOLATED").contains(policy)) {
            warnings.add("Invalid setting Overwrite policy; used ALWAYS.");
            policy = "ALWAYS";
        }
        s.overwritePolicy = policy;
        s.sectorClass = p.getProperty("sectorClass", s.sectorClass);
        s.technologyClass = p.getProperty("technologyClass", s.technologyClass);

        for (int i : rowIndices(p, "regions", warnings)) {
            String region = p.getProperty("regions." + i, "");
            if (!region.isEmpty()) {
                s.regions.add(region);
            }
        }
        return s;
    }

    private static Properties readReadable(String comment, List<String> warnings) {
        Properties p = new Properties();
        Map<String, String> keys = new LinkedHashMap<>();
        for (String key : SCALAR_KEYS) {
            keys.put(label(key), key);
        }
        put(p, "regions.count", 0);

        for (String line : comment.split("\\R")) {
            int colon = line.indexOf(':');
            if (!line.startsWith("#") || colon < 0) {
                continue;
            }
            String name = line.substring(1, colon);
            String raw = line.substring(colon + 1);
            if (raw.startsWith(" ")) {
                raw = raw.substring(1);
            }
            List<String> values;
            try {
                values = fields(raw);
            } catch (IllegalArgumentException ex) {
                warnings.add("Skipped unreadable metadata entry: " + name + ".");
                continue;
            }
            if (keys.containsKey(name)) {
                if (values.size() != 1) {
                    warnings.add("Skipped malformed setting: " + name + ".");
                } else if (p.containsKey(keys.get(name))) {
                    warnings.add("Ignored duplicate setting: " + name + "; kept the first value.");
                } else {
                    put(p, keys.get(name), values.get(0));
                }
            } else if ("Regions".equals(name)) {
                int index = count(p, "regions");
                if (!raw.isEmpty()) {
                    for (String value : values) {
                        put(p, "regions." + index++, value);
                    }
                }
                put(p, "regions.count", index);
            } else if (!"Scenario component type".equals(name)) {
                warnings.add("Ignored unrecognized metadata setting: " + name + ".");
            }
        }
        return p;
    }

    private static boolean recoverBoolean(Properties p, String key, boolean fallback, List<String> warnings) {
        String value = p.getProperty(key, "");
        if ("true".equals(value) || "false".equals(value)) {
            return Boolean.parseBoolean(value);
        }
        warnings.add("Invalid setting " + label(key) + "; used the dialog default (" + fallback + ").");
        return fallback;
    }

    private static String recoverIntString(Properties p, String key, String fallback, List<String> warnings) {
        String value = p.getProperty(key, "").trim();
        try {
            Integer.parseInt(value);
            return value;
        } catch (NumberFormatException ex) {
            warnings.add("Invalid setting " + label(key) + "; used the dialog default (" + fallback + ").");
            return fallback;
        }
    }

    private static String label(String key) {
        return switch (key) {
            case "globalDb" -> "Global technology database";
            default -> Character.toUpperCase(key.charAt(0))
                    + key.substring(1).replaceAll("([A-Z])", " $1").toLowerCase(Locale.ROOT);
        };
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n")
                .replace(",", "\\,").replaceAll("(?<=-)-", "\\\\-");
    }

    private static List<String> fields(String value) {
        List<String> result = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') {
                if (++i == value.length()) {
                    throw new IllegalArgumentException("Incomplete metadata escape.");
                }
                char next = value.charAt(i);
                field.append(next == 'n' ? '\n' : next == 'r' ? '\r' : next);
            } else if (c == ',') {
                if (field.length() > 0 && field.charAt(field.length() - 1) == ' ') {
                    field.setLength(field.length() - 1);
                }
                result.add(field.toString());
                field.setLength(0);
                if (i + 1 < value.length() && value.charAt(i + 1) == ' ') {
                    i++;
                }
            } else {
                field.append(c);
            }
        }
        result.add(field.toString());
        return result;
    }

    private static TreeSet<Integer> rowIndices(Properties p, String group, List<String> warnings) {
        TreeSet<Integer> indices = new TreeSet<>();
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith(group + ".") || key.equals(group + ".count")) {
                continue;
            }
            String index = key.substring(group.length() + 1).split("\\.", 2)[0];
            try {
                int i = Integer.parseInt(index);
                if (i < 0 || i >= 100000) {
                    throw new NumberFormatException();
                }
                indices.add(i);
            } catch (NumberFormatException ex) {
                warnings.add("Ignored invalid table index: " + key + ".");
            }
        }
        return indices;
    }

    private static void put(Properties p, String key, Object value) {
        p.setProperty(key, value == null ? "" : value.toString());
    }

    private static int count(Properties p, String key) {
        int n = Integer.parseInt(p.getProperty(key + ".count", "0"));
        if (n < 0 || n > 100000) {
            throw new IllegalArgumentException("Invalid row count: " + key);
        }
        return n;
    }
}
