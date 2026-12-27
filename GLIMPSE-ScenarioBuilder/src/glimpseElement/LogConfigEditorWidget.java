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
 * The lead GLIMPSE & GLIMPSE- CE developer is Dr. Dan Loughlin (formerly USEPA).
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
import glimpseUtil.GLIMPSEVariables;
import glimpseUtil.UtilsDialogs;
import gui.Client;
import java.io.File;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.net.URI;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * A focused editor for GCAM log_conf.xml that supports quick presets and
 * constrained advanced edits while keeping XML serialization safe.
 */
public class LogConfigEditorWidget {

    private static final double INITIAL_DIALOG_WIDTH = 1120;
    private static final double INITIAL_DIALOG_HEIGHT = 720;
    private static final double MIN_DIALOG_WIDTH = 570;
    private static final double MIN_DIALOG_HEIGHT = 480;
    private static final String WINDOW_PREF_KEY_PREFIX = "log.config.editor.window";
    private static final double DIALOG_EXTRA_WIDTH_PADDING = 28;
    private static final double DIALOG_EXTRA_HEIGHT_PADDING = 20;
    private static final double DIALOG_MAX_SCREEN_WIDTH_FACTOR = 0.96;
    private static final double DIALOG_MAX_SCREEN_HEIGHT_FACTOR = 0.96;

    private static final String[] KNOWN_LOGGER_ORDER = {
        "main_log", "solver_log", "single_market_log", "worst_market_log", "calibration_log",
        "dependency_finder_log", "parallel-grain-log", "solver-data-log", "solver-data-key",
        "climate-log", "target_finder_log"
    };

    private static final String PRESET_MINIMAL = "Minimal";
    private static final String PRESET_NORMAL = "Normal";
    private static final String PRESET_DEBUG = "Debug";
    private static final String PRESET_QUIET = "Quiet";
    private static final String PRESET_DEFAULT = "Default";
    private static final String[] DEBUG_PRESET_TARGETS = {
        "main_log", "solver_log", "single_market_log", "worst_market_log"
    };
    private static final String[] QUIET_PRESET_TARGETS = {
        "single_market_log", "worst_market_log", "dependency_finder_log",
        "solver-data-log", "solver-data-key"
    };

    private final GLIMPSEVariables vars = GLIMPSEVariables.getInstance();
    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();
    private final GLIMPSEStyles styles = GLIMPSEStyles.getInstance();

    private final ObservableList<LoggerModel> allLoggers = FXCollections.observableArrayList();
    private final ObservableList<LoggerModel> filteredLoggers = FXCollections.observableArrayList();
    private final Map<String, LoggerModel> baselineByName = new HashMap<String, LoggerModel>();

    private final TextField searchField = new TextField();
    private final ListView<LoggerModel> loggerListView = new ListView<LoggerModel>(filteredLoggers);

    private final Label loadedFileLabel = new Label("Loaded file: --");
    private final Label savedPathLabel = new Label("Last saved: --");
    private final Label statusLabel = new Label("Status: --");
    private final Label validationLabel = new Label("Validation: --");
    private final Button detailsButton = new Button("Details");

    private final CheckBox enabledCheckBox = new CheckBox("Enable logger");
    private final TextField outputFileField = new TextField();
    private final ComboBox<String> presetCombo = new ComboBox<String>();

    private final TextField advancedNameField = new TextField();
    private final TextField advancedTypeField = new TextField();
    private final ComboBox<String> printLogWarningCombo = new ComboBox<String>();
    private final ComboBox<String> minLogWarningCombo = new ComboBox<String>();
    private final ComboBox<String> minToScreenWarningCombo = new ComboBox<String>();
    private final TextArea headerMessageArea = new TextArea();

    private final TextArea warningsArea = new TextArea();
    private final TextArea previewArea = new TextArea();

    private TabPane detailsTabPane;
    private VBox loggerDetailsPane;

    private Stage stage;
    private File currentFile;
    private Document xmlDocument;
    private boolean dirty = false;
    private boolean updatingUi = false;
    private boolean dialogAutoFitPending = false;
    private String lastSavedDisplay = "--";

    private static final List<String> PRINT_LOG_WARNING_OPTIONS = Arrays.asList(
            "0 (False) - Do not print warning-level labels",
            "1 (True) - Print warning-level labels");

    private static final List<String> WARNING_LEVEL_OPTIONS = Arrays.asList(
            "1 (DEBUG) - Very detailed troubleshooting messages",
            "2 (NOTICE) - General informational messages",
            "3 (WARNING) - Potential problems that should be reviewed",
            "4 (ERROR) - Actual errors",
            "5 (SEVERE) - Critical problems; run may not continue",
            "6 (NONE)");

    private static final String DEFAULT_SETTINGS_FILENAME = "default_log_configurator_settings.txt";
    private static final Map<String, LoggerDefaults> HARD_DEFAULTS = buildHardDefaults();
    private Map<String, LoggerDefaults> activeDefaults = HARD_DEFAULTS;

    public void createAndShow() {
        createAndShow(null);
    }

    public void createAndShow(File initialFile) {
        activeDefaults = loadDefaults();
        stage = new Stage();
        stage.setTitle("Log Configurator");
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
        installDialogAutoFitTriggers(root, scene);
        stage.setOnShown(e -> ensureDialogFitsContent(root, scene));

        stage.setOnCloseRequest(e -> {
            if (!confirmDiscardIfDirty("Close editor and discard unsaved changes?")) {
                e.consume();
            }
        });
        stage.setOnHidden(e -> Client.persistDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT));

        File defaultFile = (initialFile != null && initialFile.isFile()) ? initialFile : resolveDefaultLogConfig();
        if (defaultFile != null) {
            loadFromFile(defaultFile);
        } else {
            updateHeaderLabels();
            validationLabel.setText("Validation: no default log_conf.xml was found. Use Open to choose a file.");
            statusLabel.setText("Status: ready");
            statusLabel.setStyle("-fx-text-fill: black;");
            setDetailsButtonVisible(true);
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

    private void applyAppFontStyle(Region region) {
        if (region == null) {
            return;
        }
        region.setStyle(mergeStyle(region.getStyle(), styles.getFontStyle()));
    }

    private String mergeStyle(String existingStyle, String styleToAdd) {
        String existing = safe(existingStyle).trim();
        String addition = safe(styleToAdd).trim();
        if (addition.isEmpty()) {
            return existing;
        }
        if (existing.isEmpty()) {
            return addition;
        }
        if (existing.endsWith(";")) {
            return existing + " " + addition;
        }
        return existing + "; " + addition;
    }

    private VBox buildHeader() {
        Button openButton = new Button("Open");
        Button saveButton = new Button("Save");
        Button saveAsButton = new Button("Save As");
        Button revertButton = new Button("Revert");
        Button compareButton = new Button("Compare to Default");
        Button editRawButton = new Button("Open in Text Editor");

        openButton.setOnAction(e -> openConfigFile());
        saveButton.setOnAction(e -> saveCurrentFile());
        saveAsButton.setOnAction(e -> saveAsNewFile());
        revertButton.setOnAction(e -> {
            if (currentFile != null && confirmDiscardIfDirty("Revert to disk version and discard unsaved changes?")) {
                loadFromFile(currentFile);
            }
        });
        compareButton.setOnAction(e -> showDiffFromBaseline());
        editRawButton.setOnAction(e -> {
            if (currentFile != null) {
                files.showFileInTextEditor(currentFile.getAbsolutePath());
            }
        });
        detailsButton.setOnAction(e -> showValidationDetailsDialog());
        setDetailsButtonVisible(false);

        HBox buttonRow = new HBox(8, openButton, revertButton,
                compareButton, editRawButton, saveButton, saveAsButton);
        buttonRow.setAlignment(Pos.CENTER_LEFT);
        HBox statusRow = new HBox(8, statusLabel, validationLabel, detailsButton);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(6, buttonRow, loadedFileLabel, savedPathLabel, statusRow);
        header.setPadding(new Insets(0, 0, 10, 0));
        return header;
    }

    private BorderPane buildMainArea() {
        BorderPane pane = new BorderPane();

        pane.setLeft(buildLoggerListPanel());
        pane.setCenter(buildDetailsPanel());

        return pane;
    }

    private VBox buildLoggerListPanel() {
        searchField.setPromptText("Search logger name or output file");

        ChangeListener<Object> refreshFilter = (obs, oldVal, newVal) -> refilterLoggerList();
        searchField.textProperty().addListener(refreshFilter);

        loggerListView.setCellFactory(list -> new ListCell<LoggerModel>() {
            @Override
            protected void updateItem(LoggerModel item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                String onOff = item.enabled ? "on" : "off";
                String output = safe(item.fileName);
                String levelSummary = "P/M/S " + safe(item.printLogWarningLevel) + "/"
                        + safe(item.minLogWarningLevel) + "/" + safe(item.minToScreenWarningLevel);
                setText(item.name + "  [" + onOff + "]\n" + output + "\n" + levelSummary);
                setStyle(item.enabled ? "-fx-text-fill: #1a7f37;" : "-fx-text-fill: #666666;");
            }
        });

        loggerListView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (oldSel != null) {
                applyUiToModel(oldSel);
            }
            populateDetails(newSel);
        });

        Button debugButton = new Button("Debug");
        Button quietButton = new Button("Quiet");
        Button defaultButton = new Button("Default");

        debugButton.setOnAction(e -> applyQuickDebugPreset());
        quietButton.setOnAction(e -> applyQuietProductionPreset());
        defaultButton.setOnAction(e -> restoreDefaults());

        Label globalActionsLabel = new Label("Set globally:");
        HBox globalActions = new HBox(8, debugButton, quietButton, defaultButton);
        globalActions.setAlignment(Pos.CENTER_LEFT);

        VBox pane = new VBox(6,
                new Label("Logger list"),
                searchField,
                loggerListView,
                globalActionsLabel,
                globalActions);
        pane.setPadding(new Insets(0, 10, 0, 0));
        pane.setPrefWidth(320);
        VBox.setVgrow(loggerListView, Priority.ALWAYS);
        return pane;
    }

    private TabPane buildDetailsPanel() {
        TabPane tabs = new TabPane();
        detailsTabPane = tabs;

        Tab detailsTab = new Tab("Logger Details", buildLoggerDetailsPane());
        Tab previewTab = new Tab("Preview", buildPreviewPane());

        detailsTab.setClosable(false);
        previewTab.setClosable(false);

        tabs.getTabs().addAll(detailsTab, previewTab);
        return tabs;
    }

    private VBox buildLoggerDetailsPane() {
        presetCombo.getItems().addAll(PRESET_DEBUG, PRESET_QUIET, PRESET_DEFAULT);
        printLogWarningCombo.getItems().setAll(PRINT_LOG_WARNING_OPTIONS);
        minLogWarningCombo.getItems().setAll(WARNING_LEVEL_OPTIONS);
        minToScreenWarningCombo.getItems().setAll(WARNING_LEVEL_OPTIONS);
        printLogWarningCombo.setEditable(false);
        minLogWarningCombo.setEditable(false);
        minToScreenWarningCombo.setEditable(false);

        advancedNameField.setEditable(false);
        advancedTypeField.setEditable(false);
        headerMessageArea.setPrefRowCount(5);

        applyTooltip(presetCombo, "Applies to the selected logger only.");
        applyTooltip(printLogWarningCombo, "Whether warning-level labels are printed in log messages.");
        applyTooltip(minLogWarningCombo, "Minimum severity retained by this logger.");
        applyTooltip(minToScreenWarningCombo, "Messages from this logger that appear in the console.");
        applyTooltip(headerMessageArea, "Prefix text attached to log entries.");

        enabledCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (updatingUi) {
                return;
            }
            LoggerModel selected = loggerListView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            selected.enabled = newVal.booleanValue();
            if (!selected.enabled) {
                selected.printLogWarningLevel = "0";
                selected.minLogWarningLevel = "6";
                selected.minToScreenWarningLevel = "6";
            } else if ("6".equals(safe(selected.minLogWarningLevel))
                    && "6".equals(safe(selected.minToScreenWarningLevel))) {
                applyHardDefaultVerbosityToModel(selected);
            }
            populateDetails(selected);
            markDirtyAndRefresh();
        });

        presetCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (updatingUi || newVal == null) {
                return;
            }
            LoggerModel selected = loggerListView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            applySelectedVerbosityPreset(selected, newVal);
            populateDetails(selected);
            markDirtyAndRefresh();
        });

        outputFileField.textProperty().addListener((obs, oldVal, newVal) -> markDirtyIfUserEdit());
        printLogWarningCombo.valueProperty().addListener((obs, oldVal, newVal) -> markDirtyIfUserEdit());
        minLogWarningCombo.valueProperty().addListener((obs, oldVal, newVal) -> markDirtyIfUserEdit());
        minToScreenWarningCombo.valueProperty().addListener((obs, oldVal, newVal) -> markDirtyIfUserEdit());
        headerMessageArea.textProperty().addListener((obs, oldVal, newVal) -> markDirtyIfUserEdit());

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        int r = 0;
        grid.add(enabledCheckBox, 0, r++, 2, 1);
        grid.add(createDetailsLabel("Presets:"), 0, r);
        grid.add(presetCombo, 1, r++);
        grid.add(createDetailsLabel("Name:"), 0, r);
        grid.add(advancedNameField, 1, r++);
        grid.add(createDetailsLabel("Type:"), 0, r);
        grid.add(advancedTypeField, 1, r++);
        grid.add(createDetailsLabel("FileName:"), 0, r);
        grid.add(outputFileField, 1, r++);
        grid.add(new Separator(), 0, r++, 2, 1);
        grid.add(createDetailsLabel("printLogWarningLevel:"), 0, r);
        grid.add(printLogWarningCombo, 1, r++);
        grid.add(createDetailsLabel("minLogWarningLevel:"), 0, r);
        grid.add(minLogWarningCombo, 1, r++);
        grid.add(createDetailsLabel("minToScreenWarningLevel:"), 0, r);
        grid.add(minToScreenWarningCombo, 1, r++);
        grid.add(new Separator(), 0, r++, 2, 1);
        grid.add(createDetailsLabel("headerMessage:"), 0, r);
        grid.add(headerMessageArea, 1, r++);

        VBox box = new VBox(10, grid);
        box.setPadding(new Insets(10));
        loggerDetailsPane = box;
        return box;
    }

    private Label createDetailsLabel(String text) {
        Label label = new Label(text);
        // Prevent clipping of the label column when users run with larger font settings.
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }

    private void installDialogAutoFitTriggers(BorderPane root, Scene scene) {
        if (root == null || scene == null) {
            return;
        }
        root.styleProperty().addListener((obs, oldVal, newVal) -> requestDialogAutoFit(root, scene));
        loadedFileLabel.textProperty().addListener((obs, oldVal, newVal) -> requestDialogAutoFit(root, scene));
        savedPathLabel.textProperty().addListener((obs, oldVal, newVal) -> requestDialogAutoFit(root, scene));
        statusLabel.textProperty().addListener((obs, oldVal, newVal) -> requestDialogAutoFit(root, scene));
        validationLabel.textProperty().addListener((obs, oldVal, newVal) -> requestDialogAutoFit(root, scene));
        detailsButton.visibleProperty().addListener((obs, oldVal, newVal) -> requestDialogAutoFit(root, scene));
    }

    private void requestDialogAutoFit(BorderPane root, Scene scene) {
        if (dialogAutoFitPending || stage == null || !stage.isShowing()) {
            return;
        }
        dialogAutoFitPending = true;
        Platform.runLater(() -> {
            dialogAutoFitPending = false;
            ensureDialogFitsContent(root, scene);
        });
    }

    private void ensureDialogFitsContent(BorderPane root, Scene scene) {
        if (stage == null || root == null || scene == null) {
            return;
        }
        root.applyCss();
        root.layout();

        double contentWidth = root.prefWidth(-1);
        if (Double.isNaN(contentWidth) || contentWidth <= 0) {
            return;
        }

        double windowChromeWidth = stage.getWidth() - scene.getWidth();
        if (Double.isNaN(windowChromeWidth) || windowChromeWidth < 0) {
            windowChromeWidth = 16;
        }
        double windowChromeHeight = stage.getHeight() - scene.getHeight();
        if (Double.isNaN(windowChromeHeight) || windowChromeHeight < 0) {
            windowChromeHeight = 39;
        }

        double requiredWidth = contentWidth + windowChromeWidth + DIALOG_EXTRA_WIDTH_PADDING;
        double maxWidth = getMaxDialogWidth();
        if (maxWidth > 0) {
            requiredWidth = Math.min(requiredWidth, maxWidth);
        }

        double availableContentWidth = scene.getWidth();
        if (Double.isNaN(availableContentWidth) || availableContentWidth <= 0) {
            availableContentWidth = Math.max(0, stage.getWidth() - windowChromeWidth);
        }
        boolean widthNeedsGrowth = requiredWidth - stage.getWidth() > 1.0d
                && contentWidth - availableContentWidth > 1.0d;
        if (widthNeedsGrowth) {
            double newWidth = Math.max(stage.getWidth(), requiredWidth);
            stage.setWidth(newWidth);
            root.applyCss();
            root.layout();
        }

        double requiredHeight = getRequiredDialogHeight(root, scene, windowChromeHeight);
        double maxHeight = getMaxDialogHeight();
        if (maxHeight > 0) {
            requiredHeight = Math.min(requiredHeight, maxHeight);
        }
        double newHeight = Math.max(INITIAL_DIALOG_HEIGHT, requiredHeight);
        if (newHeight > stage.getHeight()) {
            stage.setHeight(newHeight);
        }
    }

    private double getRequiredDialogHeight(BorderPane root, Scene scene, double windowChromeHeight) {
        if (root == null || scene == null) {
            return INITIAL_DIALOG_HEIGHT;
        }
        double widthForHeight = scene.getWidth();
        if (Double.isNaN(widthForHeight) || widthForHeight <= 0) {
            widthForHeight = INITIAL_DIALOG_WIDTH;
        }

        if (loggerDetailsPane == null || detailsTabPane == null) {
            return root.prefHeight(widthForHeight) + windowChromeHeight + DIALOG_EXTRA_HEIGHT_PADDING;
        }

        double detailsWidth = detailsTabPane.getWidth();
        if (Double.isNaN(detailsWidth) || detailsWidth <= 0) {
            detailsWidth = Math.max(320, widthForHeight - 360);
        }
        double tabChromeHeight = detailsTabPane.getHeight() - loggerDetailsPane.getHeight();
        if (Double.isNaN(tabChromeHeight) || tabChromeHeight < 0) {
            tabChromeHeight = 40;
        }

        double requiredMainHeight = Math.max(0, loggerDetailsPane.prefHeight(detailsWidth)) + tabChromeHeight;
        double topHeight = root.getTop() == null ? 0 : root.getTop().prefHeight(widthForHeight);
        double bottomHeight = root.getBottom() == null ? 0 : root.getBottom().prefHeight(widthForHeight);
        Insets rootInsets = root.getInsets();
        double contentHeight = topHeight + bottomHeight + requiredMainHeight
                + rootInsets.getTop() + rootInsets.getBottom();
        return contentHeight + windowChromeHeight + DIALOG_EXTRA_HEIGHT_PADDING;
    }

    private double getMaxDialogWidth() {
        Rectangle2D visualBounds = getTargetScreenVisualBounds();
        if (visualBounds == null || visualBounds.getWidth() <= 0) {
            return -1;
        }
        return visualBounds.getWidth() * DIALOG_MAX_SCREEN_WIDTH_FACTOR;
    }

    private double getMaxDialogHeight() {
        Rectangle2D visualBounds = getTargetScreenVisualBounds();
        if (visualBounds == null || visualBounds.getHeight() <= 0) {
            return -1;
        }
        return visualBounds.getHeight() * DIALOG_MAX_SCREEN_HEIGHT_FACTOR;
    }

    private Rectangle2D getTargetScreenVisualBounds() {
        Screen targetScreen = null;
        if (stage != null) {
            double windowX = stage.getX();
            double windowY = stage.getY();
            double windowWidth = Math.max(1, stage.getWidth());
            double windowHeight = Math.max(1, stage.getHeight());
            List<Screen> matchingScreens = Screen.getScreensForRectangle(windowX, windowY, windowWidth, windowHeight);
            if (!matchingScreens.isEmpty()) {
                targetScreen = matchingScreens.get(0);
            }
        }
        if (targetScreen == null) {
            targetScreen = Screen.getPrimary();
        }
        return targetScreen == null ? null : targetScreen.getVisualBounds();
    }

    private VBox buildPreviewPane() {
        warningsArea.setEditable(false);
        warningsArea.setWrapText(true);
        warningsArea.setPrefRowCount(6);

        previewArea.setEditable(false);
        previewArea.setWrapText(false);

        VBox box = new VBox(8,
                new Label("Warnings"), warningsArea,
                new Label("XML preview"), previewArea);
        box.setPadding(new Insets(10));
        VBox.setVgrow(previewArea, Priority.ALWAYS);
        return box;
    }

    private HBox buildFooter() {
        Button closeButton = new Button("Close");
        closeButton.setCancelButton(true);
        closeButton.setOnAction(e -> {
            if (confirmDiscardIfDirty("Close editor and discard unsaved changes?")) {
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

    private void openConfigFile() {
        if (!confirmDiscardIfDirty("Open another file and discard unsaved changes?")) {
            return;
        }
        File initialDir = currentFile != null ? currentFile.getParentFile() : resolveDefaultParentDir();
        File selected = FileChooserPlus.showOpenDialog(
                UtilsDialogs.getPrimaryOwnerWindow(),
                "Open log configuration XML",
                initialDir,
                new javafx.stage.FileChooser.ExtensionFilter("XML Files", "*.xml"));
        if (selected != null) {
            loadFromFile(selected);
        }
    }

    private void saveCurrentFile() {
        if (currentFile == null) {
            saveAsNewFile();
            return;
        }
        persistToFile(currentFile);
    }

    private void saveAsNewFile() {
        File initialDir = currentFile != null ? currentFile.getParentFile() : resolveDefaultParentDir();
        String initialName = currentFile != null ? currentFile.getName() : "log_conf.xml";
        File chosen = FileChooserPlus.showSaveDialog(
                UtilsDialogs.getPrimaryOwnerWindow(),
                "Save log configuration XML",
                initialDir,
                initialName,
                new javafx.stage.FileChooser.ExtensionFilter("XML Files", "*.xml"));
        if (chosen != null) {
            persistToFile(chosen);
        }
    }

    private void loadFromFile(File file) {
        if (file == null) {
            return;
        }
        Document doc = XMLModifier.openXmlDocument(file);
        if (doc == null) {
            showError("Unable to open XML file", "Could not parse: " + file.getAbsolutePath());
            return;
        }

        this.currentFile = file;
        this.xmlDocument = doc;
        allLoggers.clear();
        filteredLoggers.clear();
        baselineByName.clear();

        List<LoggerModel> parsed = parseLoggerModels(doc);
        allLoggers.addAll(sortLoggers(parsed));
        for (LoggerModel model : allLoggers) {
            baselineByName.put(model.name, model.copyWithoutElement());
        }

        dirty = false;
        lastSavedDisplay = "--";
        refilterLoggerList();
        if (!filteredLoggers.isEmpty()) {
            loggerListView.getSelectionModel().select(0);
        } else {
            populateDetails(null);
        }
        updateStatusAndPreview();
        updateHeaderLabels();
    }

    private void persistToFile(File outFile) {
        applyCurrentSelectionToModel();
        List<String> errors = validateModels();
        if (!errors.isEmpty()) {
            showError("Cannot save invalid configuration", String.join("\n", errors));
            return;
        }
        applyModelsToDocument(xmlDocument, allLoggers);
        XMLModifier.writeXmlDocument(xmlDocument, outFile.getAbsolutePath());
        currentFile = outFile;
        dirty = false;
        lastSavedDisplay = outFile.getAbsolutePath() + " @ "
                + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        updateHeaderLabels();
        updateStatusAndPreview();
    }

    private void restoreDefaults() {
        if (allLoggers.isEmpty()) {
            return;
        }
        for (LoggerModel current : allLoggers) {
            LoggerDefaults defaults = activeDefaults.get(current.name);
            if (defaults != null) {
                defaults.applyTo(current);
            }
        }
        LoggerModel selected = loggerListView.getSelectionModel().getSelectedItem();
        populateDetails(selected);
        markDirtyAndRefresh();
    }

    private void showDiffFromBaseline() {
        applyCurrentSelectionToModel();
        StringBuilder diff = new StringBuilder();
        for (LoggerModel logger : allLoggers) {
            LoggerDefaults defaults = activeDefaults.get(logger.name);
            if (defaults == null) {
                diff.append("No default exists for logger: ").append(logger.name).append("\n");
                continue;
            }
            appendFieldDiff(diff, logger.name, "Type", defaults.type, logger.type);
            appendFieldDiff(diff, logger.name, "FileName", defaults.fileName, logger.fileName);
            appendFieldDiff(diff, logger.name, "printLogWarningLevel", defaults.printLogWarningLevel, logger.printLogWarningLevel);
            appendFieldDiff(diff, logger.name, "minLogWarningLevel", defaults.minLogWarningLevel, logger.minLogWarningLevel);
            appendFieldDiff(diff, logger.name, "minToScreenWarningLevel", defaults.minToScreenWarningLevel, logger.minToScreenWarningLevel);
            appendFieldDiff(diff, logger.name, "headerMessage", defaults.headerMessage, logger.headerMessage);
        }

        Alert alert = new Alert(AlertType.INFORMATION);
        UtilsDialogs.initDialogOwner(alert);
        UtilsDialogs.applyDialogTheme(alert);
        applyAppFontStyle(alert.getDialogPane());
        alert.setTitle("Compare to Default");
        alert.setHeaderText("Differences from default settings");
        alert.getDialogPane().setExpandableContent(new TextArea(diff.length() == 0 ? "No differences." : diff.toString()));
        alert.getDialogPane().setExpanded(true);
        alert.showAndWait();
    }

    private void appendFieldDiff(StringBuilder diff, String loggerName, String field, String before, String after) {
        String b = safe(before);
        String a = safe(after);
        if (!b.equals(a)) {
            diff.append(loggerName)
                .append(" :: ")
                .append(field)
                .append(" = '")
                .append(b)
                .append("' -> '")
                .append(a)
                .append("'\n");
        }
    }

    private void applyQuickDebugPreset() {
        applyNamedPreset("solver_log", PRESET_DEBUG, true);
        applyNamedPreset("single_market_log", PRESET_DEBUG, true);
        applyNamedPreset("worst_market_log", PRESET_DEBUG, true);
        markDirtyAndRefresh();
    }

    private void applyQuietProductionPreset() {
        applyNamedPreset("single_market_log", PRESET_MINIMAL, false);
        applyNamedPreset("worst_market_log", PRESET_MINIMAL, false);
        applyNamedPreset("dependency_finder_log", PRESET_MINIMAL, false);
        applyNamedPreset("solver-data-log", PRESET_MINIMAL, false);
        applyNamedPreset("solver-data-key", PRESET_MINIMAL, false);
        applyNamedPreset("main_log", PRESET_NORMAL, true);
        markDirtyAndRefresh();
    }

    private void applyNamedPreset(String loggerName, String preset, boolean enabled) {
        for (LoggerModel model : allLoggers) {
            if (loggerName.equalsIgnoreCase(model.name)) {
                model.enabled = enabled;
                if (enabled) {
                    applyInternalPresetToModel(model, preset);
                } else {
                    model.printLogWarningLevel = "0";
                    model.minLogWarningLevel = "6";
                    model.minToScreenWarningLevel = "6";
                }
                break;
            }
        }
        populateDetails(loggerListView.getSelectionModel().getSelectedItem());
    }

    private void refilterLoggerList() {
        applyCurrentSelectionToModel();
        filteredLoggers.clear();
        for (LoggerModel logger : allLoggers) {
            if (matchesFilter(logger)) {
                filteredLoggers.add(logger);
            }
        }

        LoggerModel selected = loggerListView.getSelectionModel().getSelectedItem();
        if (selected != null && !filteredLoggers.contains(selected) && !filteredLoggers.isEmpty()) {
            loggerListView.getSelectionModel().select(0);
        } else if (selected == null && !filteredLoggers.isEmpty()) {
            loggerListView.getSelectionModel().select(0);
        }
        loggerListView.refresh();
    }

    private boolean matchesFilter(LoggerModel logger) {
        String search = safe(searchField.getText()).toLowerCase(Locale.ROOT);
        if (!search.isEmpty()) {
            String haystack = (safe(logger.name) + " " + safe(logger.fileName)).toLowerCase(Locale.ROOT);
            if (!haystack.contains(search)) {
                return false;
            }
        }
        return true;
    }

    private void populateDetails(LoggerModel model) {
        updatingUi = true;
        try {
            if (model == null) {
                enabledCheckBox.setSelected(false);
                outputFileField.setText("");
                presetCombo.getSelectionModel().clearSelection();
                advancedNameField.setText("");
                advancedTypeField.setText("");
                printLogWarningCombo.getSelectionModel().clearSelection();
                minLogWarningCombo.getSelectionModel().clearSelection();
                minToScreenWarningCombo.getSelectionModel().clearSelection();
                headerMessageArea.setText("");
                return;
            }

            enabledCheckBox.setSelected(model.enabled);
            outputFileField.setText(safe(model.fileName));
            advancedNameField.setText(safe(model.name));
            advancedTypeField.setText(safe(model.type));
            selectPrintLogBooleanOrDefault(printLogWarningCombo, model.printLogWarningLevel);
            selectLevelValueOrDefault(minLogWarningCombo, model.minLogWarningLevel);
            selectLevelValueOrDefault(minToScreenWarningCombo, model.minToScreenWarningLevel);
            headerMessageArea.setText(safe(model.headerMessage));

            String detectedPreset = detectPreset(model);
            if (detectedPreset == null) {
                // select(null) can leave a stale value in some JavaFX selection models.
                presetCombo.getSelectionModel().clearSelection();
            } else {
                presetCombo.getSelectionModel().select(detectedPreset);
            }
        } finally {
            updatingUi = false;
        }
    }

    private void applyCurrentSelectionToModel() {
        LoggerModel selected = loggerListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            applyUiToModel(selected);
        }
    }

    private void applyUiToModel(LoggerModel model) {
        if (updatingUi || model == null) {
            return;
        }
        model.enabled = enabledCheckBox.isSelected();
        model.fileName = safe(outputFileField.getText()).trim();
        model.printLogWarningLevel = printLogOptionToValue(printLogWarningCombo.getSelectionModel().getSelectedItem());
        model.minLogWarningLevel = optionToLevelValue(minLogWarningCombo.getSelectionModel().getSelectedItem());
        model.minToScreenWarningLevel = optionToLevelValue(minToScreenWarningCombo.getSelectionModel().getSelectedItem());
        model.headerMessage = safe(headerMessageArea.getText());
    }

    private void markDirtyIfUserEdit() {
        if (updatingUi) {
            return;
        }
        markDirtyAndRefresh();
    }

    private void markDirtyAndRefresh() {
        applyCurrentSelectionToModel();
        dirty = true;
        updateStatusAndPreview();
        loggerListView.refresh();
    }

    private void updateStatusAndPreview() {
        applyCurrentSelectionToModel();
        List<String> warnings = validateModels();
        boolean valid = warnings.isEmpty();

        if (valid) {
            validationLabel.setText("Validation: no blocking issues");
            statusLabel.setText("Status: " + (dirty ? "unsaved changes" : "valid"));
            statusLabel.setStyle(dirty ? "-fx-text-fill: #b8860b;" : "-fx-text-fill: #1a7f37;");
        } else {
            validationLabel.setText("Validation: " + warnings.size() + " issue(s)");
            statusLabel.setText("Status: invalid");
            statusLabel.setStyle("-fx-text-fill: #b00020;");
        }
        setDetailsButtonVisible(!valid);

        warningsArea.setText(warnings.isEmpty() ? "No warnings." : String.join("\n", warnings));
        previewArea.setText(buildXmlPreviewText());
        updateHeaderLabels();
    }

    private void setDetailsButtonVisible(boolean visible) {
        detailsButton.setVisible(visible);
        detailsButton.setManaged(visible);
    }

    private void updateHeaderLabels() {
        loadedFileLabel.setText("Loaded file: " + (currentFile == null ? "--" : currentFile.getAbsolutePath()));
        savedPathLabel.setText("Last saved: " + lastSavedDisplay);
    }

    private List<String> validateModels() {
        List<String> issues = new ArrayList<String>();
        Set<String> usedFiles = new LinkedHashSet<String>();

        if (allLoggers.isEmpty()) {
            issues.add("No logger sections were found in the XML file.");
        }

        for (LoggerModel logger : allLoggers) {
            if (isBlank(logger.name)) {
                issues.add("Logger is missing required field: name");
            }
            if (isBlank(logger.type)) {
                issues.add("Logger '" + safe(logger.name) + "' is missing required field: type");
            }
            if (isBlank(logger.fileName)) {
                issues.add("Logger '" + safe(logger.name) + "' is missing required field: FileName");
            }

            Integer print = parseIntField(logger, "printLogWarningLevel", logger.printLogWarningLevel, issues);
            Integer min = parseIntField(logger, "minLogWarningLevel", logger.minLogWarningLevel, issues);
            Integer screen = parseIntField(logger, "minToScreenWarningLevel", logger.minToScreenWarningLevel, issues);

            if (print != null && !isBooleanFlag(print.intValue())) {
                issues.add("Logger '" + safe(logger.name) + "' has printLogWarningLevel outside expected range (0 or 1).");
            }
            if (min != null && !isInRange(min.intValue())) {
                issues.add("Logger '" + safe(logger.name) + "' has minLogWarningLevel outside expected range (1 to 6).");
            }
            if (screen != null && !isInRange(screen.intValue())) {
                issues.add("Logger '" + safe(logger.name) + "' has minToScreenWarningLevel outside expected range (1 to 6).");
            }

            String key = safe(logger.fileName).trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty() && usedFiles.contains(key)) {
                issues.add("Two or more loggers write to the same file: " + logger.fileName);
            }
            if (!key.isEmpty()) {
                usedFiles.add(key);
            }
        }

        try {
            buildXmlPreviewText();
        } catch (Exception e) {
            issues.add("XML preview failed: " + e.getMessage());
        }

        return issues;
    }

    private void showValidationDetailsDialog() {
        applyCurrentSelectionToModel();
        List<String> issues = validateModels();

        AlertType type = issues.isEmpty() ? AlertType.INFORMATION : AlertType.WARNING;
        Alert alert = new Alert(type);
        UtilsDialogs.initDialogOwner(alert);
        UtilsDialogs.applyDialogTheme(alert);
        applyAppFontStyle(alert.getDialogPane());
        alert.setTitle("Validation Details");
        alert.setHeaderText(issues.isEmpty() ? "No validation issues were found." : "Current validation issues");

        TextArea detailsArea = new TextArea(issues.isEmpty() ? "No issues." : String.join("\n", issues));
        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);
        detailsArea.setPrefRowCount(12);
        alert.getDialogPane().setExpandableContent(detailsArea);
        alert.getDialogPane().setExpanded(true);
        alert.showAndWait();
    }

    private boolean isInRange(int value) {
        return value >= 1 && value <= 6;
    }

    private boolean isBooleanFlag(int value) {
        return value == 0 || value == 1;
    }

    private Map<String, LoggerDefaults> loadDefaults() {
        Map<String, LoggerDefaults> merged = new HashMap<String, LoggerDefaults>(HARD_DEFAULTS);
        File settingsFile = resolveDefaultSettingsFile();
        if (settingsFile == null || !settingsFile.isFile()) {
            return Collections.unmodifiableMap(merged);
        }
        int loadedCount = 0;
        try {
            List<String> lines = Files.readAllLines(settingsFile.toPath(), StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine == null ? "" : rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",", 7);
                if (parts.length < 7) {
                    System.err.println("LogConfigEditorWidget: skipping malformed default line in "
                            + settingsFile.getName() + ": " + line);
                    continue;
                }
                String name = parts[0].trim();
                if ("name".equalsIgnoreCase(name)) {
                    continue; // header row
                }
                if (name.isEmpty()) {
                    continue;
                }
                putHardDefault(merged,
                        name,
                        parts[1].trim(),
                        parts[2].trim(),
                        parts[3].trim(),
                        parts[4].trim(),
                        parts[5].trim(),
                        parts[6].trim());
                loadedCount++;
            }
            System.out.println("LogConfigEditorWidget: loaded " + loadedCount
                    + " default logger setting(s) from " + settingsFile.getAbsolutePath());
        } catch (Exception ex) {
            System.err.println("LogConfigEditorWidget: unable to read " + settingsFile.getAbsolutePath()
                    + "; using built-in defaults: " + ex.getMessage());
            return HARD_DEFAULTS;
        }
        return Collections.unmodifiableMap(merged);
    }

    private File resolveDefaultSettingsFile() {
        List<File> candidates = new ArrayList<File>();
        candidates.add(new File("config", DEFAULT_SETTINGS_FILENAME));
        candidates.add(new File("GLIMPSE-ScenarioBuilder" + File.separator + "config", DEFAULT_SETTINGS_FILENAME));
        try {
            String glimpseDir = vars.getGlimpseDir();
            if (glimpseDir != null && !glimpseDir.trim().isEmpty()) {
                candidates.add(new File(glimpseDir, "GLIMPSE-ScenarioBuilder" + File.separator + "config" + File.separator + DEFAULT_SETTINGS_FILENAME));
                candidates.add(new File(glimpseDir, "config" + File.separator + DEFAULT_SETTINGS_FILENAME));
            }
        } catch (Exception ignored) {
        }
        for (File candidate : candidates) {
            if (candidate.isFile()) {
                return candidate;
            }
        }
        return null;
    }

    private static Map<String, LoggerDefaults> buildHardDefaults() {
        Map<String, LoggerDefaults> defaults = new HashMap<String, LoggerDefaults>();
        putHardDefault(defaults, "main_log", "PlainTextLogger", "logs/main_log.txt", "0", "1", "2", "{date}:{time}");
        putHardDefault(defaults, "worst_market_log", "PlainTextLogger", "logs/worst_market_log.txt", "0", "1", "6", "{date}:{time}");
        putHardDefault(defaults, "single_market_log", "PlainTextLogger", "logs/single_market_log.txt", "0", "1", "4", "{date}:{time}");
        putHardDefault(defaults, "solver_log", "PlainTextLogger", "logs/solver_log.csv", "0", "3", "4", "{date}:{time}");
        putHardDefault(defaults, "calibration_log", "PlainTextLogger", "logs/calibration_log.txt", "0", "1", "4", "{date}:{time}");
        putHardDefault(defaults, "dependency_finder_log", "PlainTextLogger", "logs/dependency_finder_log.txt", "0", "1", "4", "{date}:{time}");
        putHardDefault(defaults, "parallel-grain-log", "PlainTextLogger", "logs/parallel-grain-log.txt", "0", "1", "4", "{date}:{time}");
        putHardDefault(defaults, "solver-data-log", "PlainTextLogger", "logs/solver-data-log.txt", "0", "6", "6", "{date}:{time}");
        putHardDefault(defaults, "solver-data-key", "PlainTextLogger", "logs/solver-data-key.txt", "0", "6", "6", "{date}:{time}");
        putHardDefault(defaults, "climate-log", "PlainTextLogger", "logs/climate-log.txt", "0", "1", "4", "{date}:{time}");
        putHardDefault(defaults, "target_finder_log", "PlainTextLogger", "logs/target_finder_log.txt", "0", "1", "4", "{date}:{time}");
        return Collections.unmodifiableMap(defaults);
    }

    private static void putHardDefault(Map<String, LoggerDefaults> map, String name, String type, String fileName,
            String printLevel, String minLogLevel, String minScreenLevel, String headerMessage) {
        map.put(name, new LoggerDefaults(type, fileName, printLevel, minLogLevel, minScreenLevel, headerMessage));
    }

    private Integer parseIntField(LoggerModel logger, String fieldName, String value, List<String> issues) {
        String trimmed = safe(value).trim();
        if (trimmed.isEmpty()) {
            issues.add("Logger '" + safe(logger.name) + "' is missing required field: " + fieldName);
            return null;
        }
        try {
            return Integer.valueOf(Integer.parseInt(trimmed));
        } catch (NumberFormatException nfe) {
            issues.add("Logger '" + safe(logger.name) + "' has non-integer " + fieldName + ": " + trimmed);
            return null;
        }
    }

    private void selectLevelValueOrDefault(ComboBox<String> comboBox, String value) {
        String normalized = safe(value).trim();
        if (normalized.isEmpty()) {
            normalized = "6";
        }
        comboBox.getSelectionModel().select(levelValueToOption(normalized));
    }

    private void selectPrintLogBooleanOrDefault(ComboBox<String> comboBox, String value) {
        String normalized = safe(value).trim();
        comboBox.getSelectionModel().select("0".equals(normalized) ? PRINT_LOG_WARNING_OPTIONS.get(0)
                : PRINT_LOG_WARNING_OPTIONS.get(1));
    }

    private String levelValueToOption(String value) {
        String normalized = safe(value).trim();
        if (normalized.isEmpty()) {
            normalized = "6";
        }
        // Backward compatibility: some existing configs store DEBUG as 0.
        if ("0".equals(normalized)) {
            normalized = "1";
        }
        for (String option : WARNING_LEVEL_OPTIONS) {
            if (option.startsWith(normalized + " ") || option.equals(normalized)) {
                return option;
            }
        }
        return "6 (NONE)";
    }

    private String printLogOptionToValue(String option) {
        String normalized = safe(option).trim();
        return normalized.startsWith("0") ? "0" : "1";
    }

    private String optionToLevelValue(String option) {
        String normalized = safe(option).trim();
        if (normalized.isEmpty()) {
            return "6";
        }
        int spaceIdx = normalized.indexOf(' ');
        if (spaceIdx > 0) {
            return normalized.substring(0, spaceIdx).trim();
        }
        return normalized;
    }

    private String buildXmlPreviewText() {
        if (xmlDocument == null) {
            return "";
        }

        Document previewDoc = (Document) xmlDocument.cloneNode(true);
        applyModelsToDocument(previewDoc, allLoggers);

        try {
            TransformerFactory tf = TransformerFactory.newInstance();
            Transformer t = tf.newTransformer();
            t.setOutputProperty(OutputKeys.INDENT, "yes");
            t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            StringWriter writer = new StringWriter();
            t.transform(new DOMSource(previewDoc), new StreamResult(writer));
            return writer.toString();
        } catch (Exception ex) {
            return "Unable to generate XML preview: " + ex.getMessage();
        }
    }

    private void applyModelsToDocument(Document doc, List<LoggerModel> models) {
        List<Element> loggerElements = getLoggerElements(doc);
        int count = Math.min(loggerElements.size(), models.size());
        for (int i = 0; i < count; i++) {
            models.get(i).applyToElement(loggerElements.get(i));
        }
    }

    private List<LoggerModel> parseLoggerModels(Document doc) {
        List<LoggerModel> list = new ArrayList<LoggerModel>();
        List<Element> loggerElements = getLoggerElements(doc);
        for (Element loggerEl : loggerElements) {
            list.add(LoggerModel.fromElement(loggerEl));
        }
        return list;
    }

    private List<Element> getLoggerElements(Document doc) {
        List<Element> out = new ArrayList<Element>();
        if (doc == null) {
            return out;
        }
        NodeList nodeList = doc.getElementsByTagName("*");
        for (int i = 0; i < nodeList.getLength(); i++) {
            Node node = nodeList.item(i);
            if (node instanceof Element) {
                Element el = (Element) node;
                if ("logger".equalsIgnoreCase(el.getTagName())) {
                    out.add(el);
                }
            }
        }
        return out;
    }

    private List<LoggerModel> sortLoggers(List<LoggerModel> input) {
        List<LoggerModel> sorted = new ArrayList<LoggerModel>();
        List<LoggerModel> remaining = new ArrayList<LoggerModel>(input);

        for (String known : KNOWN_LOGGER_ORDER) {
            for (int i = 0; i < remaining.size(); i++) {
                if (known.equalsIgnoreCase(remaining.get(i).name)) {
                    sorted.add(remaining.remove(i));
                    break;
                }
            }
        }
        sorted.addAll(remaining);
        return sorted;
    }

    private void applyPresetToModel(LoggerModel model, String preset) {
        if (model == null || preset == null) {
            return;
        }
        if ("Minimal".equals(preset)) {
            model.printLogWarningLevel = "0";
            model.minLogWarningLevel = "3";
            model.minToScreenWarningLevel = "4";
        } else if ("Normal".equals(preset)) {
            model.printLogWarningLevel = "0";
            model.minLogWarningLevel = "2";
            model.minToScreenWarningLevel = "3";
        } else if (PRESET_DEBUG.equals(preset)) {
            model.printLogWarningLevel = "0";
            model.minLogWarningLevel = "1";
            model.minToScreenWarningLevel = "1";
        }
    }

    private void applyInternalPresetToModel(LoggerModel model, String preset) {
        applyPresetToModel(model, preset);
    }

    private void applySelectedVerbosityPreset(LoggerModel model, String preset) {
        if (model == null || preset == null) {
            return;
        }
        if (PRESET_DEBUG.equals(preset)) {
            if (isNamedLogger(model.name, DEBUG_PRESET_TARGETS)) {
                model.enabled = true;
                applyInternalPresetToModel(model, PRESET_DEBUG);
            } else {
                applyHardDefaultVerbosityToModel(model);
            }
        } else if (PRESET_QUIET.equals(preset)) {
            if (isNamedLogger(model.name, QUIET_PRESET_TARGETS)) {
                model.enabled = false;
                model.printLogWarningLevel = "0";
                model.minLogWarningLevel = "6";
                model.minToScreenWarningLevel = "6";
            } else if ("main_log".equalsIgnoreCase(safe(model.name).trim())) {
                model.enabled = true;
                applyInternalPresetToModel(model, "Normal");
            } else {
                applyHardDefaultVerbosityToModel(model);
            }
        } else if (PRESET_DEFAULT.equals(preset)) {
            applyHardDefaultVerbosityToModel(model);
        }
    }

    private void applyHardDefaultVerbosityToModel(LoggerModel model) {
        if (model == null || model.name == null) {
            return;
        }
        LoggerDefaults defaults = activeDefaults.get(model.name);
        if (defaults == null) {
            return;
        }
        model.printLogWarningLevel = defaults.printLogWarningLevel;
        model.minLogWarningLevel = defaults.minLogWarningLevel;
        model.minToScreenWarningLevel = defaults.minToScreenWarningLevel;
        model.enabled = !"6".equals(defaults.minLogWarningLevel)
                || !"6".equals(defaults.minToScreenWarningLevel);
    }

    private String detectPreset(LoggerModel model) {
        if (model == null) {
            return null;
        }
        if (matchesHardDefaultVerbosity(model)) {
            return PRESET_DEFAULT;
        }
        if (matchesQuietPreset(model)) {
            return PRESET_QUIET;
        }
        if (matchesDebugPreset(model)) {
            return PRESET_DEBUG;
        }
        return null;
    }

    private boolean matchesHardDefaultVerbosity(LoggerModel model) {
        if (model == null || model.name == null) {
            return false;
        }
        LoggerDefaults defaults = activeDefaults.get(model.name);
        if (defaults == null) {
            return false;
        }
        return safe(model.printLogWarningLevel).trim().equals(defaults.printLogWarningLevel)
                && safe(model.minLogWarningLevel).trim().equals(defaults.minLogWarningLevel)
                && safe(model.minToScreenWarningLevel).trim().equals(defaults.minToScreenWarningLevel)
                && model.enabled == (!"6".equals(defaults.minLogWarningLevel)
                        || !"6".equals(defaults.minToScreenWarningLevel));
    }

    private boolean matchesDebugPreset(LoggerModel model) {
        return isNamedLogger(model == null ? null : model.name, DEBUG_PRESET_TARGETS)
                && model.enabled
                && "0".equals(safe(model.printLogWarningLevel).trim())
                && "1".equals(safe(model.minLogWarningLevel).trim())
                && "1".equals(safe(model.minToScreenWarningLevel).trim());
    }

    private boolean matchesQuietPreset(LoggerModel model) {
        if (model == null || model.name == null) {
            return false;
        }
        String name = model.name.trim();
        if ("main_log".equalsIgnoreCase(name)) {
            return model.enabled
                    && "0".equals(safe(model.printLogWarningLevel).trim())
                    && "2".equals(safe(model.minLogWarningLevel).trim())
                    && "3".equals(safe(model.minToScreenWarningLevel).trim());
        }
        if (!isNamedLogger(name, QUIET_PRESET_TARGETS)) {
            return false;
        }
        return !model.enabled
                && "0".equals(safe(model.printLogWarningLevel).trim())
                && "6".equals(safe(model.minLogWarningLevel).trim())
                && "6".equals(safe(model.minToScreenWarningLevel).trim());
    }

    private boolean isNamedLogger(String name, String[] targets) {
        if (name == null || targets == null) {
            return false;
        }
        for (String target : targets) {
            if (target != null && target.equalsIgnoreCase(name.trim())) {
                return true;
            }
        }
        return false;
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
        alert.setTitle("Log Configuration Editor");
        alert.setHeaderText(header);
        alert.showAndWait();
    }

    private void applyTooltip(javafx.scene.control.Control node, String text) {
        node.setTooltip(new Tooltip(text));
    }

    private File resolveDefaultLogConfig() {
        File candidate = resolveLogConfigInDirectory(vars.getgCamExecutableDir());
        if (candidate != null) {
            return candidate;
        }

        candidate = resolveLogConfigInDirectory(System.getProperty("user.dir"));
        if (candidate != null) {
            return candidate;
        }

        File editorLocation = resolveEditorLocationDirectory();
        if (editorLocation != null) {
            candidate = resolveLogConfigInDirectory(editorLocation.getAbsolutePath());
            if (candidate != null) {
                return candidate;
            }
        }

        return null;
    }

    private File resolveLogConfigInDirectory(String directory) {
        if (directory == null || directory.trim().isEmpty()) {
            return null;
        }
        File candidate = Paths.get(directory.trim(), "log_conf.xml").toFile();
        return candidate.isFile() ? candidate : null;
    }

    private File resolveEditorLocationDirectory() {
        try {
            URL location = LogConfigEditorWidget.class.getProtectionDomain().getCodeSource().getLocation();
            if (location == null) {
                return null;
            }
            URI uri = location.toURI();
            File file = new File(uri);
            if (file.isFile()) {
                return file.getParentFile();
            }
            return file;
        } catch (Exception ignored) {
            return null;
        }
    }

    private File resolveDefaultParentDir() {
        File defaultFile = resolveDefaultLogConfig();
        if (defaultFile != null && defaultFile.getParentFile() != null) {
            return defaultFile.getParentFile();
        }
        return new File(System.getProperty("user.home", "."));
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private static final class LoggerModel {
        private Element element;
        private String name;
        private String type;
        private String fileName;
        private String printLogWarningLevel;
        private String minLogWarningLevel;
        private String minToScreenWarningLevel;
        private String headerMessage;
        private boolean enabled;

        static LoggerModel fromElement(Element element) {
            LoggerModel m = new LoggerModel();
            m.element = element;
            m.name = readAttr(element, "name");
            m.type = readAttr(element, "type");
            m.fileName = readChildText(element, "FileName");
            m.printLogWarningLevel = normalizePrintLogFlag(readChildText(element, "printLogWarningLevel"));
            m.minLogWarningLevel = normalizeLevelValue(readChildText(element, "minLogWarningLevel"));
            m.minToScreenWarningLevel = normalizeLevelValue(readChildText(element, "minToScreenWarningLevel"));
            m.headerMessage = readChildText(element, "headerMessage");
            m.enabled = !"6".equals(safe(m.minLogWarningLevel).trim())
                    || !"6".equals(safe(m.minToScreenWarningLevel).trim());
            return m;
        }

        LoggerModel copyWithoutElement() {
            LoggerModel c = new LoggerModel();
            c.name = name;
            c.type = type;
            c.fileName = fileName;
            c.printLogWarningLevel = printLogWarningLevel;
            c.minLogWarningLevel = minLogWarningLevel;
            c.minToScreenWarningLevel = minToScreenWarningLevel;
            c.headerMessage = headerMessage;
            c.enabled = enabled;
            return c;
        }

        void copyValuesFrom(LoggerModel other) {
            if (other == null) {
                return;
            }
            this.name = other.name;
            this.type = other.type;
            this.fileName = other.fileName;
            this.printLogWarningLevel = other.printLogWarningLevel;
            this.minLogWarningLevel = other.minLogWarningLevel;
            this.minToScreenWarningLevel = other.minToScreenWarningLevel;
            this.headerMessage = other.headerMessage;
            this.enabled = other.enabled;
        }

        void applyToElement(Element loggerElement) {
            if (loggerElement == null) {
                return;
            }
            writeAttrIfPresent(loggerElement, "name", name);
            writeAttrIfPresent(loggerElement, "type", type);
            writeChildText(loggerElement, "FileName", fileName);
            writeChildText(loggerElement, "printLogWarningLevel", printLogWarningLevel);
            writeChildText(loggerElement, "minLogWarningLevel", minLogWarningLevel);
            writeChildText(loggerElement, "minToScreenWarningLevel", minToScreenWarningLevel);
            writeChildText(loggerElement, "headerMessage", headerMessage);
        }

        private static String readAttr(Element element, String key) {
            if (element == null || key == null) {
                return "";
            }
            return element.hasAttribute(key) ? element.getAttribute(key) : "";
        }

        private static void writeAttrIfPresent(Element element, String key, String value) {
            if (element == null || key == null) {
                return;
            }
            if (value != null) {
                element.setAttribute(key, value);
            }
        }

        private static String readChildText(Element parent, String tagName) {
            Element child = getChildByTagIgnoreCase(parent, tagName);
            return child == null ? "" : safe(child.getTextContent());
        }

        private static void writeChildText(Element parent, String tagName, String value) {
            Element child = getChildByTagIgnoreCase(parent, tagName);
            if (child == null) {
                child = parent.getOwnerDocument().createElement(tagName);
                parent.appendChild(child);
            }
            child.setTextContent(safe(value));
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

        private static String safe(String s) {
            return s == null ? "" : s;
        }

        private static String normalizeLevelValue(String value) {
            String trimmed = safe(value).trim();
            if (trimmed.isEmpty()) {
                return "6";
            }
            // Backward compatibility with older logger encodings.
            if ("-1".equals(trimmed) || "0".equals(trimmed)) {
                return "1";
            }
            return trimmed;
        }

        private static String normalizePrintLogFlag(String value) {
            String trimmed = safe(value).trim();
            if (trimmed.isEmpty()) {
                return "0";
            }
            if ("-1".equals(trimmed)) {
                return "0";
            }
            return "0".equals(trimmed) ? "0" : "1";
        }
    }

    private static final class LoggerDefaults {
        private final String type;
        private final String fileName;
        private final String printLogWarningLevel;
        private final String minLogWarningLevel;
        private final String minToScreenWarningLevel;
        private final String headerMessage;

        private LoggerDefaults(String type, String fileName, String printLogWarningLevel,
                String minLogWarningLevel, String minToScreenWarningLevel, String headerMessage) {
            this.type = type;
            this.fileName = fileName;
            this.printLogWarningLevel = printLogWarningLevel;
            this.minLogWarningLevel = minLogWarningLevel;
            this.minToScreenWarningLevel = minToScreenWarningLevel;
            this.headerMessage = headerMessage;
        }

        private void applyTo(LoggerModel model) {
            if (model == null) {
                return;
            }
            model.type = type;
            model.fileName = fileName;
            model.printLogWarningLevel = printLogWarningLevel;
            model.minLogWarningLevel = minLogWarningLevel;
            model.minToScreenWarningLevel = minToScreenWarningLevel;
            model.headerMessage = headerMessage;
            model.enabled = !"6".equals(minLogWarningLevel)
                    || !"6".equals(minToScreenWarningLevel);
        }
    }
}