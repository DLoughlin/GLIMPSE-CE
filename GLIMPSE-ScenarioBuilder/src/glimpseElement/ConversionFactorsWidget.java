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

import glimpseUtil.GLIMPSEFiles;
import glimpseUtil.GLIMPSEStyles;
import glimpseUtil.UtilsDialogs;
import gui.Client;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Reference dialog listing common unit and dollar-year conversion factors
 * helpful to GCAM modelers. Dollar-year factors are computed dynamically from
 * {@code monetary_conversions.csv} (annual GDP deflator % changes). Includes
 * category filtering, text search, a Reverse button to invert all factors,
 * an inline quick calculator, and a custom dollar-year converter.
 */
public class ConversionFactorsWidget {

    private static final double INITIAL_DIALOG_WIDTH = 940;
    private static final double INITIAL_DIALOG_HEIGHT = 650;
    private static final double MIN_DIALOG_WIDTH = 660;
    private static final double MIN_DIALOG_HEIGHT = 460;
    private static final String WINDOW_PREF_KEY_PREFIX = "conversion.factors.widget.window";
    private static final String BASE_WINDOW_TITLE = "GCAM Conversion Factors";
    private static final String ALL_CATEGORIES = "All Categories";
    private static final String CAT_ENERGY = "Energy";
    private static final String CAT_POWER = "Power";
    private static final String CAT_TRANSPORT = "Distance & Transport";
    private static final String CAT_MASS_EMISSIONS = "Mass & Emissions";
    private static final String CAT_VOLUME_AREA = "Volume & Area";
    private static final KeyCombination COPY_KEY = new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN);

    private static final int SIGNIFICANT_DIGITS = 7;
    private static final MathContext SIG_FIG_CONTEXT = new MathContext(SIGNIFICANT_DIGITS, RoundingMode.HALF_UP);
    private static final DecimalFormat STD_FORMAT = new DecimalFormat("#,##0.##########");
    private static final DecimalFormat SCI_FORMAT = new DecimalFormat("0.######E0");

    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();
    private final GLIMPSEStyles styles = GLIMPSEStyles.getInstance();

    private Stage stage;
    private boolean reversed = false;
    private String dollarSourceNote = "";
    private final TreeMap<Integer, Double> gdpDeflatorPctByYear = new TreeMap<>();

    private final ObservableList<ConversionRow> allRows = FXCollections.observableArrayList();
    private FilteredList<ConversionRow> filteredRows;

    private ComboBox<String> categoryCombo;
    private TextField searchField;
    private ToggleButton reverseButton;
    private Button copyFactorButton;
    private Label directionLabel;
    private TableView<ConversionRow> table;
    private Label statusLabel;

    // Quick row calculator
    private TextField calcInputField;
    private Label calcFromLabel;
    private Label calcFactorLabel;
    private Label calcResultLabel;
    private Label calcToLabel;

    // Custom dollar-year converter
    private TextField dollarAmountField;
    private ComboBox<Integer> dollarFromCombo;
    private ComboBox<Integer> dollarToCombo;
    private Label dollarResultLabel;
    private Label dollarFactorLabel;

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

        loadMonetaryDeflatorData();
        populateConversionRows();

        BorderPane root = new BorderPane();
        root.setTop(buildTopSection());
        root.setCenter(buildCenterSection());
        root.setBottom(buildBottomSection());

        Scene scene = new Scene(root, INITIAL_DIALOG_WIDTH, INITIAL_DIALOG_HEIGHT);
        gui.ScenarioBuilder.applyModernTheme(scene);
        Client.registerSceneForRuntimeFontSize(scene);

        stage.setScene(scene);
        stage.setMinWidth(MIN_DIALOG_WIDTH);
        stage.setMinHeight(MIN_DIALOG_HEIGHT);
        Client.applyPersistedDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT,
                INITIAL_DIALOG_WIDTH, INITIAL_DIALOG_HEIGHT);
        stage.setOnHidden(e -> Client.persistDialogBounds(stage, WINDOW_PREF_KEY_PREFIX,
                MIN_DIALOG_WIDTH, MIN_DIALOG_HEIGHT));

        updateRowCalculator();
        updateDollarConverter();
        stage.show();
    }

    private VBox buildTopSection() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(10, 12, 6, 12));

        Label titleLabel = new Label("GCAM Modelers Conversion Factors");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");

        String subtitle = "Multiply a value in 'From Unit' by 'Multiply By' to obtain 'To Unit'. "
                + "Use Reverse to invert all factors (1 / factor). "
                + dollarSourceNote;
        Label descLabel = new Label(subtitle);
        descLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #666;");
        descLabel.setWrapText(true);

        // Filter & Reverse toolbar
        categoryCombo = new ComboBox<>();
        categoryCombo.getItems().addAll(
                ALL_CATEGORIES,
                CAT_ENERGY,
                CAT_POWER,
                CAT_TRANSPORT,
                CAT_MASS_EMISSIONS,
                CAT_VOLUME_AREA);
        categoryCombo.setValue(ALL_CATEGORIES);
        categoryCombo.setOnAction(e -> applyFilters());

        searchField = new TextField();
        searchField.setPromptText("Search units or notes (e.g., MMBTU, GWh, miles, CO2)...");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        HBox.setHgrow(searchField, Priority.ALWAYS);

        reverseButton = new ToggleButton("Reverse (1 / factor)");
        reverseButton.setTooltip(new Tooltip("Swap From/To units and invert all conversion factors."));
        reverseButton.setOnAction(e -> {
            reversed = reverseButton.isSelected();
            applyDirection();
        });

        copyFactorButton = new Button("Copy Factor");
        copyFactorButton.setTooltip(new Tooltip("Copy the selected row's conversion factor to the clipboard."));
        copyFactorButton.setDisable(true);
        copyFactorButton.setOnAction(e -> copySelectedFactor());

        directionLabel = new Label("Direction: Normal");
        directionLabel.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #0066cc;");
        directionLabel.setMinWidth(Region.USE_PREF_SIZE);

        HBox controls = new HBox(8,
                new Label("Category:"), categoryCombo,
                searchField,
                reverseButton,
                copyFactorButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        box.getChildren().addAll(titleLabel, descLabel, controls, directionLabel, new Separator());
        return box;
    }

    private VBox buildCenterSection() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(0, 12, 8, 12));

        filteredRows = new FilteredList<>(allRows, row -> true);

        table = new TableView<>(filteredRows);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No conversion factors match the current filter."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<ConversionRow, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        catCol.setMinWidth(130);
        catCol.setPrefWidth(145);

        TableColumn<ConversionRow, String> fromCol = new TableColumn<>("From Unit");
        fromCol.setCellValueFactory(cell -> cell.getValue().fromUnitProperty());
        fromCol.setMinWidth(130);
        fromCol.setPrefWidth(175);

        TableColumn<ConversionRow, String> toCol = new TableColumn<>("To Unit");
        toCol.setCellValueFactory(cell -> cell.getValue().toUnitProperty());
        toCol.setMinWidth(130);
        toCol.setPrefWidth(175);

        TableColumn<ConversionRow, String> factorCol = new TableColumn<>("Multiply By");
        factorCol.setCellValueFactory(cell -> cell.getValue().factorTextProperty());
        factorCol.setMinWidth(120);
        factorCol.setPrefWidth(140);
        factorCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setAlignment(Pos.CENTER_RIGHT);
                    setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace;");
                }
            }
        });

        TableColumn<ConversionRow, String> notesCol = new TableColumn<>("Notes");
        notesCol.setCellValueFactory(cell -> cell.getValue().notesProperty());
        notesCol.setMinWidth(160);
        notesCol.setPrefWidth(260);
        notesCol.setCellFactory(col -> new TableCell<>() {
            private final Tooltip tooltip = new Tooltip();
            {
                tooltip.setWrapText(true);
                tooltip.setMaxWidth(360);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                    tooltip.setText(item);
                    setTooltip(tooltip);
                }
            }
        });

        table.getColumns().add(catCol);
        table.getColumns().add(fromCol);
        table.getColumns().add(toCol);
        table.getColumns().add(factorCol);
        table.getColumns().add(notesCol);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> updateRowCalculator());
        copyFactorButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        table.setOnKeyPressed(e -> {
            if (COPY_KEY.match(e)) {
                copySelectedFactor();
                e.consume();
            }
        });

        box.getChildren().addAll(table, buildQuickCalculatorPane(), buildDollarConverterPane());
        return box;
    }

    private VBox buildQuickCalculatorPane() {
        VBox pane = new VBox(4);
        pane.setPadding(new Insets(8));
        pane.setStyle("-fx-border-color: #d0d0d0; -fx-border-radius: 4; -fx-background-radius: 4;");

        Label header = new Label("Selected Row Calculator");
        header.setStyle("-fx-font-weight: bold; -fx-font-size: 11;");

        calcInputField = new TextField("1");
        calcInputField.setPrefWidth(95);
        calcInputField.textProperty().addListener((obs, oldVal, newVal) -> updateRowCalculator());

        calcFromLabel = new Label("—");
        calcFromLabel.setStyle("-fx-font-weight: bold;");

        calcFactorLabel = new Label("× —  =");
        calcFactorLabel.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace;");

        calcResultLabel = new Label("—");
        calcResultLabel.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-weight: bold; -fx-text-fill: #0066cc;");

        calcToLabel = new Label("—");
        calcToLabel.setStyle("-fx-font-weight: bold;");

        Button copyResultBtn = new Button("Copy Result");
        copyResultBtn.setOnAction(e -> {
            String txt = calcResultLabel.getText();
            if (txt != null && !txt.equals("—") && !txt.equals("Invalid")) {
                copyToClipboard(txt.replace(",", ""));
                statusLabel.setText("Copied result: " + txt);
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8, calcInputField, calcFromLabel, calcFactorLabel, calcResultLabel, calcToLabel, spacer, copyResultBtn);
        row.setAlignment(Pos.CENTER_LEFT);

        pane.getChildren().addAll(header, row);
        return pane;
    }

    private VBox buildDollarConverterPane() {
        VBox pane = new VBox(4);
        pane.setPadding(new Insets(8));
        pane.setStyle("-fx-border-color: #d0d0d0; -fx-border-radius: 4; -fx-background-radius: 4;");

        Label header = new Label("Custom Dollar-Year Converter (US GDP Deflator)");
        header.setStyle("-fx-font-weight: bold; -fx-font-size: 11;");

        List<Integer> years = new ArrayList<>(gdpDeflatorPctByYear.keySet());
        Collections.reverse(years);

        dollarAmountField = new TextField("1");
        dollarAmountField.setPrefWidth(80);
        dollarAmountField.textProperty().addListener((obs, oldVal, newVal) -> updateDollarConverter());

        dollarFromCombo = new ComboBox<>(FXCollections.observableArrayList(years));
        dollarToCombo = new ComboBox<>(FXCollections.observableArrayList(years));

        if (years.contains(1975)) {
            dollarFromCombo.setValue(1975);
        } else if (!years.isEmpty()) {
            dollarFromCombo.setValue(years.get(years.size() - 1));
        }
        if (years.contains(2025)) {
            dollarToCombo.setValue(2025);
        } else if (!years.isEmpty()) {
            dollarToCombo.setValue(years.get(0));
        }

        dollarFromCombo.setOnAction(e -> updateDollarConverter());
        dollarToCombo.setOnAction(e -> updateDollarConverter());

        Button swapBtn = new Button("Swap ⇄");
        swapBtn.setTooltip(new Tooltip("Swap source and target dollar years."));
        swapBtn.setOnAction(e -> {
            Integer from = dollarFromCombo.getValue();
            Integer to = dollarToCombo.getValue();
            dollarFromCombo.setValue(to);
            dollarToCombo.setValue(from);
            updateDollarConverter();
        });

        dollarFactorLabel = new Label("factor: —");
        dollarFactorLabel.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-text-fill: #666;");

        dollarResultLabel = new Label("—");
        dollarResultLabel.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-weight: bold; -fx-text-fill: #0066cc;");

        Button copyFactorBtn = new Button("Copy Factor");
        copyFactorBtn.setOnAction(e -> {
            Integer from = dollarFromCombo.getValue();
            Integer to = dollarToCombo.getValue();
            Double f = computeDollarFactor(from, to);
            if (f != null) {
                String formatted = formatFactorPlain(f);
                copyToClipboard(formatted);
                statusLabel.setText("Copied " + from + "$ → " + to + "$ factor: " + formatted);
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8,
                dollarAmountField,
                new Label("$ in"), dollarFromCombo,
                swapBtn,
                new Label("to"), dollarToCombo,
                new Label("="),
                dollarResultLabel,
                dollarFactorLabel,
                spacer,
                copyFactorBtn);
        row.setAlignment(Pos.CENTER_LEFT);

        boolean hasData = !years.isEmpty();
        pane.setDisable(!hasData);

        pane.getChildren().addAll(header, row);
        return pane;
    }

    private HBox buildBottomSection() {
        HBox hbox = new HBox(10);
        hbox.setPadding(styles.getHorizontalPadding10());
        hbox.setAlignment(Pos.CENTER_LEFT);
        hbox.setStyle("-fx-border-color: #d0d0d0; -fx-border-width: 1 0 0 0;");

        statusLabel = new Label("Showing " + allRows.size() + " conversion factors");
        statusLabel.setStyle("-fx-text-fill: #0066cc;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeButton = new Button("Close");
        closeButton.setOnAction(e -> stage.close());

        hbox.getChildren().addAll(statusLabel, spacer, closeButton);
        return hbox;
    }

    private void loadMonetaryDeflatorData() {
        gdpDeflatorPctByYear.clear();
        try {
            ArrayList<String> lines = files.getMonetaryConversionsFileContent();
            if (lines != null) {
                for (String line : lines) {
                    if (line == null) {
                        continue;
                    }
                    String trimmed = line.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    String[] parts = trimmed.split(",", -1);
                    if (parts.length < 2) {
                        continue;
                    }
                    String yrStr = parts[0].trim();
                    String pctStr = parts[1].trim();
                    if (yrStr.isEmpty() || pctStr.isEmpty()) {
                        continue;
                    }
                    try {
                        int yr = Integer.parseInt(yrStr);
                        double pct = Double.parseDouble(pctStr);
                        gdpDeflatorPctByYear.put(yr, pct);
                    } catch (NumberFormatException ignored) {
                        // skip header line
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("ConversionFactorsWidget: unable to read monetary_conversions.csv: " + ex.getMessage());
        }

        if (!gdpDeflatorPctByYear.isEmpty()) {
            dollarSourceNote = "Dollar-year factors computed from monetary_conversions.csv ("
                    + gdpDeflatorPctByYear.firstKey() + "–" + gdpDeflatorPctByYear.lastKey() + ", BEA GDP deflator).";
        } else {
            dollarSourceNote = "Note: monetary_conversions.csv not loaded; dollar-year factors unavailable.";
        }
    }

    private Double computeDollarFactor(Integer fromYear, Integer toYear) {
        if (fromYear == null || toYear == null || gdpDeflatorPctByYear.isEmpty()) {
            return null;
        }
        if (fromYear.equals(toYear)) {
            return 1.0;
        }
        double factor = 1.0;
        if (toYear > fromYear) {
            for (int y = fromYear + 1; y <= toYear; y++) {
                Double pct = gdpDeflatorPctByYear.get(y);
                if (pct == null) {
                    return null;
                }
                factor *= (1.0 + pct / 100.0);
            }
        } else {
            for (int y = toYear + 1; y <= fromYear; y++) {
                Double pct = gdpDeflatorPctByYear.get(y);
                if (pct == null) {
                    return null;
                }
                factor /= (1.0 + pct / 100.0);
            }
        }
        return factor;
    }

    private void populateConversionRows() {
        allRows.clear();

        // --- Energy ---
        addRow(CAT_ENERGY, "EJ", "GWh", 1.0e18 / 3.6e12, "Exact (10^18 J / 3.6×10^12 J per GWh)");
        addRow(CAT_ENERGY, "EJ", "TWh", 1.0e18 / 3.6e15, "Exact");
        addRow(CAT_ENERGY, "EJ", "PJ", 1_000.0, "Exact (10^18 / 10^15)");
        addRow(CAT_ENERGY, "EJ", "GJ", 1.0e9, "Exact (10^18 / 10^9)");
        addRow(CAT_ENERGY, "EJ", "Quad (10^15 BTU)", 1.0e18 / 1.05505585262e18, "International Table BTU");
        addRow(CAT_ENERGY, "EJ", "MMBTU", 1.0e12 / 1_055.05585262, "International Table BTU");
        addRow(CAT_ENERGY, "EJ", "Mtoe", 1.0e9 / 41.868e6, "IEA tonne of oil equivalent (41.868 GJ/toe)");
        addRow(CAT_ENERGY, "EJ", "Gcal (billion kcal)", 1.0e9 / 4.184, "Thermochemical calorie");
        addRow(CAT_ENERGY, "GJ", "MMBTU", 1.0 / 1.05505585262, "Common GCAM energy price unit ($/GJ ↔ $/MMBTU)");
        addRow(CAT_ENERGY, "GJ", "kWh", 1.0e9 / 3.6e6, "Exact (277.7778 kWh/GJ)");
        addRow(CAT_ENERGY, "GJ", "MWh", 1.0 / 3.6, "Exact (0.277778 MWh/GJ)");
        addRow(CAT_ENERGY, "GJ", "BTU", 1.0e9 / 1_055.05585262, "International Table BTU");
        addRow(CAT_ENERGY, "GJ", "therm", 10.0 / 1.05505585262, "1 therm = 100,000 BTU");
        addRow(CAT_ENERGY, "MMBTU", "GJ", 1.05505585262, "International Table BTU");
        addRow(CAT_ENERGY, "MMBTU", "MJ", 1_055.05585262, "International Table BTU");
        addRow(CAT_ENERGY, "MMBTU", "kWh", 1_055.05585262 / 3.6, "Exact");
        addRow(CAT_ENERGY, "MMBTU", "MWh", 1.05505585262 / 3.6, "Exact");
        addRow(CAT_ENERGY, "MMBTU", "therm", 10.0, "Exact (1 MMBTU = 10 therms)");
        addRow(CAT_ENERGY, "MMBTU", "toe", 1.05505585262 / 41.868, "IEA toe (41.868 GJ/toe)");
        addRow(CAT_ENERGY, "kWh", "MJ", 3.6, "Exact");
        addRow(CAT_ENERGY, "MWh", "GJ", 3.6, "Exact");
        addRow(CAT_ENERGY, "GWh", "TJ", 3.6, "Exact");
        addRow(CAT_ENERGY, "GWh", "PJ", 0.0036, "Exact");
        addRow(CAT_ENERGY, "Quad", "EJ", 1.05505585262, "International Table BTU");
        addRow(CAT_ENERGY, "toe", "GJ", 41.868, "IEA standard tonne of oil equivalent");
        addRow(CAT_ENERGY, "Mtoe", "PJ", 41.868, "IEA standard");
        addRow(CAT_ENERGY, "kcal", "kJ", 4.184, "Thermochemical calorie");
        addRow(CAT_ENERGY, "BOE (barrel oil eq.)", "GJ", 6.1178632, "Approx. 5.8 MMBTU/bbl (US EIA)");
        addRow(CAT_ENERGY, "short ton coal", "GJ", 20.8, "Approx. US average (~19.7 MMBTU/short ton)");
        addRow(CAT_ENERGY, "Mcf natural gas", "GJ", 1.094, "Approx. US average (~1.037 MMBTU/Mcf)");

        // --- Power ---
        addRow(CAT_POWER, "GW", "MW", 1_000.0, "Exact");
        addRow(CAT_POWER, "MW", "kW", 1_000.0, "Exact");
        addRow(CAT_POWER, "GW-yr (100% CF)", "GWh", 8_760.0, "365 days × 24 hours");
        addRow(CAT_POWER, "GW-yr (100% CF)", "TWh", 8.76, "365 days × 24 hours");
        addRow(CAT_POWER, "GW-yr (100% CF)", "EJ", 0.031536, "1 GW continuous for 365 days");
        addRow(CAT_POWER, "MW-yr (100% CF)", "MWh", 8_760.0, "365 days × 24 hours");
        addRow(CAT_POWER, "kW-yr (100% CF)", "GJ", 31.536, "1 kW continuous for 365 days");

        // --- Distance & Transport ---
        addRow(CAT_TRANSPORT, "miles", "km", 1.609344, "Exact");
        addRow(CAT_TRANSPORT, "miles", "m", 1_609.344, "Exact");
        addRow(CAT_TRANSPORT, "feet", "m", 0.3048, "Exact");
        addRow(CAT_TRANSPORT, "mpg (US)", "km/L", 1.609344 / 3.785411784, "Exact");
        addRow(CAT_TRANSPORT, "mph", "km/h", 1.609344, "Exact");
        addRow(CAT_TRANSPORT, "pass-mile", "pass-km", 1.609344, "Exact");
        addRow(CAT_TRANSPORT, "short ton-mile", "tonne-km", 0.90718474 * 1.609344, "US short ton (2,000 lb)");

        // --- Mass & Emissions ---
        addRow(CAT_MASS_EMISSIONS, "Mt C", "Mt CO2", 44.0 / 12.0, "Exact 44/12 molecular weight ratio");
        addRow(CAT_MASS_EMISSIONS, "kg C", "kg CO2", 44.0 / 12.0, "Exact 44/12 molecular weight ratio");
        addRow(CAT_MASS_EMISSIONS, "$/t C", "$/t CO2", 12.0 / 44.0, "Exact 12/44 carbon price ratio");
        addRow(CAT_MASS_EMISSIONS, "short ton (US)", "metric tonne (t)", 0.90718474, "Exact (2,000 lb)");
        addRow(CAT_MASS_EMISSIONS, "long ton (UK)", "metric tonne (t)", 1.0160469088, "Exact (2,240 lb)");
        addRow(CAT_MASS_EMISSIONS, "metric tonne (t)", "kg", 1_000.0, "Exact");
        addRow(CAT_MASS_EMISSIONS, "metric tonne (t)", "lb", 1_000.0 / 0.45359237, "Exact");
        addRow(CAT_MASS_EMISSIONS, "Tg", "Mt", 1.0, "Exact (1 Tg = 1 Mt)");
        addRow(CAT_MASS_EMISSIONS, "Gg", "kt", 1.0, "Exact (1 Gg = 1 kt)");
        addRow(CAT_MASS_EMISSIONS, "kg", "lb", 1.0 / 0.45359237, "Exact");
        addRow(CAT_MASS_EMISSIONS, "lb / MMBTU", "kg / GJ", 0.45359237 / 1.05505585262, "Common emission factor conversion");
        addRow(CAT_MASS_EMISSIONS, "short ton / MMBTU", "kg / GJ", 907.18474 / 1.05505585262, "US short ton (2,000 lb) per MMBTU");
        addRow(CAT_MASS_EMISSIONS, "lb / MWh", "kg / GJ", 0.45359237 / 3.6, "Power plant emission factor conversion");
        addRow(CAT_MASS_EMISSIONS, "g / kWh", "kg / GJ", 0.001 / 0.0036, "Exact (1/3.6)");
        addRow(CAT_MASS_EMISSIONS, "g / mile", "g / km", 1.0 / 1.609344, "Vehicle emission factor conversion");

        // --- Volume & Area ---
        addRow(CAT_VOLUME_AREA, "US gallon", "liter (L)", 3.785411784, "Exact");
        addRow(CAT_VOLUME_AREA, "US gallon", "m^3", 0.003785411784, "Exact");
        addRow(CAT_VOLUME_AREA, "barrel (bbl, US oil)", "US gallon", 42.0, "Exact");
        addRow(CAT_VOLUME_AREA, "barrel (bbl, US oil)", "liter (L)", 42.0 * 3.785411784, "Exact");
        addRow(CAT_VOLUME_AREA, "km^3", "billion m^3 (BCM)", 1.0, "Exact (water volume)");
        addRow(CAT_VOLUME_AREA, "acre-foot", "m^3", 43_560.0 * Math.pow(0.3048, 3), "Exact (water volume)");
        addRow(CAT_VOLUME_AREA, "km^2", "hectare (ha)", 100.0, "Exact");
        addRow(CAT_VOLUME_AREA, "km^2", "acre", 1.0e6 / (43_560.0 * Math.pow(0.3048, 2)), "Exact");
        addRow(CAT_VOLUME_AREA, "km^2", "mi^2", 1.0 / (1.609344 * 1.609344), "Exact");
        addRow(CAT_VOLUME_AREA, "million km^2", "thousand km^2", 1_000.0, "Exact (GCAM land area)");
        addRow(CAT_VOLUME_AREA, "hectare (ha)", "acre", 10_000.0 / (43_560.0 * Math.pow(0.3048, 2)), "Exact");
    }

    private void addRow(String category, String fromUnit, String toUnit, double factor, String notes) {
        allRows.add(new ConversionRow(category, fromUnit, toUnit, factor, notes));
    }

    private void applyDirection() {
        for (ConversionRow row : allRows) {
            row.setReversed(reversed);
        }
        directionLabel.setText(reversed ? "Direction: Reversed (1 / factor)" : "Direction: Normal");
        directionLabel.setStyle(reversed
                ? "-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #aa5500;"
                : "-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #0066cc;");
        table.refresh();
        updateRowCalculator();
        applyFilters();
    }

    private void applyFilters() {
        String selectedCat = categoryCombo.getValue();
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        filteredRows.setPredicate(row -> {
            if (selectedCat != null && !ALL_CATEGORIES.equals(selectedCat) && !selectedCat.equals(row.getCategory())) {
                return false;
            }
            if (query.isEmpty()) {
                return true;
            }
            return row.getCategory().toLowerCase(Locale.ROOT).contains(query)
                    || row.getFromUnit().toLowerCase(Locale.ROOT).contains(query)
                    || row.getToUnit().toLowerCase(Locale.ROOT).contains(query)
                    || row.getNotes().toLowerCase(Locale.ROOT).contains(query);
        });

        statusLabel.setText("Showing " + filteredRows.size() + " of " + allRows.size() + " conversion factors"
                + (reversed ? " (reversed)" : ""));
    }

    private void updateRowCalculator() {
        ConversionRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            calcFromLabel.setText("—");
            calcFactorLabel.setText("× —  =");
            calcResultLabel.setText("—");
            calcToLabel.setText("(select a row above)");
            return;
        }
        double factor = sel.getActiveFactor();
        calcFromLabel.setText(sel.getFromUnit());
        calcToLabel.setText(sel.getToUnit());
        calcFactorLabel.setText("× " + formatFactor(factor) + "  =");

        try {
            double val = Double.parseDouble(calcInputField.getText().trim().replace(",", ""));
            calcResultLabel.setText(formatFactor(val * factor));
        } catch (NumberFormatException ex) {
            calcResultLabel.setText("Invalid");
        }
    }

    private void updateDollarConverter() {
        if (dollarFromCombo == null || dollarToCombo == null || dollarAmountField == null) {
            return;
        }
        Integer from = dollarFromCombo.getValue();
        Integer to = dollarToCombo.getValue();
        Double factor = computeDollarFactor(from, to);
        if (factor == null) {
            dollarFactorLabel.setText("(factor: —)");
            dollarResultLabel.setText("—");
            return;
        }
        dollarFactorLabel.setText("(× " + formatFactor(factor) + ")");
        try {
            double amt = Double.parseDouble(dollarAmountField.getText().trim().replace(",", ""));
            dollarResultLabel.setText(formatFactor(amt * factor) + " " + to + "$");
        } catch (NumberFormatException ex) {
            dollarResultLabel.setText("Invalid");
        }
    }

    private void copySelectedFactor() {
        ConversionRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            statusLabel.setText("Select a row first to copy its factor.");
            return;
        }
        String formatted = formatFactorPlain(sel.getActiveFactor());
        copyToClipboard(formatted);
        statusLabel.setText("Copied factor (" + sel.getFromUnit() + " → " + sel.getToUnit() + "): " + formatted);
    }

    private static void copyToClipboard(String text) {
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
    }

    private static String formatFactor(double value) {
        if (value == 0.0 || !Double.isFinite(value)) {
            return value == 0.0 ? "0" : String.valueOf(value);
        }
        BigDecimal rounded = BigDecimal.valueOf(value).round(SIG_FIG_CONTEXT);
        double abs = Math.abs(rounded.doubleValue());
        if (abs >= 1.0e9 || abs < 1.0e-4) {
            return SCI_FORMAT.format(rounded);
        }
        return STD_FORMAT.format(rounded);
    }

    private static String formatFactorPlain(double value) {
        if (value == 0.0 || !Double.isFinite(value)) {
            return value == 0.0 ? "0" : String.valueOf(value);
        }
        BigDecimal rounded = BigDecimal.valueOf(value).round(SIG_FIG_CONTEXT);
        double abs = Math.abs(rounded.doubleValue());
        if (abs >= 1.0e9 || abs < 1.0e-4) {
            return String.format(Locale.US, "%.6e", rounded.doubleValue());
        }
        return rounded.stripTrailingZeros().toPlainString();
    }

    /**
     * Table row representing a reversible unit conversion factor.
     */
    public static class ConversionRow {
        private final StringProperty category;
        private final String baseFromUnit;
        private final String baseToUnit;
        private final double baseFactor;
        private final StringProperty fromUnit;
        private final StringProperty toUnit;
        private final StringProperty factorText;
        private final StringProperty notes;
        private boolean isReversed;

        public ConversionRow(String category, String fromUnit, String toUnit, double factor, String notes) {
            this.category = new SimpleStringProperty(category);
            this.baseFromUnit = fromUnit;
            this.baseToUnit = toUnit;
            this.baseFactor = factor;
            this.fromUnit = new SimpleStringProperty(fromUnit);
            this.toUnit = new SimpleStringProperty(toUnit);
            this.factorText = new SimpleStringProperty(formatFactor(factor));
            this.notes = new SimpleStringProperty(notes);
            this.isReversed = false;
        }

        public void setReversed(boolean reversed) {
            this.isReversed = reversed;
            if (reversed) {
                fromUnit.set(baseToUnit);
                toUnit.set(baseFromUnit);
                factorText.set(formatFactor(1.0 / baseFactor));
            } else {
                fromUnit.set(baseFromUnit);
                toUnit.set(baseToUnit);
                factorText.set(formatFactor(baseFactor));
            }
        }

        public double getActiveFactor() {
            return isReversed ? (1.0 / baseFactor) : baseFactor;
        }

        public String getCategory() {
            return category.get();
        }

        public StringProperty categoryProperty() {
            return category;
        }

        public String getFromUnit() {
            return fromUnit.get();
        }

        public StringProperty fromUnitProperty() {
            return fromUnit;
        }

        public String getToUnit() {
            return toUnit.get();
        }

        public StringProperty toUnitProperty() {
            return toUnit;
        }

        public StringProperty factorTextProperty() {
            return factorText;
        }

        public String getNotes() {
            return notes.get();
        }

        public StringProperty notesProperty() {
            return notes;
        }
    }
}
