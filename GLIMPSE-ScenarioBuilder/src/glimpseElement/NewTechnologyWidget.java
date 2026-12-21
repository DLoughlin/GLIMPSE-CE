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
 * authority under the U.S. Government, and failure to obtain such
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

import glimpseUtil.FileChooserPlus;
import glimpseUtil.GLIMPSEFiles;
import glimpseUtil.GLIMPSEStyles;
import glimpseUtil.GLIMPSEUtils;
import glimpseUtil.GLIMPSEVariables;
import glimpseUtil.UtilsDialogs;
import gui.Client;
import java.io.File;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckBoxTreeItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Widget for defining a new GCAM technology and generating a valid GCAM 9.1
 * XML add-on file. Supports both conversion and end-use technologies, global
 * technology database or single-region placement, per-input coefficients,
 * clipboard-pasteable Cost (Year, Cost) and Non-CO2 Emission Factors
 * (Year, Pollutant, Value) tables, share-weight interpolation rules, optional
 * vintage lifetime, and optional CO2 tag.
 */
public class NewTechnologyWidget {

    private static final double INITIAL_DIALOG_WIDTH = 1320;
    private static final double INITIAL_DIALOG_HEIGHT = 820;
    private static final double MIN_DIALOG_WIDTH = 860;
    private static final double MIN_DIALOG_HEIGHT = 600;
    private static final double TREE_ROW_HEIGHT = 24;
    private static final double TREE_EXTRA_CHROME_HEIGHT = 76;
    private static final String WINDOW_PREF_KEY_PREFIX = "new.technology.widget.window";
    private static final String BASE_WINDOW_TITLE = "New Technology";
    private static final KeyCombination PASTE_KEY = new KeyCodeCombination(KeyCode.V, KeyCombination.SHORTCUT_DOWN);

    private static final String TYPE_CONVERSION = "Conversion";
    private static final String TYPE_END_USE = "End-Use";
    private static final String PLACEMENT_GLOBAL_DB = "Global Tech Database (all regions)";
    private static final String PLACEMENT_REGION = "Selected Regions (full definition)";

    private final GLIMPSEVariables vars = GLIMPSEVariables.getInstance();
    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();
    private final GLIMPSEStyles styles = GLIMPSEStyles.getInstance();
    private final GLIMPSEUtils utils = GLIMPSEUtils.getInstance();

    private Stage stage;
    private boolean dirty;
    private boolean suppressDirtyTracking;

    // Runtime options loaded from tech_bnd_list via GLIMPSEVariables.getTechInfo()
    private final Set<String> techBoundSectors = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> techBoundSubsectors = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> techBoundInputs = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> techBoundOutputs = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, Set<String>> subsectorsBySector = new LinkedHashMap<>();
    private final Map<String, String> defaultOutputBySector = new LinkedHashMap<>();
    private final Map<String, String> unitsByOutput = new LinkedHashMap<>();
    private boolean updatingTechBoundCombos;

    // Placement & Identity
    private ComboBox<String> placementCombo;
    private ComboBox<String> sectorCombo;
    private ComboBox<String> subsectorCombo;
    private CheckBox subsectorExistsCheckBox;
    private TextField techNameField;
    private ComboBox<String> techTypeCombo;
    private ComboBox<String> primaryOutputCombo;
    private TextField outputUnitsField;

    // Multi-region tree
    private PaneForCountryStateTree regionTreePane;
    private Label regionHintLabel;
    private Label regionCountLabel;

    // Inputs
    private Label inputValueLabel;
    private TableColumn<InputRow, String> inputValueCol;
    private TableView<InputRow> inputsTable;
    private final ObservableList<InputRow> inputRows = FXCollections.observableArrayList();
    private ComboBox<String> inputNameCombo;
    private TextField inputValueField;

    // Costs (Year, Cost) - editable & clipboard pasteable
    private TextField nonEnergyInputNameField;
    private TableView<CostRow> costTable;
    private final ObservableList<CostRow> costRows = FXCollections.observableArrayList();

    // Availability & Vintage
    private TextField firstAvailableYearField;
    private CheckBox vintagedCheckBox;
    private Label lifetimeLabel;
    private TextField lifetimeField;
    private Label halfLifeLabel;
    private TextField halfLifeField;
    private Label steepnessLabel;
    private TextField steepnessField;

    // Share Weight
    private TextField startYearField;
    private TextField startValueField;
    private TextField endYearField;
    private TextField endValueField;
    private ComboBox<String> interpolationCombo;

    // Optional Emissions (Year, Pollutant, Value) - editable & clipboard pasteable
    private CheckBox includeCo2CheckBox;
    private TableView<EmissionFactorRow> emissionFactorsTable;
    private final ObservableList<EmissionFactorRow> emissionRows = FXCollections.observableArrayList();

    // Optional Secondary Outputs (Year, Output Name, Output Ratio) - editable & clipboard pasteable
    private TableView<SecondaryOutputRow> secondaryOutputsTable;
    private final ObservableList<SecondaryOutputRow> secondaryOutputRows = FXCollections.observableArrayList();

    // Preview & Status
    private TextArea xmlPreviewArea;
    private TextArea validationArea;
    private Label statusLabel;

    public void createAndShow() {
        stage = new Stage();
        stage.setTitle(BASE_WINDOW_TITLE);
        try {
            Window owner = UtilsDialogs.getPrimaryOwnerWindow();
            if (owner != null) {
                stage.initOwner(owner);
                stage.initModality(Modality.WINDOW_MODAL);
            } else {
                stage.initModality(Modality.NONE);
            }
        } catch (Exception ignored) {
            stage.initModality(Modality.NONE);
        }

        suppressDirtyTracking = true;
        loadTechBoundOptions();
        BorderPane root = buildRoot();
        applyTypeAndPlacementUiState();
        updatePrimaryOutputUnitsState();
        refreshPreview();
        dirty = false;
        suppressDirtyTracking = false;
        updateWindowTitle();

        Scene scene = new Scene(root, INITIAL_DIALOG_WIDTH, INITIAL_DIALOG_HEIGHT);
        gui.ScenarioBuilder.applyModernTheme(scene);
        Client.registerSceneForRuntimeFontSize(scene);

        stage.setScene(scene);
        stage.setMinWidth(MIN_DIALOG_WIDTH);
        stage.setMinHeight(MIN_DIALOG_HEIGHT);
        Client.applyPersistedDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT,
                INITIAL_DIALOG_WIDTH, INITIAL_DIALOG_HEIGHT);
        stage.setOnCloseRequest(e -> {
            if (dirty && !utils.confirmAction("Close New Technology and discard unsaved changes?")) {
                e.consume();
            }
        });
        stage.setOnHidden(e -> Client.persistDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT));

        stage.show();
    }

    private BorderPane buildRoot() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopSection());

        SplitPane splitPane = new SplitPane();
        splitPane.getItems().addAll(buildFormPane(), buildPreviewPane());
        splitPane.setDividerPositions(0.56);
        root.setCenter(splitPane);

        root.setBottom(buildBottomSection());
        return root;
    }

    private VBox buildTopSection() {
        VBox vbox = new VBox(4);
        vbox.setPadding(new Insets(8, 10, 4, 10));

        Label titleLabel = new Label("Specify New Technology (GCAM 9.1 XML)");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");

        Label descLabel = new Label(
                "Define a conversion or end-use technology and save a GCAM 9.1 add-on XML file. "
                        + "Costs, Emissions, and Secondary Outputs tables support Excel/CSV paste (Ctrl+V) and inline editing.");
        descLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #666;");
        descLabel.setWrapText(true);

        vbox.getChildren().addAll(titleLabel, descLabel, new Separator());
        return vbox;
    }

    private ScrollPane buildFormPane() {
        VBox form = new VBox(8);
        form.setPadding(new Insets(8));

        form.getChildren().addAll(
                buildPlacementSection(),
                buildRegionPane(),
                buildInputsSection(),
                buildCostSection(),
                buildAvailabilityAndVintageSection(),
                buildShareWeightSection(),
                buildEmissionsSection(),
                buildSecondaryOutputsSection()
        );

        ScrollPane scrollPane = new ScrollPane(form);
        scrollPane.setFitToWidth(true);
        return scrollPane;
    }

    private VBox buildPlacementSection() {
        GridPane grid = createFormGrid();

        placementCombo = new ComboBox<>();
        placementCombo.getItems().addAll(PLACEMENT_GLOBAL_DB, PLACEMENT_REGION);
        placementCombo.setValue(PLACEMENT_GLOBAL_DB);
        placementCombo.setMaxWidth(Double.MAX_VALUE);
        placementCombo.setTooltip(new Tooltip(
                "Global Tech Database writes one <global-technology-database>/<location-info> template "
                        + "plus optional <stub-technology> pointers for each checked region. "
                        + "Selected Regions writes the full <technology> definition under each checked region."));
        placementCombo.setOnAction(e -> {
            applyTypeAndPlacementUiState();
            markDirtyAndRefresh();
        });

        sectorCombo = createEditableComboBox("Select or type supplysector (e.g., electricity)", techBoundSectors);
        sectorCombo.setTooltip(new Tooltip("Loaded from tech_bnd_list at runtime; type a custom name if needed."));
        sectorCombo.setOnAction(e -> onSectorChanged());
        sectorCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingTechBoundCombos) {
                onSectorChanged();
            }
        });

        subsectorCombo = createEditableComboBox("Select or type subsector (e.g., gas)", techBoundSubsectors);
        subsectorCombo.setTooltip(new Tooltip("Filtered by selected supplysector from tech_bnd_list; type a custom name if needed."));
        subsectorCombo.setOnAction(e -> {
            if (!updatingTechBoundCombos) {
                syncSubsectorExistsCheckbox();
                markDirtyAndRefresh();
            }
        });
        subsectorCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingTechBoundCombos) {
                syncSubsectorExistsCheckbox();
                markDirtyAndRefresh();
            }
        });

        subsectorExistsCheckBox = new CheckBox("Subsector already exists (emit nocreate=\"1\")");
        subsectorExistsCheckBox.setWrapText(true);
        subsectorExistsCheckBox.setSelected(true);
        subsectorExistsCheckBox.setTooltip(new Tooltip(
                "Leave checked for existing GCAM subsectors. Uncheck when creating a brand-new subsector "
                        + "so GCAM does not skip/error on nocreate=\"1\"."));
        subsectorExistsCheckBox.setOnAction(e -> markDirtyAndRefresh());

        techNameField = new TextField();
        techNameField.setPromptText("e.g., gas (CC advanced)");
        techNameField.setTooltip(new Tooltip("Name of the new <technology>."));

        techTypeCombo = new ComboBox<>();
        techTypeCombo.getItems().addAll(TYPE_CONVERSION, TYPE_END_USE);
        techTypeCombo.setValue(TYPE_CONVERSION);
        techTypeCombo.setMaxWidth(Double.MAX_VALUE);
        techTypeCombo.setTooltip(new Tooltip(
                "Conversion uses <coefficient> (input per unit output). "
                        + "End-Use uses <efficiency> (output per unit input)."));
        techTypeCombo.setOnAction(e -> {
            applyTypeAndPlacementUiState();
            markDirtyAndRefresh();
        });

        primaryOutputCombo = createEditableComboBox("Select or type output (optional)", techBoundOutputs);
        primaryOutputCombo.setTooltip(new Tooltip(
                "Loaded from tech_bnd_list at runtime. Units auto-fill when a listed output is selected; "
                        + "if custom, enter Units manually."));
        primaryOutputCombo.setOnAction(e -> {
            if (!updatingTechBoundCombos) {
                updatePrimaryOutputUnitsState();
                markDirtyAndRefresh();
            }
        });
        primaryOutputCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingTechBoundCombos) {
                updatePrimaryOutputUnitsState();
                markDirtyAndRefresh();
            }
        });

        outputUnitsField = new TextField();
        outputUnitsField.setMinWidth(70);
        outputUnitsField.setPrefWidth(90);
        outputUnitsField.setPromptText("Units");
        outputUnitsField.textProperty().addListener((obs, oldVal, newVal) -> markDirtyAndRefresh());

        Label unitsLabel = new Label("Units:");
        unitsLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox outputRow = new HBox(6, primaryOutputCombo, unitsLabel, outputUnitsField);
        outputRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(primaryOutputCombo, Priority.ALWAYS);

        int row = 0;
        addGridRow(grid, row++, new Label("Placement *:"), placementCombo);
        addGridRow(grid, row++, new Label("Supplysector *:"), sectorCombo);
        addGridRow(grid, row++, new Label("Subsector *:"), subsectorCombo);
        addGridRow(grid, row++, new Label(""), subsectorExistsCheckBox);
        addGridRow(grid, row++, new Label("Technology Name *:"), techNameField);
        addGridRow(grid, row++, new Label("Technology Type *:"), techTypeCombo);
        addGridRow(grid, row++, new Label("Primary Output:"), outputRow);

        attachRefreshListeners(techNameField);

        return wrapSection("1. Placement & Identity", grid);
    }

    private void loadTechBoundOptions() {
        techBoundSectors.clear();
        techBoundSubsectors.clear();
        techBoundInputs.clear();
        techBoundOutputs.clear();
        subsectorsBySector.clear();
        defaultOutputBySector.clear();
        unitsByOutput.clear();

        String[][] matrix = null;
        try {
            files.ensureTechBoundFileContentLoaded();
            matrix = vars.getTechInfo();
        } catch (Exception ex) {
            System.err.println("NewTechnologyWidget: unable to read tech_bnd_list from vars.getTechInfo(): " + ex.getMessage());
        }
        if (matrix == null || matrix.length == 0) {
            return;
        }

        for (String[] row : matrix) {
            if (row == null || row.length < 2) {
                continue;
            }
            String sector = safeTrim(row[0]);
            String subsector = safeTrim(row[1]);
            String input = row.length > 3 ? safeTrim(row[3]) : "";
            String output = row.length > 5 ? safeTrim(row[5]) : "";
            String outputUnits = row.length > 6 ? safeTrim(row[6]) : "";

            if (!sector.isEmpty()) {
                techBoundSectors.add(sector);
                if (!subsector.isEmpty()) {
                    subsectorsBySector
                            .computeIfAbsent(sector.toLowerCase(Locale.ROOT), k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER))
                            .add(subsector);
                }
                if (!output.isEmpty()) {
                    defaultOutputBySector.putIfAbsent(sector.toLowerCase(Locale.ROOT), output);
                }
            }
            if (!subsector.isEmpty()) {
                techBoundSubsectors.add(subsector);
            }
            if (!input.isEmpty()) {
                techBoundInputs.add(input);
            }
            if (!output.isEmpty()) {
                techBoundOutputs.add(output);
                if (!outputUnits.isEmpty()) {
                    unitsByOutput.putIfAbsent(output.toLowerCase(Locale.ROOT), outputUnits);
                }
            }
        }
    }

    private void onSectorChanged() {
        if (updatingTechBoundCombos) {
            return;
        }
        updatingTechBoundCombos = true;
        try {
            String sector = getComboText(sectorCombo);
            String key = sector.toLowerCase(Locale.ROOT);
            String currentSubsector = getComboText(subsectorCombo);

            Set<String> matchingSubsectors = subsectorsBySector.get(key);
            subsectorCombo.getItems().setAll(
                    (matchingSubsectors != null && !matchingSubsectors.isEmpty())
                            ? matchingSubsectors
                            : techBoundSubsectors);
            if (!currentSubsector.isEmpty()) {
                subsectorCombo.getEditor().setText(currentSubsector);
            }

            String defaultOut = defaultOutputBySector.get(key);
            String currentOut = getComboText(primaryOutputCombo);
            if (defaultOut != null && (currentOut.isEmpty() || techBoundOutputs.contains(currentOut))) {
                primaryOutputCombo.setValue(defaultOut);
                primaryOutputCombo.getEditor().setText(defaultOut);
            }
        } finally {
            updatingTechBoundCombos = false;
        }
        updatePrimaryOutputUnitsState();
        syncSubsectorExistsCheckbox();
        markDirtyAndRefresh();
    }

    private void syncSubsectorExistsCheckbox() {
        if (subsectorExistsCheckBox == null) {
            return;
        }
        String sector = getComboText(sectorCombo).toLowerCase(Locale.ROOT);
        String subsector = getComboText(subsectorCombo);
        if (subsector.isEmpty()) {
            return;
        }
        Set<String> knownForSector = subsectorsBySector.get(sector);
        boolean exists = knownForSector != null && knownForSector.contains(subsector);
        subsectorExistsCheckBox.setSelected(exists);
    }

    private void updatePrimaryOutputUnitsState() {
        if (outputUnitsField == null || primaryOutputCombo == null) {
            return;
        }
        String output = getComboText(primaryOutputCombo);
        String knownUnits = output.isEmpty() ? null : unitsByOutput.get(output.toLowerCase(Locale.ROOT));
        if (knownUnits != null) {
            outputUnitsField.setText(knownUnits);
            outputUnitsField.setEditable(false);
            outputUnitsField.setStyle("-fx-background-color: -fx-control-inner-background; -fx-opacity: 0.85;");
            outputUnitsField.setTooltip(new Tooltip("Auto-populated from tech_bnd_list (" + knownUnits + ")."));
        } else {
            if (!outputUnitsField.isEditable()) {
                outputUnitsField.clear();
            }
            outputUnitsField.setEditable(true);
            outputUnitsField.setStyle("");
            outputUnitsField.setTooltip(new Tooltip(output.isEmpty()
                    ? "Select a primary output or type a custom output and its units."
                    : "Custom primary output: please specify units."));
        }
    }

    private ComboBox<String> createEditableComboBox(String prompt, Set<String> items) {
        ComboBox<String> combo = new ComboBox<>();
        combo.setEditable(true);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setPromptText(prompt);
        combo.getEditor().setPromptText(prompt);
        if (items != null && !items.isEmpty()) {
            combo.getItems().addAll(items);
        }
        return combo;
    }

    private void attachEditableComboRefresh(ComboBox<String> combo) {
        combo.setOnAction(e -> {
            if (!updatingTechBoundCombos) {
                markDirtyAndRefresh();
            }
        });
        combo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingTechBoundCombos) {
                markDirtyAndRefresh();
            }
        });
    }

    private static String getComboText(ComboBox<String> combo) {
        if (combo == null) {
            return "";
        }
        String editorText = combo.getEditor() != null ? combo.getEditor().getText() : null;
        if (editorText != null && !editorText.trim().isEmpty()) {
            return editorText.trim();
        }
        String val = combo.getValue();
        return val == null ? "" : val.trim();
    }

    private VBox buildRegionPane() {
        VBox box = new VBox(6);

        regionHintLabel = new Label();
        regionHintLabel.setWrapText(true);
        regionHintLabel.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");

        regionCountLabel = new Label("Selected: 0 region(s)");
        regionCountLabel.setStyle("-fx-font-size: 11; -fx-font-weight: bold;");

        regionTreePane = new PaneForCountryStateTree();

        TreeView<String> tree = regionTreePane.getTree();
        if (tree != null) {
            tree.setFixedCellSize(TREE_ROW_HEIGHT);
            regionTreePane.addEventHandlerToAllLeafs(e -> markDirtyAndRefresh());
            TreeItem<String> root = tree.getRoot();
            if (root != null) {
                root.addEventHandler(CheckBoxTreeItem.<String>checkBoxSelectionChangedEvent(), e -> markDirtyAndRefresh());
                if (root instanceof CheckBoxTreeItem<String> checkRoot) {
                    checkRoot.setSelected(true);
                }
                root.setExpanded(false);
                attachTreeExpansionListeners(root);
            }
            updateRegionTreeHeight();
        }

        box.getChildren().addAll(regionCountLabel, regionHintLabel, regionTreePane);
        return wrapSection("2. Regions", box);
    }

    private void attachTreeExpansionListeners(TreeItem<String> node) {
        if (node == null) {
            return;
        }
        node.expandedProperty().addListener((obs, oldVal, newVal) -> updateRegionTreeHeight());
        for (TreeItem<String> child : node.getChildren()) {
            attachTreeExpansionListeners(child);
        }
    }

    private void updateRegionTreeHeight() {
        if (regionTreePane == null || regionTreePane.getTree() == null) {
            return;
        }
        TreeView<String> tree = regionTreePane.getTree();
        int visibleRows = countVisibleTreeItems(tree.getRoot());
        double treeHeight = Math.max(TREE_ROW_HEIGHT + 6, visibleRows * TREE_ROW_HEIGHT + 8);
        tree.setMinHeight(treeHeight);
        tree.setPrefHeight(treeHeight);
        tree.setMaxHeight(treeHeight);

        double paneHeight = treeHeight + TREE_EXTRA_CHROME_HEIGHT;
        regionTreePane.setMinHeight(paneHeight);
        regionTreePane.setPrefHeight(paneHeight);
    }

    private static int countVisibleTreeItems(TreeItem<?> node) {
        if (node == null) {
            return 0;
        }
        int count = 1;
        if (node.isExpanded()) {
            for (TreeItem<?> child : node.getChildren()) {
                count += countVisibleTreeItems(child);
            }
        }
        return count;
    }

    private VBox buildInputsSection() {
        VBox box = new VBox(8);

        inputsTable = new TableView<>(inputRows);
        inputsTable.setPrefHeight(115);
        inputsTable.setEditable(true);
        inputsTable.setPlaceholder(new Label("Add at least one input below (press Enter or click Add Input)."));
        inputsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<InputRow, String> inputNameCol = new TableColumn<>("Energy Input Name");
        inputNameCol.setCellValueFactory(cell -> cell.getValue().nameProperty());
        inputNameCol.setCellFactory(TextFieldTableCell.forTableColumn());
        inputNameCol.setOnEditCommit(e -> {
            e.getRowValue().setName(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        inputValueCol = new TableColumn<>("Coefficient");
        inputValueCol.setCellValueFactory(cell -> cell.getValue().valueProperty());
        inputValueCol.setCellFactory(TextFieldTableCell.forTableColumn());
        inputValueCol.setOnEditCommit(e -> {
            e.getRowValue().setValue(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        inputsTable.getColumns().add(inputNameCol);
        inputsTable.getColumns().add(inputValueCol);
        inputRows.addListener((ListChangeListener<InputRow>) c -> markDirtyAndRefresh());

        inputNameCombo = createEditableComboBox("Select or type input (e.g., regional natural gas)", techBoundInputs);
        inputNameCombo.setTooltip(new Tooltip("Loaded from tech_bnd_list at runtime; type a custom input name if needed."));
        inputNameCombo.getEditor().setOnAction(e -> addInput());
        HBox.setHgrow(inputNameCombo, Priority.ALWAYS);

        Label inputLabel = new Label("Input:");
        inputLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox inputRow1 = new HBox(6, inputLabel, inputNameCombo);
        inputRow1.setAlignment(Pos.CENTER_LEFT);

        inputValueLabel = new Label("Coefficient:");
        inputValueLabel.setMinWidth(Region.USE_PREF_SIZE);
        inputValueField = new TextField();
        inputValueField.setPromptText("e.g., 1.8");
        inputValueField.setPrefWidth(85);
        inputValueField.setOnAction(e -> addInput());

        Button addBtn = new Button("Add");
        addBtn.setTooltip(new Tooltip("Add energy input row"));
        addBtn.setOnAction(e -> addInput());

        Button removeBtn = new Button("Remove");
        removeBtn.setTooltip(new Tooltip("Remove selected energy input row"));
        removeBtn.setOnAction(e -> removeSelectedInput());

        FlowPane inputRow2 = new FlowPane(6, 6, inputValueLabel, inputValueField, addBtn, removeBtn);
        inputRow2.setAlignment(Pos.CENTER_LEFT);

        Label inputsHeader = new Label("Energy Inputs * (double-click cell to edit):");
        inputsHeader.setWrapText(true);
        box.getChildren().addAll(inputsHeader, inputRow1, inputRow2, inputsTable);
        return wrapSection("3. Energy Inputs", box);
    }

    private VBox buildCostSection() {
        VBox box = new VBox(8);

        GridPane nameGrid = createFormGrid();
        nonEnergyInputNameField = new TextField("non-energy");
        nonEnergyInputNameField.setTooltip(new Tooltip("Name attribute for <minicam-non-energy-input>."));
        addGridRow(nameGrid, 0, new Label("Non-Energy Input:"), nonEnergyInputNameField);
        attachRefreshListeners(nonEnergyInputNameField);

        costTable = new TableView<>(costRows);
        costTable.setPrefHeight(135);
        costTable.setEditable(true);
        costTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        costTable.setPlaceholder(new Label("Paste Year, Cost rows (Ctrl+V) or click Add Row."));
        costTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<CostRow, String> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(cell -> cell.getValue().yearProperty());
        yearCol.setCellFactory(TextFieldTableCell.forTableColumn());
        yearCol.setOnEditCommit(e -> {
            e.getRowValue().setYear(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<CostRow, String> costCol = new TableColumn<>("Non-Energy Cost");
        costCol.setCellValueFactory(cell -> cell.getValue().costProperty());
        costCol.setCellFactory(TextFieldTableCell.forTableColumn());
        costCol.setOnEditCommit(e -> {
            e.getRowValue().setCost(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<CostRow, String> omFixedCol = new TableColumn<>("OM-fixed (opt)");
        omFixedCol.setCellValueFactory(cell -> cell.getValue().omFixedProperty());
        omFixedCol.setCellFactory(TextFieldTableCell.forTableColumn());
        omFixedCol.setOnEditCommit(e -> {
            e.getRowValue().setOmFixed(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<CostRow, String> omVarCol = new TableColumn<>("OM-var (opt)");
        omVarCol.setCellValueFactory(cell -> cell.getValue().omVarProperty());
        omVarCol.setCellFactory(TextFieldTableCell.forTableColumn());
        omVarCol.setOnEditCommit(e -> {
            e.getRowValue().setOmVar(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        costTable.getColumns().add(yearCol);
        costTable.getColumns().add(costCol);
        costTable.getColumns().add(omFixedCol);
        costTable.getColumns().add(omVarCol);
        costRows.addListener((ListChangeListener<CostRow>) c -> markDirtyAndRefresh());

        costTable.setOnKeyPressed(e -> {
            if (PASTE_KEY.match(e)) {
                pasteCostRowsFromClipboard();
                e.consume();
            } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                removeSelectedRows(costTable, costRows);
                e.consume();
            }
        });

        Button addBtn = new Button("Add Row");
        addBtn.setOnAction(e -> costRows.add(new CostRow(safeTrim(startYearField.getText()), "0", "", "")));

        Button pasteBtn = new Button("Paste");
        pasteBtn.setTooltip(new Tooltip("Paste 2–4 columns: Year, Cost[, OM-fixed[, OM-var]] (Ctrl+V)."));
        pasteBtn.setOnAction(e -> pasteCostRowsFromClipboard());

        Button removeBtn = new Button("Remove");
        removeBtn.setTooltip(new Tooltip("Remove selected cost row(s)"));
        removeBtn.setOnAction(e -> removeSelectedRows(costTable, costRows));

        Button clearBtn = new Button("Clear");
        clearBtn.setOnAction(e -> costRows.clear());

        FlowPane toolbar = new FlowPane(6, 6, addBtn, pasteBtn, removeBtn, clearBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("Paste 2–4 columns (Year, Cost, optional OM-fixed, optional OM-var). GCAM typically uses 1975$/GJ (or $/unit output).");
        hint.setWrapText(true);
        hint.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");

        box.getChildren().addAll(nameGrid, toolbar, costTable, hint);
        return wrapSection("4. Costs (Year, Cost, optional O&M) *", box);
    }

    private VBox buildAvailabilityAndVintageSection() {
        GridPane grid = createFormGrid();

        firstAvailableYearField = new TextField("2025");
        firstAvailableYearField.setPromptText("e.g., 2025");
        firstAvailableYearField.setTooltip(new Tooltip(
                "First model year the technology can be deployed. "
                        + "Included as a <period> year in the generated XML."));

        vintagedCheckBox = new CheckBox("Vintaged technology (<lifetime> + s-curve shutdown decider)");
        vintagedCheckBox.setWrapText(true);
        vintagedCheckBox.setSelected(true);
        vintagedCheckBox.setOnAction(e -> {
            applyTypeAndPlacementUiState();
            markDirtyAndRefresh();
        });

        lifetimeLabel = new Label("Lifetime (years):");
        lifetimeField = new TextField("30");
        lifetimeField.setPromptText("e.g., 30");
        lifetimeField.setTooltip(new Tooltip("Technology lifetime in years written as <lifetime>."));

        halfLifeLabel = new Label("Half-life (years):");
        halfLifeField = new TextField("15");
        halfLifeField.setPromptText("e.g., 15");
        halfLifeField.setTooltip(new Tooltip("Retirement half-life written as <half-life> inside <s-curve-shutdown-decider>."));

        steepnessLabel = new Label("Slope / steepness:");
        steepnessField = new TextField("0.1");
        steepnessField.setPromptText("e.g., 0.1");
        steepnessField.setTooltip(new Tooltip("Slope at half-life written as <steepness> inside <s-curve-shutdown-decider>."));

        int row = 0;
        addGridRow(grid, row++, new Label("First Available Year *:"), firstAvailableYearField);
        addGridRow(grid, row++, new Label("Vintage:"), vintagedCheckBox);
        addGridRow(grid, row++, lifetimeLabel, lifetimeField);
        addGridRow(grid, row++, halfLifeLabel, halfLifeField);
        addGridRow(grid, row++, steepnessLabel, steepnessField);

        attachRefreshListeners(firstAvailableYearField, lifetimeField, halfLifeField, steepnessField);

        return wrapSection("5. Availability & Vintage", grid);
    }

    private VBox buildShareWeightSection() {
        GridPane grid = createFormGrid();

        startYearField = new TextField("2025");
        startYearField.setPromptText("e.g., 2025");
        startValueField = new TextField("0");
        startValueField.setPromptText("e.g., 0 or 0.1");

        Label startValLabel = new Label("Value *:");
        startValLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox startBox = new HBox(6, startYearField, startValLabel, startValueField);
        startBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(startYearField, Priority.ALWAYS);
        HBox.setHgrow(startValueField, Priority.ALWAYS);

        endYearField = new TextField("2050");
        endYearField.setPromptText("e.g., 2050");
        endValueField = new TextField("1");
        endValueField.setPromptText("Blank = 0");
        endValueField.setTooltip(new Tooltip("Optional ending share-weight. Defaults to 0 if left blank."));

        Label endValLabel = new Label("Value:");
        endValLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox endBox = new HBox(6, endYearField, endValLabel, endValueField);
        endBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(endYearField, Priority.ALWAYS);
        HBox.setHgrow(endValueField, Priority.ALWAYS);

        interpolationCombo = new ComboBox<>();
        interpolationCombo.getItems().addAll("linear", "fixed", "s-curve");
        interpolationCombo.setValue("linear");
        interpolationCombo.setMaxWidth(Double.MAX_VALUE);
        interpolationCombo.setTooltip(new Tooltip("GCAM <interpolation-function> for share-weight."));
        interpolationCombo.setOnAction(e -> markDirtyAndRefresh());

        int row = 0;
        addGridRow(grid, row++, new Label("Start Year *:"), startBox);
        addGridRow(grid, row++, new Label("End Year *:"), endBox);
        addGridRow(grid, row++, new Label("Interpolation *:"), interpolationCombo);

        attachRefreshListeners(startYearField, startValueField, endYearField, endValueField);

        return wrapSection("6. Share Weight", grid);
    }

    private VBox buildEmissionsSection() {
        VBox box = new VBox(8);

        includeCo2CheckBox = new CheckBox("Include <CO2 name=\"CO2\"/> tag in share-weight periods");
        includeCo2CheckBox.setSelected(false);
        includeCo2CheckBox.setOnAction(e -> markDirtyAndRefresh());

        emissionFactorsTable = new TableView<>(emissionRows);
        emissionFactorsTable.setPrefHeight(145);
        emissionFactorsTable.setEditable(true);
        emissionFactorsTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        emissionFactorsTable.setPlaceholder(new Label("Paste Year, Pollutant, Value rows (Ctrl+V) or click Add Row."));
        emissionFactorsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<EmissionFactorRow, String> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(cell -> cell.getValue().yearProperty());
        yearCol.setCellFactory(TextFieldTableCell.forTableColumn());
        yearCol.setOnEditCommit(e -> {
            e.getRowValue().setYear(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<EmissionFactorRow, String> pollutantCol = new TableColumn<>("Pollutant");
        pollutantCol.setCellValueFactory(cell -> cell.getValue().pollutantNameProperty());
        pollutantCol.setCellFactory(TextFieldTableCell.forTableColumn());
        pollutantCol.setOnEditCommit(e -> {
            e.getRowValue().setPollutantName(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<EmissionFactorRow, String> factorCol = new TableColumn<>("Value (emiss-coef)");
        factorCol.setCellValueFactory(cell -> cell.getValue().emissionValueProperty());
        factorCol.setCellFactory(TextFieldTableCell.forTableColumn());
        factorCol.setOnEditCommit(e -> {
            e.getRowValue().setEmissionValue(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        emissionFactorsTable.getColumns().add(yearCol);
        emissionFactorsTable.getColumns().add(pollutantCol);
        emissionFactorsTable.getColumns().add(factorCol);
        emissionRows.addListener((ListChangeListener<EmissionFactorRow>) c -> markDirtyAndRefresh());

        emissionFactorsTable.setOnKeyPressed(e -> {
            if (PASTE_KEY.match(e)) {
                pasteEmissionRowsFromClipboard();
                e.consume();
            } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                removeSelectedRows(emissionFactorsTable, emissionRows);
                e.consume();
            }
        });

        Button addBtn = new Button("Add Row");
        addBtn.setOnAction(e -> emissionRows.add(new EmissionFactorRow(safeTrim(startYearField.getText()), "NOx", "0")));

        Button pasteBtn = new Button("Paste");
        pasteBtn.setTooltip(new Tooltip("Paste tab- or comma-separated Year, Pollutant, Value rows from clipboard (Ctrl+V)."));
        pasteBtn.setOnAction(e -> pasteEmissionRowsFromClipboard());

        Button removeBtn = new Button("Remove");
        removeBtn.setTooltip(new Tooltip("Remove selected emission row(s)"));
        removeBtn.setOnAction(e -> removeSelectedRows(emissionFactorsTable, emissionRows));

        Button clearBtn = new Button("Clear");
        clearBtn.setOnAction(e -> emissionRows.clear());

        FlowPane toolbar = new FlowPane(6, 6, addBtn, pasteBtn, removeBtn, clearBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("Accepts Excel (tab) or CSV (comma) paste. Header rows are skipped automatically.");
        hint.setWrapText(true);
        hint.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");

        box.getChildren().addAll(includeCo2CheckBox, new Label("Non-CO2 Emission Factors (optional):"), toolbar, emissionFactorsTable, hint);
        return wrapSection("7. Optional Emissions (Year, Pollutant, Value)", box);
    }

    private VBox buildSecondaryOutputsSection() {
        VBox box = new VBox(8);

        secondaryOutputsTable = new TableView<>(secondaryOutputRows);
        secondaryOutputsTable.setPrefHeight(130);
        secondaryOutputsTable.setEditable(true);
        secondaryOutputsTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        secondaryOutputsTable.setPlaceholder(new Label("Paste Year, Output Name, Output Ratio rows (Ctrl+V) or click Add Row."));
        secondaryOutputsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<SecondaryOutputRow, String> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(cell -> cell.getValue().yearProperty());
        yearCol.setCellFactory(TextFieldTableCell.forTableColumn());
        yearCol.setOnEditCommit(e -> {
            e.getRowValue().setYear(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<SecondaryOutputRow, String> nameCol = new TableColumn<>("Output Name");
        nameCol.setCellValueFactory(cell -> cell.getValue().outputNameProperty());
        nameCol.setCellFactory(TextFieldTableCell.forTableColumn());
        nameCol.setOnEditCommit(e -> {
            e.getRowValue().setOutputName(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        TableColumn<SecondaryOutputRow, String> ratioCol = new TableColumn<>("Output Ratio");
        ratioCol.setCellValueFactory(cell -> cell.getValue().outputRatioProperty());
        ratioCol.setCellFactory(TextFieldTableCell.forTableColumn());
        ratioCol.setOnEditCommit(e -> {
            e.getRowValue().setOutputRatio(safeTrim(e.getNewValue()));
            markDirtyAndRefresh();
        });

        secondaryOutputsTable.getColumns().add(yearCol);
        secondaryOutputsTable.getColumns().add(nameCol);
        secondaryOutputsTable.getColumns().add(ratioCol);
        secondaryOutputRows.addListener((ListChangeListener<SecondaryOutputRow>) c -> markDirtyAndRefresh());

        secondaryOutputsTable.setOnKeyPressed(e -> {
            if (PASTE_KEY.match(e)) {
                pasteSecondaryOutputRowsFromClipboard();
                e.consume();
            } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                removeSelectedRows(secondaryOutputsTable, secondaryOutputRows);
                e.consume();
            }
        });

        Button addBtn = new Button("Add Row");
        addBtn.setOnAction(e -> secondaryOutputRows.add(new SecondaryOutputRow(safeTrim(startYearField.getText()), "", "0")));

        Button pasteBtn = new Button("Paste");
        pasteBtn.setTooltip(new Tooltip("Paste tab- or comma-separated Year, Output Name, Output Ratio rows from clipboard (Ctrl+V)."));
        pasteBtn.setOnAction(e -> pasteSecondaryOutputRowsFromClipboard());

        Button removeBtn = new Button("Remove");
        removeBtn.setTooltip(new Tooltip("Remove selected secondary output row(s)"));
        removeBtn.setOnAction(e -> removeSelectedRows(secondaryOutputsTable, secondaryOutputRows));

        Button clearBtn = new Button("Clear");
        clearBtn.setOnAction(e -> secondaryOutputRows.clear());

        FlowPane toolbar = new FlowPane(6, 6, addBtn, pasteBtn, removeBtn, clearBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("Emits <secondary-output name=\"...\"><output-ratio>...</output-ratio></secondary-output> per period. Header rows are skipped automatically.");
        hint.setWrapText(true);
        hint.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");

        Label secHeader = new Label("Secondary Outputs (optional, e.g., desalinated water, electricity, heat):");
        secHeader.setWrapText(true);
        box.getChildren().addAll(secHeader, toolbar, secondaryOutputsTable, hint);
        return wrapSection("8. Optional Secondary Outputs (Year, Output, Ratio)", box);
    }

    private VBox buildPreviewPane() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));

        Label previewTitle = new Label("Live GCAM 9.1 XML Preview");
        previewTitle.setStyle("-fx-font-weight: bold;");

        validationArea = new TextArea();
        validationArea.setEditable(false);
        validationArea.setWrapText(true);
        validationArea.setPrefRowCount(4);
        validationArea.setStyle("-fx-control-inner-background: #fff5f5; -fx-text-fill: #990000; -fx-font-size: 11;");
        validationArea.setManaged(false);
        validationArea.setVisible(false);

        xmlPreviewArea = new TextArea();
        xmlPreviewArea.setEditable(false);
        xmlPreviewArea.setWrapText(false);
        xmlPreviewArea.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-size: 11;");
        VBox.setVgrow(xmlPreviewArea, Priority.ALWAYS);

        box.getChildren().addAll(previewTitle, validationArea, xmlPreviewArea);
        return box;
    }

    private HBox buildBottomSection() {
        HBox hbox = new HBox(10);
        hbox.setPadding(styles.getHorizontalPadding10());
        hbox.setAlignment(Pos.CENTER_LEFT);
        hbox.setStyle("-fx-border-color: #d0d0d0; -fx-border-width: 1 0 0 0;");

        statusLabel = new Label("Ready");
        statusLabel.setStyle("-fx-text-fill: #0066cc;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button saveButton = new Button("Save XML...");
        saveButton.setOnAction(e -> saveXmlFile());

        Button closeButton = new Button("Close");
        closeButton.setOnAction(e -> {
            if (!dirty || utils.confirmAction("Close Specify New Technology and discard unsaved changes?")) {
                stage.close();
            }
        });

        hbox.getChildren().addAll(statusLabel, spacer, saveButton, closeButton);
        return hbox;
    }

    private VBox wrapSection(String title, javafx.scene.Node content) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(8));
        section.setStyle("-fx-border-color: #d0d0d0; -fx-border-radius: 4; -fx-background-radius: 4;");

        Label header = new Label(title);
        header.setWrapText(true);
        header.setStyle("-fx-font-weight: bold;");

        section.getChildren().addAll(header, content);
        return section;
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(6);

        ColumnConstraints colLabel = new ColumnConstraints();
        colLabel.setHgrow(Priority.NEVER);
        colLabel.setMinWidth(Region.USE_PREF_SIZE);

        ColumnConstraints colField = new ColumnConstraints();
        colField.setHgrow(Priority.ALWAYS);
        colField.setFillWidth(true);
        colField.setMinWidth(120);

        grid.getColumnConstraints().addAll(colLabel, colField);
        return grid;
    }

    private void addGridRow(GridPane grid, int row, Label label, javafx.scene.Node field) {
        label.setMinWidth(Region.USE_PREF_SIZE);
        label.setWrapText(false);
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
    }

    private void attachRefreshListeners(TextField... fields) {
        for (TextField f : fields) {
            f.textProperty().addListener((obs, oldVal, newVal) -> markDirtyAndRefresh());
        }
    }

    private void applyTypeAndPlacementUiState() {
        boolean isGlobal = PLACEMENT_GLOBAL_DB.equals(placementCombo.getValue());
        regionHintLabel.setText(isGlobal
                ? "Optional: check regions to add <stub-technology> pointers."
                : "Required: check one or more regions to define the technology in.");
        updateRegionCountLabel();

        boolean isEndUse = TYPE_END_USE.equals(techTypeCombo.getValue());
        String metric = isEndUse ? "Efficiency" : "Coefficient";
        inputValueLabel.setText(metric + ":");
        inputValueCol.setText(metric);
        inputValueField.setPromptText(isEndUse ? "e.g., 0.85" : "e.g., 1.8");

        boolean vintaged = vintagedCheckBox.isSelected();
        lifetimeLabel.setDisable(!vintaged);
        lifetimeField.setDisable(!vintaged);
    }

    private List<String> getSelectedRegions() {
        List<String> regions = new ArrayList<>();
        if (regionTreePane == null || regionTreePane.getTree() == null) {
            return regions;
        }
        String[] selected = utils.getAllSelectedRegions(regionTreePane.getTree());
        if (selected == null) {
            return regions;
        }
        selected = utils.removeWorldRegion(selected);
        Set<String> seen = new HashSet<>();
        for (String r : selected) {
            String trimmed = safeTrim(r);
            if (!trimmed.isEmpty() && !"world".equalsIgnoreCase(trimmed) && seen.add(trimmed)) {
                regions.add(trimmed);
            }
        }
        return regions;
    }

    private void updateRegionCountLabel() {
        if (regionCountLabel != null) {
            int count = getSelectedRegions().size();
            regionCountLabel.setText("Selected: " + count + " region(s)");
        }
    }

    private void markDirtyAndRefresh() {
        if (suppressDirtyTracking) {
            return;
        }
        dirty = true;
        updateWindowTitle();
        refreshPreview();
    }

    private void updateWindowTitle() {
        if (stage != null) {
            stage.setTitle(dirty ? BASE_WINDOW_TITLE + " *" : BASE_WINDOW_TITLE);
        }
    }

    private void addInput() {
        String name = getComboText(inputNameCombo);
        String valueText = safeTrim(inputValueField.getText());
        String metric = TYPE_END_USE.equals(techTypeCombo.getValue()) ? "efficiency" : "coefficient";

        if (name.isEmpty()) {
            utils.warningMessage("Please enter or select an energy input name.");
            inputNameCombo.requestFocus();
            return;
        }
        for (InputRow existing : inputRows) {
            if (existing.getName().equalsIgnoreCase(name)) {
                utils.warningMessage("Input \"" + name + "\" is already listed.");
                inputNameCombo.requestFocus();
                return;
            }
        }
        Double parsed = parsePositiveDouble(valueText);
        if (parsed == null) {
            utils.warningMessage("Input " + metric + " must be a positive number.");
            inputValueField.requestFocus();
            return;
        }

        inputRows.add(new InputRow(name, valueText));
        inputNameCombo.getEditor().clear();
        inputNameCombo.setValue(null);
        inputValueField.clear();
        inputNameCombo.requestFocus();
    }

    private void removeSelectedInput() {
        int idx = inputsTable.getSelectionModel().getSelectedIndex();
        if (idx >= 0) {
            inputRows.remove(idx);
        }
    }

    private <T> void removeSelectedRows(TableView<T> table, ObservableList<T> backingList) {
        List<T> selected = new ArrayList<>(table.getSelectionModel().getSelectedItems());
        if (!selected.isEmpty()) {
            backingList.removeAll(selected);
        }
    }

    private void pasteCostRowsFromClipboard() {
        String text = readClipboardText();
        if (text == null || text.isEmpty()) {
            utils.warningMessage("Clipboard is empty. Copy Year, Cost rows first.");
            return;
        }
        String[] lines = text.split("\\r?\\n");
        int added = 0;
        int skipped = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = splitClipboardLine(line);
            if (parts.length < 2) {
                skipped++;
                continue;
            }
            String year = parts[0].trim();
            String cost = parts[1].trim();
            String omFixed = parts.length >= 3 ? parts[2].trim() : "";
            String omVar = parts.length >= 4 ? parts[3].trim() : "";
            if (i == 0 && parseInteger(year) == null) {
                continue; // skip header row
            }
            costRows.add(new CostRow(year, cost, omFixed, omVar));
            added++;
        }
        if (added > 0) {
            statusLabel.setText("Pasted " + added + " cost row(s)" + (skipped > 0 ? " (" + skipped + " skipped)" : ""));
            statusLabel.setStyle("-fx-text-fill: #0066cc;");
        } else {
            utils.warningMessage("No valid Year, Cost rows found in clipboard.");
        }
    }

    private void pasteEmissionRowsFromClipboard() {
        String text = readClipboardText();
        if (text == null || text.isEmpty()) {
            utils.warningMessage("Clipboard is empty. Copy Year, Pollutant, Value rows first.");
            return;
        }
        String[] lines = text.split("\\r?\\n");
        int added = 0;
        int skipped = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = splitClipboardLine(line);
            if (parts.length < 3) {
                skipped++;
                continue;
            }
            String year = parts[0].trim();
            String pollutant = parts[1].trim();
            String value = parts[2].trim();
            if (i == 0 && parseInteger(year) == null) {
                continue; // skip header row
            }
            emissionRows.add(new EmissionFactorRow(year, pollutant, value));
            added++;
        }
        if (added > 0) {
            statusLabel.setText("Pasted " + added + " emission row(s)" + (skipped > 0 ? " (" + skipped + " skipped)" : ""));
            statusLabel.setStyle("-fx-text-fill: #0066cc;");
        } else {
            utils.warningMessage("No valid Year, Pollutant, Value rows found in clipboard.");
        }
    }

    private void pasteSecondaryOutputRowsFromClipboard() {
        String text = readClipboardText();
        if (text == null || text.isEmpty()) {
            utils.warningMessage("Clipboard is empty. Copy Year, Output Name, Output Ratio rows first.");
            return;
        }
        String[] lines = text.split("\\r?\\n");
        int added = 0;
        int skipped = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = splitClipboardLine(line);
            if (parts.length < 3) {
                skipped++;
                continue;
            }
            String year = parts[0].trim();
            String outputName = parts[1].trim();
            String outputRatio = parts[2].trim();
            if (i == 0 && parseInteger(year) == null) {
                continue; // skip header row
            }
            secondaryOutputRows.add(new SecondaryOutputRow(year, outputName, outputRatio));
            added++;
        }
        if (added > 0) {
            statusLabel.setText("Pasted " + added + " secondary output row(s)" + (skipped > 0 ? " (" + skipped + " skipped)" : ""));
            statusLabel.setStyle("-fx-text-fill: #0066cc;");
        } else {
            utils.warningMessage("No valid Year, Output Name, Output Ratio rows found in clipboard.");
        }
    }

    private static String readClipboardText() {
        Clipboard cb = Clipboard.getSystemClipboard();
        return cb.hasString() ? cb.getString() : "";
    }

    private static String[] splitClipboardLine(String line) {
        if (line.contains("\t")) {
            return line.split("\t", -1);
        }
        if (line.contains(",")) {
            return line.split(",", -1);
        }
        return line.split("\\s+");
    }

    private void refreshPreview() {
        updateRegionCountLabel();
        List<String> errors = validateInputs();
        if (!errors.isEmpty()) {
            validationArea.setText("Incomplete or invalid fields:\n• " + String.join("\n• ", errors));
            validationArea.setVisible(true);
            validationArea.setManaged(true);
            statusLabel.setText(errors.size() + " validation issue(s)");
            statusLabel.setStyle("-fx-text-fill: #cc0000;");
            xmlPreviewArea.setText("<!-- Fix validation issues above to generate GCAM 9.1 XML -->");
            return;
        }

        validationArea.setVisible(false);
        validationArea.setManaged(false);
        validationArea.clear();

        try {
            String xml = generateXml();
            xmlPreviewArea.setText(xml);
            statusLabel.setText("Valid GCAM 9.1 XML ready to save");
            statusLabel.setStyle("-fx-text-fill: #008800;");
        } catch (Exception ex) {
            validationArea.setText("XML generation error: " + ex.getMessage());
            validationArea.setVisible(true);
            validationArea.setManaged(true);
            statusLabel.setText("Error generating XML");
            statusLabel.setStyle("-fx-text-fill: #cc0000;");
        }
    }

    private List<String> validateInputs() {
        List<String> errors = new ArrayList<>();

        boolean isRegionMode = PLACEMENT_REGION.equals(placementCombo.getValue());
        if (isRegionMode && getSelectedRegions().isEmpty()) {
            errors.add("Select at least one region in the Regions tree.");
        }
        if (getComboText(sectorCombo).isEmpty()) {
            errors.add("Supplysector is required.");
        }
        if (getComboText(subsectorCombo).isEmpty()) {
            errors.add("Subsector is required.");
        }
        String customOutput = getComboText(primaryOutputCombo);
        if (!customOutput.isEmpty()
                && !unitsByOutput.containsKey(customOutput.toLowerCase(Locale.ROOT))
                && safeTrim(outputUnitsField.getText()).isEmpty()) {
            errors.add("Units are required for custom Primary Output \"" + customOutput + "\".");
        }
        if (safeTrim(techNameField.getText()).isEmpty()) {
            errors.add("Technology Name is required.");
        }
        if (inputRows.isEmpty()) {
            errors.add("At least one energy input is required.");
        }

        Set<String> seenInputs = new HashSet<>();
        for (InputRow row : inputRows) {
            String key = safeTrim(row.getName()).toLowerCase(Locale.ROOT);
            if (key.isEmpty() || !seenInputs.add(key)) {
                errors.add("Duplicate or blank energy input: " + row.getName());
            }
            if (parsePositiveDouble(row.getValue()) == null) {
                errors.add("Input \"" + row.getName() + "\" must have a positive numeric value.");
            }
        }

        if (safeTrim(nonEnergyInputNameField.getText()).isEmpty()) {
            errors.add("Non-energy input name is required.");
        }
        if (costRows.isEmpty()) {
            errors.add("At least one Cost row (Year, Cost) is required.");
        }
        Set<Integer> seenCostYears = new HashSet<>();
        for (CostRow row : costRows) {
            Integer yr = parseInteger(row.getYear());
            if (yr == null) {
                errors.add("Cost row has invalid year: \"" + row.getYear() + "\".");
            } else if (!seenCostYears.add(yr)) {
                errors.add("Duplicate cost year: " + yr + ".");
            }
            Double cost = parseDouble(row.getCost());
            if (cost == null || cost < 0) {
                errors.add("Cost for year \"" + row.getYear() + "\" must be a non-negative number.");
            }
            String omFixedText = safeTrim(row.getOmFixed());
            if (!omFixedText.isEmpty()) {
                Double omf = parseDouble(omFixedText);
                if (omf == null || omf < 0) {
                    errors.add("OM-fixed for year \"" + row.getYear() + "\" must be a non-negative number (or blank).");
                }
            }
            String omVarText = safeTrim(row.getOmVar());
            if (!omVarText.isEmpty()) {
                Double omv = parseDouble(omVarText);
                if (omv == null || omv < 0) {
                    errors.add("OM-var for year \"" + row.getYear() + "\" must be a non-negative number (or blank).");
                }
            }
        }

        Integer firstAvailYear = parseInteger(firstAvailableYearField.getText());
        if (firstAvailYear == null) {
            errors.add("First Available Year must be a valid integer.");
        }

        Integer startYear = parseInteger(startYearField.getText());
        Integer endYear = parseInteger(endYearField.getText());
        if (startYear == null) {
            errors.add("Start Year must be a valid integer.");
        }
        if (endYear == null) {
            errors.add("End Year must be a valid integer.");
        }
        if (firstAvailYear != null && startYear != null && startYear < firstAvailYear) {
            errors.add("Share-weight Start Year cannot be before First Available Year (" + firstAvailYear + ").");
        }
        if (startYear != null && endYear != null && endYear <= startYear) {
            errors.add("End Year must be greater than Start Year.");
        }

        if (parseDouble(startValueField.getText()) == null) {
            errors.add("Start share-weight value must be a valid number.");
        }
        String endValText = safeTrim(endValueField.getText());
        if (!endValText.isEmpty() && parseDouble(endValText) == null) {
            errors.add("End share-weight value must be a valid number (or left blank for 0).");
        }

        if (vintagedCheckBox.isSelected()) {
            Integer lifetime = parseInteger(lifetimeField.getText());
            if (lifetime == null || lifetime <= 0) {
                errors.add("Lifetime must be a positive integer when Vintaged is checked.");
            }
            if (parsePositiveDouble(halfLifeField.getText()) == null) {
                errors.add("Half-life must be a positive number when Vintaged is checked.");
            }
            if (parsePositiveDouble(steepnessField.getText()) == null) {
                errors.add("Slope / steepness must be a positive number when Vintaged is checked.");
            }
        }

        Set<String> seenPollutantsByYear = new HashSet<>();
        for (EmissionFactorRow row : emissionRows) {
            Integer yr = parseInteger(row.getYear());
            String pol = safeTrim(row.getPollutantName());
            if (yr == null) {
                errors.add("Emission factor row has invalid year: \"" + row.getYear() + "\".");
            }
            if (pol.isEmpty()) {
                errors.add("Emission factor row is missing a pollutant name (year " + row.getYear() + ").");
            }
            if (yr != null && !pol.isEmpty()) {
                String key = yr + "|" + pol.toLowerCase(Locale.ROOT);
                if (!seenPollutantsByYear.add(key)) {
                    errors.add("Duplicate emission factor for " + pol + " in year " + yr + ".");
                }
            }
            Double ef = parseDouble(row.getEmissionValue());
            if (ef == null || ef < 0) {
                errors.add("Emission factor for \"" + pol + "\" (" + row.getYear() + ") must be a non-negative number.");
            }
        }

        Set<String> seenSecondaryByYear = new HashSet<>();
        for (SecondaryOutputRow row : secondaryOutputRows) {
            Integer yr = parseInteger(row.getYear());
            String name = safeTrim(row.getOutputName());
            if (yr == null) {
                errors.add("Secondary output row has invalid year: \"" + row.getYear() + "\".");
            }
            if (name.isEmpty()) {
                errors.add("Secondary output row is missing an output name (year " + row.getYear() + ").");
            }
            if (yr != null && !name.isEmpty()) {
                String key = yr + "|" + name.toLowerCase(Locale.ROOT);
                if (!seenSecondaryByYear.add(key)) {
                    errors.add("Duplicate secondary output \"" + name + "\" in year " + yr + ".");
                }
            }
            Double ratio = parseDouble(row.getOutputRatio());
            if (ratio == null || ratio < 0) {
                errors.add("Output ratio for secondary output \"" + name + "\" (" + row.getYear() + ") must be a non-negative number.");
            }
        }

        return errors;
    }

    private String generateXml() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element scenario = doc.createElement("scenario");
        doc.appendChild(scenario);

        Element world = doc.createElement("world");
        scenario.appendChild(world);

        List<String> selectedRegions = getSelectedRegions();
        String sectorName = getComboText(sectorCombo);
        String subsectorName = getComboText(subsectorCombo);
        String techName = safeTrim(techNameField.getText());
        String outputNote = getComboText(primaryOutputCombo);
        String outputUnits = safeTrim(outputUnitsField.getText());
        boolean isGlobal = PLACEMENT_GLOBAL_DB.equals(placementCombo.getValue());

        if (!outputNote.isEmpty()) {
            String unitSuffix = outputUnits.isEmpty() ? "" : " [" + outputUnits + "]";
            if (!outputNote.equals(sectorName)) {
                world.appendChild(doc.createComment(
                        " Primary output: " + outputNote + unitSuffix
                                + " (GCAM output market is governed by supplysector \"" + sectorName + "\") "));
            } else if (!outputUnits.isEmpty()) {
                world.appendChild(doc.createComment(" Primary output units: " + outputUnits + " "));
            }
        }

        int firstAvailYear = parseInteger(firstAvailableYearField.getText());
        int startYear = parseInteger(startYearField.getText());
        int endYear = parseInteger(endYearField.getText());
        String startShareWeight = safeTrim(startValueField.getText());
        String endShareWeight = safeTrim(endValueField.getText()).isEmpty() ? "0" : safeTrim(endValueField.getText());

        // Index costs and emission factors by year
        Map<Integer, CostRow> costByYear = new LinkedHashMap<>();
        for (CostRow row : costRows) {
            costByYear.put(parseInteger(row.getYear()), row);
        }

        Map<Integer, List<EmissionFactorRow>> emissionsByYear = new LinkedHashMap<>();
        for (EmissionFactorRow row : emissionRows) {
            int yr = parseInteger(row.getYear());
            emissionsByYear.computeIfAbsent(yr, k -> new ArrayList<>()).add(row);
        }

        Map<Integer, List<SecondaryOutputRow>> secondaryOutputsByYear = new LinkedHashMap<>();
        for (SecondaryOutputRow row : secondaryOutputRows) {
            int yr = parseInteger(row.getYear());
            secondaryOutputsByYear.computeIfAbsent(yr, k -> new ArrayList<>()).add(row);
        }

        // Collect all post-calibration modeled years (5-year steps from firstAvailYear through 2100)
        // plus any explicitly entered years.
        TreeSet<Integer> allYears = new TreeSet<>();
        int stepStart = firstAvailYear;
        int endHorizon = Math.max(2100, endYear);
        for (int yr = stepStart; yr <= endHorizon; yr += 5) {
            allYears.add(yr);
        }
        allYears.add(firstAvailYear);
        allYears.add(startYear);
        allYears.add(endYear);
        allYears.addAll(costByYear.keySet());
        allYears.addAll(emissionsByYear.keySet());
        allYears.addAll(secondaryOutputsByYear.keySet());

        String[] subsectorParts = splitNestedSubsector(subsectorName);
        String globalSubsectorName = subsectorParts[subsectorParts.length - 1];

        if (isGlobal) {
            if (subsectorParts.length > 1) {
                world.appendChild(doc.createComment(
                        " Nested subsector path: " + subsectorName + " "));
            }
            Element globalDb = doc.createElement("global-technology-database");
            world.appendChild(globalDb);

            Element locationInfo = doc.createElement("location-info");
            locationInfo.setAttribute("sector-name", sectorName);
            locationInfo.setAttribute("subsector-name", globalSubsectorName);
            globalDb.appendChild(locationInfo);

            locationInfo.appendChild(buildTechnologyElement(
                    doc, techName, startYear, endYear, startShareWeight, endShareWeight,
                    allYears, costByYear, emissionsByYear, secondaryOutputsByYear));

            // Emit <stub-technology> pointers for each checked region
            for (String regionName : selectedRegions) {
                Element region = doc.createElement("region");
                region.setAttribute("name", regionName);
                world.appendChild(region);

                Element sector = doc.createElement("supplysector");
                sector.setAttribute("name", sectorName);
                sector.setAttribute("nocreate", "1");
                region.appendChild(sector);

                Element leafSubsector = appendSubsectorChain(
                        doc, sector, subsectorParts, subsectorExistsCheckBox.isSelected());

                Element stubTech = doc.createElement("stub-technology");
                stubTech.setAttribute("name", techName);
                leafSubsector.appendChild(stubTech);
            }
        } else {
            // Emit full <technology> definition under each checked region
            for (String regionName : selectedRegions) {
                Element region = doc.createElement("region");
                region.setAttribute("name", regionName);
                world.appendChild(region);

                Element sector = doc.createElement("supplysector");
                sector.setAttribute("name", sectorName);
                region.appendChild(sector);

                Element leafSubsector = appendSubsectorChain(
                        doc, sector, subsectorParts, false);

                leafSubsector.appendChild(buildTechnologyElement(
                        doc, techName, startYear, endYear, startShareWeight, endShareWeight,
                        allYears, costByYear, emissionsByYear, secondaryOutputsByYear));
            }
        }

        TransformerFactory tFactory = TransformerFactory.newInstance();
        Transformer transformer = tFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");

        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }

    private static String[] splitNestedSubsector(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return new String[] { "" };
        }
        String[] parts = raw.split("=>");
        List<String> cleaned = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim();
            if (!t.isEmpty()) {
                cleaned.add(t);
            }
        }
        return cleaned.isEmpty() ? new String[] { raw.trim() } : cleaned.toArray(new String[0]);
    }

    private static Element appendSubsectorChain(
            Document doc,
            Element sectorElem,
            String[] subsectorParts,
            boolean noCreateLeaf) {
        Element parent = sectorElem;
        for (int i = 0; i < subsectorParts.length; i++) {
            String tag = (i == 0) ? "subsector" : "nesting-subsector";
            Element node = doc.createElement(tag);
            node.setAttribute("name", subsectorParts[i]);
            boolean isLeaf = (i == subsectorParts.length - 1);
            if (!isLeaf || noCreateLeaf) {
                // Keep nocreate="1" on parent/existing subsectors when requested
                if (isLeaf) {
                    node.setAttribute("nocreate", "1");
                }
            }
            parent.appendChild(node);
            parent = node;
        }
        return parent;
    }

    private Element buildTechnologyElement(
            Document doc,
            String techName,
            int startYear,
            int endYear,
            String startShareWeight,
            String endShareWeight,
            TreeSet<Integer> allYears,
            Map<Integer, CostRow> costByYear,
            Map<Integer, List<EmissionFactorRow>> emissionsByYear,
            Map<Integer, List<SecondaryOutputRow>> secondaryOutputsByYear) {
        Element tech = doc.createElement("technology");
        tech.setAttribute("name", techName);

        Element interpRule = doc.createElement("interpolation-rule");
        interpRule.setAttribute("apply-to", "share-weight");
        interpRule.setAttribute("from-year", String.valueOf(startYear));
        interpRule.setAttribute("to-year", String.valueOf(endYear));
        Element interpFn = doc.createElement("interpolation-function");
        interpFn.setAttribute("name", interpolationCombo.getValue());
        interpRule.appendChild(interpFn);
        tech.appendChild(interpRule);

        CostRow lastKnownCost = null;
        for (int yr : allYears) {
            if (costByYear.containsKey(yr)) {
                lastKnownCost = costByYear.get(yr);
            }
            String swForYear;
            if (yr == startYear) {
                swForYear = startShareWeight;
            } else if (yr == endYear) {
                swForYear = endShareWeight;
            } else if (yr > endYear) {
                swForYear = "1";
            } else {
                swForYear = null; // interpolated between startYear and endYear
            }
            List<EmissionFactorRow> efForYear = emissionsByYear.get(yr);
            List<SecondaryOutputRow> soForYear = secondaryOutputsByYear.get(yr);
            tech.appendChild(buildPeriodElement(doc, yr, swForYear, lastKnownCost, efForYear, soForYear));
        }

        return tech;
    }

    private Element buildPeriodElement(
            Document doc,
            int year,
            String shareWeight,
            CostRow costRow,
            List<EmissionFactorRow> periodEmissions,
            List<SecondaryOutputRow> periodSecondaryOutputs) {
        Element period = doc.createElement("period");
        period.setAttribute("year", String.valueOf(year));

        boolean isEndUse = TYPE_END_USE.equals(techTypeCombo.getValue());
        String inputParamTag = isEndUse ? "efficiency" : "coefficient";

        for (InputRow row : inputRows) {
            Element energyInput = doc.createElement("minicam-energy-input");
            energyInput.setAttribute("name", safeTrim(row.getName()));
            Element param = doc.createElement(inputParamTag);
            param.setTextContent(safeTrim(row.getValue()));
            energyInput.appendChild(param);
            period.appendChild(energyInput);
        }

        if (costRow != null) {
            Element nonEnergyInput = doc.createElement("minicam-non-energy-input");
            nonEnergyInput.setAttribute("name", safeTrim(nonEnergyInputNameField.getText()));
            Element inputCost = doc.createElement("input-cost");
            inputCost.setTextContent(safeTrim(costRow.getCost()));
            nonEnergyInput.appendChild(inputCost);
            period.appendChild(nonEnergyInput);

            String omFixed = safeTrim(costRow.getOmFixed());
            if (!omFixed.isEmpty()) {
                Element omFixedInput = doc.createElement("input-OM-fixed");
                omFixedInput.setAttribute("name", "OM-fixed");
                Element omFixedVal = doc.createElement("OM-fixed");
                omFixedVal.setTextContent(omFixed);
                omFixedInput.appendChild(omFixedVal);
                period.appendChild(omFixedInput);
            }

            String omVar = safeTrim(costRow.getOmVar());
            if (!omVar.isEmpty()) {
                Element omVarInput = doc.createElement("input-OM-var");
                omVarInput.setAttribute("name", "OM-var");
                Element omVarVal = doc.createElement("OM-var");
                omVarVal.setTextContent(omVar);
                omVarInput.appendChild(omVarVal);
                period.appendChild(omVarInput);
            }
        }

        if (shareWeight != null) {
            Element sw = doc.createElement("share-weight");
            sw.setTextContent(shareWeight);
            period.appendChild(sw);

            if (includeCo2CheckBox.isSelected()) {
                Element co2 = doc.createElement("CO2");
                co2.setAttribute("name", "CO2");
                period.appendChild(co2);
            }
        }

        if (vintagedCheckBox.isSelected()) {
            Element lifetime = doc.createElement("lifetime");
            lifetime.setTextContent(safeTrim(lifetimeField.getText()));
            period.appendChild(lifetime);

            Element shutdown = doc.createElement("s-curve-shutdown-decider");
            shutdown.setAttribute("name", "s-curve");
            Element steepness = doc.createElement("steepness");
            steepness.setTextContent(safeTrim(steepnessField.getText()));
            Element halfLife = doc.createElement("half-life");
            halfLife.setTextContent(safeTrim(halfLifeField.getText()));
            shutdown.appendChild(steepness);
            shutdown.appendChild(halfLife);
            period.appendChild(shutdown);
        }

        if (periodSecondaryOutputs != null) {
            for (SecondaryOutputRow row : periodSecondaryOutputs) {
                Element secOut = doc.createElement("secondary-output");
                secOut.setAttribute("name", safeTrim(row.getOutputName()));
                Element ratio = doc.createElement("output-ratio");
                ratio.setTextContent(safeTrim(row.getOutputRatio()));
                secOut.appendChild(ratio);
                period.appendChild(secOut);
            }
        }

        if (periodEmissions != null) {
            for (EmissionFactorRow row : periodEmissions) {
                Element nonCo2 = doc.createElement("Non-CO2");
                nonCo2.setAttribute("name", safeTrim(row.getPollutantName()));
                Element coef = doc.createElement("emiss-coef");
                coef.setTextContent(safeTrim(row.getEmissionValue()));
                nonCo2.appendChild(coef);
                nonCo2.appendChild(doc.createElement("output-driver"));
                period.appendChild(nonCo2);
            }
        }

        return period;
    }

    private void saveXmlFile() {
        List<String> errors = validateInputs();
        if (!errors.isEmpty()) {
            refreshPreview();
            utils.warningMessage("Please fix the validation issues before saving:\n\n• " + String.join("\n• ", errors));
            return;
        }

        try {
            String xml = generateXml();
            String safeBase = safeTrim(techNameField.getText()).replaceAll("[^A-Za-z0-9_-]+", "_");
            String suggestedFilename = (safeBase.isEmpty() ? "new" : safeBase) + "_technology.xml";
            File initialDir = resolveDefaultSaveDir();

            File file = FileChooserPlus.showSaveDialog(
                    stage,
                    "Save GCAM 9.1 Technology XML",
                    initialDir,
                    suggestedFilename,
                    new FileChooser.ExtensionFilter("XML Files", "*.xml")
            );

            if (file != null) {
                files.saveFile(xml, file);
                dirty = false;
                updateWindowTitle();
                statusLabel.setText("Saved: " + file.getName());
                statusLabel.setStyle("-fx-text-fill: #008800;");

                boolean openNow = utils.selectYesOrNoDialog(
                        "Saved GCAM 9.1 technology XML to:\n" + file.getAbsolutePath() + "\n\nOpen file in editor now?");
                if (openNow) {
                    files.showFileInXmlEditor(file.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            utils.warningMessage("Error saving XML file: " + e.getMessage());
            statusLabel.setText("Save failed: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #cc0000;");
        }
    }

    private File resolveDefaultSaveDir() {
        String compDir = vars.getScenarioComponentsDir();
        if (compDir != null && !compDir.trim().isEmpty()) {
            File f = new File(compDir);
            if (f.isDirectory()) {
                return f;
            }
        }
        String glimpseDir = vars.getGlimpseDir();
        if (glimpseDir != null && !glimpseDir.trim().isEmpty()) {
            File f = new File(glimpseDir);
            if (f.isDirectory()) {
                return f;
            }
        }
        return null;
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private static Integer parseInteger(String text) {
        try {
            return Integer.parseInt(safeTrim(text));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Double parseDouble(String text) {
        try {
            return Double.parseDouble(safeTrim(text));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Double parsePositiveDouble(String text) {
        Double val = parseDouble(text);
        return (val != null && val > 0) ? val : null;
    }

    /**
     * Data model for energy input rows.
     */
    public static class InputRow {
        private final StringProperty name;
        private final StringProperty value;

        public InputRow(String name, String value) {
            this.name = new SimpleStringProperty(name);
            this.value = new SimpleStringProperty(value);
        }

        public String getName() {
            return name.get();
        }

        public void setName(String value) {
            name.set(value);
        }

        public StringProperty nameProperty() {
            return name;
        }

        public String getValue() {
            return value.get();
        }

        public void setValue(String value) {
            this.value.set(value);
        }

        public StringProperty valueProperty() {
            return value;
        }
    }

    /**
     * Data model for cost rows (Year, Non-Energy Cost, optional OM-fixed, optional OM-var).
     */
    public static class CostRow {
        private final StringProperty year;
        private final StringProperty cost;
        private final StringProperty omFixed;
        private final StringProperty omVar;

        public CostRow(String year, String cost, String omFixed, String omVar) {
            this.year = new SimpleStringProperty(year);
            this.cost = new SimpleStringProperty(cost);
            this.omFixed = new SimpleStringProperty(omFixed);
            this.omVar = new SimpleStringProperty(omVar);
        }

        public String getYear() {
            return year.get();
        }

        public void setYear(String value) {
            year.set(value);
        }

        public StringProperty yearProperty() {
            return year;
        }

        public String getCost() {
            return cost.get();
        }

        public void setCost(String value) {
            cost.set(value);
        }

        public StringProperty costProperty() {
            return cost;
        }

        public String getOmFixed() {
            return omFixed.get();
        }

        public void setOmFixed(String value) {
            omFixed.set(value);
        }

        public StringProperty omFixedProperty() {
            return omFixed;
        }

        public String getOmVar() {
            return omVar.get();
        }

        public void setOmVar(String value) {
            omVar.set(value);
        }

        public StringProperty omVarProperty() {
            return omVar;
        }
    }

    /**
     * Data model for Non-CO2 emission factor rows (Year, Pollutant, Value).
     */
    public static class EmissionFactorRow {
        private final StringProperty year;
        private final StringProperty pollutantName;
        private final StringProperty emissionValue;

        public EmissionFactorRow(String year, String pollutantName, String emissionValue) {
            this.year = new SimpleStringProperty(year);
            this.pollutantName = new SimpleStringProperty(pollutantName);
            this.emissionValue = new SimpleStringProperty(emissionValue);
        }

        public String getYear() {
            return year.get();
        }

        public void setYear(String value) {
            year.set(value);
        }

        public StringProperty yearProperty() {
            return year;
        }

        public String getPollutantName() {
            return pollutantName.get();
        }

        public void setPollutantName(String value) {
            pollutantName.set(value);
        }

        public StringProperty pollutantNameProperty() {
            return pollutantName;
        }

        public String getEmissionValue() {
            return emissionValue.get();
        }

        public void setEmissionValue(String value) {
            emissionValue.set(value);
        }

        public StringProperty emissionValueProperty() {
            return emissionValue;
        }
    }

    /**
     * Data model for secondary output rows (Year, Output Name, Output Ratio).
     */
    public static class SecondaryOutputRow {
        private final StringProperty year;
        private final StringProperty outputName;
        private final StringProperty outputRatio;

        public SecondaryOutputRow(String year, String outputName, String outputRatio) {
            this.year = new SimpleStringProperty(year);
            this.outputName = new SimpleStringProperty(outputName);
            this.outputRatio = new SimpleStringProperty(outputRatio);
        }

        public String getYear() {
            return year.get();
        }

        public void setYear(String value) {
            year.set(value);
        }

        public StringProperty yearProperty() {
            return year;
        }

        public String getOutputName() {
            return outputName.get();
        }

        public void setOutputName(String value) {
            outputName.set(value);
        }

        public StringProperty outputNameProperty() {
            return outputName;
        }

        public String getOutputRatio() {
            return outputRatio.get();
        }

        public void setOutputRatio(String value) {
            outputRatio.set(value);
        }

        public StringProperty outputRatioProperty() {
            return outputRatio;
        }
    }
}
