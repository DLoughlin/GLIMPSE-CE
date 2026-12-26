# GLIMPSE-CE ModelInterface - User Guide & Transition Guide

This guide introduces **GLIMPSE-CE ModelInterface** for users transitioning from the original **JGCRI ModelInterface** (`https://github.com/JGCRI/modelinterface`). It highlights what stays familiar, what is new or changed, and how to move existing workflows, queries, and scripts smoothly.

---

## 1. Quick Overview: Original ModelInterface vs. GLIMPSE-CE

GLIMPSE-CE ModelInterface builds on the JGCRI ModelInterface **v4.11** codebase (`src/mif411/ModelInterface/`) and adds a dedicated enhancement layer (`src/MIEnhancements/`) alongside new core dialogs, theme/UI improvements, GCAM 9.1 query catalogs, and richer visualization tools.

| Area | Original JGCRI ModelInterface | GLIMPSE-CE ModelInterface |
|---|---|---|
| **Codebase scope** | 168 Java files (`ModelInterface/`) | 237 Java files (`151` in `mif411/` + `86` in `MIEnhancements/`) |
| **Built-in visualization** | Tables + basic export (`MyExcelExportPlugin`) | Interactive JFreeChart suite (**line, bar, stacked bar/percent, area, stacked area, pie, scatter, box-and-whisker**), **thumbnail grids**, **breakout/transpose**, **difference charts**, **Sankey diagrams**, and **choropleth maps** (world + U.S. state) |
| **Filtering & tree selection** | Basic query/scenario selection | Multi-select **tri-state check-box filter trees** (`FilterTreePane`, `FilterTreePaneYears`) and filtered result tables (`FilteredTable`) |
| **Favorites & region presets** | Manual query/region selection each session | Built-in **Favorite Queries** manager (Load / Create / Append) and **preset region lists** |
| **Difference analysis** | Manual export to Excel | Built-in **DiffResultsPanel** and **DifferenceChartPane** |
| **Unit conversions** | Not built into GUI | Configurable **`units_rules.csv`** (`UnitConversionInstance`, `-u` flag, `disableUnitConversions` toggle) |
| **Database management** | Basic open/view | **ManageDatabaseDialog** (including scenario zipping via `zipExportedScenarios`) |
| **CSV-to-XML conversion** | Separate / external | Built-in **CsvToXmlDialog** |
| **Preferences & theming** | Minimal `ShowPreferencesAction` | Unified **PreferenceDialog**, lightweight **ThemeManager** (modernized light theme), consistent button sizing (`SwingButtonSizer`), native-first file dialogs (`NativeFirstFileChooserWrapper`) |
| **CLI options** | Basic `-b`, `-l`, `-o`, `-q` | Adds **`-u`** (units), **`-p`** (preset regions), **`-f`** (favorites), **`-m`** (mapping directory), and **`-s`** (font size override) |
| **Legacy modules removed** | Includes `DMsource/` (data manipulator) and `PPsource/` preprocessor builders (`DataBuilder`, `Preprocess`, `MatrixRepository`, etc.) | Removed unused `DMsource/` and preprocessor build classes (retains runtime `PPViewer`/repository classes) and replaced `MyExcelExportPlugin` with `ExportExcel` |

---

## 2. Launching & Command-Line Options

### Launchers
- **Windows:** `run_GLIMPSE-ModelInterface-Windows.bat` (requires `%JAVA_HOME%\bin\java.exe`, prepends `%JAVA_HOME%\bin\server` and `%JAVA_HOME%\bin` to `PATH`, runs `java -jar ./GLIMPSE-ModelInterface.jar ...`).
- **Linux:** `run-GLIMPSE-ModelInterface_Linux.sh` (requires `$JAVA_HOME/bin/java`).

### Command-Line Flags
All standard flags continue to work, plus new GLIMPSE-CE flags:

| Flag | Description | Status |
|---|---|---|
| `-o <db>` | Path to XML DB | Standard |
| `-q <file>` | Path to query XML file | Standard |
| `-b <file>` | XML batch file to process (`-` reads stdin) | Standard |
| `-l <file>` | Log file for redirected output | Standard |
| `-u <csv>` | Path to CSV file for unit conversions (e.g., `config/units_rules.csv`) | **New** |
| `-p <file>` | Path to preset region list (e.g., `config/preset_region_list.txt`) | **New** |
| `-f <file>` | Path to favorite queries file (e.g., `config/favorite_queries_list.txt`) | **New** |
| `-m <dir>` | Path to mapping resources directory (`map_resources`) | **New** |
| `-s <size>` | Startup UI font size override (`8, 9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24`; persisted to `model_interface.properties`) | **New** |

**Windows example:**
```bat
java -jar .\GLIMPSE-ModelInterface.jar -q %QUERY_FILE% -o %DATABASE% -u %UNITS% -f %FAVORITES% -p %REGIONS% -m %MAPS% -s 14
```

**Linux example:**
```bash
java -jar ./GLIMPSE-ModelInterface.jar -q "$QUERY_FILE" -o "$DATABASE" -u "$UNITS" -f "$FAVORITES" -p "$REGIONS" -m "$MAPS" -s 14
```

---

## 3. What's Familiar

If you have used the original ModelInterface, your core workflow stays the same:
- Open a BaseX XML database (`File` → `Open DB` or recent files list).
- Select scenarios, regions, and queries in the main `DbViewer` window.
- Run queries to inspect results in tabbed tables.
- Edit, save, and organize queries in the **Query Tree** (`Edit` → `Query Tree`).
- Execute automated **Batch Query File** runs and export results.

---

## 4. Major New & Updated Features

### A. Integrated Charting & Visualization (`MIEnhancements.chart`, `graphDisplay`)
Query results can be plotted directly inside ModelInterface (controlled by `autoGenerateGraphics` in Preferences):
- **Chart types:** Line, XY line, scatter, bar, stacked bar, stacked percent bar, area, stacked area, pie, and box-and-whisker (`Category*Chart`, `XY*Chart`, `BoxAndWhiskerChartPane`).
- **Thumbnails:** Multi-chart thumbnail grids per query result (`Thumbnail`, `ThumbnailUtil`).
  - Defaults in **Preferences → Text and Graphics → Thumbnail settings**: **Same Scale** (`graphicsThumbnailSameScale`) and **Fill Thumbnail Area** (`graphicsThumbnailFillArea`).
  - Can be overridden per query result from the thumbnail **Options** menu.
  - **Fill Thumbnail Area** displays a single column scaled to the panel width without cropping or distorting aspect ratio. (Breakout and transpose windows always use the standard wrapping layout.)
- **Breakout & Transpose windows:** Pop out individual charts or transpose axes for side-by-side inspection (`Breakout`).
- **Difference & Summary Views:** Built-in scenario difference tables/charts (`DiffResultsPanel`, `DifferenceChartPane`) and cross-series aggregation (`SumAcrossChartPane`).
- **Annotations & Legend Customization:** Add chart annotations (`AnnotationChartPane`), customize colors/legends (`ModifyLegend`, `ColorChooser4DynamicModifyColor`, `config/LegendBundle.properties`), and configure decimal formatting (`SelectDecimalFormat`).
- **Sankey Diagrams:** Interactive flow diagrams generated directly from result tables (`SankeyDiagramPanel`, `SankeyDiagramFromTable`, controlled by `enableSankey`).

### B. Interactive Geographic Mapping (`mapOptions`, `graphDisplay`)
When `enableMapping` is `true` and `map_resources` is configured:
- **World Map (`WorldMapPanel`)** and **U.S. State Map (`StateMapPanel`)** views with automatic mode detection (`ModeAwareMapPanel`, `MapModeResolver`).
- Customizable color palettes and legends (`MapColorPalette`, `LegendPanel`).

### C. Filtering & Year Selection (`filter`)
- **Tri-state filter trees** (`FilterTreePane`, `FilterTreePaneYears`, `TristateCheckBox`) let you interactively narrow rows by category and year without re-running queries.
- **Filtered tables** (`FilteredTable`) keep table views and exports synchronized with your filter selection.
- Built-in year options in `model_interface.properties`:
  - `remove1975` (hide 1975 base year quickly)
  - `selectYearsToShow`, `allYearList`, `selectedYearList`
  - `limitSigDigits` and `significantDigits`

### D. Favorite Queries & Preset Region Lists
- **Favorites (`FavoriteQueriesManager`):** Accessed via **Edit → Favorites** (`Load Favorite Queries File`, `Create Favorite Queries File`, `Append Favorite Queries File`). Store reusable lists in `config/favorite_queries_list.txt` (or `favorite_queries_list-global.txt`).
- **Preset Region Lists:** Store named region groups in `config/preset_region_list.txt` for fast multi-region selection.

### E. Query Catalogs & Experimental XQuery Guide
GLIMPSE-CE ships versioned GCAM query files under `config/`:
- `Main_queries_GLIMPSE-7p0.xml`
- `Main_queries_GLIMPSE-8.2.xml`
- `Main_queries_GLIMPSE-9.1.xml` (default in `model_interface.properties`)
- `experimental-queries.xml`

For help reading or extending the XQuery code inside these files, see **`Experimental-Queries-XQuery-Guide.md`**.

### F. Unit Conversions & Export
- **Unit conversion rules:** Configured in `config/units_rules.csv` (`unitsFile` property; can be toggled with `disableUnitConversions`).
- **Excel export:** `ExportExcel` replaces the original `MyExcelExportPlugin`.
- **Copy options:** `copyIncludeQueryName` controls whether copied tables include the query title.

### G. Database Management & CSV-to-XML
- **Manage Database (`ManageDatabaseDialog`):** Manage scenarios in an XML database, including optional zipping of exported scenarios (`zipExportedScenarios`).
- **CSV to XML (`CsvToXmlDialog`):** Built-in dialog for converting CSV inputs to XML.

### H. Modernized Preferences, File Dialogs & Theme
- **Unified Preferences (`PreferenceDialog`):** Centralizes UI font size, thumbnail defaults, graphics font/line-width settings, significant digits, year lists, mapping paths, external editors (`txtEditor`, `xmlEditor`, `csvEditor`), and debugging toggles (`do_output_timings`, `showQueryErrorStackTrace`, `nativeFileDialogDebug`).
- **Native-first file dialogs:** Controlled by `nativeFileDialog` (`NativeFirstFileChooserWrapper`).
- **Clean light theme:** Applied automatically via `ThemeManager`.

---

## 5. Configuration File (`model_interface.properties`)

All settings are stored as Java XML properties in `model_interface.properties` in the `GLIMPSE-ModelInterface/` directory. Key groups include:

- **Files & paths:** `queryFile`, `unitsFile`, `favoriteQueriesFile`, `presetRegionsFile`, `legendBundlesLoc`, `mapResourceFolder`, `shapeFileLocationPrefix`, `lastDirectory`
- **Recent files:** `RecentFilesLength`, `RecentFile1`..`RecentFile5`
- **UI & theme:** `fontSize`, `nativeFileDialog`, `lastWidth`, `lastHeight`, `isMaximized`, `scenarioRegionsSplit`, `queriesSplit`, `tableCreatorSplit`
- **Graphics & thumbnails:** `autoGenerateGraphics`, `graphicsThumbnailSameScale`, `graphicsThumbnailFillArea`, `graphicsTitleFontSize`, `graphicsSubtitleFontSize`, `graphicsLegendFontSize`, `graphicsAxisLabelFontSize`, `graphicsAxisTickFontSize`, `graphicsLineWidthScale`, `graphicsThumbnailLineWidthScale`
- **Data display:** `remove1975`, `limitSigDigits`, `significantDigits`, `disableUnitConversions`, `copyIncludeQueryName`
- **Mapping & diagnostics:** `enableMapping`, `suppressStartupWarning`, `showStartupSteps`, `do_output_timings`, `showQueryErrorStackTrace`

---

## 6. Transition Checklist for Original ModelInterface Users

1. **Point to your existing database:** Launch with `-o <path/to/database>` or open it from **File → Open DB** (existing BaseX XML databases remain compatible).
2. **Choose the matching query catalog:** Set `queryFile` in Preferences (or pass `-q`) to `Main_queries_GLIMPSE-9.1.xml`, `Main_queries_GLIMPSE-8.2.xml`, or `Main_queries_GLIMPSE-7p0.xml` to match your GCAM version—or keep using your own custom query XML.
3. **Check unit conversions:** If you expect raw GCAM units instead of converted units, toggle `disableUnitConversions` to `true` in Preferences (or review `config/units_rules.csv`).
4. **Save time with Favorites & Presets:** Move your frequently run query names into `config/favorite_queries_list.txt` and common region subsets into `config/preset_region_list.txt`.
5. **Update batch scripts if desired:** Existing `-b`, `-l`, `-o`, `-q` scripts continue to work unchanged; optionally add `-u`, `-p`, `-f`, `-m`, and `-s`.
6. **Note removed legacy tools:** If you relied on the old `DMsource` data manipulator or `PPsource` preprocessor builder classes from `JGCRI/modelinterface`, note that they are not included in GLIMPSE-CE ModelInterface.
7. **Adjust display scaling:** Use **Preferences → General → Font size** or the `-s` startup flag for high-DPI monitors.

---

## 7. Related Documentation

- `../README.md` — Thumbnail defaults, launcher requirements, and `-s` font-size override notes
- `../Experimental-Queries-XQuery-Guide.md` — Guide to reading and understanding experimental XQuery queries
