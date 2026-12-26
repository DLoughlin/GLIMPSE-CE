# XML Header Inspector - Developer Guide

## Architecture & File Locations

- **Widget / Editor:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/XmlHeaderInspectorWidget.java` (~1,827 lines)
- **Standalone Launcher:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/XmlHeaderInspectorLauncher.java` (~226 lines)
- **Menu Integration:** `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java` (`Tools` → `Additional Tools` → `XML Header Inspector`)

### Key Classes

#### `XmlHeaderInspectorWidget`
- Builds the JavaFX Stage (initial `1120×720`, min `570×480`, bounds persisted via `xml.header.inspector.window`).
- Exposes `createAndShow()`, `createAndShow(File)`, and `createAndShow(File, boolean promptForFileIfMissing)`.
- Maintains `fileLines` and `removedHeaderLineIndices` so saving updates modified headers in place, preserves comments/non-header lines, inserts new headers at the top, and removes deleted headers.
- Tracks unsaved state (`dirty`, shown as `Status*: ...`) with confirmation prompts on **Revert** and **Close**.
- Stores last opened header file in Java Preferences under `XmlHeaderInspectorLauncher.PREFS_NODE` / `PREF_KEY_LAST_HEADER_FILE` (best-effort).

#### `HeaderEntry` (inner class)
Tracks each parsed or newly added header definition:
`lineIndex`, `tableId`, `originalTableId`, `headerExpression`, `originalHeaderExpression`, `rows`, and `isNew`.

#### `XmlHeaderInspectorLauncher`
Standalone JavaFX `Application`:
- Initializes shared GLIMPSE singletons (`GLIMPSEVariables`, `GLIMPSEFiles`, `GLIMPSEStyles`, `GLIMPSEUtils`).
- Parses CLI flags: `-options <file>`, `-clearLastHeader`, and an optional positional header file path.
- Prompts **Open Last** / **Find New...** / **Cancel** when no file argument is supplied and a valid remembered path exists.
- Launches `new XmlHeaderInspectorWidget().createAndShow(initialFile, promptForFileIfMissing)`.

## UI Structure

- **Top bar (`buildHeader()`):** **Open**, **Revert**, **Open in Text Editor**, **Save**, **Save As**, `loadedFileLabel`, `statusLabel`.
- **Left panel (`buildHeaderListPane()`, width `320`):** `headerFilterField`, `headerListView` (double-click to rename), and **Add**, **Duplicate**, **Rename**, **Delete** buttons.
- **Right panel (`buildRightPane()`, `TabPane`):**
  - **Header + Table:** Vertical `SplitPane` (`0.50`) with editable `headerTextArea`, action row (**Update Table**, **Save Header File**, **Add Row**, **Delete**, **Clear**, **Save Table**), and editable multi-cell `tableView`.
  - **Header + XML:** Vertical `SplitPane` (`0.50`) with read-only `previewHeaderTextArea`, **Update XML** / **Save XML** buttons, and read-only `previewArea`.
- **Footer (`buildFooter()`):** **Close** (cancel button with unsaved-changes prompt).

## Defaults & Editing Notes

- `DEFAULT_NEW_HEADER_EXPRESSION = "scenario, scenario/world"`
- Table uses `TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS` and keeps equal column widths via `applyEqualColumnWidths()`.
- Keyboard bindings on `tableView`: `Ctrl+V`/`Shift+Insert` (paste), `Ctrl+C`/`Ctrl+Insert` (copy), `Ctrl+X` (cut), `Delete`/`Backspace` (delete selected rows), `Ctrl+A` (select all).

## Dependencies

- `GLIMPSEVariables`, `GLIMPSEFiles`, `GLIMPSEStyles`, `GLIMPSEUtils`
- `Client` (persisted dialog bounds)
- `UtilsDialogs` (primary owner window lookup)

## Related Documentation

- `XmlHeaderInspector-QuickStart.md`
- `XmlHeaderInspector-UserGuide.md`
- `XmlHeaderInspector-Implementation-Summary.md`
