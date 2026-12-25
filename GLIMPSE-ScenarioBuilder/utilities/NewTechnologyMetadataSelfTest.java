import glimpseElement.NewTechnologyMetadata;
import glimpseElement.NewTechnologyWidget;
import glimpseElement.NewTechnologyWidget.*;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.xml.sax.InputSource;

/** Run with the ScenarioBuilder and JavaFX classes on the classpath. */
public class NewTechnologyMetadataSelfTest {
    public static void main(String[] args) throws Exception {
        for (boolean global : new boolean[] { true, false }) {
            TechnologySpec s = new TechnologySpec();
            s.globalDb = global;
            s.endUse = true;
            s.subsectorExists = false;
            s.includeCo2 = true;
            s.vintaged = false;
            s.sectorName = "electricity";
            s.subsectorName = "solar => PV";
            s.techName = "PV --- advanced <&> 雪, custom: 50%";
            s.primaryOutput = "electricity";
            s.outputUnits = "EJ";
            s.nonEnergyInputName = "cost -- custom";
            s.firstAvailYear = 2030;
            s.startYear = 2035;
            s.endYear = 2060;
            s.startShareWeight = "0.25";
            s.endShareWeight = "";
            s.interpolationFunction = "fixed";
            s.lifetime = "45";
            s.halfLife = "22.5";
            s.steepness = "0.3";
            s.selectedRegions = List.of("CA", "DC");
            s.historicalYears = List.of(1975, 1990, 2020, 2025);
            s.inputRows.add(new InputRow("2030", "solar\\custom\tvalue\nline --", "0.9"));
            s.inputRows.add(new InputRow("2045", "solar\\custom\tvalue\nline --", "1.2"));
            s.inputRows.add(new InputRow("2030", "electricity", "1.1"));
            s.costRows.add(new CostRow("2030", "12.5", "", "0.3"));
            s.costRows.add(new CostRow("2050", "9", "1", ""));
            s.emissionRows.add(new EmissionFactorRow("2035", "NOx", "0.02"));
            s.secondaryOutputRows.add(new SecondaryOutputRow("2040", "heat & steam", "0.1"));

            String comment = NewTechnologyMetadata.encode(s);
            check(!comment.contains("--"), "Unsafe XML comment");
            String xml = NewTechnologyWidget.generateXml(s);
            int marker = xml.indexOf(NewTechnologyMetadata.MARKER);
            check(marker > xml.indexOf("<?xml") && marker < xml.indexOf("<scenario>"), "Metadata must precede scenario");
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            List<String> warnings = new ArrayList<>();
            TechnologySpec restored = NewTechnologyMetadata.decode(xml, warnings);
            check(warnings.isEmpty(), "Current metadata unexpectedly warned: " + warnings);
            check(restored != null, "Metadata not detected");
            check(comment.equals(NewTechnologyMetadata.encode(restored)), "Settings changed on round trip");
            check(comment.contains("########## Scenario Component Metadata ##########"), "Missing readable header");
            check(comment.contains("#Tech name: PV"), "Missing readable setting label");
            check(comment.contains("#Cost data (Year, Cost, OM-fixed, OM-var): 2030 , 12.5 ,  , 0.3"), "Cost row not readable");
            check(restored.techName.equals(s.techName), "Special characters changed");
            check(restored.inputRows.get(0).getName().equals(s.inputRows.get(0).getName()), "Escaped input changed");
            check(restored.inputRows.get(1).getYear().equals("2045"), "Input year changed");
            check(comment.contains("#Input data (Year, Name, Value): 2030 , electricity , 1.1"), "Input row not readable");
            for (int version : new int[] { 1, 2, 3, 99 }) {
                TechnologySpec recovered = expectRecovery("<!--" + comment.replace(" v4\n", " v" + version + "\n") + "-->");
                check(comment.equals(NewTechnologyMetadata.encode(recovered)), "Version mismatch lost known settings");
            }
            TechnologySpec recovered = expectRecovery("<!--" + comment.replace("#Sector class: supplysector\n", "") + "-->");
            check(recovered.techName.equals(s.techName) && recovered.sectorClass.equals("supplysector"), "Missing scalar lost settings/default");
            recovered = expectRecovery("<!--" + comment.replace("#Input data (Year, Name, Value): 2030 , electricity , 1.1",
                    "#Input data (Year, Name, Value): electricity , 1.1") + "-->");
            check(recovered.inputRows.size() == 2 && recovered.costRows.size() == 2, "Incomplete row lost other rows");
            recovered = expectRecovery("<!--" + comment.replace("#Input data (Year, Name, Value): 2030 , electricity , 1.1",
                    "#Input data (Name, Value): electricity , 1.1") + "-->");
            check(recovered.inputRows.size() == 3 && recovered.inputRows.get(2).getYear().equals("2030"), "Older input row not recovered");
            check(comment.equals(NewTechnologyMetadata.encode(NewTechnologyMetadata.decode("<!--"
                    + comment.replace("\n", "\r\n") + "-->"))), "CRLF metadata changed");
            check(restored.inputRows.size() == 3 && restored.costRows.size() == 2, "Lost table rows");
            check(restored.selectedRegions.equals(s.selectedRegions), "Lost regions");
            NewTechnologyWidget.generateXml(restored);
            checkNesting(s, "solar", "PV", "subsector");
            s.subsectorName = "renewables => solar => PV";
            s.subsectorExists = true;
            checkNesting(s, "renewables", "PV", "subsector");
            s.technologyClass = "tranTechnology";
            s.performance.put("loadFactor", "1");
            checkNesting(s, "renewables", "PV", "tranSubsector");
        }
        check(NewTechnologyMetadata.decode("<?xml version=\"1.0\"?><scenario><!-- ordinary comment --></scenario>") == null,
                "Ordinary XML incorrectly detected");
        expectRecovery("<!--#" + NewTechnologyMetadata.MARKER + "\nversion=99\n-->");
        expectRecovery("<!--#" + NewTechnologyMetadata.MARKER + "\nversion=1\n-->");
        expectRecovery("<!--#" + NewTechnologyMetadata.MARKER + " v2\nversion=2 version=2\n-->");
        TechnologySpec legacy = expectRecovery("<!--#" + NewTechnologyMetadata.MARKER + " v2\n"
                + "version=2 techName=%ZZ sectorName=electricity\ntechName=PV+advanced firstAvailYear=2035\n"
                + "inputs.count=999999 inputs.3.name=solar inputs.3.value=0.9\n-->");
        check(legacy.techName.equals("PV advanced") && legacy.sectorName.equals("electricity"), "Damaged property lost later properties");
        check(legacy.inputRows.size() == 1 && legacy.inputRows.get(0).getYear().equals("2035"), "Legacy row/default year lost");
        legacy = expectRecovery("<!--#" + NewTechnologyMetadata.MARKER + "\nversion=1\ntechName=PV\\u0020advanced\n"
                + "firstAvailYear=bad\nincludeCo2=bad\ncosts.4.year=2030\ncosts.4.cost=12.5\nyears.0=bad\nyears.1=2021\n-->");
        check(legacy.techName.equals("PV advanced") && legacy.firstAvailYear == 2025 && !legacy.includeCo2, "Scalar defaults/recovery failed");
        check(legacy.costRows.size() == 1 && legacy.costRows.get(0).getCost().equals("12.5"), "Missing count lost table data");
        check(legacy.historicalYears.equals(List.of(2021)), "Invalid model year lost valid years");
        expectInvalid("<!--#" + NewTechnologyMetadata.MARKER + " v4\n");
        TechnologySpec nullable = new TechnologySpec();
        nullable.selectedRegions = null;
        nullable.historicalYears = null;
        TechnologySpec restored = NewTechnologyMetadata.decode(NewTechnologyWidget.generateXml(nullable));
        check(restored.selectedRegions.isEmpty() && restored.historicalYears.isEmpty(), "Nullable lists not handled");
        String comment = NewTechnologyMetadata.encode(nullable);
        check(!comment.contains("#Performance ") && !comment.contains("#Tech name:")
                && !comment.contains("#Regions:") && !comment.contains("#Historical years:"),
                "Empty metadata lines should be omitted");
        restored = expectRecovery("<!--" + comment.replace("#Vintaged: true\n",
                "#Vintaged: true\n#Tech name: broken\\\n#Sector name: electricity\n#Sector name: ignored\n#Future option: value\n") + "-->");
        check(restored.techName.equals("") && restored.sectorName.equals("electricity"), "Malformed escape or duplicate lost readable data");
        for (boolean endUse : new boolean[] { false, true }) {
            TechnologySpec spec = new TechnologySpec();
            spec.endUse = endUse;
            String inferred = endUse ? "efficiency" : "coefficient";
            String text = NewTechnologyMetadata.encode(spec);
            restored = expectRecovery("<!--" + text.replace("#Input metric: " + inferred + "\n", "") + "-->");
            check(restored.inputMetric.equals(inferred) && restored.endUse == endUse, "Missing metric fallback changed technology type");
            restored = expectRecovery("<!--" + text.replace("#Input metric: " + inferred, "#Input metric: unknown") + "-->");
            check(restored.inputMetric.equals(inferred), "Invalid metric fallback failed");
            spec.inputMetric = endUse ? "coefficient" : "efficiency";
            List<String> warnings = new ArrayList<>();
            restored = NewTechnologyMetadata.decode("<!--" + NewTechnologyMetadata.encode(spec) + "-->", warnings);
            check(warnings.isEmpty() && restored.inputMetric.equals(spec.inputMetric) && restored.endUse == endUse,
                    "Explicit metric not restored independently of technology type");
        }
        System.out.println("NewTechnologyMetadataSelfTest: PASS");
    }

    private static void checkNesting(TechnologySpec s, String parent, String leaf, String leafTag) throws Exception {
        var doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
                new InputSource(new StringReader(NewTechnologyWidget.generateXml(s))));
        var xpath = javax.xml.xpath.XPathFactory.newInstance().newXPath();
        String path = "/scenario/world/region/supplysector/nesting-subsector[@name='" + parent + "'][@nocreate='1']";
        if (s.subsectorName.startsWith("renewables")) {
            path += "/nesting-subsector[@name='solar'][@nocreate='1']";
        }
        path += "/" + leafTag + "[@name='" + leaf + "']";
        check("2".equals(xpath.evaluate("count(" + path + ")", doc)), "Incorrect nested regional hierarchy");
        check((s.subsectorExists ? "1" : "").equals(xpath.evaluate("string(" + path + "/@nocreate)", doc)),
                "Incorrect leaf creation flag");
        if (s.globalDb) {
            check(leaf.equals(xpath.evaluate("string(/scenario/world/global-technology-database/location-info/@subsector-name)", doc)),
                    "Global database must use leaf name");
            check("2".equals(xpath.evaluate("count(" + path + "/stub-technology)", doc)), "Missing nested stubs");
        } else {
            check("2".equals(xpath.evaluate("count(" + path + "/" + s.technologyClass + ")", doc)), "Missing nested technologies");
        }
    }

    private static TechnologySpec expectRecovery(String xml) throws Exception {
        List<String> warnings = new ArrayList<>();
        TechnologySpec restored = NewTechnologyMetadata.decode(xml, warnings);
        check(restored != null && !warnings.isEmpty(), "Recovery must return settings and warnings");
        return restored;
    }

    private static void expectInvalid(String xml) throws Exception {
        try {
            NewTechnologyMetadata.decode(xml);
            throw new AssertionError("Invalid metadata accepted");
        } catch (IllegalArgumentException expected) { }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}