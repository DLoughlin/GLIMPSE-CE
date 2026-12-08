# XML Header Inspector - User Guide (Launcher)

This guide covers the standalone **XML Header Inspector** launched from its launcher/JAR.

## 1) Starting the Tool

Example launch:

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
- `-clearLastHeader`: clears remembered last header file for this run.
- `<xml_headers.txt>`: directly opens that header file.

## 2) Startup Behavior

When started without a file path:

- If a remembered header file exists, you can choose to:
  - **Open Last**
  - **Find New...**
  - **Cancel**
- If no file is available, the tool prompts you to choose one.

## 3) Main Areas

- **Header list (left):** select a header definition.
- **Header expression (top-right):** edit header expression text.
- **Sample table (bottom-right):** editable sample input table.
- **XML preview tab:** generated XML based on expression + sample table.

## 4) Header Actions (left panel)

- **Add**: creates `NewHeader` (or `NewHeader2`, etc. if needed).
- **Duplicate**: copies selected header to `<name>-Copy` (or `<name>-Copy2`, etc.).
- **Rename**: renames selected header.
- **Delete**: removes selected header (with confirmation).
- You can also **double-click** a header name to rename it.

## 5) Editing and Saving

- Edit expression in the header text area.
- Click **Update Table** to rebuild expected columns.
- Use **Save Header File** (or top **Save / Save As**) to write changes.
- A `*` in the window title/status indicates unsaved header changes.

## 6) Table and Preview Helpers

- Table supports copy/paste/cut/delete and multi-cell selection.
- **Save Table** exports the current sample table as CSV.
- **Update XML** refreshes preview.
- **Save XML** writes preview output to an XML file.

## 7) File Content Preservation Notes

When saving header files:

- Existing non-header lines (including comment lines) are preserved.
- Modified header lines are updated in place.
- New headers are inserted at the top of the file.
- Deleted headers are removed from the saved file.

## 8) Quick Tips

- If preview fails, verify root headers include both:
  - `scenario`
  - `scenario/world`
- Use **Open in Text Editor** for direct file inspection.
- Use **Revert** to reload from disk and discard unsaved expression changes.
