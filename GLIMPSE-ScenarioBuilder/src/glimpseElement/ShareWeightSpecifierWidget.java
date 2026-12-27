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

import glimpseUtil.FileChooserPlus;
import glimpseUtil.GLIMPSEFiles;
import glimpseUtil.GLIMPSEStyles;
import glimpseUtil.GLIMPSEUtils;
import glimpseUtil.GLIMPSEVariables;
import glimpseUtil.UtilsDialogs;
import gui.Client;
import java.io.File;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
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
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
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
 * Widget for overriding the share weights of an existing GCAM technology by
 * generating a Scenario Component Library XML add-on file. Supports selecting a
 * technology from the tech_bnds file (or entering values manually), targeting
 * specific regions or the global technology database, and specifying an
 * interpolation rule with start/end year, optional start/end share-weight
 * values, and interpolation function.
 */
public class ShareWeightSpecifierWidget {

    private static final double INITIAL_DIALOG_WIDTH = 1120;
    private static final double INITIAL_DIALOG_HEIGHT = 720;
    private static final double MIN_DIALOG_WIDTH = 820;
    private static final double MIN_DIALOG_HEIGHT = 540;
    private static final double TREE_ROW_HEIGHT = 24;
    private static final double TREE_EXTRA_CHROME_HEIGHT = 76;
    private static final String WINDOW_PREF_KEY_PREFIX = "share.weight.specifier.widget.window";
    private static final String BASE_WINDOW_TITLE = "Tech Share Weight Specifier";

    private static final String PLACEMENT_REGION = "Selected Regions (stub-technology override)";
    private static final String PLACEMENT_GLOBAL_DB = "Global Tech Database (all regions)";

    private static final String DEFAULT_SECTOR_CLASS = "supplysector";
    private static final String DEFAULT_TECH_CLASS = "stub-technology";

    private final GLIMPSEVariables vars = GLIMPSEVariables.getInstance();
    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();
    private final GLIMPSEStyles styles = GLIMPSEStyles.getInstance();
    private final GLIMPSEUtils utils = GLIMPSEUtils.getInstance();

    private Stage stage;
    private boolean dirty;
    private boolean suppressDirtyTracking;
    private final Map<Integer, TitledPane> sectionPanes = new LinkedHashMap<>();
    private ShareWeightSpec loadedSpec;
    private File editingFile;
    private Runnable onSaved;

    // Runtime options loaded from tech_bnd_list via GLIMPSEVariables.getTechInfo()
    private final Set<String> techBoundSectors = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> techBoundSubsectors = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> techBoundTechnologies = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, Set<String>> subsectorsBySector = new LinkedHashMap<>();
    private final Map<String, Set<String>> technologiesBySectorSubsector = new LinkedHashMap<>();
    private final List<TechEntry> allTechEntries = new ArrayList<>();
    private boolean updatingCombos;

    // Section 1: Technology Selection
    private ComboBox<String> placementCombo;
    private TextField filterField;
    private ComboBox<String> quickPickCombo;
    private ComboBox<String> sectorCombo;
    private ComboBox<String> subsectorCombo;
    private ComboBox<String> techCombo;

    // Section 2: Regions
    private PaneForCountryStateTree regionTreePane;
    private Label regionHintLabel;
    private Label regionCountLabel;

    // Section 3: Share Weight Rule
    private TextField startYearField;
    private TextField startValueField;
    private TextField endYearField;
    private TextField endValueField;
    private ComboBox<String> interpolationCombo;
    private ComboBox<String> overwritePolicyCombo;
    private CheckBox deleteExistingCheckBox;

    // Section 4: Advanced XML Structure
    private ComboBox<String> sectorClassCombo;
    private ComboBox<String> technologyClassCombo;

    // Section 5: Expected Model Values
    private TableView<ExpectedValueRow> expectedValuesTable;
    private final ObservableList<ExpectedValueRow> expectedValueRows = FXCollections.observableArrayList();

    // Preview & Status
    private TextArea xmlPreviewArea;
    private TextArea validationArea;
    private Label statusLabel;

    /**
     * Opens the Tech Share Weight Specifier pre-populated with previously saved metadata.
     */
    public void showEdit(File file, ShareWeightSpec spec, Runnable onSaved) {
        this.editingFile = file;
        this.loadedSpec = spec;
        this.onSaved = onSaved;
        createAndShow();
    }

    /**
     * Opens the Tech Share Weight Specifier dialog window.
     */
    public void createAndShow() {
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

        suppressDirtyTracking = true;
        loadTechBoundOptions();
        BorderPane root = buildRoot();
        if (loadedSpec != null) {
            restoreSettings(loadedSpec);
        }
        applyPlacementUiState();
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
            if (dirty && !utils.confirmAction("Close Tech Share Weight Specifier and discard unsaved changes?")) {
                e.consume();
            }
        });
        stage.setOnHidden(e -> Client.persistDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT));

        stage.show();
    }

    private void restoreSettings(ShareWeightSpec s) {
        updatingCombos = true;
        try {
            placementCombo.setValue(s.globalDb ? PLACEMENT_GLOBAL_DB : PLACEMENT_REGION);
            setComboText(sectorCombo, s.sectorName);
            Set<String> matchingSubsectors = subsectorsBySector.get(safeTrim(s.sectorName).toLowerCase(Locale.ROOT));
            subsectorCombo.getItems().setAll(
                    (matchingSubsectors != null && !matchingSubsectors.isEmpty())
                            ? matchingSubsectors
                            : techBoundSubsectors);
            setComboText(subsectorCombo, s.subsectorName);
            Set<String> matchingTechs = technologiesBySectorSubsector.get(key(s.sectorName, s.subsectorName));
            techCombo.getItems().setAll(
                    (matchingTechs != null && !matchingTechs.isEmpty())
                            ? matchingTechs
                            : techBoundTechnologies);
            setComboText(techCombo, s.techName);

            startYearField.setText(safeTrim(s.startYear));
            endYearField.setText(safeTrim(s.endYear));
            startValueField.setText(safeTrim(s.startValue));
            endValueField.setText(safeTrim(s.endValue));
            if (!safeTrim(s.interpolationFunction).isEmpty()) {
                interpolationCombo.setValue(safeTrim(s.interpolationFunction));
            }
            if (!safeTrim(s.overwritePolicy).isEmpty()) {
                overwritePolicyCombo.setValue(safeTrim(s.overwritePolicy));
            }
            deleteExistingCheckBox.setSelected(s.deleteExisting);
            if (!safeTrim(s.sectorClass).isEmpty()) {
                setComboText(sectorClassCombo, s.sectorClass);
            }
            if (!safeTrim(s.technologyClass).isEmpty()) {
                setComboText(technologyClassCombo, s.technologyClass);
            }

            if (regionTreePane != null && regionTreePane.getTree() != null) {
                TreeItem<String> root = regionTreePane.getTree().getRoot();
                if (root instanceof CheckBoxTreeItem<?> checkRoot) {
                    checkRoot.setSelected(false);
                }
                restoreRegionSelection(root, new HashSet<>(s.regions == null ? List.of() : s.regions));
            }
        } finally {
            updatingCombos = false;
        }
    }

    private void restoreRegionSelection(TreeItem<String> node, Set<String> selected) {
        if (node == null) {
            return;
        }
        if (selected.contains(node.getValue()) && node instanceof CheckBoxTreeItem<?> checkNode) {
            checkNode.setSelected(true);
        }
        for (TreeItem<String> child : node.getChildren()) {
            restoreRegionSelection(child, selected);
        }
    }

    private BorderPane buildRoot() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopSection());

        SplitPane splitPane = new SplitPane();
        splitPane.getItems().addAll(buildFormPane(), buildPreviewPane());
        splitPane.setDividerPositions(0.54);
        root.setCenter(splitPane);

        root.setBottom(buildBottomSection());
        return root;
    }

    private VBox buildTopSection() {
        VBox vbox = new VBox(4);
        vbox.setPadding(new Insets(8, 10, 4, 10));

        Label titleLabel = new Label("Tech Share Weight Specifier (GCAM XML)");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");

        Button toggleSectionsButton = new Button("+/-");
        toggleSectionsButton.setTooltip(new Tooltip("Expand all sections; collapse all when all are expanded."));
        toggleSectionsButton.setAccessibleText("Expand or collapse all sections");
        toggleSectionsButton.setOnAction(e -> {
            boolean expand = sectionPanes.values().stream().anyMatch(pane -> !pane.isExpanded());
            sectionPanes.values().forEach(pane -> pane.setExpanded(expand));
        });
        HBox titleRow = new HBox(10, titleLabel, toggleSectionsButton);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label descLabel = new Label(
                "Override share weights for an existing technology from tech_bnds and save a GCAM XML add-on file "
                        + "for the Scenario Component Library. Start and end values are optional.");
        descLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #666;");
        descLabel.setWrapText(true);

        vbox.getChildren().addAll(titleRow, descLabel, new Separator());
        return vbox;
    }

    private ScrollPane buildFormPane() {
        VBox form = new VBox(8);
        form.setPadding(new Insets(8));

        form.getChildren().addAll(
                buildTechnologySelectionSection(),
                buildRegionPane(),
                buildShareWeightRuleSection(),
                buildAdvancedStructureSection(),
                buildExpectedValuesSection()
        );

        ScrollPane scrollPane = new ScrollPane(form);
        scrollPane.setFitToWidth(true);
        return scrollPane;
    }

    private VBox buildTechnologySelectionSection() {
        GridPane grid = createFormGrid();

        placementCombo = new ComboBox<>();
        placementCombo.getItems().addAll(PLACEMENT_REGION, PLACEMENT_GLOBAL_DB);
        placementCombo.setValue(PLACEMENT_REGION);
        placementCombo.setMaxWidth(Double.MAX_VALUE);
        placementCombo.setTooltip(new Tooltip(
                "Selected Regions writes a <stub-technology> share-weight override under each selected <region>. "
                        + "Global Tech Database writes the override under <global-technology-database>/<location-info>."));
        placementCombo.setOnAction(e -> {
            applyPlacementUiState();
            markDirtyAndRefresh();
        });

        filterField = new TextField();
        filterField.setPromptText("Filter tech_bnds entries (sector, subsector, or technology)...");
        filterField.textProperty().addListener((obs, oldVal, newVal) -> updateQuickPickItems());

        quickPickCombo = new ComboBox<>();
        quickPickCombo.setMaxWidth(Double.MAX_VALUE);
        quickPickCombo.setPromptText("Select from tech_bnds list...");
        quickPickCombo.setTooltip(new Tooltip("Choose a technology from tech_bnds to populate Sector, Subsector, and Technology."));
        quickPickCombo.setOnAction(e -> onQuickPickSelected());
        updateQuickPickItems();

        sectorCombo = createEditableCombo(techBoundSectors, "Select or enter sector name");
        sectorCombo.setOnAction(e -> onSectorChanged());
        sectorCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingCombos) {
                onSectorChanged();
                markDirtyAndRefresh();
            }
        });

        subsectorCombo = createEditableCombo(techBoundSubsectors, "Select or enter subsector (use => for nested)");
        subsectorCombo.setTooltip(new Tooltip("Use '=>' to separate nested subsectors (e.g., parent => child)."));
        subsectorCombo.setOnAction(e -> onSubsectorChanged());
        subsectorCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingCombos) {
                onSubsectorChanged();
                markDirtyAndRefresh();
            }
        });

        techCombo = createEditableCombo(techBoundTechnologies, "Select or enter technology name");
        techCombo.setOnAction(e -> {
            if (!updatingCombos) {
                markDirtyAndRefresh();
            }
        });
        techCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingCombos) {
                markDirtyAndRefresh();
            }
        });

        int row = 0;
        addGridRow(grid, row++, new Label("Placement *:"), placementCombo);
        addGridRow(grid, row++, new Label("Search tech_bnds:"), filterField);
        addGridRow(grid, row++, new Label("Quick Pick:"), quickPickCombo);
        addGridRow(grid, row++, new Label("Sector *:"), sectorCombo);
        addGridRow(grid, row++, new Label("Subsector *:"), subsectorCombo);
        addGridRow(grid, row++, new Label("Technology *:"), techCombo);

        VBox box = new VBox(6, grid);
        if (allTechEntries.isEmpty()) {
            Label note = new Label("Note: No entries were loaded from tech_bnds. You can type Sector, Subsector, and Technology manually.");
            note.setStyle("-fx-font-size: 10.5; -fx-text-fill: #8a6d3b;");
            note.setWrapText(true);
            box.getChildren().add(note);
        }
        return wrapSection("1. Technology Selection", box, true);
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
        return wrapSection("2. Regions", box, false);
    }

    private VBox buildShareWeightRuleSection() {
        GridPane grid = createFormGrid();

        startYearField = new TextField("2025");
        startYearField.setPromptText("e.g., 2025");
        startValueField = new TextField();
        startValueField.setPromptText("Optional (blank = omit)");
        startValueField.setTooltip(new Tooltip("Optional starting share-weight written as a <period>/<share-weight> at Start Year."));

        Label startValLabel = new Label("Value:");
        startValLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox startBox = new HBox(6, startYearField, startValLabel, startValueField);
        startBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(startYearField, Priority.ALWAYS);
        HBox.setHgrow(startValueField, Priority.ALWAYS);

        endYearField = new TextField("2050");
        endYearField.setPromptText("e.g., 2050");
        endValueField = new TextField();
        endValueField.setPromptText("Optional (blank = omit)");
        endValueField.setTooltip(new Tooltip("Optional ending share-weight written as a <period>/<share-weight> at End Year."));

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

        overwritePolicyCombo = new ComboBox<>();
        overwritePolicyCombo.getItems().addAll("ALWAYS", "NEVER", "INTERPOLATED");
        overwritePolicyCombo.setValue("ALWAYS");
        overwritePolicyCombo.setMaxWidth(Double.MAX_VALUE);
        overwritePolicyCombo.setTooltip(new Tooltip(
                "GCAM <overwrite-policy warn=\"0\"> inside <interpolation-rule>: ALWAYS, NEVER, or INTERPOLATED."));
        overwritePolicyCombo.setOnAction(e -> markDirtyAndRefresh());

        deleteExistingCheckBox = new CheckBox("Delete existing interpolation rules (delete=\"1\")");
        deleteExistingCheckBox.setSelected(true);
        deleteExistingCheckBox.setTooltip(new Tooltip(
                "Adds delete=\"1\" on <interpolation-rule> so GCAM replaces existing share-weight interpolation rules for this technology."));
        deleteExistingCheckBox.setOnAction(e -> markDirtyAndRefresh());

        int row = 0;
        addGridRow(grid, row++, new Label("Start Year *:"), startBox);
        addGridRow(grid, row++, new Label("End Year *:"), endBox);
        addGridRow(grid, row++, new Label("Interpolation *:"), interpolationCombo);
        addGridRow(grid, row++, new Label("Overwrite Policy *:"), overwritePolicyCombo);
        addGridRow(grid, row++, new Label("Override Mode:"), deleteExistingCheckBox);

        attachRefreshListeners(startYearField, startValueField, endYearField, endValueField);

        Label hint = new Label(
                "Leave Start Value and/or End Value blank to emit only the interpolation rule without overriding that period's share-weight value.");
        hint.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");
        hint.setWrapText(true);

        return wrapSection("3. Share Weight Rule", new VBox(8, grid, hint), false);
    }

    private VBox buildAdvancedStructureSection() {
        GridPane grid = createFormGrid();

        sectorClassCombo = new ComboBox<>();
        sectorClassCombo.setEditable(true);
        sectorClassCombo.getItems().addAll("supplysector", "pass-through-sector", "tranSupplysector");
        sectorClassCombo.setValue(DEFAULT_SECTOR_CLASS);
        sectorClassCombo.setMaxWidth(Double.MAX_VALUE);
        sectorClassCombo.setTooltip(new Tooltip("XML element name for the sector (default: supplysector)."));
        sectorClassCombo.setOnAction(e -> markDirtyAndRefresh());
        sectorClassCombo.getEditor().textProperty().addListener((obs, o, n) -> markDirtyAndRefresh());

        technologyClassCombo = new ComboBox<>();
        technologyClassCombo.setEditable(true);
        technologyClassCombo.getItems().addAll("stub-technology", "technology", "tranTechnology");
        technologyClassCombo.setValue(DEFAULT_TECH_CLASS);
        technologyClassCombo.setMaxWidth(Double.MAX_VALUE);
        technologyClassCombo.setTooltip(new Tooltip("XML element name for the technology (default: stub-technology for regional overrides)."));
        technologyClassCombo.setOnAction(e -> markDirtyAndRefresh());
        technologyClassCombo.getEditor().textProperty().addListener((obs, o, n) -> markDirtyAndRefresh());

        addGridRow(grid, 0, new Label("Sector XML class:"), sectorClassCombo);
        addGridRow(grid, 1, new Label("Technology XML class:"), technologyClassCombo);

        Label hint = new Label(
                "For most GCAM technologies, keep supplysector and stub-technology. "
                        + "For transportation sectors, choose tranSupplysector / tranTechnology.");
        hint.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");
        hint.setWrapText(true);

        return wrapSection("4. Advanced XML Structure", new VBox(8, grid, hint), false);
    }

    private VBox buildExpectedValuesSection() {
        expectedValuesTable = new TableView<>(expectedValueRows);
        expectedValuesTable.setPrefHeight(190);
        expectedValuesTable.setEditable(false);
        expectedValuesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        expectedValuesTable.setPlaceholder(new Label("Enter a valid Start Year and End Year to preview expected model values."));

        TableColumn<ExpectedValueRow, String> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(cell -> cell.getValue().yearProperty());
        yearCol.setPrefWidth(90);

        TableColumn<ExpectedValueRow, String> valueCol = new TableColumn<>("Expected Share Weight");
        valueCol.setCellValueFactory(cell -> cell.getValue().valueProperty());

        expectedValuesTable.getColumns().add(yearCol);
        expectedValuesTable.getColumns().add(valueCol);

        Label note = new Label(
                "Note: Values shown are an estimate of what the model is expected to use and may be different "
                        + "than shown if starting and ending values are not specified (or for s-curve interpolation).");
        note.setStyle("-fx-font-size: 10.5; -fx-text-fill: #666;");
        note.setWrapText(true);

        return wrapSection("5. Expected Model Values", new VBox(8, expectedValuesTable, note), false);
    }

    private VBox buildPreviewPane() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));

        Label previewTitle = new Label("Live GCAM XML Preview");
        previewTitle.setStyle("-fx-font-weight: bold;");

        Button findButton = new Button("Find");
        findButton.setTooltip(new Tooltip("Find text in the XML preview (Ctrl+F)."));
        HBox previewHeader = new HBox(8, previewTitle, findButton);
        previewHeader.setAlignment(Pos.CENTER_LEFT);

        TextField searchField = new TextField();
        searchField.setPromptText("Find text in preview");
        CheckBox matchCase = new CheckBox("Match case");
        Button findNextButton = new Button("Find Next");
        Button closeSearchButton = new Button("Close");
        Label searchStatus = new Label();
        FlowPane searchBar = new FlowPane(6, 6,
                searchField, findNextButton, matchCase, closeSearchButton, searchStatus);
        searchBar.setVisible(false);
        searchBar.setManaged(false);
        Runnable showSearch = () -> {
            searchBar.setManaged(true);
            searchBar.setVisible(true);
            searchField.requestFocus();
            searchField.selectAll();
        };
        findButton.setOnAction(e -> showSearch.run());
        closeSearchButton.setOnAction(e -> {
            searchBar.setVisible(false);
            searchBar.setManaged(false);
            xmlPreviewArea.requestFocus();
        });
        findNextButton.setOnAction(e -> findInPreview(
                searchField.getText(), matchCase.isSelected(), searchStatus));
        searchField.setOnAction(e -> findNextButton.fire());
        searchField.textProperty().addListener((obs, oldValue, newValue) -> searchStatus.setText(""));
        matchCase.setOnAction(e -> searchStatus.setText(""));
        box.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN).match(e)) {
                showSearch.run();
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE && searchBar.isVisible()) {
                closeSearchButton.fire();
                e.consume();
            }
        });

        validationArea = new TextArea();
        validationArea.setEditable(false);
        validationArea.setWrapText(true);
        validationArea.setPrefRowCount(4);
        validationArea.setStyle("-fx-text-fill: #aa2200; -fx-font-size: 11;");

        xmlPreviewArea = new TextArea();
        xmlPreviewArea.setEditable(false);
        xmlPreviewArea.setWrapText(false);
        xmlPreviewArea.setStyle("-fx-font-family: monospace; -fx-font-size: 11.5;");
        VBox.setVgrow(xmlPreviewArea, Priority.ALWAYS);

        box.getChildren().addAll(previewHeader, searchBar, validationArea, xmlPreviewArea);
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
        saveButton.setTooltip(new Tooltip("Choose a filename to save this share-weight override XML component."));
        saveButton.setOnAction(e -> saveXmlFile());

        Button closeButton = new Button("Close");
        closeButton.setOnAction(e -> {
            if (!dirty || utils.confirmAction("Close Tech Share Weight Specifier and discard unsaved changes?")) {
                stage.close();
            }
        });

        hbox.getChildren().addAll(statusLabel, spacer, saveButton, closeButton);
        return hbox;
    }

    private void loadTechBoundOptions() {
        techBoundSectors.clear();
        techBoundSubsectors.clear();
        techBoundTechnologies.clear();
        subsectorsBySector.clear();
        technologiesBySectorSubsector.clear();
        allTechEntries.clear();

        String[][] matrix = null;
        try {
            files.ensureTechBoundFileContentLoaded();
            matrix = vars.getTechInfo();
        } catch (Exception ex) {
            System.err.println("ShareWeightSpecifierWidget: unable to read tech_bnd_list from vars.getTechInfo(): " + ex.getMessage());
        }
        if (matrix == null || matrix.length == 0) {
            return;
        }

        Set<String> seenEntries = new LinkedHashSet<>();
        for (String[] row : matrix) {
            if (row == null || row.length < 3) {
                continue;
            }
            String sector = safeTrim(row[0]);
            String subsector = safeTrim(row[1]);
            String tech = safeTrim(row[2]);
            if (sector.isEmpty() && subsector.isEmpty() && tech.isEmpty()) {
                continue;
            }
            if (!sector.isEmpty()) {
                techBoundSectors.add(sector);
                if (!subsector.isEmpty()) {
                    subsectorsBySector
                            .computeIfAbsent(sector.toLowerCase(Locale.ROOT), k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER))
                            .add(subsector);
                }
            }
            if (!subsector.isEmpty()) {
                techBoundSubsectors.add(subsector);
            }
            if (!tech.isEmpty()) {
                techBoundTechnologies.add(tech);
                String pairKey = key(sector, subsector);
                technologiesBySectorSubsector
                        .computeIfAbsent(pairKey, k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER))
                        .add(tech);
            }
            String display = sector + " : " + subsector + " : " + tech;
            if (seenEntries.add(display.toLowerCase(Locale.ROOT))) {
                allTechEntries.add(new TechEntry(sector, subsector, tech, display));
            }
        }
        allTechEntries.sort((a, b) -> a.display.compareToIgnoreCase(b.display));
    }

    private void updateQuickPickItems() {
        if (quickPickCombo == null) {
            return;
        }
        String filter = filterField == null ? "" : safeTrim(filterField.getText()).toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (TechEntry entry : allTechEntries) {
            if (filter.isEmpty() || entry.display.toLowerCase(Locale.ROOT).contains(filter)) {
                matches.add(entry.display);
            }
        }
        boolean wasUpdating = updatingCombos;
        updatingCombos = true;
        try {
            String previous = quickPickCombo.getValue();
            quickPickCombo.getItems().setAll(matches);
            if (previous != null && matches.contains(previous)) {
                quickPickCombo.setValue(previous);
            } else {
                quickPickCombo.setValue(null);
            }
        } finally {
            updatingCombos = wasUpdating;
        }
    }

    private void onQuickPickSelected() {
        if (updatingCombos) {
            return;
        }
        String selectedDisplay = quickPickCombo.getValue();
        if (selectedDisplay == null || selectedDisplay.isEmpty()) {
            return;
        }
        TechEntry match = null;
        for (TechEntry entry : allTechEntries) {
            if (entry.display.equals(selectedDisplay)) {
                match = entry;
                break;
            }
        }
        if (match == null) {
            return;
        }
        updatingCombos = true;
        try {
            setComboText(sectorCombo, match.sector);
            Set<String> matchingSubsectors = subsectorsBySector.get(match.sector.toLowerCase(Locale.ROOT));
            subsectorCombo.getItems().setAll(
                    (matchingSubsectors != null && !matchingSubsectors.isEmpty())
                            ? matchingSubsectors
                            : techBoundSubsectors);
            setComboText(subsectorCombo, match.subsector);

            Set<String> matchingTechs = technologiesBySectorSubsector.get(key(match.sector, match.subsector));
            techCombo.getItems().setAll(
                    (matchingTechs != null && !matchingTechs.isEmpty())
                            ? matchingTechs
                            : techBoundTechnologies);
            setComboText(techCombo, match.technology);
        } finally {
            updatingCombos = false;
        }
        markDirtyAndRefresh();
    }

    private void onSectorChanged() {
        if (updatingCombos) {
            return;
        }
        updatingCombos = true;
        try {
            String sector = getComboText(sectorCombo);
            String currentSubsector = getComboText(subsectorCombo);

            Set<String> matchingSubsectors = subsectorsBySector.get(sector.toLowerCase(Locale.ROOT));
            subsectorCombo.getItems().setAll(
                    (matchingSubsectors != null && !matchingSubsectors.isEmpty())
                            ? matchingSubsectors
                            : techBoundSubsectors);
            if (!currentSubsector.isEmpty()) {
                subsectorCombo.getEditor().setText(currentSubsector);
            }
            refreshTechComboOptions();
        } finally {
            updatingCombos = false;
        }
    }

    private void onSubsectorChanged() {
        if (updatingCombos) {
            return;
        }
        updatingCombos = true;
        try {
            refreshTechComboOptions();
        } finally {
            updatingCombos = false;
        }
    }

    private void refreshTechComboOptions() {
        String sector = getComboText(sectorCombo);
        String subsector = getComboText(subsectorCombo);
        String currentTech = getComboText(techCombo);
        Set<String> matchingTechs = technologiesBySectorSubsector.get(key(sector, subsector));
        techCombo.getItems().setAll(
                (matchingTechs != null && !matchingTechs.isEmpty())
                        ? matchingTechs
                        : techBoundTechnologies);
        if (!currentTech.isEmpty()) {
            techCombo.getEditor().setText(currentTech);
        }
    }

    private void applyPlacementUiState() {
        boolean isGlobal = PLACEMENT_GLOBAL_DB.equals(placementCombo.getValue());
        if (regionHintLabel != null) {
            regionHintLabel.setText(isGlobal
                    ? "Global Tech Database writes one <global-technology-database>/<location-info> override (region selection is not used)."
                    : "Check one or more regions to receive the <stub-technology> share-weight override.");
        }
        if (regionTreePane != null) {
            regionTreePane.setDisable(isGlobal);
        }
        updateRegionCountLabel();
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

    private List<String> getSelectedRegions() {
        List<String> regions = new ArrayList<>();
        if (regionTreePane == null || regionTreePane.getTree() == null) {
            return regions;
        }
        String[] selected = utils.getAllSelectedRegions(regionTreePane.getTree());
        if (selected != null) {
            for (String r : selected) {
                String trimmed = safeTrim(r);
                if (!trimmed.isEmpty()) {
                    regions.add(trimmed);
                }
            }
        }
        return regions;
    }

    private void updateRegionCountLabel() {
        if (regionCountLabel == null) {
            return;
        }
        if (PLACEMENT_GLOBAL_DB.equals(placementCombo.getValue())) {
            regionCountLabel.setText("Placement: Global Tech Database (all regions)");
        } else {
            regionCountLabel.setText("Selected: " + getSelectedRegions().size() + " region(s)");
        }
    }

    private ShareWeightSpec captureSpec() {
        ShareWeightSpec spec = new ShareWeightSpec();
        spec.globalDb = PLACEMENT_GLOBAL_DB.equals(placementCombo.getValue());
        spec.sectorName = getComboText(sectorCombo);
        spec.subsectorName = getComboText(subsectorCombo);
        spec.techName = getComboText(techCombo);
        spec.regions = getSelectedRegions();
        spec.startYear = safeTrim(startYearField.getText());
        spec.endYear = safeTrim(endYearField.getText());
        spec.startValue = safeTrim(startValueField.getText());
        spec.endValue = safeTrim(endValueField.getText());
        spec.interpolationFunction = safeTrim(interpolationCombo.getValue());
        spec.overwritePolicy = safeTrim(overwritePolicyCombo.getValue());
        spec.deleteExisting = deleteExistingCheckBox.isSelected();
        spec.sectorClass = getComboText(sectorClassCombo);
        spec.technologyClass = getComboText(technologyClassCombo);
        return spec;
    }

    private void refreshPreview() {
        updateRegionCountLabel();
        ShareWeightSpec spec = captureSpec();
        List<String> errors = validateSpec(spec);

        List<ExpectedValueRow> computed = computeExpectedValues(spec);
        expectedValueRows.setAll(computed);

        updateSectionCompletion(1, !spec.sectorName.isEmpty() && !spec.subsectorName.isEmpty() && !spec.techName.isEmpty());
        updateSectionCompletion(2, spec.globalDb || !spec.regions.isEmpty());
        updateSectionCompletion(3, validateRuleFields(spec).isEmpty());
        updateSectionCompletion(4, !spec.sectorClass.isEmpty() && !spec.technologyClass.isEmpty());
        updateSectionCompletion(5, !computed.isEmpty());

        if (!errors.isEmpty()) {
            validationArea.setText("Incomplete or invalid fields:\n• " + String.join("\n• ", errors));
            validationArea.setVisible(true);
            validationArea.setManaged(true);
            xmlPreviewArea.setText("");
            statusLabel.setText(errors.size() + " issue(s) to fix");
            statusLabel.setStyle("-fx-text-fill: #aa2200;");
            return;
        }

        try {
            String xml = generateXml(spec);
            validationArea.setText("");
            validationArea.setVisible(false);
            validationArea.setManaged(false);
            xmlPreviewArea.setText(xml);
            statusLabel.setText("Valid XML ready to save");
            statusLabel.setStyle("-fx-text-fill: #008800;");
        } catch (Exception ex) {
            validationArea.setText("Error generating XML preview: " + ex.getMessage());
            validationArea.setVisible(true);
            validationArea.setManaged(true);
            xmlPreviewArea.setText("");
            statusLabel.setText("Preview error");
            statusLabel.setStyle("-fx-text-fill: #cc0000;");
        }
    }

    private void saveXmlFile() {
        ShareWeightSpec spec = captureSpec();
        List<String> errors = validateSpec(spec);
        if (!errors.isEmpty()) {
            refreshPreview();
            utils.warningMessage("Please fix the validation issues before saving:\n\n• " + String.join("\n• ", errors));
            return;
        }

        try {
            String xml = generateXml(spec);
            String safeBase = safeTrim(spec.techName).replaceAll("[^A-Za-z0-9_-]+", "_");
            String suggestedFilename = (safeBase.isEmpty() ? "technology" : safeBase) + "_share_weight.xml";
            File initialDir = editingFile == null ? resolveDefaultSaveDir() : editingFile.getAbsoluteFile().getParentFile();

            File file = FileChooserPlus.showSaveDialog(
                    stage,
                    "Save Share Weight Override XML",
                    initialDir,
                    editingFile == null ? suggestedFilename : editingFile.getName(),
                    new FileChooser.ExtensionFilter("XML Files", "*.xml")
            );

            if (file != null) {
                if (file.equals(editingFile) && !utils.confirmAction("Replace component " + file.getName() + "?")) {
                    return;
                }
                Files.writeString(file.toPath(), xml, StandardCharsets.UTF_8);
                editingFile = file;
                dirty = false;
                updateWindowTitle();
                statusLabel.setText("Saved: " + file.getName());
                statusLabel.setStyle("-fx-text-fill: #008800;");
                if (onSaved != null) {
                    onSaved.run();
                }

                boolean openNow = utils.selectYesOrNoDialog(
                        "Saved share-weight override XML to:\n" + file.getAbsolutePath() + "\n\nOpen file in editor now?");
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

    private void findInPreview(String query, boolean matchCase, Label status) {
        if (xmlPreviewArea == null) {
            return;
        }
        String text = xmlPreviewArea.getText();
        if (query == null || query.isEmpty()) {
            status.setText("Enter search text.");
            return;
        }
        String haystack = matchCase ? text : text.toLowerCase(Locale.ROOT);
        String needle = matchCase ? query : query.toLowerCase(Locale.ROOT);
        int start = xmlPreviewArea.getSelection().getEnd();
        int index = haystack.indexOf(needle, start);
        boolean wrapped = false;
        if (index < 0) {
            index = haystack.indexOf(needle);
            wrapped = index >= 0;
        }
        if (index < 0) {
            status.setText("Not found.");
            return;
        }
        xmlPreviewArea.requestFocus();
        xmlPreviewArea.selectRange(index, index + query.length());
        status.setText(wrapped ? "Wrapped to start." : "");
    }

    private VBox wrapSection(String title, javafx.scene.Node content, boolean expanded) {
        VBox body = new VBox(content);
        body.setPadding(new Insets(8));
        TitledPane pane = new TitledPane(title, body);
        pane.setCollapsible(true);
        pane.setExpanded(expanded);
        pane.setAnimated(false);
        pane.setMaxWidth(Double.MAX_VALUE);
        pane.setUserData(title);
        sectionPanes.put(Integer.parseInt(title.substring(0, title.indexOf('.'))), pane);
        return new VBox(pane);
    }

    private void updateSectionCompletion(int section, boolean complete) {
        TitledPane pane = sectionPanes.get(section);
        if (pane != null) {
            pane.setText((complete ? "\u2713 " : "") + pane.getUserData());
        }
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

    private ComboBox<String> createEditableCombo(Set<String> items, String prompt) {
        ComboBox<String> combo = new ComboBox<>();
        combo.setEditable(true);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setPromptText(prompt);
        if (items != null && !items.isEmpty()) {
            combo.getItems().setAll(items);
        }
        return combo;
    }

    private void attachRefreshListeners(TextField... fields) {
        for (TextField tf : fields) {
            tf.textProperty().addListener((obs, oldVal, newVal) -> markDirtyAndRefresh());
        }
    }

    private void markDirtyAndRefresh() {
        if (!suppressDirtyTracking) {
            dirty = true;
            updateWindowTitle();
        }
        if (validationArea != null && xmlPreviewArea != null) {
            refreshPreview();
        }
    }

    private void updateWindowTitle() {
        if (stage == null) {
            return;
        }
        String suffix = editingFile == null ? "" : " - " + editingFile.getName();
        stage.setTitle((dirty ? "* " : "") + BASE_WINDOW_TITLE + suffix);
    }

    /**
     * Validates the share-weight specification and returns a list of human-readable errors.
     */
    public static List<String> validateSpec(ShareWeightSpec spec) {
        List<String> errors = new ArrayList<>();
        if (spec == null) {
            errors.add("Specification is missing.");
            return errors;
        }
        if (safeTrim(spec.sectorName).isEmpty()) {
            errors.add("Sector is required.");
        }
        if (safeTrim(spec.subsectorName).isEmpty()) {
            errors.add("Subsector is required.");
        }
        if (safeTrim(spec.techName).isEmpty()) {
            errors.add("Technology is required.");
        }
        if (!spec.globalDb && (spec.regions == null || spec.regions.isEmpty())) {
            errors.add("Select at least one region (or choose Global Tech Database).");
        }
        errors.addAll(validateRuleFields(spec));
        if (safeTrim(spec.sectorClass).isEmpty()) {
            errors.add("Sector XML class is required.");
        }
        if (safeTrim(spec.technologyClass).isEmpty()) {
            errors.add("Technology XML class is required.");
        }
        return errors;
    }

    private static List<String> validateRuleFields(ShareWeightSpec spec) {
        List<String> errors = new ArrayList<>();
        Integer startYear = parseInteger(spec.startYear);
        Integer endYear = parseInteger(spec.endYear);
        if (startYear == null) {
            errors.add("Start Year must be a valid integer year.");
        }
        if (endYear == null) {
            errors.add("End Year must be a valid integer year.");
        }
        if (startYear != null && endYear != null && endYear < startYear) {
            errors.add("End Year must be greater than or equal to Start Year.");
        }
        String startVal = safeTrim(spec.startValue);
        if (!startVal.isEmpty() && parseDouble(startVal) == null) {
            errors.add("Start Value must be a valid number (or left blank).");
        }
        String endVal = safeTrim(spec.endValue);
        if (!endVal.isEmpty() && parseDouble(endVal) == null) {
            errors.add("End Value must be a valid number (or left blank).");
        }
        if (startYear != null && endYear != null && startYear.equals(endYear)
                && !startVal.isEmpty() && !endVal.isEmpty() && !startVal.equals(endVal)) {
            errors.add("Start Value and End Value must match when Start Year equals End Year.");
        }
        if (safeTrim(spec.interpolationFunction).isEmpty()) {
            errors.add("Interpolation function is required.");
        }
        String policy = safeTrim(spec.overwritePolicy);
        if (!List.of("ALWAYS", "NEVER", "INTERPOLATED").contains(policy)) {
            errors.add("Overwrite Policy must be ALWAYS, NEVER, or INTERPOLATED.");
        }
        return errors;
    }

    /**
     * Converts the share-weight rule into a preview table of values the model is expected to use
     * across 5-year model periods from startYear through endYear (inclusive).
     */
    public static List<ExpectedValueRow> computeExpectedValues(ShareWeightSpec spec) {
        List<ExpectedValueRow> rows = new ArrayList<>();
        if (spec == null) {
            return rows;
        }
        Integer startYear = parseInteger(spec.startYear);
        Integer endYear = parseInteger(spec.endYear);
        if (startYear == null || endYear == null || endYear < startYear) {
            return rows;
        }

        String startStr = safeTrim(spec.startValue);
        String endStr = safeTrim(spec.endValue);
        Double startVal = startStr.isEmpty() ? null : parseDouble(startStr);
        Double endVal = endStr.isEmpty() ? null : parseDouble(endStr);
        if ((!startStr.isEmpty() && startVal == null) || (!endStr.isEmpty() && endVal == null)) {
            return rows;
        }

        Set<Integer> years = new TreeSet<>();
        years.add(startYear);
        int firstFive = ((startYear + 4) / 5) * 5;
        for (int yr = firstFive; yr <= endYear; yr += 5) {
            years.add(yr);
        }
        years.add(endYear);

        String fn = safeTrim(spec.interpolationFunction).toLowerCase(Locale.ROOT);
        for (int yr : years) {
            String display;
            if (startYear.equals(endYear)) {
                if (startVal != null) {
                    display = formatNumber(startVal);
                } else if (endVal != null) {
                    display = formatNumber(endVal);
                } else {
                    display = "(existing model value)";
                }
            } else if (startVal != null && endVal != null) {
                double t = (double) (yr - startYear) / (double) (endYear - startYear);
                double val;
                if ("fixed".equals(fn)) {
                    val = (yr == endYear) ? endVal : startVal;
                } else if ("s-curve".equals(fn)) {
                    double smooth = t * t * (3.0 - 2.0 * t);
                    val = startVal + (endVal - startVal) * smooth;
                } else {
                    val = startVal + (endVal - startVal) * t;
                }
                display = formatNumber(val);
            } else if (startVal != null) {
                display = (yr == startYear)
                        ? formatNumber(startVal)
                        : ("fixed".equals(fn) ? formatNumber(startVal) : "(depends on existing end value)");
            } else if (endVal != null) {
                display = (yr == endYear)
                        ? formatNumber(endVal)
                        : "(depends on existing start value)";
            } else {
                display = "(depends on existing start/end values)";
            }
            rows.add(new ExpectedValueRow(String.valueOf(yr), display));
        }
        return rows;
    }

    private static String formatNumber(double val) {
        if (Double.compare(val, -0.0) == 0) {
            val = 0.0;
        }
        String s = String.format(Locale.ROOT, "%.4f", val);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return s;
    }

    /**
     * Generates a GCAM XML document overriding the share-weight rule (and optional
     * start/end share-weight period values) for the specified technology.
     */
    public static String generateXml(ShareWeightSpec spec) throws Exception {
        List<String> errors = validateSpec(spec);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errors));
        }

        String sectorName = safeTrim(spec.sectorName);
        String subsectorName = safeTrim(spec.subsectorName);
        String techName = safeTrim(spec.techName);
        String sectorClass = safeTrim(spec.sectorClass);
        String techClass = safeTrim(spec.technologyClass);
        int startYear = parseInteger(spec.startYear);
        int endYear = parseInteger(spec.endYear);
        String startVal = safeTrim(spec.startValue);
        String endVal = safeTrim(spec.endValue);
        String interpFn = safeTrim(spec.interpolationFunction);
        String overwritePolicy = safeTrim(spec.overwritePolicy);
        String[] subsectorParts = splitNestedSubsector(subsectorName);

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        doc.appendChild(doc.createComment(ShareWeightMetadata.encode(spec)));

        Element scenario = doc.createElement("scenario");
        doc.appendChild(scenario);

        Element world = doc.createElement("world");
        scenario.appendChild(world);

        if (spec.globalDb) {
            String globalSubsectorName = subsectorParts[subsectorParts.length - 1];
            if (subsectorParts.length > 1) {
                world.appendChild(doc.createComment(" Nested subsector path: " + subsectorName + " "));
            }
            Element globalDb = doc.createElement("global-technology-database");
            world.appendChild(globalDb);

            Element locationInfo = doc.createElement("location-info");
            locationInfo.setAttribute("sector-name", sectorName);
            locationInfo.setAttribute("subsector-name", globalSubsectorName);
            globalDb.appendChild(locationInfo);

            String globalTechTag = "stub-technology".equals(techClass) ? "technology" : techClass;
            locationInfo.appendChild(buildTechnologyElement(
                    doc, globalTechTag, techName, startYear, endYear, startVal, endVal, interpFn, overwritePolicy, spec.deleteExisting));
        } else {
            for (String regionName : spec.regions) {
                Element region = doc.createElement("region");
                region.setAttribute("name", safeTrim(regionName));
                world.appendChild(region);

                Element sector = doc.createElement(sectorClass);
                sector.setAttribute("name", sectorName);
                sector.setAttribute("nocreate", "1");
                region.appendChild(sector);

                Element leafSubsector = appendSubsectorChain(doc, sector, subsectorParts, techClass);
                leafSubsector.appendChild(buildTechnologyElement(
                        doc, techClass, techName, startYear, endYear, startVal, endVal, interpFn, overwritePolicy, spec.deleteExisting));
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

    private static Element buildTechnologyElement(
            Document doc,
            String techClass,
            String techName,
            int startYear,
            int endYear,
            String startVal,
            String endVal,
            String interpFnName,
            String overwritePolicy,
            boolean deleteExisting) {
        Element tech = doc.createElement(techClass);
        tech.setAttribute("name", techName);

        Element interpRule = doc.createElement("interpolation-rule");
        interpRule.setAttribute("apply-to", "share-weight");
        if (deleteExisting) {
            interpRule.setAttribute("delete", "1");
        }
        interpRule.setAttribute("from-year", String.valueOf(startYear));
        interpRule.setAttribute("to-year", String.valueOf(endYear));
        Element interpFn = doc.createElement("interpolation-function");
        interpFn.setAttribute("name", interpFnName);
        interpRule.appendChild(interpFn);
        if (!safeTrim(overwritePolicy).isEmpty()) {
            Element policyElem = doc.createElement("overwrite-policy");
            policyElem.setAttribute("warn", "0");
            policyElem.setTextContent(safeTrim(overwritePolicy));
            interpRule.appendChild(policyElem);
        }
        tech.appendChild(interpRule);

        if (!startVal.isEmpty()) {
            tech.appendChild(buildShareWeightPeriod(doc, startYear, startVal));
        }
        if (!endVal.isEmpty() && !(endYear == startYear && !startVal.isEmpty())) {
            tech.appendChild(buildShareWeightPeriod(doc, endYear, endVal));
        }

        return tech;
    }

    private static Element buildShareWeightPeriod(Document doc, int year, String value) {
        Element period = doc.createElement("period");
        period.setAttribute("year", String.valueOf(year));
        Element sw = doc.createElement("share-weight");
        sw.setTextContent(value);
        period.appendChild(sw);
        return period;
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
            String technologyClass) {
        Element parent = sectorElem;
        for (int i = 0; i < subsectorParts.length; i++) {
            boolean isLeaf = (i == subsectorParts.length - 1);
            String tag = isLeaf
                    ? ("tranTechnology".equals(technologyClass) ? "tranSubsector" : "subsector")
                    : "nesting-subsector";
            Element node = doc.createElement(tag);
            node.setAttribute("name", subsectorParts[i]);
            node.setAttribute("nocreate", "1");
            parent.appendChild(node);
            parent = node;
        }
        return parent;
    }

    private static String key(String sector, String subsector) {
        return safeTrim(sector).toLowerCase(Locale.ROOT) + "\u0000" + safeTrim(subsector).toLowerCase(Locale.ROOT);
    }

    private static String getComboText(ComboBox<String> combo) {
        if (combo == null) {
            return "";
        }
        String text = combo.isEditable() && combo.getEditor() != null
                ? combo.getEditor().getText()
                : combo.getValue();
        return safeTrim(text);
    }

    private static void setComboText(ComboBox<String> combo, String value) {
        String safe = safeTrim(value);
        combo.setValue(safe);
        if (combo.isEditable() && combo.getEditor() != null) {
            combo.getEditor().setText(safe);
        }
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
            double value = Double.parseDouble(safeTrim(text));
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static final class TechEntry {
        final String sector;
        final String subsector;
        final String technology;
        final String display;

        TechEntry(String sector, String subsector, String technology, String display) {
            this.sector = sector;
            this.subsector = subsector;
            this.technology = technology;
            this.display = display;
        }
    }

    /**
     * Table row model for the expected share-weight preview.
     */
    public static class ExpectedValueRow {
        private final StringProperty year;
        private final StringProperty value;

        public ExpectedValueRow(String year, String value) {
            this.year = new SimpleStringProperty(year);
            this.value = new SimpleStringProperty(value);
        }

        public String getYear() {
            return year.get();
        }

        public StringProperty yearProperty() {
            return year;
        }

        public String getValue() {
            return value.get();
        }

        public StringProperty valueProperty() {
            return value;
        }
    }

    /**
     * Serializable-friendly specification of a share-weight override rule.
     */
    public static class ShareWeightSpec {
        public boolean globalDb;
        public String sectorName = "";
        public String subsectorName = "";
        public String techName = "";
        public List<String> regions = new ArrayList<>();
        public String startYear = "2025";
        public String endYear = "2050";
        public String startValue = "";
        public String endValue = "";
        public String interpolationFunction = "linear";
        public String overwritePolicy = "ALWAYS";
        public boolean deleteExisting = true;
        public String sectorClass = DEFAULT_SECTOR_CLASS;
        public String technologyClass = DEFAULT_TECH_CLASS;
    }
}
