# Log Configurator - Developer Guide

## Architecture & File Locations

- **Widget / Editor:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/LogConfigEditorWidget.java` (~1,616 lines)
- **Standalone Launcher:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/LogConfigEditorLauncher.java` (~126 lines)
- **Menu Integration:** `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java` (`Tools` → `Additional Tools` → `Log Configurator`)

### Key Classes

#### `LogConfigEditorWidget`
- Builds the JavaFX Stage (initial `1120×720`, min `570×480`, bounds persisted via `log.config.editor.window`).
- Maintains `allLoggers`, `filteredLoggers`, and `baselineByName` (used by **Compare to Default**).
- Hosts built-in GCAM defaults in `HARD_DEFAULTS` (built by `buildHardDefaults()`) and display order in `KNOWN_LOGGER_ORDER`.
- Supports live filtering, per-logger and global presets (`Debug`, `Quiet`, `Default`), integer field validation with a **Details** dialog, warnings pane, and XML preview (`buildXmlPreviewText()`).

#### `LoggerModel` & `LoggerDefaults` (inner classes)
- `LoggerModel`: mutable UI/editing state for each logger entry.
- `LoggerDefaults`: immutable built-in defaults (`type`, `fileName`, `printLevel`, `minLogLevel`, `minScreenLevel`, `headerMessage`).

#### `LogConfigEditorLauncher`
Standalone JavaFX `Application`:
- Initializes `GLIMPSEVariables`, `GLIMPSEFiles`, `GLIMPSEStyles`, and `GLIMPSEUtils`.
- Parses optional `-options <file>` and a positional `<log_conf.xml>` argument.
- Calls `new LogConfigEditorWidget().createAndShow(initialFile)`.

## Preset Targets

- `DEBUG_PRESET_TARGETS`: `main_log`, `solver_log`, `single_market_log`, `worst_market_log`
- `QUIET_PRESET_TARGETS`: `single_market_log`, `worst_market_log`, `dependency_finder_log`, `solver-data-log`, `solver-data-key`

## UI Structure

- **Top bar (`buildHeader()`):** **Open**, **Revert**, **Compare to Default**, **Open in Text Editor**, **Save**, **Save As**, `loadedFileLabel`, `savedPathLabel`, `statusLabel`, `validationLabel`, contextual `detailsButton`.
- **Left panel (`buildLoggerListPanel()`, width `320`):** `searchField`, `loggerListView` (custom cell showing `[on/off]`, filename, and `P/M/S`), global **Debug** / **Quiet** / **Default** buttons.
- **Right panel (`buildDetailsPanel()`, `TabPane`):**
  - **Logger Details:** `enabledCheckBox`, `presetCombo`, read-only `advancedNameField`/`advancedTypeField`, `outputFileField`, `printLogWarningCombo`, `minLogWarningCombo`, `minToScreenWarningCombo`, `headerMessageArea`.
  - **Preview:** read-only `warningsArea` and `previewArea`.
- **Footer (`buildFooter()`):** **Close** (cancel button with unsaved-changes confirmation).

## Dependencies

- `GLIMPSEVariables`, `GLIMPSEFiles`, `GLIMPSEStyles`, `GLIMPSEUtils`
- `Client` (persisted dialog bounds)

## Related Documentation

- `LogConfigEditor-QuickStart.md`
- `LogConfigEditor-UserGuide.md`
- `LogConfigEditor-Implementation-Summary.md`
