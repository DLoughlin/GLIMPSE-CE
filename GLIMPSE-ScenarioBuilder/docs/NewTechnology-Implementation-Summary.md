# New Technology Specifier - Implementation Summary

## Overview

The **New Technology Specifier** tool in GLIMPSE-CE ScenarioBuilder provides a full JavaFX wizard for defining GCAM 9.1 technologies, previewing generated XML live, saving add-on XML files with embedded **v4** metadata, and reopening saved components for editing.

## Current Components

### 1. Core Widget & XML Generator
- **File:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyWidget.java` (~3,005 lines)
- **Features:**
  - Split-pane UI with 9 collapsible `TitledPane` sections on the left (expand/collapse all via **+/-**) and live GCAM 9.1 XML preview on the right.
  - Inline XML preview search bar (**Find** / **Ctrl+F**, **Find Next**, **Match case**, **Esc**).
  - Unsaved-changes tracking (`dirty`) with close and overwrite confirmations.
  - Window bounds persistence via Java Preferences (`new.technology.widget.window`).
  - Dynamic sector/subsector dropdowns loaded from `tech_bnd_list`, including nested subsector syntax (`nesting => leaf`).
  - Independent **Technology Type** (`Conversion` / `End-Use`), **Input Metric** (`Efficiency` / `Coefficient`), and **Technology Family** (`General / Industrial`, `Electricity Generation`, `Transportation`).
  - Collapsible **Advanced GCAM Structure** sub-panel with sector XML class selection and optional technology XML class override.
  - Four editable tables (**Energy Inputs**, **Costs**, **Emissions**, **Secondary Outputs**) with **Ctrl+V** / **Paste** Excel/CSV support, double-click inline editing, **Add / Remove / Clear** buttons.
  - Step-function carry-forward (no interpolation) for inputs and costs across configured model years (or 5-year steps through `2100`).
  - Exact GCAM-USA state/DC `<electric-sector-market>` auto-resolution (blank or `auto`) for all 50 states + DC.
  - Static `generateXml(TechnologySpec)` entry point shared between GUI and automated tests.

### 2. Metadata Codec (v4)
- **File:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyMetadata.java` (~467 lines)
- **Features:**
  - Encodes all scalar settings, structure flags, performance fields, regions, historical years, and table rows into a readable XML comment block (`#GLIMPSE NewTechnologyWidget metadata v4`) ignored by GCAM.
  - Best-effort decoding of older metadata formats (v2/v3 property-style and readable headers), inferring missing `inputMetric` / `technologyFamily` and reporting recovery warnings without discarding valid fields.
  - Omits empty optional keys (`sectorName`, `subsectorName`, `techName`, `primaryOutput`, `outputUnits`) and empty performance entries on encode for clean headers.

### 3. Menu Integration
- **File:** `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java`
- **Entry:** **Tools** → **Additional Tools** → **New Technology Specifier** (`new NewTechnologyWidget().createAndShow()`).

### 4. Automated Tests
- `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyWidgetXmlTest.java` — XML generation, validation, and grid market resolution.
- `GLIMPSE-ScenarioBuilder/utilities/NewTechnologyMetadataSelfTest.java` — v4 metadata round-trip and legacy recovery warnings.
- `GLIMPSE-ScenarioBuilder/utilities/NewTechnologyStructureUiSelfTest.java` — technology family / override UI visibility and value retention.

### 5. Documentation
- `NewTechnology-QuickStart.md` — concise workflow and shortcuts.
- `NewTechnology-UserGuide.md` — full reference for all 9 sections, tables, metadata, and GCAM XML structure.
- `NewTechnology-DeveloperGuide.md` — architecture, data models, data flow, extension points, and tests.
- `NewTechnology-Implementation-Summary.md` — this summary.

## XML Output Highlights

- Leading `<!-- ########## Scenario Component Metadata ########## ... -->` v4 comment.
- `<scenario><world>` root with either `<global-technology-database>/<location-info>` (+ optional regional `<stub-technology>` pointers) or full regional `<technology|intermittent-technology|tranTechnology>` definitions.
- `<interpolation-rule apply-to="share-weight" ...>` and period elements populated across model years with energy inputs (`<efficiency>` or `<coefficient>`), non-energy/O&M costs, share weights, lifetime/half-life/steepness, optional emissions (`CO2` / `Non-CO2`), optional secondary outputs, optional regional `<market-name>`, and family-specific tags (such as `<electric-sector-market>`).

## Known Scope / Limitations

- One technology definition is edited per window session.
- Performance values apply across all model periods; use separate components when selected regions require different explicit grid markets (GCAM-USA states/DC auto-resolve per state when left blank or set to `auto`).
- No built-in GCAM XSD schema validation; users should validate generated files by running GCAM.
