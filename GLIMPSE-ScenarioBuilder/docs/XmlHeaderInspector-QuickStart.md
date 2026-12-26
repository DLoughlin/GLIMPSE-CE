# XML Header Inspector - Quick Start Guide

## Launch

- **From ScenarioBuilder:** **Tools** → **Additional Tools** → **XML Header Inspector**
- **Standalone JAR:**
  ```powershell
  java -jar XmlHeaderInspector.jar
  ```
  Optional flags: `-options <options_.txt>`, `-clearLastHeader`, or pass `<xml_headers.txt>` directly.

## Basic Workflow

1. **Open** a header file (or choose **Open Last** / **Find New...** in the standalone launcher).
2. Filter or select a header in the left **Headers** list (filters match both name and expression).
3. On the **Header + Table** tab:
   - Edit the **Selected header expression**.
   - Click **Update Table** to rebuild the expected columns.
   - Enter or paste sample values into the table (**Ctrl+V** / **Shift+Insert**).
4. Switch to **Header + XML** and click **Update XML** to verify the generated XML.
5. Click **Save**, **Save As**, or **Save Header File** to persist changes (non-header/comment lines are preserved).

## Handy Actions & Shortcuts

- **Header list:** **Add** (`NewHeader`), **Duplicate** (`<name>-Copy`), **Rename** (or double-click), **Delete**.
- **Table:** `Ctrl+A` (select all), `Ctrl+C` / `Ctrl+Insert` (copy), `Ctrl+V` / `Shift+Insert` (paste), `Ctrl+X` (cut), `Delete` / `Backspace` (delete rows), right-click context menu.
- **Exports:** **Save Table** (CSV), **Save XML** (XML).
- **File helpers:** **Open in Text Editor**, **Revert** (reload from disk).
- **Unsaved changes:** indicated by `Status*: ...` and confirmed on **Revert** / **Close**.

## More Details

- `XmlHeaderInspector-UserGuide.md`
- `XmlHeaderInspector-DeveloperGuide.md`
- `XmlHeaderInspector-Implementation-Summary.md`
