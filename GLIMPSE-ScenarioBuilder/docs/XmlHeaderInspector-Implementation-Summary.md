# XML Header Inspector - Implementation Summary

## Overview

The **XML Header Inspector** enables users to inspect, filter, create, duplicate, rename, delete, edit, and test CSV-to-XML header definitions used by GLIMPSE-CE ScenarioBuilder, either from inside the application or as a standalone launcher JAR.

## Components

### 1. Editor Widget
- **File:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/XmlHeaderInspectorWidget.java` (~1,827 lines)
- **Capabilities:**
  - Two-tab right workspace (**Header + Table**, **Header + XML**) with vertical split panes and equal-width constrained columns.
  - Filterable header list (matches both header ID and expression text) with **Add**, **Duplicate**, **Rename** (and double-click rename), and **Delete**.
  - Editable multi-cell sample table with clipboard shortcuts (`Ctrl+C`, `Ctrl+V`, `Ctrl+X`, `Ctrl+A`, `Delete`/`Backspace`, `Ctrl+Insert`, `Shift+Insert`) and context menu.
  - CSV export (**Save Table**) and XML preview export (**Save XML**).
  - In-place header file saving that preserves non-header and comment lines, inserts new headers at the top, and removes deleted headers.
  - Unsaved-changes tracking (`Status*: ...`) with confirmation on **Revert** / **Close**.
  - External editor integration (**Open in Text Editor**).
  - Persisted window bounds (`xml.header.inspector.window`) and remembered last header file.

### 2. Standalone Launcher
- **File:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/XmlHeaderInspectorLauncher.java` (~226 lines)
- **Capabilities:**
  - Supports `-options <file>`, `-clearLastHeader`, and direct `<xml_headers.txt>` path arguments.
  - Offers **Open Last** / **Find New...** / **Cancel** startup prompt when a remembered header file exists.

### 3. Menu Integration
- **File:** `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java`
- **Entry:** **Tools** → **Additional Tools** → **XML Header Inspector**.

### 4. Documentation
- `XmlHeaderInspector-QuickStart.md`
- `XmlHeaderInspector-UserGuide.md`
- `XmlHeaderInspector-DeveloperGuide.md`
- `XmlHeaderInspector-Implementation-Summary.md`
