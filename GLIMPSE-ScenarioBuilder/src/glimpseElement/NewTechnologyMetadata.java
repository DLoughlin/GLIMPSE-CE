package glimpseElement;

import java.io.StringReader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import glimpseElement.NewTechnologyWidget.CostRow;
import glimpseElement.NewTechnologyWidget.EmissionFactorRow;
import glimpseElement.NewTechnologyWidget.InputRow;
import glimpseElement.NewTechnologyWidget.SecondaryOutputRow;
import glimpseElement.NewTechnologyWidget.TechnologySpec;

/** Versioned dialog settings stored in a leading XML comment, ignored by GCAM. */
public final class NewTechnologyMetadata {
    public static final String MARKER = "GLIMPSE NewTechnologyWidget metadata";
    private static final String HEADER = "########## Scenario Component Metadata ##########";

    private NewTechnologyMetadata() { }

    public static String encode(TechnologySpec s) throws Exception {
        Properties p = new Properties();
        p.setProperty("version", "4");
        put(p, "globalDb", s.globalDb);
        put(p, "endUse", s.endUse);
        put(p, "inputMetric", NewTechnologyWidget.getInputMetric(s));
        put(p, "subsectorExists", s.subsectorExists);
        put(p, "includeCo2", s.includeCo2);
        put(p, "vintaged", s.vintaged);
        put(p, "sectorName", s.sectorName);
        put(p, "subsectorName", s.subsectorName);
        put(p, "techName", s.techName);
        put(p, "primaryOutput", s.primaryOutput);
        put(p, "outputUnits", s.outputUnits);
        put(p, "nonEnergyInputName", s.nonEnergyInputName);
        put(p, "firstAvailYear", s.firstAvailYear);
        put(p, "startYear", s.startYear);
        put(p, "endYear", s.endYear);
        put(p, "startShareWeight", s.startShareWeight);
        put(p, "endShareWeight", s.endShareWeight);
        put(p, "interpolationFunction", s.interpolationFunction);
        put(p, "lifetime", s.lifetime);
        put(p, "halfLife", s.halfLife);
        put(p, "steepness", s.steepness);
        put(p, "sectorClass", s.sectorClass);
        put(p, "technologyClass", s.technologyClass);
        NewTechnologyWidget.StructureSettings structure = NewTechnologyWidget.getStructureSettings(s);
        put(p, "technologyFamily", structure.family());
        put(p, "intermittent", structure.intermittentRequested());
        put(p, "valueFactor", structure.valueFactorRequested());
        put(p, "overrideTechnologyClass", s.overrideTechnologyClass);
        put(p, "transportService", s.transportService);
        put(p, "capitalCost", s.capitalCost);
        put(p, "resourceInput", s.resourceInput);
        put(p, "regionalInputMarket", s.regionalInputMarket);
        for (String key : performanceKeys()) put(p, "performance." + key, s.performance.get(key));
        List<String> regions = s.selectedRegions == null ? List.of() : s.selectedRegions;
        List<Integer> years = s.historicalYears == null ? List.of()
                : s.historicalYears.stream().filter(java.util.Objects::nonNull).toList();
        put(p, "regions.count", regions.size());
        for (int i = 0; i < regions.size(); i++) put(p, "regions." + i, regions.get(i));
        put(p, "years.count", years.size());
        for (int i = 0; i < years.size(); i++) put(p, "years." + i, years.get(i));
        put(p, "inputs.count", s.inputRows.size());
        for (int i = 0; i < s.inputRows.size(); i++) {
            InputRow r = s.inputRows.get(i);
            put(p, "inputs." + i + ".year", r.getYear());
            put(p, "inputs." + i + ".name", r.getName());
            put(p, "inputs." + i + ".value", r.getValue());
        }
        put(p, "costs.count", s.costRows.size());
        for (int i = 0; i < s.costRows.size(); i++) {
            CostRow r = s.costRows.get(i);
            put(p, "costs." + i + ".year", r.getYear());
            put(p, "costs." + i + ".cost", r.getCost());
            put(p, "costs." + i + ".fixed", r.getOmFixed());
            put(p, "costs." + i + ".variable", r.getOmVar());
        }
        put(p, "emissions.count", s.emissionRows.size());
        for (int i = 0; i < s.emissionRows.size(); i++) {
            EmissionFactorRow r = s.emissionRows.get(i);
            put(p, "emissions." + i + ".year", r.getYear());
            put(p, "emissions." + i + ".name", r.getPollutantName());
            put(p, "emissions." + i + ".value", r.getEmissionValue());
        }
        put(p, "outputs.count", s.secondaryOutputRows.size());
        for (int i = 0; i < s.secondaryOutputRows.size(); i++) {
            SecondaryOutputRow r = s.secondaryOutputRows.get(i);
            put(p, "outputs." + i + ".year", r.getYear());
            put(p, "outputs." + i + ".name", r.getOutputName());
            put(p, "outputs." + i + ".ratio", r.getOutputRatio());
        }
        StringBuilder text = new StringBuilder("\n" + HEADER + "\n#" + MARKER + " v4\n"
                + "#Scenario component type: New Technology\n");
        for (String key : new TreeSet<>(p.stringPropertyNames())) {
            if (!key.contains(".") && !key.equals("version")) {
                String value = p.getProperty(key);
                if (value.isEmpty() && OPTIONAL_EMPTY_KEYS.contains(key)) continue;
                text.append('#').append(label(key)).append(": ").append(escape(value)).append('\n');
            }
        }
        for (String key : performanceKeys()) {
            String value = p.getProperty("performance." + key);
            if (!value.isEmpty()) {
                text.append("#Performance ").append(key).append(": ")
                        .append(escape(value)).append('\n');
            }
        }
        appendRows(text, p, "regions", "Regions", "");
        appendRows(text, p, "years", "Historical years", "");
        appendRows(text, p, "inputs", "Input data (Year, Name, Value)", ".year", ".name", ".value");
        appendRows(text, p, "costs", "Cost data (Year, Cost, OM-fixed, OM-var)", ".year", ".cost", ".fixed", ".variable");
        appendRows(text, p, "emissions", "Emission data (Year, Pollutant, Value)", ".year", ".name", ".value");
        appendRows(text, p, "outputs", "Secondary output data (Year, Name, Ratio)", ".year", ".name", ".ratio");
        return text.append("#################################################\n").toString();
    }

    private static String label(String key) {
        return switch (key) {
            case "globalDb" -> "Global technology database";
            case "endUse" -> "End-use technology";
            case "includeCo2" -> "Include CO2";
            case "firstAvailYear" -> "First available year";
            default -> Character.toUpperCase(key.charAt(0)) + key.substring(1).replaceAll("([A-Z])", " $1").toLowerCase(java.util.Locale.ROOT);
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
                if (++i == value.length()) throw new IllegalArgumentException("Incomplete metadata escape.");
                char next = value.charAt(i);
                field.append(next == 'n' ? '\n' : next == 'r' ? '\r' : next);
            } else if (c == ',') {
                // Delimiters are written as ' , '; remove only that formatting space.
                if (field.length() > 0 && field.charAt(field.length() - 1) == ' ') field.setLength(field.length() - 1);
                result.add(field.toString());
                field.setLength(0);
                if (i + 1 < value.length() && value.charAt(i + 1) == ' ') i++;
            } else field.append(c);
        }
        result.add(field.toString());
        return result;
    }

    private static void appendRows(StringBuilder text, Properties p, String group, String label, String... suffixes) {
        int n = count(p, group);
        if (n == 0) return;
        if (suffixes.length == 1) {
            List<String> values = new ArrayList<>();
            for (int i = 0; i < n; i++) values.add(escape(get(p, group + "." + i)));
            text.append('#').append(label).append(": ").append(String.join(" , ", values)).append('\n');
        } else for (int i = 0; i < n; i++) {
            List<String> values = new ArrayList<>();
            for (String suffix : suffixes) values.add(escape(get(p, group + "." + i + suffix)));
            text.append('#').append(label).append(": ").append(String.join(" , ", values)).append('\n');
        }
    }

    private static Properties readReadable(String comment, List<String> warnings) {
        Properties p = new Properties();
        p.setProperty("version", "4");
        Map<String, String> keys = new LinkedHashMap<>();
        for (String key : List.of("globalDb", "endUse", "inputMetric", "subsectorExists", "includeCo2", "vintaged",
                "sectorName", "subsectorName", "techName", "primaryOutput", "outputUnits", "nonEnergyInputName",
                "firstAvailYear", "startYear", "endYear", "startShareWeight", "endShareWeight", "interpolationFunction",
                "lifetime", "halfLife", "steepness", "sectorClass", "technologyClass", "capitalCost", "resourceInput", "regionalInputMarket",
                "technologyFamily", "intermittent", "valueFactor", "overrideTechnologyClass", "transportService"))
            keys.put(label(key), key);
        for (String key : performanceKeys()) keys.put("Performance " + key, "performance." + key);
        Map<String, String[]> rows = new LinkedHashMap<>();
        rows.put("Regions", new String[] { "regions", "" });
        rows.put("Historical years", new String[] { "years", "" });
        rows.put("Input data (Year, Name, Value)", new String[] { "inputs", ".year", ".name", ".value" });
        rows.put("Input data (Name, Value)", new String[] { "inputs", ".name", ".value" });
        rows.put("Cost data (Year, Cost, OM-fixed, OM-var)", new String[] { "costs", ".year", ".cost", ".fixed", ".variable" });
        rows.put("Emission data (Year, Pollutant, Value)", new String[] { "emissions", ".year", ".name", ".value" });
        rows.put("Secondary output data (Year, Name, Ratio)", new String[] { "outputs", ".year", ".name", ".ratio" });
        for (String[] row : rows.values()) put(p, row[0] + ".count", 0);
        for (String line : comment.split("\\R")) {
            int colon = line.indexOf(':');
            if (!line.startsWith("#") || colon < 0) continue;
            String name = line.substring(1, colon);
            String raw = line.substring(colon + 1);
            if (raw.startsWith(" ")) raw = raw.substring(1);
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
                } else put(p, keys.get(name), values.get(0));
            } else if (rows.containsKey(name)) {
                String[] row = rows.get(name);
                int index = count(p, row[0]);
                if (row.length == 2) {
                    if (!raw.isEmpty()) for (String value : values) put(p, row[0] + "." + index++, value);
                } else {
                    if (values.size() < row.length - 1) {
                        warnings.add("Skipped incomplete metadata row: " + name + ".");
                        continue;
                    }
                    if (values.size() > row.length - 1) warnings.add("Ignored extra columns in metadata row: " + name + ".");
                    for (int i = 1; i < row.length; i++) put(p, row[0] + "." + index + row[i], values.get(i - 1));
                    index++;
                }
                put(p, row[0] + ".count", index);
            } else if (!"Scenario component type".equals(name)) {
                warnings.add("Ignored unrecognized metadata setting: " + name + ".");
            }
        }
        return p;
    }

    /** Returns null for ordinary XML; restores recognizable metadata using defaults where needed. */
    public static TechnologySpec decode(String xml) throws Exception {
        return decode(xml, new ArrayList<>());
    }

    /** Adds recovery/version warnings to the supplied list for presentation by the caller. */
    public static TechnologySpec decode(String xml, List<String> warnings) throws Exception {
        int start = xml.indexOf("<!--");
        while (start >= 0) {
            int end = xml.indexOf("-->", start + 4);
            if (end < 0) throw new IllegalArgumentException("Unclosed XML comment.");
            String comment = xml.substring(start + 4, end);
            if (comment.trim().startsWith("#" + MARKER)
                    || (comment.trim().startsWith(HEADER) && comment.contains("#" + MARKER))) return read(comment, warnings);
            start = xml.indexOf("<!--", end + 3);
        }
        return null;
    }

    private static TechnologySpec read(String comment, List<String> warnings) throws Exception {
        boolean currentVersion = comment.lines().anyMatch(line -> line.trim().equals("#" + MARKER + " v4"));
        if (!currentVersion) warnings.add("Metadata version differs from the current version (v4), or is missing. Recognizable settings were loaded on a best-effort basis.");
        Properties p = comment.trim().startsWith(HEADER) || comment.lines().anyMatch(line -> line.startsWith("#Tech name:"))
                ? readReadable(comment, warnings) : readProperties(comment, warnings);
        TechnologySpec s = new TechnologySpec();
        // Seed only scalar settings, leaving absent table rows absent rather than inventing data.
        Properties defaults = readReadable(encode(s), new ArrayList<>());
        for (String key : OPTIONAL_EMPTY_KEYS) put(defaults, key, "");
        for (String key : performanceKeys()) put(defaults, "performance." + key, "");
        for (String key : defaults.stringPropertyNames()) {
            if (key.endsWith(".count") || List.of("version", "inputMetric", "technologyFamily", "intermittent",
                    "valueFactor", "overrideTechnologyClass", "transportService").contains(key)) continue;
            if (!p.containsKey(key)) {
                boolean omittedEmpty = key.startsWith("performance.") || OPTIONAL_EMPTY_KEYS.contains(key);
                if (!omittedEmpty) {
                    warnings.add("Missing setting " + labelForWarning(key) + "; used the dialog default.");
                }
                put(p, key, defaults.getProperty(key));
            }
        }
        for (String key : List.of("globalDb", "endUse", "subsectorExists", "includeCo2", "vintaged",
                "capitalCost", "resourceInput", "regionalInputMarket")) {
            if (!List.of("true", "false").contains(get(p, key))) {
                warnings.add("Invalid setting " + label(key) + "; used the dialog default.");
                put(p, key, defaults.getProperty(key));
            }
        }
        for (String key : List.of("firstAvailYear", "startYear", "endYear")) {
            try {
                integer(p, key);
            } catch (NumberFormatException ex) {
                warnings.add("Invalid setting " + label(key) + "; used the dialog default.");
                put(p, key, defaults.getProperty(key));
            }
        }
        s.globalDb = bool(p, "globalDb");
        s.endUse = bool(p, "endUse");
        String metric = p.getProperty("inputMetric", "").trim();
        if (!List.of("efficiency", "coefficient").contains(metric)) {
            metric = s.endUse ? "efficiency" : "coefficient";
            warnings.add("Missing or invalid Input metric; inferred " + metric + " from Technology Type.");
        }
        s.inputMetric = metric;
        s.subsectorExists = bool(p, "subsectorExists");
        s.includeCo2 = bool(p, "includeCo2");
        s.vintaged = bool(p, "vintaged");
        s.sectorName = get(p, "sectorName");
        s.subsectorName = get(p, "subsectorName");
        s.techName = get(p, "techName");
        s.primaryOutput = get(p, "primaryOutput");
        s.outputUnits = get(p, "outputUnits");
        s.nonEnergyInputName = get(p, "nonEnergyInputName");
        s.firstAvailYear = integer(p, "firstAvailYear");
        s.startYear = integer(p, "startYear");
        s.endYear = integer(p, "endYear");
        s.startShareWeight = get(p, "startShareWeight");
        s.endShareWeight = get(p, "endShareWeight");
        s.interpolationFunction = get(p, "interpolationFunction");
        s.lifetime = get(p, "lifetime");
        s.halfLife = get(p, "halfLife");
        s.steepness = get(p, "steepness");
        s.sectorClass = get(p, "sectorClass");
        s.technologyClass = get(p, "technologyClass");
        s.capitalCost = bool(p, "capitalCost");
        s.resourceInput = bool(p, "resourceInput");
        s.regionalInputMarket = bool(p, "regionalInputMarket");
        for (String key : performanceKeys()) s.performance.put(key, get(p, "performance." + key));
        NewTechnologyWidget.StructureSettings inferred = NewTechnologyWidget.getStructureSettings(s);
        String family = p.getProperty("technologyFamily", "");
        if (!List.of(NewTechnologyWidget.FAMILY_GENERAL, NewTechnologyWidget.FAMILY_ELECTRICITY,
                NewTechnologyWidget.FAMILY_TRANSPORTATION).contains(family)) {
            family = inferred.family();
            warnings.add("Missing or invalid Technology family; inferred " + family + " from saved GCAM settings.");
        }
        s.technologyFamily = family;
        s.intermittent = recoverBoolean(p, "intermittent", inferred.intermittentRequested(), warnings);
        s.valueFactor = recoverBoolean(p, "valueFactor", inferred.valueFactorRequested(), warnings);
        s.overrideTechnologyClass = recoverBoolean(p, "overrideTechnologyClass", false, warnings);
        String service = p.getProperty("transportService", "");
        if (!List.of("Freight", "Passenger").contains(service)) {
            service = "Freight";
            warnings.add("Missing or invalid Transport service; used Freight. Review transport units if applicable.");
        }
        s.transportService = service;
        for (int i : rowIndices(p, "regions", warnings)) s.selectedRegions.add(p.getProperty("regions." + i, ""));
        for (int i : rowIndices(p, "years", warnings)) {
            try {
                s.historicalYears.add(integer(p, "years." + i));
            } catch (IllegalArgumentException ex) {
                warnings.add("Skipped invalid model year in metadata row " + (i + 1) + ".");
            }
        }
        for (int i : rowIndices(p, "inputs", warnings)) {
            String k = "inputs." + i;
            String year = p.getProperty(k + ".year");
            if (year == null) {
                year = String.valueOf(s.firstAvailYear);
                warnings.add("Input row " + (i + 1) + " has no year; used First Available Year (" + year + ").");
            }
            s.inputRows.add(new InputRow(year, rowValue(p, k + ".name", warnings), rowValue(p, k + ".value", warnings)));
        }
        for (int i : rowIndices(p, "costs", warnings)) {
            String k = "costs." + i;
            s.costRows.add(new CostRow(rowValue(p, k + ".year", warnings), rowValue(p, k + ".cost", warnings),
                    p.getProperty(k + ".fixed", ""), p.getProperty(k + ".variable", "")));
        }
        for (int i : rowIndices(p, "emissions", warnings)) {
            String k = "emissions." + i;
            s.emissionRows.add(new EmissionFactorRow(rowValue(p, k + ".year", warnings),
                    rowValue(p, k + ".name", warnings), rowValue(p, k + ".value", warnings)));
        }
        for (int i : rowIndices(p, "outputs", warnings)) {
            String k = "outputs." + i;
            s.secondaryOutputRows.add(new SecondaryOutputRow(rowValue(p, k + ".year", warnings),
                    rowValue(p, k + ".name", warnings), rowValue(p, k + ".ratio", warnings)));
        }
        return s;
    }

    private static boolean recoverBoolean(Properties p, String key, boolean fallback, List<String> warnings) {
        String value = p.getProperty(key, "");
        if (List.of("true", "false").contains(value)) return Boolean.parseBoolean(value);
        warnings.add("Missing or invalid " + label(key) + "; used " + fallback + ".");
        return fallback;
    }

    private static String labelForWarning(String key) {
        return key.startsWith("performance.") ? key : label(key);
    }

    private static String rowValue(Properties p, String key, List<String> warnings) {
        if (!p.containsKey(key)) warnings.add("Missing table field " + key + "; left blank for review.");
        return p.getProperty(key, "");
    }

    private static TreeSet<Integer> rowIndices(Properties p, String group, List<String> warnings) {
        TreeSet<Integer> indices = new TreeSet<>();
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith(group + ".") || key.equals(group + ".count")) continue;
            String index = key.substring(group.length() + 1).split("\\.", 2)[0];
            try {
                int i = Integer.parseInt(index);
                if (i < 0 || i >= 100000) throw new NumberFormatException();
                indices.add(i);
            } catch (NumberFormatException ex) {
                warnings.add("Ignored invalid table index: " + key + ".");
            }
        }
        if (p.containsKey(group + ".count")) {
            try {
                if (count(p, group) != indices.size()) warnings.add("Table count differs from available " + group + " rows; loaded available rows.");
            } catch (IllegalArgumentException ex) {
                warnings.add("Invalid " + group + " table count; loaded available rows.");
            }
        }
        return indices;
    }

    private static Properties readProperties(String comment, List<String> warnings) {
        Properties p = new Properties();
        boolean encoded = comment.lines().anyMatch(line -> line.trim().equals("#" + MARKER + " v2"));
        for (String line : comment.split("\\R")) {
            if (line.trim().isEmpty() || line.trim().startsWith("#")) continue;
            for (String entry : encoded ? line.trim().split("\\s+") : new String[] { line }) {
                try {
                    Properties parsed = new Properties();
                    if (encoded) {
                        int separator = entry.indexOf('=');
                        if (separator <= 0) throw new IllegalArgumentException();
                        put(parsed, entry.substring(0, separator), URLDecoder.decode(entry.substring(separator + 1), StandardCharsets.UTF_8));
                    } else parsed.load(new StringReader(entry));
                    for (String key : parsed.stringPropertyNames()) {
                        if (p.containsKey(key)) warnings.add("Ignored duplicate setting: " + key + "; kept the first value.");
                        else put(p, key, parsed.getProperty(key));
                    }
                } catch (Exception ex) {
                    warnings.add("Skipped unreadable property entry in technology metadata.");
                }
            }
        }
        return p;
    }

    private static void put(Properties p, String key, Object value) {
        p.setProperty(key, value == null ? "" : value.toString());
    }

    private static final List<String> OPTIONAL_EMPTY_KEYS = List.of(
            "sectorName", "subsectorName", "techName", "primaryOutput", "outputUnits");

    private static List<String> performanceKeys() {
        return List.of("loadFactor", "capacity-factor", "electric-sector-name", "trial-market-name",
                "electric-sector-market", "value-factor-intercept", "value-factor-slope", "interest-rate", "payback-years");
    }

    private static String get(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Missing technology setting: " + key);
        return value;
    }

    private static int integer(Properties p, String key) { return Integer.parseInt(get(p, key)); }

    private static boolean bool(Properties p, String key) {
        String value = get(p, key);
        if (!"true".equals(value) && !"false".equals(value)) throw new IllegalArgumentException("Invalid setting: " + key);
        return Boolean.parseBoolean(value);
    }

    private static int count(Properties p, String key) {
        int n = integer(p, key + ".count");
        if (n < 0 || n > 100000) throw new IllegalArgumentException("Invalid row count: " + key);
        return n;
    }
}