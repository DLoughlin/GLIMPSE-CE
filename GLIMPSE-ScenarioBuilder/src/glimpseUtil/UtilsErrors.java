package glimpseUtil;

import java.io.File;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

import gui.ScenarioBuilder;
import gui.ScenarioLibraryReportHelper;
import gui.ScenarioLibraryReportHelper.ErrorTextReport;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Error-report dialog helpers extracted from {@link GLIMPSEUtils}.
 */
public final class UtilsErrors {

	private static final UtilsErrors INSTANCE = new UtilsErrors();

	private final Pattern intPattern = Pattern.compile("-?[0-9]+");
	private final Pattern doublePattern = Pattern.compile("-?(([0-9]+)|([0-9]*\\.[0-9]+))");
	/** Markets with both supply and demand at or below this value are treated as "small markets". */
	private static final double SMALL_MARKET_DEMAND_CUTOFF = 1e-3;
	private static final int MAX_TOP_MARKETS_TO_SHOW = 3;
	private static final int MAX_PERSISTENT_MARKETS_TO_SHOW = 3;
	private static final int MAX_SOLVER_ISSUES_TO_SHOW = 3;
	private static final String[] LOG_LINE_LEVEL_PREFIXES = {
			"TRACE", "DEBUG", "INFO", "NOTICE", "WARN", "WARNING"
	};
	private static final Pattern TAX_POLICY_PATTERN = Pattern.compile(
			"\\b(tax|emissioncap|ghgpolicy|linked[-_ ]?ghg[-_ ]?policy)\\b|\\bco2\\b.*\\b(policy|cap)\\b");
	private static final Pattern CALIBRATION_PATTERN = Pattern.compile(
			"\\binverse[-_ ]?calibration\\b|\\bcalibration\\b");
	private static final Pattern TRIAL_PATTERN = Pattern.compile(
			"\\btrial\\b|\\buse[-_ ]?trial[-_ ]?market\\b");
	private static final Pattern RES_SUBSIDY_PATTERN = Pattern.compile(
			"\\b(portfolio[-_ ]?standard|res|rps|subsidy|input[-_ ]?subsidy)\\b");
	private static final Pattern DEMAND_PRICE_PATTERN = Pattern.compile(
			"\\b(demand[-_ ]?price|price[-_ ]?elastic|linked[-_ ]?market)\\b");
	private static final Pattern WATER_MARKET_PATTERN = Pattern.compile(
			"water_td_|water consumption|water withdrawals|water[-_ ]?market|\\bbasin\\b");
	private static final Pattern LAND_BIO_PATTERN = Pattern.compile(
			"land[-_ ]?alloc|\\bbiomass\\b|\\bbio\\b|\\baglu\\b|\\bcropland\\b|\\bpasture\\b|\\bforest\\b|\\bfertilizer\\b|\\bcorn\\b|\\bwheat\\b|\\bsoy\\b");
	private static final Pattern ELECTRICITY_PATTERN = Pattern.compile(
			"elect_td_|\\belectricity\\b|\\bgrid\\b|\\bbackup\\b|\\bintermittent\\b|capacity[-_ ]?credit|load[-_ ]?segment");
	private static final Pattern TRADE_MARKET_PATTERN = Pattern.compile(
			"net[-_ ]?export|net[-_ ]?import|\\btraded\\b|global.*trade");
	private static final Pattern SOLVER_ISSUE_PATTERN = Pattern.compile(
			"\\b(nan|inf|infinity)\\b|bracket|bracketing|max[-_ ]?price|min[-_ ]?price|\\b(bisect|broyden|newton|derivative|preconditioner)\\b|did not converge|solution not found");
	private static final Pattern YEAR_PATTERN = Pattern.compile("\\b(19[7-9][0-9]|20[0-9]{2}|21[0-5][0-9])\\b");

	private GLIMPSEVariables vars;
	private GLIMPSEStyles styles;
	private GLIMPSEFiles files;
	private GLIMPSEUtils utils;

	private UtilsErrors() {
	}

	/**
	 * Returns the shared error-report helper instance.
	 *
	 * @return singleton {@link UtilsErrors} instance
	 */
	public static UtilsErrors getInstance() {
		return INSTANCE;
	}

	/**
	 * Initializes the helper with shared GLIMPSE services.
	 *
	 * @param vars shared variables instance
	 * @param styles shared style definitions
	 * @param files shared file utilities
	 * @param utils shared utility facade
	 */
	public void init(GLIMPSEVariables vars, GLIMPSEStyles styles, GLIMPSEFiles files, GLIMPSEUtils utils) {
		this.vars = vars;
		this.styles = styles;
		this.files = files;
		this.utils = utils;
	}

	/**
	 * Displays a list of lines in a text dialog without line wrapping.
	 *
	 * @param arrayListArg lines to display
	 * @param title dialog title
	 */
	public void displayArrayList(ArrayList<String> arrayListArg, String title) {
		Platform.runLater(() -> displayArrayList(arrayListArg, title, false));
	}

	/**
	 * Displays a list of lines in a text dialog.
	 *
	 * @param arrayListArg lines to display
	 * @param title dialog title
	 * @param doWrap whether line wrapping should be enabled
	 */
	public void displayArrayList(ArrayList<String> arrayListArg, String title, boolean doWrap) {
		displayArrayList(arrayListArg, title, doWrap, false, null);
	}

	/**
	 * Displays a list of lines in a text dialog, optionally including Copy and Save As... buttons.
	 *
	 * @param arrayListArg lines to display
	 * @param title dialog title
	 * @param doWrap whether line wrapping should be enabled
	 * @param showCopyAndSave whether to show Copy and Save As... buttons
	 * @param defaultSaveFileName suggested filename when saving (may be null)
	 */
	public void displayArrayList(ArrayList<String> arrayListArg, String title, boolean doWrap,
			boolean showCopyAndSave, String defaultSaveFileName) {
		if (styles == null || vars == null)
			return;
		final String finalTitle = title;
		Runnable displayTask = () -> {
			BorderPane border = new BorderPane();
			String usedTitle = finalTitle == null ? GLIMPSEUtils.LABEL_DISPLAY : finalTitle;
			Stage stage = new Stage();
			initializeStageOwnerAndCentering(stage);
			stage.setTitle(usedTitle);
			stage.setWidth(900);
			stage.setHeight(800);
			stage.setResizable(true);
			stage.setAlwaysOnTop(true);
			TextArea textArea = new TextArea();
			textArea.setEditable(false);
			textArea.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
			textArea.setMinHeight(0);
			textArea.setWrapText(doWrap);
			Button closeButton = utils.createButton(GLIMPSEUtils.LABEL_CLOSE, styles.getBigButtonWidth(), null);
			closeButton.setOnAction(e -> stage.close());
			StringBuilder text = new StringBuilder();
			if (arrayListArg != null) {
				for (String str : arrayListArg) {
					if (str.indexOf(vars.getEol()) < 0)
						text.append(str).append(vars.getEol());
					else
						text.append(str);
				}
				textArea.setText(text.toString());
				HBox buttonBox = new HBox();
				buttonBox.setPadding(new Insets(4, 4, 4, 4));
				buttonBox.setSpacing(5);
				buttonBox.setAlignment(Pos.CENTER);
				buttonBox.getChildren().addAll(closeButton);
				if (showCopyAndSave) {
					Button copyButton = new Button("Copy");
					copyButton.setTooltip(new Tooltip("Copy the displayed text to the clipboard"));
					copyButton.setOnAction(e -> {
						ClipboardContent content = new ClipboardContent();
						content.putString(textArea.getText());
						Clipboard.getSystemClipboard().setContent(content);
						copyButton.setText("Copied!");
						javafx.animation.PauseTransition resetLabel = new javafx.animation.PauseTransition(
								javafx.util.Duration.seconds(1.5));
						resetLabel.setOnFinished(ev -> copyButton.setText("Copy"));
						resetLabel.play();
					});

					Button saveAsButton = new Button("Save As...");
					saveAsButton.setTooltip(new Tooltip("Save the displayed text to a file"));
					saveAsButton.setOnAction(e -> {
						boolean prevAlwaysOnTop = stage.isAlwaysOnTop();
						stage.setAlwaysOnTop(false);
						try {
							File initialDir = null;
							String logDir = vars.getGlimpseLogDir();
							if (logDir != null && !logDir.trim().isEmpty()) {
								File dir = new File(logDir);
								if (dir.isDirectory()) {
									initialDir = dir;
								}
							}
							FileChooser.ExtensionFilter txtFilter = FileChooserPlus.createExtensionFilter("Text files (*.txt)", "txt");
							String defaultName = (defaultSaveFileName == null || defaultSaveFileName.trim().isEmpty())
									? "report.txt"
									: defaultSaveFileName.trim();
							File chosen = FileChooserPlus.showSaveDialog(stage, "Save " + usedTitle, initialDir, defaultName, txtFilter);
							if (chosen != null) {
								ArrayList<String> exportRows = new ArrayList<>();
								String currentText = textArea.getText();
								if (currentText != null && !currentText.isEmpty()) {
									Collections.addAll(exportRows, currentText.split("\\R", -1));
								}
								files.saveFile(exportRows, chosen.getPath());
								utils.showInformationDialog("Information", "Save successful", "Saved report to: " + chosen.getPath());
							}
						} catch (Exception ex) {
							utils.showInformationDialog("Information", "Save failed", "Could not save report: " + ex.getMessage());
						} finally {
							stage.setAlwaysOnTop(prevAlwaysOnTop);
						}
					});

					border.setTop(new ToolBar(copyButton, saveAsButton));
				}
				border.setCenter(textArea);
				border.setBottom(buttonBox);
				Scene scene = new Scene(border);
				ScenarioBuilder.applyModernTheme(scene);
				stage.setScene(scene);
				stage.show();
			}
		};
		displayTask.run();
	}

	/**
	 * Shows the scenario-library error report using the richer text report view.
	 *
	 * @param title popup title
	 * @param csvData CSV rows describing the report
	 * @param wd popup width
	 * @param ht popup height
	 */
	public void showPopupTableOfErrorReport(String title, ArrayList<String> csvData, int wd, int ht) {
		if (styles == null) {
			return;
		}
		if (csvData == null || csvData.isEmpty()) {
			utils.showPopupTableOfCSVData(title, csvData, wd, ht);
			return;
		}
		ScenarioLibraryReportHelper.ErrorTextReport report = buildTextReportFromCsv(title, csvData);
		showTextErrorReport(report, wd, ht);
	}

	/**
	 * Displays a formatted error text report with filtering and export controls.
	 *
	 * @param report report model to display
	 * @param wd popup width
	 * @param ht popup height
	 */
	public void showTextErrorReport(ScenarioLibraryReportHelper.ErrorTextReport report, int wd, int ht) {
		if (styles == null || report == null) {
			return;
		}
		Runnable popupTask = () -> {
			String usedTitle = report.getTitle() == null || report.getTitle().trim().isEmpty()
					? GLIMPSEUtils.LABEL_DISPLAY
					: report.getTitle();
			Stage stage = new Stage();
			initializeStageOwnerAndCentering(stage);
			stage.setTitle(usedTitle);
			stage.setWidth(wd);
			stage.setHeight(ht);
			stage.setResizable(true);

			BorderPane border = new BorderPane();
			TextArea textArea = new TextArea();
			textArea.setEditable(false);
			textArea.setWrapText(false);
			textArea.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
			textArea.setMinHeight(0);

			ChoiceBox<String> viewSelector = new ChoiceBox<>(FXCollections.observableArrayList(report.getFilterOptions()));
			if (viewSelector.getItems().isEmpty()) {
				viewSelector.getItems().add("All lines");
			}
			viewSelector.getSelectionModel().select(0);
			viewSelector.setTooltip(new Tooltip("Choose which lines to display"));

			TextField searchTextField = utils.createTextField();
			searchTextField.setMinWidth(styles.getBigButtonWidth());
			searchTextField.setTooltip(new Tooltip("Enter text to filter visible lines"));

			Runnable refreshText = () -> {
				String selectedFilter = viewSelector.getValue();
				String baseText = report.buildText(selectedFilter);
				if ((baseText == null || baseText.trim().isEmpty()) && !report.hasVisibleContent(selectedFilter)) {
					baseText = "No errors reported" + System.lineSeparator();
				}
				String text = filterLinesForSearch(baseText, searchTextField.getText());
				textArea.setText(text == null ? "" : text);
				textArea.positionCaret(0);
				textArea.setScrollTop(0);
				textArea.setScrollLeft(0);
			};
			refreshText.run();
			viewSelector.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> refreshText.run());
			searchTextField.textProperty().addListener((obs, oldV, newV) -> refreshText.run());

			Button saveAsBtn = new Button("Save As...");
			saveAsBtn.setTooltip(new Tooltip("Save the currently visible error report as text"));
			saveAsBtn.setOnAction(ev -> {
				try {
					File initialDir = new File(vars.getGlimpseLogDir());
					FileChooser.ExtensionFilter txtFilter = FileChooserPlus.createExtensionFilter("Text files (*.txt)", "txt");
					String defaultName = report.getDefaultSaveFileName();
					if (defaultName == null || defaultName.trim().isEmpty()) {
						defaultName = "error_report.txt";
					}
					File chosen = FileChooserPlus.showSaveDialog(stage, "Save Error Report", initialDir, defaultName, txtFilter);
					if (chosen != null) {
						ArrayList<String> exportRows = new ArrayList<>();
						String text = textArea.getText();
						if (text != null && !text.isEmpty()) {
							Collections.addAll(exportRows, text.split("\\R", -1));
						}
						files.saveFile(exportRows, chosen.getPath());
						utils.showInformationDialog("Information", "Export successful", "Saved report to: " + chosen.getPath());
					}
				} catch (Exception ex) {
					utils.showInformationDialog("Information", "Export failed", "Could not save report: " + ex.getMessage());
				}
			});

			Button closeButton = utils.createButton(GLIMPSEUtils.LABEL_CLOSE, styles.getBigButtonWidth(), null);
			closeButton.setOnAction(e -> stage.close());

			HBox controls = new HBox(10,
					new Label("View:"),
					viewSelector,
					new Label("Search:"),
					searchTextField,
					saveAsBtn);
			controls.setPadding(new Insets(6, 10, 6, 10));
			controls.setAlignment(Pos.CENTER_LEFT);

			HBox buttonBox = new HBox();
			buttonBox.setPadding(new Insets(4, 4, 4, 4));
			buttonBox.setSpacing(5);
			buttonBox.setAlignment(Pos.CENTER);
			buttonBox.getChildren().addAll(closeButton);

			border.setTop(controls);
			border.setCenter(textArea);
			border.setBottom(buttonBox);

			Scene scene = new Scene(border);
			ScenarioBuilder.applyModernTheme(scene);
			stage.setScene(scene);
			stage.show();
		};
		popupTask.run();
	}

	private String filterLinesForSearch(String text, String query) {
		if (text == null) {
			return "";
		}
		String normalizedQuery = query == null ? "" : query.trim().toLowerCase();
		if (normalizedQuery.isEmpty()) {
			return text;
		}
		StringBuilder filtered = new StringBuilder();
		String[] lines = text.split("\\R", -1);
		for (String line : lines) {
			if (line != null && line.toLowerCase().contains(normalizedQuery)) {
				if (filtered.length() > 0) {
					filtered.append(System.lineSeparator());
				}
				filtered.append(line);
			}
		}
		return filtered.toString();
	}

	private ScenarioLibraryReportHelper.ErrorTextReport buildTextReportFromCsv(String title, ArrayList<String> csvData) {
		ArrayList<ScenarioLibraryReportHelper.ErrorReportLine> reportLines = new ArrayList<>();
		if (csvData != null && !csvData.isEmpty()) {
			String[][] rawData = utils.getDataMatrixFromArrayList(csvData);
			String[] headerRow = rawData.length > 0 ? rawData[0] : new String[0];
			int classificationIndex = findColumnIndex(headerRow, "Classification");
			for (int rowIndex = 1; rowIndex < rawData.length; rowIndex++) {
				String[] row = rawData[rowIndex];
				if (row == null) {
					continue;
				}
				String classification = classificationIndex >= 0 && classificationIndex < row.length ? row[classificationIndex] : "";
				StringBuilder lineText = new StringBuilder();
				for (int col = 0; col < row.length; col++) {
					if (classificationIndex == col) {
						continue;
					}
					String value = row[col] == null ? "" : row[col].trim();
					if (lineText.length() > 0) {
						lineText.append('\t');
					}
					lineText.append(value);
				}
				reportLines.add(new ScenarioLibraryReportHelper.ErrorReportLine(classification, lineText.toString()));
			}
		}
		return new ScenarioLibraryReportHelper.ErrorTextReport(
				title,
				defaultErrorFilters(),
				reportLines,
				"error_report.txt");
	}

	private ArrayList<String> defaultErrorFilters() {
		ArrayList<String> filters = new ArrayList<>();
		filters.add("All lines");
		filters.add("Major errors");
		filters.add("Moderate errors");
		filters.add("Minor errors");
		return filters;
	}

	private int findColumnIndex(String[] headerRow, String headerName) {
		if (headerRow == null || headerName == null)
			return -1;
		for (int i = 0; i < headerRow.length; i++) {
			String header = headerRow[i] == null ? "" : headerRow[i].trim();
			if (headerName.equalsIgnoreCase(header))
				return i;
		}
		return -1;
	}

	private String getCellString(List<Object> row, int colIndex) {
		if (row == null || colIndex < 0 || colIndex >= row.size())
			return "";
		Object value = row.get(colIndex);
		return value == null ? "" : value.toString();
	}

	private String[] extractColumn(String[][] data, int columnIndex) {
		if (data == null || columnIndex < 0)
			return new String[0];
		String[] column = new String[data.length];
		for (int rowIndex = 0; rowIndex < data.length; rowIndex++) {
			if (data[rowIndex] != null && columnIndex < data[rowIndex].length && data[rowIndex][columnIndex] != null) {
				column[rowIndex] = data[rowIndex][columnIndex];
			} else {
				column[rowIndex] = "";
			}
		}
		return column;
	}

	private Class<?> deduceColumnType(String[] column) {
		if (column == null || column.length <= 1)
			return String.class;
		boolean hasValue = false;
		boolean allIntegers = true;
		boolean allNumeric = true;
		for (int rowIndex = 1; rowIndex < column.length; rowIndex++) {
			String value = column[rowIndex];
			if (value == null)
				continue;
			value = value.trim();
			if (value.isEmpty())
				continue;
			hasValue = true;
			if (!intPattern.matcher(value).matches()) {
				allIntegers = false;
			}
			if (!doublePattern.matcher(value).matches()) {
				allNumeric = false;
				break;
			}
		}
		if (!hasValue)
			return String.class;
		if (allIntegers)
			return Integer.class;
		if (allNumeric)
			return Double.class;
		return String.class;
	}

	private String getColumnHeader(String[][] data, int columnIndex) {
		if (columnIndex < 0)
			return "";
		String fallback = "Column " + (columnIndex + 1);
		if (data == null || data.length == 0 || data[0] == null || columnIndex >= data[0].length)
			return fallback;
		String header = data[0][columnIndex];
		if (header == null)
			return fallback;
		header = header.trim();
		return header.isEmpty() ? fallback : header;
	}

	private Object getDataAsType(String[] row, Class<?> type, int columnIndex) {
		try {
			if (type == Integer.class) {
				if (columnIndex < row.length) {
					return Integer.valueOf(row[columnIndex]);
				}
				return Integer.valueOf(0);
			} else if (type == Double.class) {
				if (columnIndex < row.length) {
					return Double.valueOf(row[columnIndex]);
				}
				return Double.valueOf(0.0);
			} else {
				if (columnIndex < row.length) {
					return row[columnIndex];
				}
				return "";
			}
		} catch (Exception e) {
			return "";
		}
	}

	private TableColumn<List<Object>, String> createColumn(Class<?> type, int index, String name) {
		String text = name;
		TableColumn<List<Object>, String> col = new TableColumn<>(text);
		col.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get(index).toString()));
		return col;
	}

	private void installErrorReportOverflowBehavior(TableColumn<List<Object>, String> col, int colIndex,
			int totalColumns) {
		col.setCellFactory(column -> new TableCell<List<Object>, String>() {
			private final Text textNode = new Text();
			private final StackPane textPane = new StackPane(textNode);
			private final Rectangle clip = new Rectangle();

			{
				textNode.fontProperty().bind(fontProperty());
				textNode.fillProperty().bind(textFillProperty());
				textPane.setAlignment(Pos.CENTER_LEFT);
				setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
				clip.widthProperty().bind(widthProperty());
				clip.heightProperty().bind(heightProperty());
			}

			@Override
			protected void updateItem(String item, boolean empty) {
				super.updateItem(item, empty);
				if (empty || item == null) {
					setGraphic(null);
					setText(null);
					setClip(clip);
					toBack();
					return;
				}

				textNode.setText(item);
				setText(null);
				setGraphic(textPane);

				boolean allowOverflow = shouldAllowOverflow(item, colIndex, totalColumns);
				if (allowOverflow) {
					setClip(null);
					toFront();
				} else {
					setClip(clip);
					toBack();
				}
			}

			private boolean shouldAllowOverflow(String text, int columnIndex, int columnCount) {
				if (text == null || text.trim().isEmpty()) {
					return false;
				}
				Object rowObj = getTableRow() == null ? null : getTableRow().getItem();
				if (!(rowObj instanceof List)) {
					return false;
				}
				@SuppressWarnings("unchecked")
				List<Object> rowItem = (List<Object>) rowObj;
				if (!areRightCellsEmpty(rowItem, columnIndex, columnCount)) {
					return false;
				}
				double available = getWidth();
				if (available <= 0) {
					available = col.getWidth();
				}
				if (getInsets() != null) {
					available -= (getInsets().getLeft() + getInsets().getRight());
				}
				if (available <= 0) {
					return false;
				}
				Font font = getFont();
				if (font == null) {
					return false;
				}
				Text measure = new Text(text);
				measure.setFont(font);
				double textWidth = measure.getLayoutBounds().getWidth();
				return textWidth > (available + 1.0);
			}
		});
	}

	private boolean areRightCellsEmpty(List<Object> rowItem, int columnIndex, int columnCount) {
		if (rowItem == null) {
			return false;
		}
		for (int i = columnIndex + 1; i < columnCount; i++) {
			String value = i < rowItem.size() && rowItem.get(i) != null ? rowItem.get(i).toString() : "";
			if (!value.trim().isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private String sanitizeCsvField(String value) {
		if (value == null)
			return "";
		return value.replace(",", ";").replace("\r", " ").replace("\n", " ").trim();
	}

	private String buildCsvRow(List<String> fields, int columnCount) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < columnCount; i++) {
			if (i > 0)
				sb.append(",");
			String value = i < fields.size() ? fields.get(i) : "";
			sb.append(value == null ? "" : value);
		}
		return sb.toString();
	}

	private void initializeStageOwnerAndCentering(Stage stage) {
		if (stage == null) {
			return;
		}
		try {
			Window owner = UtilsDialogs.getPrimaryOwnerWindow();
			if (owner != null) {
				stage.initOwner(owner);
			}
		} catch (Exception ignored) {
		}
		stage.setOnShown(e -> centerStageOverPrimaryOwner(stage));
	}

	private void centerStageOverPrimaryOwner(Stage stage) {
		if (stage == null) {
			return;
		}
		try {
			Window owner = UtilsDialogs.getPrimaryOwnerWindow();
			if (owner == null || !owner.isShowing()) {
				return;
			}
			double stageWidth = stage.getWidth();
			double stageHeight = stage.getHeight();
			if (stageWidth <= 0 || stageHeight <= 0) {
				return;
			}
			stage.setX(owner.getX() + ((owner.getWidth() - stageWidth) / 2.0));
			stage.setY(owner.getY() + ((owner.getHeight() - stageHeight) / 2.0));
		} catch (Exception ignored) {
		}
	}

	/**
	 * Generates CSV-style error-report rows from a GCAM main log.
	 *
	 * @param mainLogFile path to the main log file
	 * @param scenario scenario name to include in the report rows
	 * @return report rows without a header line
	 */
	public ArrayList<String> generateErrorReport(String mainLogFile, String scenario) {
		if (files == null || vars == null)
			return new ArrayList<>();
		DecimalFormat formatter = new DecimalFormat("0.###");
		formatter.setGroupingUsed(false);
		double minDmd = SMALL_MARKET_DEMAND_CUTOFF;
		double minRed = 0.01;
		int totalFails = 0;
		int minorFails = 0;
		int smallMarketFails = 0;
		int majorFails = 0;
		int majorNonSmallFails = 0;
		int moderateFails = 0;
		int waterDowngradedFails = 0;
		int severeLineCount = 0;
		ArrayList<String> solverIssueSnippets = new ArrayList<>();
		Set<String> seenSolverSnippets = new HashSet<>();
		String scenarioLabel = (scenario == null || scenario.trim().isEmpty()) ? "exe/main_log.txt" : scenario;
		ArrayList<String> report = new ArrayList<>();
		ArrayList<String[]> tokenRows = new ArrayList<>();
		ArrayList<MarketSignal> marketSignals = new ArrayList<>();
		ArrayList<String> classifications = new ArrayList<>();
		ArrayList<String> smallMarkets = new ArrayList<>();
		int maxTokenCount = 0;
		File mainlogfile = new File(mainLogFile);
		if (mainlogfile.exists()) {
			String[] prefixes = { "ERROR", "SEVERE", "Period" };
			ArrayList<String> logLines = files.getStringArrayFromFile(mainlogfile.getPath(), "#");
			Integer lastSeenPeriod = null;
			Integer lastSeenYear = null;
			for (String rawLine : logLines) {
				String errorLine = stripKnownLogLinePrefixes(rawLine);
				if (errorLine.isEmpty() || !startsWithAnyPrefix(errorLine, prefixes))
					continue;
				if (startsWithIgnoreCase(errorLine, "SEVERE")) {
					severeLineCount++;
				}
				String lowerLine = errorLine.toLowerCase();
				if (!startsWithIgnoreCase(errorLine, "Period") && SOLVER_ISSUE_PATTERN.matcher(lowerLine).find()) {
					String compact = errorLine.replaceAll("\\s+", " ").trim();
					if (compact.length() > 140) {
						compact = compact.substring(0, 137) + "...";
					}
					if (seenSolverSnippets.add(compact.toLowerCase())
							&& solverIssueSnippets.size() < MAX_SOLVER_ISSUES_TO_SHOW) {
						solverIssueSnippets.add(compact);
					}
				}
				String normalized = errorLine.replace(":", ",");
				String[] tokens = normalized.split(",");
				Integer linePeriod = extractPeriodFromTokens(tokens);
				if (linePeriod != null) {
					lastSeenPeriod = linePeriod;
					Integer lineYear = extractModelYearFromTokens(tokens);
					if (lineYear != null) {
						lastSeenYear = lineYear;
					}
				}
				maxTokenCount = Math.max(maxTokenCount, tokens.length);
				String classification = "";
				String smallMarket = "";
				try {
					if (tokens.length > 12) {
						double red = Double.parseDouble(tokens[7].trim());
						double dmd = Double.parseDouble(tokens[9].trim());
						double supply = Double.parseDouble(tokens[10].trim());
						String marketName = tokens[12].trim();
						String marketType = extractMarketType(tokens);
						String marketFamily = classifyMarketFamily(marketName, marketType);
						boolean isWaterConsumption = isWaterConsumptionMarket(marketName);
						// tokens[9] and tokens[10] are the demand/supply pair; small only if both are tiny
						boolean isSmall = Math.abs(dmd) <= minDmd && Math.abs(supply) <= minDmd;
						totalFails++;
						if (isSmall)
							smallMarketFails++;
						if ((red > minRed) && !isWaterConsumption) {
							if (red > minRed * 5.0) {
								classification = "MAJOR";
								majorFails++;
								if (!isSmall)
									majorNonSmallFails++;
							} else {
								classification = "MODERATE";
								moderateFails++;
							}
						} else {
							if (red > minRed && isWaterConsumption) {
								waterDowngradedFails++;
							}
							classification = "MINOR";
							minorFails++;
						}
						smallMarket = isSmall ? "true" : "false";
						String[] regionAndBase = splitRegionAndMarket(marketName);
						marketSignals.add(new MarketSignal(marketName, regionAndBase[0], regionAndBase[1], red, dmd,
								supply, classification, isSmall, lastSeenPeriod, lastSeenYear, marketType, marketFamily,
								isWaterConsumption));
					}
				} catch (Exception e) {
					// Ignore parse errors for robustness
				}
				tokenRows.add(tokens);
				classifications.add(classification);
				smallMarkets.add(smallMarket);
			}
			if (tokenRows.isEmpty()) {
				maxTokenCount = Math.max(maxTokenCount, 1);
				tokenRows.add(new String[] { "No errors reported" });
				classifications.add("");
				smallMarkets.add("");
			}
			if (totalFails > 0) {
				maxTokenCount = Math.max(maxTokenCount, 1);
				String verdict;
				if (totalFails == minorFails) {
					verdict = "Verdict: Pass? (all errors are minor)";
				} else if (totalFails == minorFails + moderateFails) {
					verdict = "Verdict: Pass? (all errors are minor or moderate)";
				} else if (totalFails == smallMarketFails) {
					verdict = "Verdict: Pass? (all fails are in small markets)";
				} else if (majorNonSmallFails == 0) {
					verdict = "Verdict: Pass? (all major fails are in small markets)";
				} else {
					verdict = "Verdict: Fail? (major, non-small market failures)";
				}
				String summary = "Total errors=" + totalFails + "; Major errors=" + majorFails + "; Moderate errors="
						+ moderateFails + "; Small market errors=" + smallMarketFails + "; "
						+ verdict + " (" + formatter.format(minRed * 100.0) + "-"
						+ formatter.format(minRed * 5.0 * 100.0) + "% thresholds)";
				tokenRows.add(new String[] { "Summary", summary });
				classifications.add("");
				smallMarkets.add("");

				ArrayList<String[]> narrativeRows = buildExperimentalNarrative(marketSignals, totalFails, majorFails,
						moderateFails, minorFails, smallMarketFails, waterDowngradedFails, severeLineCount,
						solverIssueSnippets, minRed, formatter);
				if (!narrativeRows.isEmpty()) {
					tokenRows.add(new String[] { "-----------", "" });
					classifications.add("");
					smallMarkets.add("");
					tokenRows.add(new String[] { "Experimental new feature:", "Diagnostic Summary" });
					classifications.add("");
					smallMarkets.add("");
					for (String[] row : narrativeRows) {
						tokenRows.add(new String[] { row[0] == null ? "" : row[0], row[1] == null ? "" : row[1] });
						classifications.add("");
						smallMarkets.add("");
					}
				}
			}
		} else {
			maxTokenCount = Math.max(maxTokenCount, 1);
			tokenRows.add(new String[] { "Main log not found" });
			classifications.add("");
			smallMarkets.add("");
		}

		int columnCount = 1 + Math.max(1, maxTokenCount) + 2;
		for (int i = 0; i < tokenRows.size(); i++) {
			ArrayList<String> fields = new ArrayList<>();
			fields.add(sanitizeCsvField(scenarioLabel));
			String[] tokens = tokenRows.get(i);
			for (int t = 0; t < Math.max(1, maxTokenCount); t++) {
				String token = (tokens != null && t < tokens.length) ? tokens[t] : "";
				fields.add(sanitizeCsvField(token));
			}
			fields.add(sanitizeCsvField(classifications.get(i)));
			fields.add(sanitizeCsvField(smallMarkets.get(i)));
			report.add(buildCsvRow(fields, columnCount));
		}
		return report;
	}

	private ArrayList<String[]> buildExperimentalNarrative(List<MarketSignal> marketSignals, int totalFails,
			int majorFails, int moderateFails, int minorFails, int smallMarketFails, int waterDowngradedFails,
			int severeLineCount, List<String> solverIssueSnippets, double minRed, DecimalFormat formatter) {
		ArrayList<String[]> rows = new ArrayList<>();

		// 1. At a Glance
		String secGlance = "1. At a Glance";
		boolean printedGlance = false;
		if (marketSignals == null || marketSignals.isEmpty()) {
			printedGlance = addNarrativeRow(rows, secGlance, printedGlance,
					"No structured market rows were parsed; inspect raw ERROR lines in main_log.txt.");
			if (severeLineCount > 0) {
				addNarrativeRow(rows, secGlance, printedGlance,
						"SEVERE lines: " + severeLineCount + " (check for crashes, NaN/Inf, or missing inputs).");
			}
			for (String snippet : solverIssueSnippets) {
				addNarrativeRow(rows, secGlance, true, "Solver msg: " + snippet);
			}
			return rows;
		}

		ArrayList<MarketSignal> ranked = new ArrayList<>(marketSignals);
		ranked.sort(UtilsErrors::compareSignalPriority);
		MarketSignal primary = ranked.get(0);

		Integer firstFailingPeriod = null;
		Integer firstFailingYear = null;
		for (MarketSignal signal : marketSignals) {
			if (signal.period == null) {
				continue;
			}
			if (firstFailingPeriod == null || signal.period.intValue() < firstFailingPeriod.intValue()) {
				firstFailingPeriod = signal.period;
				firstFailingYear = signal.modelYear;
			}
		}

		String severityText = majorFails + " major, " + moderateFails + " moderate, " + minorFails + " minor"
				+ (smallMarketFails > 0 ? " (" + smallMarketFails + " small market)" : "");
		printedGlance = addNarrativeRow(rows, secGlance, printedGlance, "Severity: " + severityText);

		if (firstFailingPeriod != null) {
			String yearSuffix = firstFailingYear != null ? " (year " + firstFailingYear + ")" : "";
			printedGlance = addNarrativeRow(rows, secGlance, printedGlance,
					"First failure: Period " + firstFailingPeriod + yearSuffix + " — start debugging here.");
		}

		double nearTolThreshold = minRed * 10.0;
		boolean likelyNumerical = (majorFails == 0 || smallMarketFails == totalFails) && primary.red <= nearTolThreshold;
		String assessment;
		if (severeLineCount > 0) {
			assessment = "Fatal/SEVERE errors present (" + severeLineCount + " line(s)) — fix crashes or missing inputs first.";
		} else if (smallMarketFails == totalFails && totalFails > 0) {
			assessment = "All failures are in very small markets — likely solver tolerance/precision limits.";
		} else if (likelyNumerical) {
			assessment = "Likely numerical/solver issue (primary RED within ~10x tolerance of "
					+ formatter.format(nearTolThreshold * 100.0) + "%).";
		} else if (majorFails > 0) {
			assessment = "Likely structural/infeasibility issue (check XML inputs/policies before tuning solver).";
		} else if (moderateFails > 0) {
			assessment = "Moderate imbalance — check market setup before only adjusting solver settings.";
		} else {
			assessment = "Minor residuals only — likely near convergence.";
		}
		printedGlance = addNarrativeRow(rows, secGlance, printedGlance, "Assessment: " + assessment);

		if (waterDowngradedFails > 0) {
			printedGlance = addNarrativeRow(rows, secGlance, printedGlance,
					"Water note: " + waterDowngradedFails + " water-consumption failure(s) counted as MINOR.");
		}
		if (solverIssueSnippets != null && !solverIssueSnippets.isEmpty()) {
			for (String snippet : solverIssueSnippets) {
				printedGlance = addNarrativeRow(rows, secGlance, printedGlance, "Solver msg: " + snippet);
			}
		}

		// 2. Top Priority Markets
		String secTop = "2. Top Priority Markets";
		boolean printedTop = false;
		int topCount = Math.min(MAX_TOP_MARKETS_TO_SHOW, ranked.size());
		for (int i = 0; i < topCount; i++) {
			MarketSignal s = ranked.get(i);
			String name = safeMarketName(s.marketName);
			String periodText = s.period != null
					? "P" + s.period + (s.modelYear != null ? "/" + s.modelYear : "")
					: "P?";
			String direction = s.excessDemand > 0 ? "excess demand" : (s.excessDemand < 0 ? "excess supply" : "balanced");
			String line = "#" + (i + 1) + " " + name
					+ " [" + s.classification + (s.smallMarket ? "/small" : "") + " | " + periodText + "]"
					+ "  RED=" + formatter.format(s.red * 100.0) + "%"
					+ "  dmd=" + formatter.format(s.demand)
					+ "  sup=" + formatter.format(s.supply)
					+ "  |diff|=" + formatter.format(s.absImbalance)
					+ " (" + direction + ")";
			printedTop = addNarrativeRow(rows, secTop, printedTop, line);
		}

		// 3. Timeline & Cascade
		Map<Integer, ArrayList<MarketSignal>> byPeriod = new TreeMap<>();
		for (MarketSignal signal : marketSignals) {
			if (signal.period != null) {
				byPeriod.computeIfAbsent(signal.period, k -> new ArrayList<>()).add(signal);
			}
		}
		if (!byPeriod.isEmpty()) {
			String secTimeline = "3. Timeline & Cascade";
			boolean printedTimeline = false;
			Set<String> firstPeriodMarkets = new HashSet<>();
			if (firstFailingPeriod != null && byPeriod.containsKey(firstFailingPeriod)) {
				for (MarketSignal s : byPeriod.get(firstFailingPeriod)) {
					firstPeriodMarkets.add(safeMarketName(s.marketName));
				}
			}
			int laterOnlyCount = 0;
			for (Map.Entry<Integer, ArrayList<MarketSignal>> entry : byPeriod.entrySet()) {
				int period = entry.getKey();
				ArrayList<MarketSignal> pRows = entry.getValue();
				pRows.sort(UtilsErrors::compareSignalPriority);
				MarketSignal pTop = pRows.get(0);
				String tag = "";
				if (firstFailingPeriod != null && period > firstFailingPeriod) {
					int newInPeriod = 0;
					for (MarketSignal s : pRows) {
						if (!firstPeriodMarkets.contains(safeMarketName(s.marketName))) {
							newInPeriod++;
						}
					}
					laterOnlyCount += newInPeriod;
					tag = newInPeriod > 0 ? "  [" + newInPeriod + " new downstream]" : "  [repeat]";
				}
				printedTimeline = addNarrativeRow(rows, secTimeline, printedTimeline,
						"Period " + period + ": " + pRows.size() + " unsolved | top: "
								+ safeMarketName(pTop.marketName)
								+ " (RED=" + formatter.format(pTop.red * 100.0)
								+ "%, |diff|=" + formatter.format(pTop.absImbalance) + ")" + tag);
			}
			if (byPeriod.size() > 1 && laterOnlyCount > 0) {
				addNarrativeRow(rows, secTimeline, printedTimeline,
						"Cascade: " + laterOnlyCount + " failure(s) appear only after period "
								+ firstFailingPeriod + " — fix period " + firstFailingPeriod + " first.");
			}
		}

		// 4. Patterns & Clues
		String secPatterns = "4. Patterns & Clues";
		boolean printedPatterns = false;

		int excessDemandCount = 0;
		int excessSupplyCount = 0;
		int tradeSignedCount = 0;
		for (MarketSignal s : marketSignals) {
			if (smallMarketFails < totalFails && s.smallMarket) {
				continue;
			}
			if ("TRADE".equals(s.marketFamily) && (s.demand < 0 || s.supply < 0)) {
				tradeSignedCount++;
				continue;
			}
			if (s.excessDemand > 0) {
				excessDemandCount++;
			} else if (s.excessDemand < 0) {
				excessSupplyCount++;
			}
		}
		if (excessDemandCount > 0 && excessSupplyCount == 0) {
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Direction: excess demand (demand > supply) — check resource/water limits, missing supply techs, or price caps.");
		} else if (excessSupplyCount > 0 && excessDemandCount == 0) {
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Direction: excess supply (supply > demand) — check minimum/fixed constraints, subsidies, calibration, or zero-price floors.");
		} else if (excessDemandCount > 0 && excessSupplyCount > 0) {
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Direction: mixed (" + excessDemandCount + " excess demand, " + excessSupplyCount + " excess supply).");
		}
		if (tradeSignedCount > 0) {
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Trade note: " + tradeSignedCount
							+ " net-export/trade failure(s) have negative dmd/sup (signed flows) — excluded from direction counts.");
		}

		Map<String, Integer> perMarketCount = new HashMap<>();
		for (MarketSignal signal : marketSignals) {
			String key = safeMarketName(signal.marketName);
			perMarketCount.put(key, perMarketCount.getOrDefault(key, 0) + 1);
		}
		ArrayList<Map.Entry<String, Integer>> persistentEntries = new ArrayList<>();
		for (Map.Entry<String, Integer> e : perMarketCount.entrySet()) {
			if (e.getValue() != null && e.getValue() > 1) {
				persistentEntries.add(e);
			}
		}
		if (!persistentEntries.isEmpty()) {
			persistentEntries.sort((a, b) -> {
				int cmp = Integer.compare(b.getValue(), a.getValue());
				return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
			});
			int limit = Math.min(MAX_PERSISTENT_MARKETS_TO_SHOW, persistentEntries.size());
			ArrayList<String> labels = new ArrayList<>();
			for (int i = 0; i < limit; i++) {
				Map.Entry<String, Integer> e = persistentEntries.get(i);
				labels.add(e.getKey() + " (" + e.getValue() + "x)");
			}
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Persistent: " + String.join(", ", labels));
		}

		Map<String, Set<String>> regionsByBaseMarket = new HashMap<>();
		Map<String, Set<String>> marketsByRegion = new HashMap<>();
		for (MarketSignal s : marketSignals) {
			if (s.region != null && !s.region.isEmpty() && s.baseMarket != null && !s.baseMarket.isEmpty()) {
				regionsByBaseMarket.computeIfAbsent(s.baseMarket, k -> new HashSet<>()).add(s.region);
				marketsByRegion.computeIfAbsent(s.region, k -> new HashSet<>()).add(s.baseMarket);
			}
		}
		for (Map.Entry<String, Set<String>> e : regionsByBaseMarket.entrySet()) {
			if (e.getValue().size() >= 3) {
				printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
						"Cluster: \"" + e.getKey() + "\" fails across " + e.getValue().size()
								+ " regions (likely global XML/policy/tech issue).");
				break;
			}
		}
		for (Map.Entry<String, Set<String>> e : marketsByRegion.entrySet()) {
			if (e.getValue().size() >= 3) {
				printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
						"Cluster: region \"" + e.getKey() + "\" has " + e.getValue().size()
								+ " failing markets (likely regional calibration/resource/stub-tech issue).");
				break;
			}
		}

		if (smallMarketFails > 0) {
			TreeSet<String> smallMarketNames = new TreeSet<>();
			for (MarketSignal signal : marketSignals) {
				if (signal.smallMarket) {
					smallMarketNames.add(safeMarketName(signal.marketName));
				}
			}
			String cutoffText = formatter.format(SMALL_MARKET_DEMAND_CUTOFF);
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Small markets (<= " + cutoffText + "): " + smallMarketFails + " of " + totalFails
							+ " [" + String.join(", ", smallMarketNames) + "] — near-zero demand inflates RED; check |diff|.");
		}

		String typeSummary = buildDetectedMarketTypeSummary(marketSignals);
		if (!typeSummary.isEmpty()) {
			printedPatterns = addNarrativeRow(rows, secPatterns, printedPatterns,
					"Families: " + typeSummary);
		}

		// 5. Market-Specific Hints
		ArrayList<String> typeHints = buildMarketTypeHints(marketSignals);
		if (!typeHints.isEmpty()) {
			String secHints = "5. Market-Specific Hints";
			boolean printedHints = false;
			for (String hint : typeHints) {
				printedHints = addNarrativeRow(rows, secHints, printedHints, hint);
			}
		}

		// 6. Next Steps
		String secNext = "6. Next Steps";
		boolean printedNext = false;
		String target = safeMarketName(primary.marketName)
				+ (primary.period != null ? " (period " + primary.period + ")" : "");
		printedNext = addNarrativeRow(rows, secNext, printedNext,
				"1. Inspect supply-demand output for " + target + ".");
		if (likelyNumerical || (smallMarketFails == totalFails && totalFails > 0)) {
			printedNext = addNarrativeRow(rows, secNext, printedNext,
					"2. Try tuning solver_config.xml (solution-tolerance, max-iterations, or bisect/broyden).");
			addNarrativeRow(rows, secNext, printedNext,
					"3. Confirm whether tiny-market residuals materially affect scenario results.");
		} else {
			printedNext = addNarrativeRow(rows, secNext, printedNext,
					"2. Compare scenario component XMLs against a known-good reference run.");
			addNarrativeRow(rows, secNext, printedNext,
					"3. Adjust solver_config.xml only after ruling out input or policy infeasibility.");
		}

		return rows;
	}

	private static boolean addNarrativeRow(List<String[]> rows, String sectionLabel, boolean headerPrinted,
			String detail) {
		if (!headerPrinted) {
			if (!rows.isEmpty()) {
				rows.add(new String[] { "--", "" });
			}
			rows.add(new String[] { sectionLabel, "" });
		}
		rows.add(new String[] { "", detail });
		return true;
	}

	private static int compareSignalPriority(MarketSignal a, MarketSignal b) {
		// 1. Non-small before small
		if (a.smallMarket != b.smallMarket) {
			return a.smallMarket ? 1 : -1;
		}
		// 2. Earliest failing period first (nulls last)
		if (a.period != null && b.period != null) {
			int cmp = Integer.compare(a.period, b.period);
			if (cmp != 0) {
				return cmp;
			}
		} else if (a.period != null) {
			return -1;
		} else if (b.period != null) {
			return 1;
		}
		// 3. Severity: MAJOR > MODERATE > MINOR
		int sevCmp = Integer.compare(severityRank(b.classification), severityRank(a.classification));
		if (sevCmp != 0) {
			return sevCmp;
		}
		// 4. Larger absolute imbalance first
		int absCmp = Double.compare(b.absImbalance, a.absImbalance);
		if (absCmp != 0) {
			return absCmp;
		}
		// 5. Larger RED first
		return Double.compare(b.red, a.red);
	}

	private static int severityRank(String classification) {
		if ("MAJOR".equals(classification)) {
			return 3;
		}
		if ("MODERATE".equals(classification)) {
			return 2;
		}
		if ("MINOR".equals(classification)) {
			return 1;
		}
		return 0;
	}

	private static String safeMarketName(String name) {
		return (name == null || name.trim().isEmpty()) ? "<unknown market>" : name.trim();
	}

	private static boolean isWaterConsumptionMarket(String marketName) {
		return marketName != null && marketName.toLowerCase().contains("water consumption");
	}

	private static String[] splitRegionAndMarket(String marketName) {
		if (marketName == null) {
			return new String[] { "", "" };
		}
		String trimmed = marketName.trim();
		String[] delimiters = { "::", "|", "/" };
		for (String delim : delimiters) {
			int idx = trimmed.indexOf(delim);
			if (idx > 0 && idx < trimmed.length() - delim.length()) {
				return new String[] { trimmed.substring(0, idx).trim(), trimmed.substring(idx + delim.length()).trim() };
			}
		}
		String lower = trimmed.toLowerCase();
		String[] knownSuffixes = { "energy net export", "energy net import", "net export", "net import" };
		for (String suffix : knownSuffixes) {
			if (lower.endsWith(suffix) && trimmed.length() > suffix.length()) {
				int cut = trimmed.length() - suffix.length();
				return new String[] { trimmed.substring(0, cut).trim(), trimmed.substring(cut).trim() };
			}
		}
		return new String[] { "", trimmed };
	}

	private String buildDetectedMarketTypeSummary(List<MarketSignal> marketSignals) {
		if (marketSignals == null || marketSignals.isEmpty()) {
			return "";
		}
		Set<String> found = new HashSet<>();
		for (MarketSignal signal : marketSignals) {
			String type = signal.marketType == null ? "" : signal.marketType.trim();
			if (!type.isEmpty() && !"NORMAL".equals(type)) {
				found.add(type);
			}
			String family = signal.marketFamily == null ? "" : signal.marketFamily.trim();
			if (!family.isEmpty() && !"OTHER".equals(family)) {
				found.add(family);
			}
		}
		if (found.isEmpty()) {
			return "NORMAL/UNSPECIFIED";
		}
		ArrayList<String> ordered = new ArrayList<>(found);
		Collections.sort(ordered);
		return String.join(", ", ordered);
	}

	private ArrayList<String> buildMarketTypeHints(List<MarketSignal> marketSignals) {
		ArrayList<String> hints = new ArrayList<>();
		if (marketSignals == null || marketSignals.isEmpty()) {
			return hints;
		}
		boolean hasTax = false;
		boolean hasCalibration = false;
		boolean hasTrial = false;
		boolean hasDemandLike = false;
		boolean hasResSubsidy = false;
		boolean hasWater = false;
		boolean hasLandBio = false;
		boolean hasElectricity = false;
		boolean hasTrade = false;
		for (MarketSignal signal : marketSignals) {
			String type = signal.marketType == null ? "" : signal.marketType.trim();
			String family = signal.marketFamily == null ? "" : signal.marketFamily.trim();
			if ("TAX".equals(type) || "GHG_POLICY".equals(family)) {
				hasTax = true;
			}
			if ("CALIBRATION".equals(type)) {
				hasCalibration = true;
			}
			if ("TRIAL".equals(type)) {
				hasTrial = true;
			}
			if ("DEMAND_PRICE".equals(type)) {
				hasDemandLike = true;
			}
			if ("RES_SUBSIDY".equals(type)) {
				hasResSubsidy = true;
			}
			if ("WATER".equals(family)) {
				hasWater = true;
			}
			if ("LAND_BIOMASS".equals(family)) {
				hasLandBio = true;
			}
			if ("ELECTRICITY".equals(family)) {
				hasElectricity = true;
			}
			if ("TRADE".equals(family)) {
				hasTrade = true;
			}
		}
		if (hasTax) {
			hints.add("[TAX/GHG] Check cap trajectory feasibility, linked-ghg-policy scope, and abatement availability.");
		}
		if (hasCalibration) {
			hints.add("[CALIBRATION] Verify base-year calibration inputs and consistency across sectors.");
		}
		if (hasTrial) {
			hints.add("[TRIAL] Inspect simultaneity loops (land/biomass/water) and solver_config.xml bisect/broyden settings.");
		}
		if (hasDemandLike) {
			hints.add("[DEMAND/PRICE] Ensure counterpart linked markets clear in the same period.");
		}
		if (hasResSubsidy) {
			hints.add("[RES/SUBSIDY] Check target stringency versus achievable qualifying supply.");
		}
		if (hasWater) {
			hints.add("[WATER] Check basin-level water limits, water_price feedback, and small-basin numerical precision.");
		}
		if (hasLandBio) {
			hints.add("[LAND/BIO] Check land-allocation share-weights, yields, and food/bioenergy feedback loops.");
		}
		if (hasElectricity) {
			hints.add("[ELECTRICITY] Check intermittent backup requirements, load-segment definitions, and stub-technology coverage.");
		}
		if (hasTrade) {
			hints.add("[TRADE] Net-export/trade markets use signed (often negative) flows; check cross-region trade links, export limits, and upstream regional market clearing.");
		}
		return hints;
	}

	private Integer extractPeriodFromTokens(String[] tokens) {
		if (tokens == null) {
			return null;
		}
		for (String token : tokens) {
			if (token == null) {
				continue;
			}
			String normalized = token.trim();
			if (normalized.isEmpty()) {
				continue;
			}
			String lower = normalized.toLowerCase();
			if (lower.startsWith("period")) {
				String digits = normalized.replaceAll("[^0-9]", "");
				if (!digits.isEmpty()) {
					try {
						return Integer.valueOf(digits);
					} catch (NumberFormatException ignored) {
						return null;
					}
				}
			}
		}
		return null;
	}

	private Integer extractModelYearFromTokens(String[] tokens) {
		if (tokens == null) {
			return null;
		}
		for (String token : tokens) {
			if (token == null) {
				continue;
			}
			java.util.regex.Matcher m = YEAR_PATTERN.matcher(token);
			if (m.find()) {
				try {
					return Integer.valueOf(m.group(1));
				} catch (NumberFormatException ignored) {
					return null;
				}
			}
		}
		return null;
	}

	private String extractMarketType(String[] tokens) {
		if (tokens == null) {
			return "";
		}
		int[] candidateIndices = { 11, 10, 12, 9, 8 };
		for (int index : candidateIndices) {
			if (index < 0 || index >= tokens.length || tokens[index] == null) {
				continue;
			}
			String candidate = tokens[index].trim();
			if (candidate.isEmpty()) {
				continue;
			}
			String canonicalType = canonicalizeMarketType(candidate);
			if (!canonicalType.isEmpty()) {
				return canonicalType;
			}
		}
		for (String token : tokens) {
			if (token == null) {
				continue;
			}
			String canonicalType = canonicalizeMarketType(token);
			if (!canonicalType.isEmpty()) {
				return canonicalType;
			}
		}
		return "";
	}

	private String canonicalizeMarketType(String value) {
		if (value == null) {
			return "";
		}
		String lower = value.trim().toLowerCase();
		if (lower.isEmpty()) {
			return "";
		}
		if (TAX_POLICY_PATTERN.matcher(lower).find()) {
			return "TAX";
		}
		if (CALIBRATION_PATTERN.matcher(lower).find()) {
			return "CALIBRATION";
		}
		if (TRIAL_PATTERN.matcher(lower).find()) {
			return "TRIAL";
		}
		if (RES_SUBSIDY_PATTERN.matcher(lower).find()) {
			return "RES_SUBSIDY";
		}
		if (DEMAND_PRICE_PATTERN.matcher(lower).find()) {
			return "DEMAND_PRICE";
		}
		if (lower.equals("normal") || lower.contains("normal market")) {
			return "NORMAL";
		}
		return "";
	}

	private String classifyMarketFamily(String marketName, String marketType) {
		String lower = marketName == null ? "" : marketName.toLowerCase();
		if (TRADE_MARKET_PATTERN.matcher(lower).find()) {
			return "TRADE";
		}
		if (WATER_MARKET_PATTERN.matcher(lower).find()) {
			return "WATER";
		}
		if (LAND_BIO_PATTERN.matcher(lower).find()) {
			return "LAND_BIOMASS";
		}
		if (ELECTRICITY_PATTERN.matcher(lower).find()) {
			return "ELECTRICITY";
		}
		if ("TAX".equals(marketType) || lower.contains("co2") || lower.contains("ghg")
				|| lower.contains("nonco2") || lower.contains("emission")) {
			return "GHG_POLICY";
		}
		return "OTHER";
	}

	private static final class MarketSignal {
		private final String marketName;
		private final String region;
		private final String baseMarket;
		private final double red;
		private final double demand;
		private final double supply;
		private final double absImbalance;
		private final double excessDemand;
		private final String classification;
		private final boolean smallMarket;
		private final Integer period;
		private final Integer modelYear;
		private final String marketType;
		private final String marketFamily;
		private final boolean waterConsumption;

		private MarketSignal(String marketName, String region, String baseMarket, double red, double demand,
				double supply, String classification, boolean smallMarket, Integer period, Integer modelYear,
				String marketType, String marketFamily, boolean waterConsumption) {
			this.marketName = marketName;
			this.region = region;
			this.baseMarket = baseMarket;
			this.red = red;
			this.demand = demand;
			this.supply = supply;
			this.excessDemand = demand - supply;
			this.absImbalance = Math.abs(this.excessDemand);
			this.classification = classification;
			this.smallMarket = smallMarket;
			this.period = period;
			this.modelYear = modelYear;
			this.marketType = marketType;
			this.marketFamily = marketFamily;
			this.waterConsumption = waterConsumption;
		}
	}

	/**
	 * Converts raw report rows into a rectangular CSV table with a header row.
	 *
	 * @param rows raw report rows generated from the log
	 * @return padded table rows suitable for popup display
	 */
	public ArrayList<String> buildErrorReportTable(ArrayList<String> rows) {
		ArrayList<String> table = new ArrayList<>();
		int maxCols = 0;
		if (rows != null) {
			for (String row : rows) {
				if (row == null)
					continue;
				int len = row.split(",", -1).length;
				if (len > maxCols)
					maxCols = len;
			}
		}
		if (maxCols < 4)
			maxCols = 4;
		int tokenCols = Math.max(1, maxCols - 3);
		ArrayList<String> header = new ArrayList<>();
		header.add("Scenario");
		for (int i = 1; i <= tokenCols; i++) {
			header.add("Field" + i);
		}
		header.add("Classification");
		header.add("SmallMarket");
		table.add(buildCsvRow(header, header.size()));

		if (rows == null || rows.isEmpty()) {
			ArrayList<String> noErr = new ArrayList<>();
			noErr.add(" ");
			noErr.add("No errors reported");
			table.add(buildCsvRow(noErr, header.size()));
			return table;
		}
		for (String row : rows) {
			String[] parts = row == null ? new String[0] : row.split(",", -1);
			ArrayList<String> fields = new ArrayList<>();
			Collections.addAll(fields, parts);
			table.add(buildCsvRow(fields, header.size()));
		}
		return table;
	}

	/**
	 * Summarizes error severities from parsed GCAM error lines.
	 *
	 * @param errors error lines to classify
	 * @param minRed minimum relative difference threshold for non-minor errors
	 * @return compact summary string, or an empty string when no errors were found
	 */
	public String processErrors(ArrayList<String> errors, double minRed) {
		if (errors == null)
			return "";
		double minDmd = SMALL_MARKET_DEMAND_CUTOFF;
		int total = 0;
		int major = 0;
		int moderate = 0;
		int minor = 0;
		int smallMarkets = 0;
		for (String errorLine : errors) {
			String normalizedLine = stripKnownLogLinePrefixes(errorLine);
			if (normalizedLine.isEmpty())
				continue;
			String normalized = normalizedLine.replace(":", ",");
			String[] tokens = normalized.split(",");
			try {
				if (tokens.length > 12) {
					double red = Double.parseDouble(tokens[7].trim());
					double dmd = Double.parseDouble(tokens[9].trim());
					String mkt = tokens[12].trim();
					total++;
					double other = Double.parseDouble(tokens[10].trim());
					if (Math.abs(dmd) <= minDmd && Math.abs(other) <= minDmd)
						smallMarkets++;
					if ((red > minRed) && !isWaterConsumptionMarket(mkt)) {
						if (red > minRed * 5.0) {
							major++;
						} else {
							moderate++;
						}
					} else {
						minor++;
					}
				}
			} catch (Exception e) {
				// ignore parse errors
			}
		}
		if (total == 0)
			return "";
		return "total=" + total + ";major=" + major + ";moderate=" + moderate + ";minor=" + minor
				+ ";small=" + smallMarkets;
	}

	private String stripKnownLogLinePrefixes(String line) {
		if (line == null) {
			return "";
		}
		String normalized = line.trim();
		if (normalized.isEmpty()) {
			return "";
		}
		boolean changed;
		do {
			changed = false;
			for (String prefix : LOG_LINE_LEVEL_PREFIXES) {
				if (prefix == null || prefix.isEmpty()) {
					continue;
				}
				if (startsWithIgnoreCase(normalized, prefix + ":")) {
					normalized = normalized.substring(prefix.length() + 1).trim();
					changed = true;
					break;
				}
			}
		} while (changed && !normalized.isEmpty());
		return normalized;
	}

	private boolean startsWithAnyPrefix(String line, String[] prefixes) {
		if (line == null || prefixes == null) {
			return false;
		}
		for (String prefix : prefixes) {
			if (prefix != null && !prefix.isEmpty() && startsWithIgnoreCase(line, prefix)) {
				return true;
			}
		}
		return false;
	}

	private boolean startsWithIgnoreCase(String value, String prefix) {
		if (value == null || prefix == null || value.length() < prefix.length()) {
			return false;
		}
		return value.regionMatches(true, 0, prefix, 0, prefix.length());
	}
}
