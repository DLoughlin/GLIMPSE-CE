# XML Header Inspector - User Guide

The **XML Header Inspector** is a GLIMPSE-CE tool for browsing, filtering, editing, testing, and previewing CSV-to-XML header definitions used by ScenarioBuilder.

## 1) Starting the Tool

### From GLIMPSE-CE ScenarioBuilder
- Click **Tools** → **Additional Tools** → **XML Header Inspector**.

### Standalone Launcher (JAR)
```powershell
java -jar XmlHeaderInspector.jar
```

Optional arguments:
```powershell
java -jar XmlHeaderInspector.jar -options C:\path\to\options_.txt
java -jar XmlHeaderInspector.jar -clearLastHeader
java -jar XmlHeaderInspector.jar C:\path\to\xml_headers.txt
```

- `-options <file>`: loads ScenarioBuilder options before opening the tool.
- `-clearLastHeader`: clears the remembered last header file for this run.
- `<xml_headers.txt>`: directly opens that header file.

## 2) Startup Behavior (Standalone Launcher)

When started without a file path:
- If a remembered header file exists, choose:
  - **Open Last**
  - **Find New...**
  - **Cancel**
- If no remembered file exists (or it no longer exists on disk), the tool prompts you to choose one.

Window size and position are persisted between sessions.

## 3) Main Layout

- **Top bar:** **Open**, **Revert**, **Open in Text Editor**, **Save**, **Save As**, plus **Loaded file** and **Status** labels (`Status*: ...` indicates unsaved changes).
- **Left panel (`Headers`):**
  - **Filter headers** search box — filters by both header ID and header expression text (case-insensitive).
  - Header list — **double-click** a header name to rename it.
  - Action buttons: **Add**, **Duplicate**, **Rename**, **Delete**.
- **Right panel (two tabs):**
  - **Header + Table** — vertical split pane with editable **Selected header expression** on top and editable **Sample table (editable)** below.
    - Action buttons: **Update Table**, **Save Header File**, **Add Row**, **Delete**, **Clear**, **Save Table**.
  - **Header + XML** — vertical split pane with read-only **Selected header expression** on top and **Generated XML** preview below.
    - Action buttons: **Update XML**, **Save XML**.
- **Footer:** **Close** button (prompts for confirmation if there are unsaved changes).

## 4) Header Actions

- **Add**: creates `NewHeader` (or `NewHeader2`, etc.) with default expression `scenario, scenario/world`.
- **Duplicate**: copies the selected header to `<name>-Copy` (or `<name>-Copy2`, etc.).
- **Rename**: renames the selected header (also available via **double-click**).
- **Delete**: removes the selected header (with confirmation).

## 5) Editing, Testing, and Saving

1. Select a header on the left (or use **Filter headers**).
2. Edit the header expression in **Header + Table**.
3. Click **Update Table** to rebuild expected table columns from the expression.
4. Edit sample data directly in the table or paste from Excel/CSV.
5. Switch to **Header + XML** and click **Update XML** to inspect the generated XML output.
6. Save changes using **Save**, **Save As**, or **Save Header File**.

## 6) Sample Table Shortcuts & Export

- **Multi-cell selection** enabled (`Ctrl+A` selects all cells).
- **Copy:** `Ctrl+C` or `Ctrl+Insert`
- **Paste:** `Ctrl+V` or `Shift+Insert`
- **Cut:** `Ctrl+X`
- **Delete rows:** `Delete` or `Backspace` (or **Delete** button)
- Right-click **context menu** for table actions.
- **Save Table** exports the current sample table as CSV.
- **Save XML** writes the generated XML preview to an XML file.

## 7) File Content Preservation

When saving header files:
- Existing non-header lines (including comments) are preserved.
- Modified header lines are updated in place.
- New headers are inserted at the top of the file.
- Deleted headers are removed from the saved file.

## 8) Quick Tips

- New headers default to `scenario, scenario/world`. If XML preview fails, verify root headers include both `scenario` and `scenario/world`.
- Use **Open in Text Editor** for direct inspection of the underlying header file.
- Use **Revert** to reload from disk and discard unsaved changes.

## Related Documentation

- `XmlHeaderInspector-QuickStart.md`
- `XmlHeaderInspector-DeveloperGuide.md`
- `XmlHeaderInspector-Implementation-Summary.md`
