/*
 * LEGAL NOTICE
 * This computer software was prepared by US EPA.
 * THE GOVERNMENT MAKES NO WARRANTY, EXPRESS OR IMPLIED, OR ASSUMES ANY
 * LIABILITY FOR THE USE OF THIS SOFTWARE. This notice including this
 * sentence must appear on any copies of this computer software.
 *
 * EXPORT CONTROL
 * User agrees that the Software will not be shipped, transferred or
 * exported into any country or used in any manner prohibited by the
 * United States Export Administration Act or any other applicable
 * export laws, restrictions or regulations (collectively the "Export Laws").
 * Export of the Software may require some form of license or other
 * authority from the U.S. Government, and failure to obtain such
 * export control license may result in criminal liability under
 * U.S. laws. In addition, if the Software is identified as export controlled
 * items under the Export Laws, User represents and warrants that User
 * is not a citizen, or otherwise located within, an embargoed nation
 * (including without limitation Iran, Syria, Sudan, Cuba, and North Korea)
 *     and that User is not otherwise prohibited
 * under the Export Laws from receiving the Software.
 *
 * SUPPORT
 * GLIMPSE-CE is a derivative of the open-source USEPA GLIMPSE software.
 * For the GLIMPSE project, GCAM development, data processing, and support for
 * policy implementations has been led by Dr. Steven J. Smith of PNNL, via Interagency
 * Agreements 89-92423101 and 89-92549601. Contributors from PNNL include
 * Maridee Weber, Catherine Ledna, Gokul Iyer, Page Kyle, Marshall Wise, Matthew
 * Binsted, and Pralit Patel.
 * The lead GLIMPSE & GLIMPSE-CE developer is Dr. Dan Loughlin (formerly USEPA).
 * Contributors include Tai Wu (USEPA), Farid Alborzi (ORISE), and Aaron Parks and
 * Yadong Xu of ARA through the EPA Environmental Modeling and Visualization
 * Laboratory contract.
 *
 */
package glimpseElement;

import glimpseBuilder.XMLModifier;
import glimpseUtil.FileChooserPlus;
import glimpseUtil.GLIMPSEFiles;
import glimpseUtil.GLIMPSEStyles;
import glimpseUtil.GLIMPSEUtils;
import glimpseUtil.GLIMPSEVariables;
import glimpseUtil.UtilsDialogs;
import gui.Client;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckBoxTreeItem;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Dialog for creating and editing GCAM policy target runner XML files
 * ({@code <policy-target-runner>}), referenced by {@code policy-target-file}
 * when {@code find-path} is set to {@code 1}.
 */
public class TargetFinderSetupWidget {

    private static final double INITIAL_DIALOG_WIDTH = 1080;
    private static final double INITIAL_DIALOG_HEIGHT = 740;
    private static final double MIN_DIALOG_WIDTH = 760;
    private static final double MIN_DIALOG_HEIGHT = 540;
    private static final String WINDOW_PREF_KEY_PREFIX = "target.finder.setup.window";
    private static final String BASE_WINDOW_TITLE = "Target Finder Setup";

    private static final String TARGET_CONCENTRATION = "concentration";
    private static final String TARGET_FORCING = "forcing";
    private static final String TARGET_STABILIZATION = "stabilization";
    private static final String TARGET_KYOTO_FORCING = "kyoto-forcing";
    private static final String TARGET_RCP_FORCING = "rcp-forcing";
    private static final String TARGET_TEMPERATURE = "temperature";
    private static final String TARGET_CUMULATIVE_EMISSIONS = "cumulative-emissions";

    private static final List<String> TARGET_TYPES = Arrays.asList(
            TARGET_CONCENTRATION,
            TARGET_FORCING,
            TARGET_STABILIZATION,
            TARGET_KYOTO_FORCING,
            TARGET_RCP_FORCING,
            TARGET_TEMPERATURE,
            TARGET_CUMULATIVE_EMISSIONS);

    private static final String MODE_STABILIZATION = "stabilization";
    private static final String MODE_OVERSHOOT = "overshoot";

    private static final List<String> PATH_MODES = Arrays.asList(
            MODE_STABILIZATION,
            MODE_OVERSHOOT);

    private static final List<String> COMMON_TAX_NAMES = Arrays.asList(
            "CO2",
            "CO2_LTG",
            "GHG");

    private static final String MARKET_CO2 = "CO2";
    private static final String MARKET_GHG = "GHG";
    private static final String MARKET_CUSTOM = "Custom";
    private static final List<String> MARKET_TYPES = Arrays.asList(
            MARKET_CO2,
            MARKET_GHG,
            MARKET_CUSTOM);

    private static final List<String> GCAM_GLOBAL_REGIONS = Arrays.asList(
            "USA", "Canada", "EU-15", "Europe_Non_EU", "European Free Trade Association",
            "Japan", "Australia_NZ", "Central Asia", "Russia", "China",
            "Middle East", "Africa_Eastern", "Africa_Northern", "Africa_Southern",
            "Africa_Western", "South Africa", "Brazil", "Central America and Caribbean",
            "Mexico", "South America_Northern", "South America_Southern", "Argentina",
            "Colombia", "Indonesia", "Pakistan", "South Asia", "Southeast Asia",
            "Taiwan", "Ukraine", "EU-12", "South Korea", "India");

    private static final List<String> COMMON_FIRST_TAX_YEARS = Arrays.asList(
            "2020", "2025", "2030", "2035", "2040", "2045", "2050",
            "2055", "2060", "2065", "2070", "2075", "2080", "2085", "2090", "2095", "2100");

    private static final List<String> COMMON_FORWARD_LOOK = Arrays.asList(
            "0", "1", "2", "3", "4", "5");

    private static final Map<String, String> TARGET_TYPE_DESCRIPTIONS = buildTargetTypeDescriptions();
    private static final Map<String, String> TARGET_VALUE_HINTS = buildTargetValueHints();

    private final GLIMPSEVariables vars = GLIMPSEVariables.getInstance();
    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();
    private final GLIMPSEStyles styles = GLIMPSEStyles.getInstance();
    private final GLIMPSEUtils utils = GLIMPSEUtils.getInstance();

    private final Label loadedFileLabel = new Label("Loaded file: (new unsaved file)");
    private final Label savedPathLabel = new Label("Last saved: --");
    private final Label statusLabel = new Label("Status: ready");
    private final Label validationLabel = new Label("Validation: --");

    private PaneForCountryStateTree regionTreePane;
    private final Label regionModeLabel = new Label();
    private final Label regionCountLabel = new Label("Selected: 0 region(s)");

    private final TextField runnerNameField = new TextField();
    private final ChoiceBox<String> marketTypeChoice = new ChoiceBox<>();
    private final ComboBox<String> taxNameCombo = new ComboBox<>();
    private final CheckBox includeMarketDefCheck = new CheckBox("Generate companion market definition XML");
    private final ChoiceBox<String> targetTypeChoice = new ChoiceBox<>();
    private final Label targetTypeHintLabel = new Label();
    private final TextField targetValueField = new TextField();
    private final Label targetValueHintLabel = new Label();
    private final TextField targetToleranceField = new TextField();
    private final TextField pathDiscountRateField = new TextField();
    private final TextField maxIterationsField = new TextField();
    private final ComboBox<String> firstTaxYearCombo = new ComboBox<>();
    private final TextField initialTaxGuessField = new TextField();
    private final ComboBox<String> forwardLookCombo = new ComboBox<>();
    private final ChoiceBox<String> pathModeChoice = new ChoiceBox<>();
    private final TextField overshootYearField = new TextField();
    private final TextField maxTaxField = new TextField();
    private final CheckBox includeCommentsCheck = new CheckBox("Include descriptive XML comments");

    private final TextArea warningsArea = new TextArea();
    private final TextArea previewArea = new TextArea();
    private final TextArea marketPreviewArea = new TextArea();
    private Tab marketDefTab;
    private final List<TitledPane> sectionPanes = new ArrayList<>();

    private Stage stage;
    private File currentFile;
    private boolean dirty = false;
    private boolean updatingUi = false;
    private String lastSavedDisplay = "--";

    public void createAndShow() {
        createAndShow(null);
    }

    public void createAndShow(File initialFile) {
        stage = new Stage();
        stage.setTitle(BASE_WINDOW_TITLE);
        try {
            Window owner = UtilsDialogs.getPrimaryOwnerWindow();
            if (owner != null) {
                stage.initOwner(owner);
            }
            stage.initModality(Modality.NONE);
        } catch (Exception ignored) {
            stage.initModality(Modality.NONE);
        }

        BorderPane root = buildRoot();
        applyAppFontStyle(root);

        Scene scene = new Scene(root, INITIAL_DIALOG_WIDTH, INITIAL_DIALOG_HEIGHT);
        gui.ScenarioBuilder.applyModernTheme(scene);
        stage.setScene(scene);
        Client.registerSceneForRuntimeFontSize(scene);
        stage.setMinWidth(MIN_DIALOG_WIDTH);
        stage.setMinHeight(MIN_DIALOG_HEIGHT);
        Client.applyPersistedDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT,
                INITIAL_DIALOG_WIDTH, INITIAL_DIALOG_HEIGHT);

        stage.setOnCloseRequest(e -> {
            if (!confirmDiscardIfDirty("Close Target Finder Setup and discard unsaved changes?")) {
                e.consume();
            }
        });
        stage.setOnHidden(e -> Client.persistDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT));

        if (initialFile != null && initialFile.isFile()) {
            loadFromFile(initialFile);
        } else {
            applyDefaultValues();
        }

        stage.show();
    }

    private BorderPane buildRoot() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));
        root.setTop(buildHeader());
        root.setCenter(buildMainArea());
        root.setBottom(buildFooter());
        return root;
    }

    private VBox buildHeader() {
        Button openButton = new Button("Open");
        Button resetButton = new Button("Reset Defaults");
        Button editRawButton = new Button("Open in Text Editor");
        Button saveButton = new Button("Save");
        Button saveAsButton = new Button("Save As");

        openButton.setOnAction(e -> openPolicyFile());
        resetButton.setOnAction(e -> {
            if (confirmDiscardIfDirty("Reset all fields to default values?")) {
                currentFile = null;
                lastSavedDisplay = "--";
                applyDefaultValues();
            }
        });
        editRawButton.setOnAction(e -> {
            if (currentFile != null && currentFile.isFile()) {
                files.showFileInTextEditor(currentFile.getAbsolutePath());
            } else {
                showInfo("No file saved yet", "Save the target finder XML file first to open it in a text editor.");
            }
        });
        saveButton.setOnAction(e -> saveCurrentFile());
        saveAsButton.setOnAction(e -> saveAsNewFile());

        HBox buttonRow = new HBox(8, openButton, resetButton, editRawButton, saveButton, saveAsButton);
        buttonRow.setAlignment(Pos.CENTER_LEFT);

        HBox statusRow = new HBox(12, statusLabel, validationLabel);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        Label presetLabel = new Label("Preset:");
        presetLabel.setStyle("-fx-font-weight: bold;");
        final String preset2p6Label = "Forcing 2.6 W/m\u00B2 (Overshoot 2100)";
        final String preset3p7Label = "Forcing 3.7 W/m\u00B2";
        final String preset4p5Label = "Forcing 4.5 W/m\u00B2";
        final String preset6p0Label = "Forcing 6.0 W/m\u00B2";
        final String presetCumGhgLabel = "Cumulative GHG Emissions";

        ComboBox<String> presetCombo = new ComboBox<>();
        presetCombo.getItems().addAll(
                preset2p6Label,
                preset3p7Label,
                preset4p5Label,
                preset6p0Label,
                presetCumGhgLabel);
        presetCombo.setPromptText("Select a preset...");
        presetCombo.setMinWidth(260);
        applyTooltip(presetCombo,
                "Loads a starting configuration based on GCAM v8.2 policy examples:\n"
                        + "• Forcing 2.6 W/m² (Overshoot 2100): CO2_LTG, overshoot year 2100, max-tax 9999\n"
                        + "• Forcing 3.7 / 4.5 / 6.0 W/m²: CO2_LTG, stabilization, first tax year 2025\n"
                        + "• Cumulative GHG Emissions: cumulative-emissions on a GHG market with\n"
                        + "  companion GHG market definition XML enabled (adjust target value as needed).");

        presetCombo.setOnAction(e -> {
            String selected = presetCombo.getValue();
            if (selected == null) {
                return;
            }
            if (preset2p6Label.equals(selected)) {
                applyPreset("forcing_2p6", "CO2_LTG", "2.6", "0.05", "0.03", "100",
                        TARGET_FORCING, "2030", "600.0", "1", MODE_OVERSHOOT, "2100", "9999", false);
            } else if (preset3p7Label.equals(selected)) {
                applyPreset("forcing_3p7", "CO2_LTG", "3.7", "0.05", "0.03", "100",
                        TARGET_FORCING, "2025", "5.0", "1", MODE_STABILIZATION, "", "7999", false);
            } else if (preset4p5Label.equals(selected)) {
                applyPreset("forcing_4p5", "CO2_LTG", "4.5", "0.05", "0.03", "100",
                        TARGET_FORCING, "2025", "5.0", "1", MODE_STABILIZATION, "", "7999", false);
            } else if (preset6p0Label.equals(selected)) {
                applyPreset("forcing_6p0", "CO2_LTG", "6.0", "0.05", "0.03", "100",
                        TARGET_FORCING, "2025", "5.0", "1", MODE_STABILIZATION, "", "7999", false);
            } else if (presetCumGhgLabel.equals(selected)) {
                applyPreset("cumulative_ghg", "GHG", "250000", "100", "0.03", "100",
                        TARGET_CUMULATIVE_EMISSIONS, "2025", "25.0", "1", MODE_STABILIZATION, "", "7999", true);
            }
        });

        Button toggleSectionsButton = new Button("+/-");
        toggleSectionsButton.setTooltip(new Tooltip("Expand all sections; collapse all when all are expanded."));
        toggleSectionsButton.setAccessibleText("Expand or collapse all sections");
        toggleSectionsButton.setOnAction(e -> {
            boolean expand = sectionPanes.stream().anyMatch(pane -> !pane.isExpanded());
            sectionPanes.forEach(pane -> pane.setExpanded(expand));
        });

        HBox presetRow = new HBox(8, presetLabel, presetCombo, toggleSectionsButton);
        presetRow.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(6, buttonRow, presetRow, loadedFileLabel, savedPathLabel, statusRow);
        header.setPadding(new Insets(0, 0, 10, 0));
        return header;
    }

    private SplitPane buildMainArea() {
        SplitPane split = new SplitPane(buildFormPane(), buildPreviewPane());
        split.setDividerPositions(0.50);
        return split;
    }

    private ScrollPane buildFormPane() {
        marketTypeChoice.getItems().setAll(MARKET_TYPES);
        marketTypeChoice.setMaxWidth(Double.MAX_VALUE);
        targetTypeChoice.getItems().setAll(TARGET_TYPES);
        pathModeChoice.getItems().setAll(PATH_MODES);

        taxNameCombo.getItems().setAll(COMMON_TAX_NAMES);
        taxNameCombo.setEditable(true);
        taxNameCombo.setMaxWidth(Double.MAX_VALUE);

        firstTaxYearCombo.getItems().setAll(COMMON_FIRST_TAX_YEARS);
        firstTaxYearCombo.setEditable(true);
        firstTaxYearCombo.setMaxWidth(Double.MAX_VALUE);

        forwardLookCombo.getItems().setAll(COMMON_FORWARD_LOOK);
        forwardLookCombo.setEditable(true);
        forwardLookCombo.setMaxWidth(Double.MAX_VALUE);

        targetTypeChoice.setMaxWidth(Double.MAX_VALUE);
        pathModeChoice.setMaxWidth(Double.MAX_VALUE);

        targetTypeHintLabel.setWrapText(true);
        targetTypeHintLabel.setStyle("-fx-text-fill: #555555; -fx-font-size: 0.9em;");
        targetValueHintLabel.setWrapText(true);
        targetValueHintLabel.setStyle("-fx-text-fill: #555555; -fx-font-size: 0.9em;");

        runnerNameField.setPromptText("e.g., forcing_2p6");
        targetValueField.setPromptText("Required numeric target");
        targetToleranceField.setPromptText("Default: 0.01");
        pathDiscountRateField.setPromptText("Default: 0.03");
        maxIterationsField.setPromptText("Default: 100");
        initialTaxGuessField.setPromptText("Default: 5");
        overshootYearField.setPromptText("e.g., 2100 (blank = last model year)");
        maxTaxField.setPromptText("Default: 4999");

        includeCommentsCheck.setSelected(true);
        includeMarketDefCheck.setSelected(false);

        applyTooltip(runnerNameField,
                "Descriptive name attribute on <policy-target-runner>.\n"
                        + "Used for labeling/logging only; it does not set a numeric target.");
        applyTooltip(marketTypeChoice,
                "Selects the policy market basket used by the target finder:\n"
                        + "• CO2: Prices global CO2 emissions directly (market name defaults to CO2).\n"
                        + "• GHG: Prices a multi-gas GHG basket (CO2, CO2_FUG, CH4, N2O, and F-gases)\n"
                        + "  linked via GWP/molecular-weight factors in a companion XML file.\n"
                        + "• Custom: Use a custom or existing market name such as CO2_LTG.");
        applyTooltip(taxNameCombo,
                "GCAM market name whose price is adjusted by the target finder (default: CO2).\n"
                        + "The market must exist in your ScenarioComponents XML files.\n"
                        + "Common values:\n"
                        + "• CO2 — direct global CO2 market\n"
                        + "• GHG — multi-gas basket linked via <linked-ghg-policy>\n"
                        + "• CO2_LTG — GCAM v8.2 long-term CO2 market linked to regional CO2\n"
                        + "  (defined in carbon_tax_0.xml + 2025_target_finder*.xml).");
        applyTooltip(includeMarketDefCheck,
                "Generates a companion <scenario> XML file defining the selected global\n"
                        + "market (<ghgpolicy> and, for GHG/custom linked markets, <linked-ghg-policy>)\n"
                        + "across all 32 GCAM global regions.\n"
                        + "Add the saved file under <ScenarioComponents> in configuration.xml\n"
                        + "if this market is not already defined there.");
        applyTooltip(targetTypeChoice,
                "Climate criterion evaluated by the target finder (default: concentration):\n"
                        + "• concentration: CO2 concentration (or another gas via config string concentration-target-gas).\n"
                        + "• forcing: Total radiative forcing (W/m²).\n"
                        + "• stabilization: Stabilize CO2 (or concentration-target-gas) regardless of level.\n"
                        + "• kyoto-forcing: Radiative forcing from Kyoto GHGs only (W/m²).\n"
                        + "• rcp-forcing: Radiative forcing using the RCP definition (MAGICC only).\n"
                        + "• temperature: Global mean temperature change (°C).\n"
                        + "• cumulative-emissions: Cumulative CO2 emissions (or cumulative-target-gas).");
        applyTooltip(targetValueField,
                "Required numeric target value. No default.\n"
                        + "Units depend on target-type:\n"
                        + "• forcing / kyoto-forcing / rcp-forcing: W/m² (e.g., 2.6, 3.7, 4.5, 6.0)\n"
                        + "• concentration: ppmv (e.g., 450)\n"
                        + "• temperature: °C (e.g., 1.5, 2.0)\n"
                        + "• cumulative-emissions: MtC (or native unit of cumulative-target-gas)");
        applyTooltip(targetToleranceField,
                "Maximum acceptable deviation from <target-value> (default: 0.01).\n"
                        + "Current GCAM forcing examples typically use 0.05 W/m².\n"
                        + "Tighter tolerances improve accuracy but may require more iterations.");
        applyTooltip(pathDiscountRateField,
                "Hotelling discount rate governing policy-price growth over time (default: 0.03).\n"
                        + "At 0.03, the tax rises by ~3% per year in real terms between model periods.");
        applyTooltip(maxIterationsField,
                "Maximum number of attempts allowed to solve any given model period (default: 100).\n"
                        + "Increase this only if the target finder approaches convergence but stops early.");
        applyTooltip(firstTaxYearCombo,
                "First model year in which policy pricing begins (default: 2020).\n"
                        + "In GCAM v8.2 examples, 2025 is common for 3.7–6.0 W/m² and 2030 for 2.6 W/m².\n"
                        + "Note: Must align with a modeled period year.");
        applyTooltip(initialTaxGuessField,
                "Starting tax price tried in the first iteration (default: 5).\n"
                        + "Providing a realistic estimate for stringent targets (e.g., 250–600 for 2.6 W/m²)\n"
                        + "can significantly reduce runtime and iterations.");
        applyTooltip(forwardLookCombo,
                "Number of future model periods skipped for forward-looking behavior (default: 0).\n"
                        + "Setting 1 enables limited look-ahead and is used in GCAM v8.2 forcing examples.\n"
                        + "Higher values can smooth price paths but may take longer to solve.");
        applyTooltip(pathModeChoice,
                "Determines how the target is enforced over time:\n"
                        + "• stabilization: Default. Stabilize at the target once it is reached.\n"
                        + "• overshoot: Permit temporary overshoot before hitting the target in the\n"
                        + "  specified year (then stabilize at the target afterward).");
        applyTooltip(overshootYearField,
                "Optional year attribute on <overshoot year=\"...\"/> (only used in overshoot mode).\n"
                        + "• If specified (e.g., 2100): must hit the target by that year and stay on target after.\n"
                        + "• If blank: emits <overshoot/> and assumes the last model year.");
        applyTooltip(maxTaxField,
                "Upper cap on the tax tested in any given period (default: 4999).\n"
                        + "Prevents extreme prices that cause solver failures.\n"
                        + "If the solved path hits this cap or fails on a stringent target, increase max-tax\n"
                        + "(e.g., 7999 or 9999 as used in GCAM v8.2 forcing examples).");
        applyTooltip(includeCommentsCheck,
                "When checked, writes GCAM's descriptive inline XML comments into the\n"
                        + "generated <policy-target-runner> XML file.");

        installListeners();

        sectionPanes.clear();

        // 1. Target Definition
        GridPane targetGrid = createFormGrid();
        int r = 0;
        targetGrid.add(createFormLabel("Runner Name (name):"), 0, r);
        targetGrid.add(runnerNameField, 1, r++);
        targetGrid.add(createFormLabel("Target Type:"), 0, r);
        targetGrid.add(targetTypeChoice, 1, r++);
        targetGrid.add(new Label(""), 0, r);
        targetGrid.add(targetTypeHintLabel, 1, r++);
        targetGrid.add(createFormLabel("Target Value:"), 0, r);
        targetGrid.add(targetValueField, 1, r++);
        targetGrid.add(new Label(""), 0, r);
        targetGrid.add(targetValueHintLabel, 1, r++);
        targetGrid.add(createFormLabel("Target Tolerance:"), 0, r);
        targetGrid.add(targetToleranceField, 1, r++);

        // 2. Path Behavior
        GridPane pathGrid = createFormGrid();
        r = 0;
        pathGrid.add(createFormLabel("Path Mode:"), 0, r);
        pathGrid.add(pathModeChoice, 1, r++);
        pathGrid.add(createFormLabel("Overshoot Year:"), 0, r);
        pathGrid.add(overshootYearField, 1, r++);
        pathGrid.add(createFormLabel("Path Discount Rate:"), 0, r);
        pathGrid.add(pathDiscountRateField, 1, r++);
        pathGrid.add(createFormLabel("Forward Look (periods):"), 0, r);
        pathGrid.add(forwardLookCombo, 1, r++);

        // 3. Policy Market & Solver
        GridPane marketGrid = createFormGrid();
        r = 0;
        marketGrid.add(createFormLabel("Market Type:"), 0, r);
        marketGrid.add(marketTypeChoice, 1, r++);
        marketGrid.add(createFormLabel("Tax / Market Name:"), 0, r);
        marketGrid.add(taxNameCombo, 1, r++);
        marketGrid.add(includeMarketDefCheck, 0, r++, 2, 1);
        marketGrid.add(createFormLabel("First Tax Year:"), 0, r);
        marketGrid.add(firstTaxYearCombo, 1, r++);
        marketGrid.add(createFormLabel("Initial Tax Guess:"), 0, r);
        marketGrid.add(initialTaxGuessField, 1, r++);
        marketGrid.add(createFormLabel("Max Tax:"), 0, r);
        marketGrid.add(maxTaxField, 1, r++);
        marketGrid.add(createFormLabel("Max Iterations:"), 0, r);
        marketGrid.add(maxIterationsField, 1, r++);

        // 4. Regions
        regionModeLabel.setText(describeGcamRegionMode());
        regionModeLabel.setWrapText(true);
        regionModeLabel.setStyle("-fx-text-fill: #555555; -fx-font-size: 0.9em;");
        regionCountLabel.setStyle("-fx-font-weight: bold;");

        regionTreePane = new PaneForCountryStateTree();
        regionTreePane.setMinHeight(200);
        regionTreePane.setPrefHeight(250);
        TreeView<String> tree = regionTreePane.getTree();
        if (tree != null) {
            regionTreePane.addEventHandlerToAllLeafs(e -> {
                updateRegionCountLabel();
                onFieldChanged();
            });
            TreeItem<String> root = tree.getRoot();
            if (root != null) {
                root.addEventHandler(CheckBoxTreeItem.<String>checkBoxSelectionChangedEvent(), e -> {
                    updateRegionCountLabel();
                    onFieldChanged();
                });
                if (root instanceof CheckBoxTreeItem<String> checkRoot) {
                    checkRoot.setSelected(true);
                }
                root.setExpanded(true);
            }
        }
        updateRegionCountLabel();

        VBox regionSection = new VBox(4, regionModeLabel, regionCountLabel, regionTreePane);
        if (tree != null) {
            applyTooltip(tree,
                    "Select the regions/subregions to include in the companion market definition XML.\n"
                            + "Automatically matches the active GCAM configuration (Global or GCAM-USA).");
        }

        VBox form = new VBox(8,
                wrapSection("1. Target Definition", targetGrid, true),
                wrapSection("2. Path Behavior", pathGrid, true),
                wrapSection("3. Policy Market & Solver", marketGrid, true),
                wrapSection("4. Regions", regionSection, true),
                includeCommentsCheck);
        form.setPadding(new Insets(8));

        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(4));
        ColumnConstraints colLabel = new ColumnConstraints();
        colLabel.setMinWidth(Region.USE_PREF_SIZE);
        colLabel.setPrefWidth(190);
        ColumnConstraints colInput = new ColumnConstraints();
        colInput.setHgrow(Priority.ALWAYS);
        colInput.setMinWidth(180);
        grid.getColumnConstraints().addAll(colLabel, colInput);
        return grid;
    }

    private TitledPane wrapSection(String title, javafx.scene.Node content, boolean expanded) {
        TitledPane pane = new TitledPane(title, content);
        pane.setCollapsible(true);
        pane.setAnimated(false);
        pane.setExpanded(expanded);
        sectionPanes.add(pane);
        return pane;
    }

    private TabPane buildPreviewPane() {
        Label noteLabel = new Label(
                "Note: Point policy-target-file in your GCAM configuration XML to the Target Runner file. "
                        + "It is used only when find-path is set to 1.");
        noteLabel.setWrapText(true);
        noteLabel.setStyle("-fx-text-fill: #444444;");

        warningsArea.setEditable(false);
        warningsArea.setWrapText(true);
        warningsArea.setPrefRowCount(5);

        previewArea.setEditable(false);
        previewArea.setWrapText(false);
        previewArea.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace;");

        Button copyXmlButton = new Button("Copy XML");
        copyXmlButton.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(safe(previewArea.getText()));
            Clipboard.getSystemClipboard().setContent(content);
            statusLabel.setText("Status: Target runner XML copied to clipboard");
            statusLabel.setStyle("-fx-text-fill: #1a7f37;");
        });

        HBox previewHeader = new HBox(8, new Label("XML Preview"), copyXmlButton);
        previewHeader.setAlignment(Pos.CENTER_LEFT);

        VBox targetBox = new VBox(8,
                noteLabel,
                new Separator(),
                new Label("Validation / Warnings"),
                warningsArea,
                previewHeader,
                previewArea);
        targetBox.setPadding(new Insets(10));
        VBox.setVgrow(previewArea, Priority.ALWAYS);

        Tab targetTab = new Tab("Target Runner XML", targetBox);
        targetTab.setClosable(false);

        Label marketNoteLabel = new Label(
                "Note: The market named in <tax-name> must be defined in your GCAM <ScenarioComponents> "
                        + "if it does not already exist. Save this companion file and add it to configuration.xml "
                        + "under <ScenarioComponents>.");
        marketNoteLabel.setWrapText(true);
        marketNoteLabel.setStyle("-fx-text-fill: #444444;");

        marketPreviewArea.setEditable(false);
        marketPreviewArea.setWrapText(false);
        marketPreviewArea.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace;");

        Button saveMarketButton = new Button("Save Market XML...");
        saveMarketButton.setOnAction(e -> saveMarketDefinitionFile());

        Button copyMarketButton = new Button("Copy Market XML");
        copyMarketButton.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(safe(marketPreviewArea.getText()));
            Clipboard.getSystemClipboard().setContent(content);
            statusLabel.setText("Status: Market definition XML copied to clipboard");
            statusLabel.setStyle("-fx-text-fill: #1a7f37;");
        });

        HBox marketActions = new HBox(8, saveMarketButton, copyMarketButton);
        marketActions.setAlignment(Pos.CENTER_LEFT);

        VBox marketBox = new VBox(8,
                marketNoteLabel,
                marketActions,
                marketPreviewArea);
        marketBox.setPadding(new Insets(10));
        VBox.setVgrow(marketPreviewArea, Priority.ALWAYS);

        marketDefTab = new Tab("Market Definition XML", marketBox);
        marketDefTab.setClosable(false);
        marketDefTab.setDisable(true);

        return new TabPane(targetTab, marketDefTab);
    }

    private HBox buildFooter() {
        Button closeButton = new Button("Close");
        closeButton.setCancelButton(true);
        closeButton.setOnAction(e -> {
            if (confirmDiscardIfDirty("Close Target Finder Setup and discard unsaved changes?")) {
                stage.close();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox footer = new HBox(8, spacer, closeButton);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(10, 0, 0, 0));
        return footer;
    }

    private void installListeners() {
        runnerNameField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        marketTypeChoice.valueProperty().addListener((obs, o, n) -> {
            if (updatingUi || n == null) {
                return;
            }
            updatingUi = true;
            try {
                if (MARKET_CO2.equals(n)) {
                    setComboText(taxNameCombo, "CO2");
                } else if (MARKET_GHG.equals(n)) {
                    setComboText(taxNameCombo, "GHG");
                }
            } finally {
                updatingUi = false;
            }
            onFieldChanged();
        });
        taxNameCombo.valueProperty().addListener((obs, o, n) -> {
            syncMarketTypeFromTaxName();
            onFieldChanged();
        });
        taxNameCombo.getEditor().textProperty().addListener((obs, o, n) -> {
            syncMarketTypeFromTaxName();
            onFieldChanged();
        });
        includeMarketDefCheck.selectedProperty().addListener((obs, o, n) -> {
            updateMarketTabState();
            onFieldChanged();
        });
        targetTypeChoice.valueProperty().addListener((obs, o, n) -> {
            updateTargetTypeHints();
            onFieldChanged();
        });
        targetValueField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        targetToleranceField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        pathDiscountRateField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        maxIterationsField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        firstTaxYearCombo.valueProperty().addListener((obs, o, n) -> onFieldChanged());
        firstTaxYearCombo.getEditor().textProperty().addListener((obs, o, n) -> onFieldChanged());
        initialTaxGuessField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        forwardLookCombo.valueProperty().addListener((obs, o, n) -> onFieldChanged());
        forwardLookCombo.getEditor().textProperty().addListener((obs, o, n) -> onFieldChanged());
        pathModeChoice.valueProperty().addListener((obs, o, n) -> {
            updateOvershootState();
            onFieldChanged();
        });
        overshootYearField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        maxTaxField.textProperty().addListener((obs, o, n) -> onFieldChanged());
        includeCommentsCheck.selectedProperty().addListener((obs, o, n) -> onFieldChanged());
    }

    private void syncMarketTypeFromTaxName() {
        if (updatingUi) {
            return;
        }
        String taxName = getComboText(taxNameCombo);
        String targetMarketType;
        if ("CO2".equalsIgnoreCase(taxName)) {
            targetMarketType = MARKET_CO2;
        } else if ("GHG".equalsIgnoreCase(taxName)) {
            targetMarketType = MARKET_GHG;
        } else {
            targetMarketType = MARKET_CUSTOM;
        }
        if (!targetMarketType.equals(marketTypeChoice.getValue())) {
            updatingUi = true;
            try {
                marketTypeChoice.setValue(targetMarketType);
            } finally {
                updatingUi = false;
            }
        }
    }

    private void updateMarketTabState() {
        if (marketDefTab != null) {
            marketDefTab.setDisable(!includeMarketDefCheck.isSelected());
        }
    }

    private void onFieldChanged() {
        if (updatingUi) {
            return;
        }
        dirty = true;
        updateStatusAndPreview();
    }

    private void updateTargetTypeHints() {
        String type = safe(targetTypeChoice.getValue());
        targetTypeHintLabel.setText(TARGET_TYPE_DESCRIPTIONS.getOrDefault(type, ""));
        targetValueHintLabel.setText(TARGET_VALUE_HINTS.getOrDefault(type, ""));
    }

    private void updateOvershootState() {
        boolean isOvershoot = MODE_OVERSHOOT.equals(pathModeChoice.getValue());
        overshootYearField.setDisable(!isOvershoot);
    }

    private void applyDefaultValues() {
        updatingUi = true;
        try {
            runnerNameField.setText("forcing_4p5");
            marketTypeChoice.setValue(MARKET_CUSTOM);
            setComboText(taxNameCombo, "CO2_LTG");
            includeMarketDefCheck.setSelected(false);
            targetTypeChoice.setValue(TARGET_FORCING);
            targetValueField.setText("4.5");
            targetToleranceField.setText("0.05");
            pathDiscountRateField.setText("0.03");
            maxIterationsField.setText("100");
            setComboText(firstTaxYearCombo, "2025");
            initialTaxGuessField.setText("5.0");
            setComboText(forwardLookCombo, "1");
            pathModeChoice.setValue(MODE_STABILIZATION);
            overshootYearField.setText("");
            maxTaxField.setText("7999");
            includeCommentsCheck.setSelected(true);
            updateTargetTypeHints();
            updateOvershootState();
            updateMarketTabState();
        } finally {
            updatingUi = false;
        }
        dirty = false;
        updateStatusAndPreview();
    }

    private void applyPreset(String name, String taxName, String targetValue, String tolerance,
            String discountRate, String maxIterations, String targetType, String firstTaxYear,
            String initialTaxGuess, String forwardLook, String pathMode, String overshootYear,
            String maxTax, boolean includeMarketDef) {
        updatingUi = true;
        try {
            runnerNameField.setText(name);
            setComboText(taxNameCombo, taxName);
            if ("CO2".equalsIgnoreCase(taxName)) {
                marketTypeChoice.setValue(MARKET_CO2);
            } else if ("GHG".equalsIgnoreCase(taxName)) {
                marketTypeChoice.setValue(MARKET_GHG);
            } else {
                marketTypeChoice.setValue(MARKET_CUSTOM);
            }
            includeMarketDefCheck.setSelected(includeMarketDef);
            targetValueField.setText(targetValue);
            targetToleranceField.setText(tolerance);
            pathDiscountRateField.setText(discountRate);
            maxIterationsField.setText(maxIterations);
            targetTypeChoice.setValue(targetType);
            setComboText(firstTaxYearCombo, firstTaxYear);
            initialTaxGuessField.setText(initialTaxGuess);
            setComboText(forwardLookCombo, forwardLook);
            pathModeChoice.setValue(pathMode);
            overshootYearField.setText(overshootYear);
            maxTaxField.setText(maxTax);
            updateTargetTypeHints();
            updateOvershootState();
            updateMarketTabState();
        } finally {
            updatingUi = false;
        }
        dirty = true;
        updateStatusAndPreview();
    }

    private void openPolicyFile() {
        if (!confirmDiscardIfDirty("Open another file and discard unsaved changes?")) {
            return;
        }
        File initialDir = currentFile != null ? currentFile.getParentFile() : resolveDefaultPolicyDir();
        File selected = FileChooserPlus.showOpenDialog(
                stage,
                "Open policy target runner XML",
                initialDir,
                new FileChooser.ExtensionFilter("XML Files", "*.xml"));
        if (selected != null) {
            loadFromFile(selected);
        }
    }

    private void loadFromFile(File file) {
        if (file == null) {
            return;
        }
        Document doc = XMLModifier.openXmlDocument(file);
        if (doc == null || doc.getDocumentElement() == null) {
            showError("Unable to open XML file", "Could not parse: " + file.getAbsolutePath());
            return;
        }

        Element root = doc.getDocumentElement();
        if (!"policy-target-runner".equalsIgnoreCase(root.getTagName())) {
            showError("Unexpected XML root element",
                    "Expected <policy-target-runner>, found <" + root.getTagName() + "> in:\n" + file.getAbsolutePath());
            return;
        }

        updatingUi = true;
        try {
            runnerNameField.setText(readAttr(root, "name"));
            String loadedTaxName = readChildTextOrDefault(root, "tax-name", "CO2");
            setComboText(taxNameCombo, loadedTaxName);
            if ("CO2".equalsIgnoreCase(loadedTaxName)) {
                marketTypeChoice.setValue(MARKET_CO2);
            } else if ("GHG".equalsIgnoreCase(loadedTaxName)) {
                marketTypeChoice.setValue(MARKET_GHG);
            } else {
                marketTypeChoice.setValue(MARKET_CUSTOM);
            }
            targetValueField.setText(readChildText(root, "target-value"));
            targetToleranceField.setText(readChildTextOrDefault(root, "target-tolerance", "0.01"));
            pathDiscountRateField.setText(readChildTextOrDefault(root, "path-discount-rate", "0.03"));
            maxIterationsField.setText(readChildTextOrDefault(root, "max-iterations", "100"));

            String targetType = readChildTextOrDefault(root, "target-type", TARGET_CONCENTRATION);
            if (!TARGET_TYPES.contains(targetType)) {
                targetType = TARGET_CONCENTRATION;
            }
            targetTypeChoice.setValue(targetType);

            setComboText(firstTaxYearCombo, readChildTextOrDefault(root, "first-tax-year", "2020"));
            initialTaxGuessField.setText(readChildTextOrDefault(root, "initial-tax-guess", "5"));
            setComboText(forwardLookCombo, readChildTextOrDefault(root, "forward-look", "0"));

            Element overshootEl = getChildByTagIgnoreCase(root, MODE_OVERSHOOT);
            if (overshootEl != null) {
                pathModeChoice.setValue(MODE_OVERSHOOT);
                overshootYearField.setText(readAttr(overshootEl, "year"));
            } else {
                pathModeChoice.setValue(MODE_STABILIZATION);
                overshootYearField.setText("");
            }

            maxTaxField.setText(readChildTextOrDefault(root, "max-tax", "4999"));
            updateTargetTypeHints();
            updateOvershootState();
        } finally {
            updatingUi = false;
        }

        currentFile = file;
        dirty = false;
        lastSavedDisplay = "--";
        updateStatusAndPreview();
    }

    private void saveCurrentFile() {
        if (currentFile == null) {
            saveAsNewFile();
            return;
        }
        persistToFile(currentFile);
    }

    private void saveAsNewFile() {
        File initialDir = currentFile != null ? currentFile.getParentFile() : resolveDefaultSaveDir();
        String initialName = currentFile != null ? currentFile.getName() : suggestFileName();
        File chosen = FileChooserPlus.showSaveDialog(
                stage,
                "Save policy target runner XML",
                initialDir,
                initialName,
                new FileChooser.ExtensionFilter("XML Files", "*.xml"));
        if (chosen != null) {
            persistToFile(chosen);
        }
    }

    private void persistToFile(File outFile) {
        List<String> issues = validateFields();
        if (!issues.isEmpty()) {
            showError("Cannot save invalid configuration", String.join("\n", issues));
            return;
        }
        try {
            String xmlContent = buildXmlText();
            Files.write(outFile.toPath(), xmlContent.getBytes(StandardCharsets.UTF_8));
            currentFile = outFile;
            dirty = false;
            lastSavedDisplay = outFile.getAbsolutePath() + " @ "
                    + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            updateStatusAndPreview();
        } catch (Exception ex) {
            showError("Unable to save XML file", "Failed to write " + outFile.getAbsolutePath() + ":\n" + ex.getMessage());
        }
    }

    private String suggestFileName() {
        String name = safe(runnerNameField.getText()).trim();
        if (name.isEmpty()) {
            return "policy_target_runner.xml";
        }
        String sanitized = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        return sanitized.toLowerCase().endsWith(".xml") ? sanitized : sanitized + ".xml";
    }

    private void updateStatusAndPreview() {
        List<String> issues = validateFields();
        boolean valid = issues.isEmpty();

        if (valid) {
            validationLabel.setText("Validation: no blocking issues");
            statusLabel.setText("Status: " + (dirty ? "unsaved changes" : "valid"));
            statusLabel.setStyle(dirty ? "-fx-text-fill: #b8860b;" : "-fx-text-fill: #1a7f37;");
        } else {
            validationLabel.setText("Validation: " + issues.size() + " issue(s)");
            statusLabel.setText("Status: invalid");
            statusLabel.setStyle("-fx-text-fill: #b00020;");
        }

        warningsArea.setText(issues.isEmpty() ? "No warnings." : String.join("\n", issues));
        previewArea.setText(buildXmlText());
        if (includeMarketDefCheck.isSelected()) {
            marketPreviewArea.setText(buildMarketDefinitionXmlText());
        } else {
            marketPreviewArea.setText("");
        }
        loadedFileLabel.setText("Loaded file: " + (currentFile == null ? "(new unsaved file)" : currentFile.getAbsolutePath()));
        savedPathLabel.setText("Last saved: " + lastSavedDisplay);
        if (stage != null) {
            stage.setTitle(dirty ? BASE_WINDOW_TITLE + " *" : BASE_WINDOW_TITLE);
        }
    }

    private void saveMarketDefinitionFile() {
        String taxName = getComboText(taxNameCombo);
        if (taxName.isEmpty()) {
            showError("Market name required", "Enter a Tax / Market Name before saving the market definition XML.");
            return;
        }
        File initialDir = currentFile != null ? currentFile.getParentFile() : resolveDefaultSaveDir();
        String sanitized = taxName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String defaultName = sanitized + "_market_definition.xml";
        File chosen = FileChooserPlus.showSaveDialog(
                stage,
                "Save companion market definition XML",
                initialDir,
                defaultName,
                new FileChooser.ExtensionFilter("XML Files", "*.xml"));
        if (chosen == null) {
            return;
        }
        try {
            String content = buildMarketDefinitionXmlText();
            Files.write(chosen.toPath(), content.getBytes(StandardCharsets.UTF_8));
            statusLabel.setText("Status: saved market XML to " + chosen.getName());
            statusLabel.setStyle("-fx-text-fill: #1a7f37;");
        } catch (Exception ex) {
            showError("Unable to save market XML file",
                    "Failed to write " + chosen.getAbsolutePath() + ":\n" + ex.getMessage());
        }
    }

    private String buildMarketDefinitionXmlText() {
        String taxName = getComboText(taxNameCombo);
        if (taxName.isEmpty()) {
            taxName = "CO2";
        }
        String firstTaxYear = getComboText(firstTaxYearCombo);
        if (firstTaxYear.isEmpty()) {
            firstTaxYear = "2020";
        }
        String marketType = safe(marketTypeChoice.getValue());
        boolean isGhg = MARKET_GHG.equals(marketType) || "GHG".equalsIgnoreCase(taxName);
        boolean isDirectCo2 = MARKET_CO2.equals(marketType) && "CO2".equalsIgnoreCase(taxName);
        String scenarioName = taxName + "_market";

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<scenario name=\"").append(escapeXmlAttr(scenarioName)).append("\">\n");
        sb.append("    <world>\n");

        List<String> targetRegions = getSelectedRegions();
        if (targetRegions.isEmpty()) {
            sb.append("        <!-- No regions selected in the Regions tree. Select at least one region. -->\n");
        }
        for (int i = 0; i < targetRegions.size(); i++) {
            String region = targetRegions.get(i);
            sb.append("        <region name=\"").append(escapeXmlAttr(region)).append("\">\n");
            sb.append("            <ghgpolicy name=\"").append(escapeXmlAttr(taxName)).append("\">\n");
            sb.append("                <market>global</market>\n");
            if (i == 0) {
                sb.append("                <fixedTax year=\"").append(escapeXmlAttr(firstTaxYear))
                        .append("\" fillout=\"1\">0</fixedTax>\n");
            }
            sb.append("            </ghgpolicy>\n");

            if (isGhg) {
                appendLinkedGas(sb, "CO2", taxName, "1", "3.666667", "1990$/tC", "MtC");
                appendLinkedGas(sb, "CO2_FUG", taxName, "1", "3.666667", "1990$/tC", "MtC");
                appendLinkedGas(sb, "CH4", taxName, "5.727273", "25", "1990$/tCH4", "TgCH4");
                appendLinkedGas(sb, "CH4_AWB", taxName, "5.727273", "25", "1990$/tCH4", "TgCH4");
                appendLinkedGas(sb, "CH4_AGR", taxName, "5.727273", "25", "1990$/tCH4", "TgCH4");
                appendLinkedGas(sb, "N2O", taxName, "84.545455", "298", "1990$/tN2O", "TgN2O");
                appendLinkedGas(sb, "N2O_AWB", taxName, "84.545455", "298", "1990$/tN2O", "TgN2O");
                appendLinkedGas(sb, "N2O_AGR", taxName, "84.545455", "298", "1990$/tN2O", "TgN2O");
                appendLinkedGas(sb, "C2F6", taxName, "0", "12.2", "1990$/tC2F6", "GgC2F6");
                appendLinkedGas(sb, "CF4", taxName, "0", "7.39", "1990$/tCF4", "GgCF4");
                appendLinkedGas(sb, "HFC125", taxName, "0", "3.5", "1990$/GgHFC125", "GgHFC125");
                appendLinkedGas(sb, "HFC134a", taxName, "0", "1.43", "1990$/GgHFC134a", "GgHFC134a");
                appendLinkedGas(sb, "HFC245fa", taxName, "0", "1.03", "1990$/GgHFC245fa", "GgHFC245fa");
                appendLinkedGas(sb, "SF6", taxName, "0", "22.8", "1990$/tSF6", "GgSF6");
            } else if (!isDirectCo2) {
                appendLinkedGas(sb, "CO2", taxName, "1", "1", "1990$/tC", "MtC");
            }

            sb.append("        </region>\n");
        }

        sb.append("    </world>\n");
        sb.append("</scenario>\n");
        return sb.toString();
    }

    private List<String> getSelectedRegions() {
        List<String> regions = new ArrayList<>();
        if (regionTreePane == null || regionTreePane.getTree() == null) {
            return new ArrayList<>(GCAM_GLOBAL_REGIONS);
        }
        String[] selected = utils.getAllSelectedRegions(regionTreePane.getTree());
        if (selected != null) {
            for (String r : selected) {
                if (r != null && !r.trim().isEmpty()) {
                    regions.add(r.trim());
                }
            }
        }
        return regions;
    }

    private void updateRegionCountLabel() {
        int count = getSelectedRegions().size();
        regionCountLabel.setText("Selected: " + count + (count == 1 ? " region" : " regions"));
    }

    private String describeGcamRegionMode() {
        if (vars.isGcamUSA()) {
            return "GCAM regional mode: GCAM-USA (regions + US states). Applies to the companion Market Definition XML.";
        }
        if (vars.isUseSubregions()) {
            return "GCAM regional mode: Subregions enabled. Applies to the companion Market Definition XML.";
        }
        return "GCAM regional mode: Global (regions). Applies to the companion Market Definition XML.";
    }

    private void appendLinkedGas(StringBuilder sb, String gasName, String linkedPolicy,
            String priceAdjust, String demandAdjust, String priceUnit, String outputUnit) {
        sb.append("            <linked-ghg-policy name=\"").append(escapeXmlAttr(gasName)).append("\">\n");
        sb.append("                <price-adjust fillout=\"1\" year=\"1975\">").append(escapeXmlText(priceAdjust)).append("</price-adjust>\n");
        sb.append("                <demand-adjust fillout=\"1\" year=\"1975\">").append(escapeXmlText(demandAdjust)).append("</demand-adjust>\n");
        sb.append("                <market>global</market>\n");
        sb.append("                <linked-policy>").append(escapeXmlText(linkedPolicy)).append("</linked-policy>\n");
        sb.append("                <price-unit>").append(escapeXmlText(priceUnit)).append("</price-unit>\n");
        sb.append("                <output-unit>").append(escapeXmlText(outputUnit)).append("</output-unit>\n");
        sb.append("            </linked-ghg-policy>\n");
    }

    private List<String> validateFields() {
        List<String> issues = new ArrayList<>();

        String targetValue = safe(targetValueField.getText()).trim();
        if (targetValue.isEmpty()) {
            issues.add("Target value (<target-value>) is required.");
        } else {
            validateDouble("Target value (<target-value>)", targetValue, false, false, issues);
        }

        String tolerance = safe(targetToleranceField.getText()).trim();
        if (!tolerance.isEmpty()) {
            validateDouble("Target tolerance (<target-tolerance>)", tolerance, true, false, issues);
        }

        String discountRate = safe(pathDiscountRateField.getText()).trim();
        if (!discountRate.isEmpty()) {
            validateDouble("Path discount rate (<path-discount-rate>)", discountRate, false, false, issues);
        }

        String maxIterations = safe(maxIterationsField.getText()).trim();
        if (!maxIterations.isEmpty()) {
            validateInt("Max iterations (<max-iterations>)", maxIterations, 1, issues);
        }

        String firstTaxYear = getComboText(firstTaxYearCombo);
        if (!firstTaxYear.isEmpty()) {
            validateInt("First tax year (<first-tax-year>)", firstTaxYear, 1900, issues);
        }

        String initialTaxGuess = safe(initialTaxGuessField.getText()).trim();
        if (!initialTaxGuess.isEmpty()) {
            validateDouble("Initial tax guess (<initial-tax-guess>)", initialTaxGuess, false, true, issues);
        }

        String forwardLook = getComboText(forwardLookCombo);
        if (!forwardLook.isEmpty()) {
            validateInt("Forward look (<forward-look>)", forwardLook, 0, issues);
        }

        if (MODE_OVERSHOOT.equals(pathModeChoice.getValue())) {
            String overshootYear = safe(overshootYearField.getText()).trim();
            if (!overshootYear.isEmpty()) {
                validateInt("Overshoot year (year attribute)", overshootYear, 1900, issues);
            }
        }

        String maxTax = safe(maxTaxField.getText()).trim();
        if (!maxTax.isEmpty()) {
            validateDouble("Max tax (<max-tax>)", maxTax, true, false, issues);
        }

        if (includeMarketDefCheck.isSelected() && getSelectedRegions().isEmpty()) {
            issues.add("Select at least one region in the Regions tree for the companion market definition XML.");
        }

        return issues;
    }

    private void validateDouble(String label, String text, boolean mustBePositive, boolean mustBeNonNegative,
            List<String> issues) {
        try {
            double val = Double.parseDouble(text);
            if (!Double.isFinite(val)) {
                issues.add(label + " must be a finite number: " + text);
            } else if (mustBePositive && val <= 0.0) {
                issues.add(label + " must be greater than 0.");
            } else if (mustBeNonNegative && val < 0.0) {
                issues.add(label + " must be 0 or greater.");
            }
        } catch (NumberFormatException ex) {
            issues.add(label + " must be a valid number: " + text);
        }
    }

    private void validateInt(String label, String text, int minValue, List<String> issues) {
        try {
            int val = Integer.parseInt(text);
            if (val < minValue) {
                issues.add(label + " must be at least " + minValue + ".");
            }
        } catch (NumberFormatException ex) {
            issues.add(label + " must be a valid integer: " + text);
        }
    }

    private String buildXmlText() {
        boolean comments = includeCommentsCheck.isSelected();
        String name = safe(runnerNameField.getText()).trim();
        String taxName = getComboText(taxNameCombo);
        String targetValue = safe(targetValueField.getText()).trim();
        String tolerance = safe(targetToleranceField.getText()).trim();
        String discountRate = safe(pathDiscountRateField.getText()).trim();
        String maxIterations = safe(maxIterationsField.getText()).trim();
        String targetType = safe(targetTypeChoice.getValue());
        String firstTaxYear = getComboText(firstTaxYearCombo);
        String initialTaxGuess = safe(initialTaxGuessField.getText()).trim();
        String forwardLook = getComboText(forwardLookCombo);
        String pathMode = safe(pathModeChoice.getValue());
        String overshootYear = safe(overshootYearField.getText()).trim();
        String maxTax = safe(maxTaxField.getText()).trim();

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<policy-target-runner");
        if (!name.isEmpty()) {
            sb.append(" name=\"").append(escapeXmlAttr(name)).append("\"");
        }
        sb.append(">\n");

        if (!taxName.isEmpty()) {
            if (comments) {
                sb.append("    <!-- tax-name | default: CO2 | The market name to change the price on -->\n");
            }
            appendElement(sb, "tax-name", taxName);
        }

        if (comments) {
            sb.append("    <!-- target-value | no default | The target value such as concentration or forcing -->\n");
        }
        appendElement(sb, "target-value", targetValue);

        if (!tolerance.isEmpty()) {
            if (comments) {
                sb.append("    <!-- target-tolerance | default: 0.01 | The solution tolerance -->\n");
            }
            appendElement(sb, "target-tolerance", tolerance);
        }

        if (!discountRate.isEmpty()) {
            if (comments) {
                sb.append("    <!-- path-discount-rate | default: 0.03 | The hotelling rate -->\n");
            }
            appendElement(sb, "path-discount-rate", discountRate);
        }

        if (!maxIterations.isEmpty()) {
            if (comments) {
                sb.append("    <!-- max-iterations | default: 100 | Maximum attempts to solve any given period -->\n");
            }
            appendElement(sb, "max-iterations", maxIterations);
        }

        if (!targetType.isEmpty()) {
            if (comments) {
                sb.append("    <!-- target-type | default: concentration | concentration, forcing, stabilization,\n");
                sb.append("         kyoto-forcing, rcp-forcing, temperature, or cumulative-emissions -->\n");
            }
            appendElement(sb, "target-type", targetType);
        }

        if (!firstTaxYear.isEmpty()) {
            if (comments) {
                sb.append("    <!-- first-tax-year | default: 2020 | The first year to start a tax in -->\n");
            }
            appendElement(sb, "first-tax-year", firstTaxYear);
        }

        if (!initialTaxGuess.isEmpty()) {
            if (comments) {
                sb.append("    <!-- initial-tax-guess | default: 5 | Starting tax value to try -->\n");
            }
            appendElement(sb, "initial-tax-guess", initialTaxGuess);
        }

        if (!forwardLook.isEmpty()) {
            if (comments) {
                sb.append("    <!-- forward-look | default: 0 | Periods skipped for forward-looking behavior -->\n");
            }
            appendElement(sb, "forward-look", forwardLook);
        }

        if (MODE_OVERSHOOT.equals(pathMode)) {
            if (comments) {
                sb.append("    <!-- overshoot | Permit overshoot until the specified year, then stabilize.\n");
                sb.append("         If year is omitted, the last model year is assumed. -->\n");
            }
            if (!overshootYear.isEmpty()) {
                sb.append("    <overshoot year=\"").append(escapeXmlAttr(overshootYear)).append("\"/>\n");
            } else {
                sb.append("    <overshoot/>\n");
            }
        } else {
            if (comments) {
                sb.append("    <!-- stabilization | Default behavior: stabilize at the target when reached -->\n");
            }
            sb.append("    <stabilization/>\n");
        }

        if (!maxTax.isEmpty()) {
            if (comments) {
                sb.append("    <!-- max-tax | default: 4999 | Maximum tax to try in any given period -->\n");
            }
            appendElement(sb, "max-tax", maxTax);
        }

        sb.append("</policy-target-runner>\n");
        return sb.toString();
    }

    private void appendElement(StringBuilder sb, String tag, String value) {
        sb.append("    <").append(tag).append(">")
                .append(escapeXmlText(value))
                .append("</").append(tag).append(">\n");
    }

    private String escapeXmlText(String value) {
        return safe(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private String escapeXmlAttr(String value) {
        return escapeXmlText(value)
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private File resolveDefaultSaveDir() {
        try {
            String compDir = vars.getScenarioComponentsDir();
            if (compDir != null && !compDir.trim().isEmpty()) {
                File dir = new File(compDir.trim());
                if (dir.isDirectory()) {
                    return dir;
                }
            }
        } catch (Exception ignored) {
        }
        return resolveDefaultPolicyDir();
    }

    private File resolveDefaultPolicyDir() {
        try {
            String exeDir = vars.getgCamExecutableDir();
            if (exeDir != null && !exeDir.trim().isEmpty()) {
                File exeFile = new File(exeDir.trim());
                File parent = exeFile.getParentFile();
                if (parent != null) {
                    File policyDir = new File(new File(parent, "input"), "policy");
                    if (policyDir.isDirectory()) {
                        return policyDir;
                    }
                    File inputDir = new File(parent, "input");
                    if (inputDir.isDirectory()) {
                        return inputDir;
                    }
                }
                if (exeFile.isDirectory()) {
                    return exeFile;
                }
            }
        } catch (Exception ignored) {
        }
        return new File(System.getProperty("user.home", "."));
    }

    private boolean confirmDiscardIfDirty(String message) {
        if (!dirty) {
            return true;
        }
        ButtonType discardButton = new ButtonType("Discard", ButtonBar.ButtonData.OK_DONE);
        Alert alert = new Alert(AlertType.CONFIRMATION, message, discardButton, ButtonType.CANCEL);
        UtilsDialogs.initDialogOwner(alert);
        UtilsDialogs.applyDialogTheme(alert);
        applyAppFontStyle(alert.getDialogPane());
        alert.setTitle("Unsaved Changes");
        alert.setHeaderText("You have unsaved changes");
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == discardButton;
    }

    private void showError(String header, String message) {
        Alert alert = new Alert(AlertType.ERROR, message, ButtonType.OK);
        UtilsDialogs.initDialogOwner(alert);
        UtilsDialogs.applyDialogTheme(alert);
        applyAppFontStyle(alert.getDialogPane());
        alert.setTitle(BASE_WINDOW_TITLE);
        alert.setHeaderText(header);
        alert.showAndWait();
    }

    private void showInfo(String header, String message) {
        Alert alert = new Alert(AlertType.INFORMATION, message, ButtonType.OK);
        UtilsDialogs.initDialogOwner(alert);
        UtilsDialogs.applyDialogTheme(alert);
        applyAppFontStyle(alert.getDialogPane());
        alert.setTitle(BASE_WINDOW_TITLE);
        alert.setHeaderText(header);
        alert.showAndWait();
    }

    private Label createFormLabel(String text) {
        Label label = new Label(text);
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }

    private Label createSectionLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    private void applyTooltip(Control control, String text) {
        control.setTooltip(new Tooltip(text));
    }

    private void applyAppFontStyle(Region region) {
        if (region == null) {
            return;
        }
        String existing = safe(region.getStyle()).trim();
        String addition = safe(styles.getFontStyle()).trim();
        if (addition.isEmpty()) {
            return;
        }
        if (existing.isEmpty()) {
            region.setStyle(addition);
        } else if (existing.endsWith(";")) {
            region.setStyle(existing + " " + addition);
        } else {
            region.setStyle(existing + "; " + addition);
        }
    }

    private void setComboText(ComboBox<String> combo, String value) {
        String v = safe(value).trim();
        combo.setValue(v);
        if (combo.isEditable()) {
            combo.getEditor().setText(v);
        }
    }

    private String getComboText(ComboBox<String> combo) {
        if (combo.isEditable()) {
            return safe(combo.getEditor().getText()).trim();
        }
        return safe(combo.getValue()).trim();
    }

    private static String readAttr(Element element, String attrName) {
        if (element == null || attrName == null || !element.hasAttribute(attrName)) {
            return "";
        }
        return safeStatic(element.getAttribute(attrName)).trim();
    }

    private static String readChildText(Element parent, String tagName) {
        Element child = getChildByTagIgnoreCase(parent, tagName);
        return child == null ? "" : safeStatic(child.getTextContent()).trim();
    }

    private static String readChildTextOrDefault(Element parent, String tagName, String defaultValue) {
        String val = readChildText(parent, tagName);
        return val.isEmpty() ? defaultValue : val;
    }

    private static Element getChildByTagIgnoreCase(Element parent, String tagName) {
        if (parent == null || tagName == null) {
            return null;
        }
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element) {
                Element el = (Element) child;
                if (tagName.equalsIgnoreCase(el.getTagName())) {
                    return el;
                }
            }
        }
        return null;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private static String safeStatic(String s) {
        return s == null ? "" : s;
    }

    private static Map<String, String> buildTargetTypeDescriptions() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(TARGET_CONCENTRATION,
                "CO2 concentration (or another gas via config string: concentration-target-gas).");
        map.put(TARGET_FORCING,
                "Total radiative forcing.");
        map.put(TARGET_STABILIZATION,
                "Stabilize CO2 (or another gas via concentration-target-gas) regardless of level.");
        map.put(TARGET_KYOTO_FORCING,
                "Radiative forcing from Kyoto GHGs only.");
        map.put(TARGET_RCP_FORCING,
                "Radiative forcing using the RCP definition (MAGICC only).");
        map.put(TARGET_TEMPERATURE,
                "Global mean temperature change.");
        map.put(TARGET_CUMULATIVE_EMISSIONS,
                "Cumulative emissions goal for CO2 (or another gas via cumulative-target-gas).");
        return map;
    }

    private static Map<String, String> buildTargetValueHints() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(TARGET_CONCENTRATION, "Required numeric concentration target (e.g., 450 ppmv).");
        map.put(TARGET_FORCING, "Required numeric radiative forcing target in W/m\u00B2 (e.g., 2.6, 3.7, 4.5, 6.0).");
        map.put(TARGET_STABILIZATION, "Required numeric value (target level is disregarded for stabilization).");
        map.put(TARGET_KYOTO_FORCING, "Required numeric Kyoto GHG forcing target in W/m\u00B2.");
        map.put(TARGET_RCP_FORCING, "Required numeric RCP forcing target in W/m\u00B2 (MAGICC only).");
        map.put(TARGET_TEMPERATURE, "Required numeric global mean temperature target (e.g., 1.5, 2.0 \u00B0C).");
        map.put(TARGET_CUMULATIVE_EMISSIONS, "Required numeric cumulative emissions goal (e.g., MtC).");
        return map;
    }
}
