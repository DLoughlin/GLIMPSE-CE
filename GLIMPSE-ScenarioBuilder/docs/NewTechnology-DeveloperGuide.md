# New Technology Specifier - Developer Guide

## Architecture & Design

The **New Technology Specifier** tool follows the established GLIMPSE-CE JavaFX widget pattern and separates UI, XML generation, metadata serialization, and automated testing.

### File Locations
- **Widget & XML generator:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyWidget.java`
- **Metadata codec (v4):** `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyMetadata.java`
- **Menu integration:** `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java` (`Tools` → `Additional Tools` → `New Technology Specifier`)
- **Automated tests:**
  - `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyWidgetXmlTest.java`
  - `GLIMPSE-ScenarioBuilder/utilities/NewTechnologyMetadataSelfTest.java`
  - `GLIMPSE-ScenarioBuilder/utilities/NewTechnologyStructureUiSelfTest.java`

### Key Types

#### `NewTechnologyWidget`
Main controller, UI builder, validator, and static XML generator:
- Builds the split-pane JavaFX Stage (initial `1320×820`, min `860×600`, bounds persisted via `new.technology.widget.window`).
- Tracks unsaved changes (`dirty` / `suppressDirtyTracking`) and prompts on close or overwrite.
- Loads sector/subsector options dynamically from `tech_bnd_list` and supports nested subsector syntax (`nesting => leaf`).
- Hosts the static `generateXml(TechnologySpec)` entry point so automated tests execute the exact same XML generation path as the GUI.
- Resolves GCAM-USA `<electric-sector-market>` values via `GCAM_USA_GRID_MARKET_BY_STATE` and `resolveElectricSectorMarket(TechnologySpec, String)`.

#### `NewTechnologyWidget.TechnologySpec`
Plain data-transfer object carrying all dialog state:
- Placement & identity: `globalDb`, `endUse`, `inputMetric`, `subsectorExists`, `includeCo2`, `vintaged`, `sectorName`, `subsectorName`, `techName`, `primaryOutput`, `outputUnits`, `nonEnergyInputName`
- Timing & share weight: `firstAvailYear`, `startYear`, `endYear`, `startShareWeight`, `endShareWeight`, `interpolationFunction`, `lifetime`, `halfLife`, `steepness`
- Structure & performance: `sectorClass`, `technologyClass`, `technologyFamily`, `intermittent`, `valueFactor`, `overrideTechnologyClass`, `transportService`, `capitalCost`, `resourceInput`, `regionalInputMarket`, `performance` (`Map<String, String>`)
- Collections: `selectedRegions`, `historicalYears`, `inputRows`, `costRows`, `emissionRows`, `secondaryOutputRows`

#### `NewTechnologyWidget.StructureSettings` (record)
Shared applicability record returned by `getStructureSettings(TechnologySpec)` and used consistently by GUI visibility, validation, metadata encoding, and XML generation:
`family`, `technologyClass`, `intermittentRequested`, `valueFactorRequested`, `capacityFactor`, `intermittent`, `transportation`, `valueFactor`, `capitalCost`.

#### Table Row Models
- `InputRow` (`year`, `name`, `value`)
- `CostRow` (`year`, `cost`, `omFixed`, `omVar`)
- `EmissionFactorRow` (`year`, `pollutantName`, `emissionValue`)
- `SecondaryOutputRow` (`year`, `outputName`, `outputRatio`)

#### `NewTechnologyMetadata`
Stateless encoder/decoder for the leading XML comment (`#GLIMPSE NewTechnologyWidget metadata v4` inside the `#Scenario component type: New Technology` header block):
- `encode(TechnologySpec)` emits readable, escaped key/value lines (omitting empty optional keys and empty performance keys) plus grouped row lines for regions, historical years, inputs, costs, emissions, and secondary outputs.
- `decode(String xml, List<String> warnings)` returns `null` for ordinary XML without the marker; otherwise parses v4 readable comments or legacy property-style comments (v2/v3), recovers recognizable values using defaults and inference (`inputMetric`, `technologyFamily`, `intermittent`, `valueFactor`, `transportService`), and records human-readable warnings.

## UI Structure

- **Top bar:** Title (`New Technology Specifier (GCAM 9.1 XML)`), **+/-** button (expand all sections; collapse all when all are expanded), and summary description.
- **Left pane (`ScrollPane` inside `SplitPane`, divider `0.56`):** Nine collapsible `TitledPane` sections tracked in `sectionPanes`:
  1. `1. Placement & Identity`
  2. `2. Regions`
  3. `3. Energy Inputs`
  4. `4. Costs (Year, Cost, optional O&M)`
  5. `5. Availability & Vintage`
  6. `6. Share Weight`
  7. `7. Optional Emissions (Year, Pollutant, Value)`
  8. `8. Optional Secondary Outputs (Year, Output, Ratio)`
  9. `9. GCAM Structure & Performance` (with nested collapsible `Advanced GCAM Structure` `TitledPane`)
- **Right pane:** Live GCAM 9.1 XML preview (`TextArea`) with inline **Find** bar (**Ctrl+F**, **Find Next**, **Match case**, **Esc** to close).
- **Bottom bar:** `statusLabel`, **Save XML...**, and **Close**.

## Data Flow

```
Form Inputs / Loaded v4 Metadata
        ↓
  TechnologySpec  ──→  getStructureSettings(spec)
        ↓
validateInputs() / validateStructureSettings(spec) / validateInputRows(rows)
        ↓
generateXml(spec)  ──→  NewTechnologyMetadata.encode(spec) + GCAM 9.1 DOM
        ↓
Live Preview (with Find)  /  Save XML... (FileChooserPlus)
```

## Key Implementation Details

### Electric Sector Market Resolution
`resolveElectricSectorMarket(TechnologySpec spec, String region)`:
1. Returns the explicit `performance.get("electric-sector-market")` value if non-blank and not `"auto"` (case-insensitive).
2. Otherwise looks up `region` (uppercased) in `GCAM_USA_GRID_MARKET_BY_STATE` (all 50 U.S. states + DC mapped to exact grid markets from `elec_segments_water_USA.xml`).

### Input & Cost Carry-Forward
- Energy inputs and costs carry forward as step functions (no interpolation) across configured model years (`GLIMPSEVariables.getAllYears()`, falling back to 5-year steps through `2100` or `endYear`).
- The earliest row backfills prior periods (including calibration periods where share-weight is zero).

### Inactive Section Retention
- Switching `technologyFamily`, toggling intermittency/value-factor, or changing capital cost interpretation hides and disables inactive controls without clearing values.
- `validateStructureSettings(spec)` and `generateXml(spec)` gate checks and XML tags on `StructureSettings`, while `NewTechnologyMetadata.encode(spec)` preserves hidden values for round-tripping.

## Menu Integration

In `SetupMenuTools.java`:
```java
createMenuItem("New Technology Specifier", () -> new NewTechnologyWidget().createAndShow()),
```

## Dependencies
- `GLIMPSEVariables`, `GLIMPSEFiles`, `GLIMPSEStyles`, `GLIMPSEUtils`
- `Client` (persisted dialog bounds and runtime font size registration)
- `gui.ScenarioBuilder` (modern theme application)
- `FileChooserPlus` (save dialog)
- Standard JDK XML DOM (`javax.xml.parsers`, `javax.xml.transform`)

## Testing
- Run `NewTechnologyWidgetXmlTest` for headless XML generation, validation, and grid market resolution tests.
- Run `NewTechnologyMetadataSelfTest` for v4 round-trip and legacy recovery warning checks.
- Run `NewTechnologyStructureUiSelfTest` for family/override UI visibility and state retention checks.

## Related Documentation
- `NewTechnology-QuickStart.md`
- `NewTechnology-UserGuide.md`
- `NewTechnology-Implementation-Summary.md`
