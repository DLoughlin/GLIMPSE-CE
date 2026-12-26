# Tech Share Weight Specifier - Implementation Summary

## Overview

The **Tech Share Weight Specifier** tool provides a non-modal JavaFX wizard modeled after **New Technology Specifier** for overriding existing technology share weights and interpolation rules. It generates Scenario Component Library XML add-on files with embedded **v1** metadata for round-trip editing.

## Implemented Components

### 1. `ShareWeightSpecifierWidget.java`
- **Location:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/ShareWeightSpecifierWidget.java`
- **Entry:** **Tools** → **Additional Tools** → **Tech Share Weight Specifier** (`new ShareWeightSpecifierWidget().createAndShow()`).
- **Edit Entry:** `showEdit(File, ShareWeightSpec, Runnable)` called from `PaneComponentLibrary`.
- **Key Features:**
  - Non-modal dialog (`Modality.NONE`) with persisted window bounds and unsaved-changes confirmation.
  - Only **Section 1. Technology Selection** starts expanded; **+/-** toggles all sections.
  - Filterable quick-pick and cascading editable dropdowns populated from `tech_bnds` (`GLIMPSEVariables.getTechInfo()`), supporting `=>` nested subsectors.
  - Region selection via `PaneForCountryStateTree` (disabled for Global Tech Database placement).
  - Interpolation rule editor: Start/End Year, optional Start/End Value, `interpolation-function` (`linear`, `fixed`, `s-curve`), `overwrite-policy` (`ALWAYS`, `NEVER`, `INTERPOLATED`, default `ALWAYS`), and `delete="1"` toggle.
  - Advanced XML structure overrides (`supplysector`, `pass-through-sector`, `tranSupplysector`, `stub-technology`, `technology`, `tranTechnology`).
  - **Section 5. Expected Model Values** read-only table estimating 5-year model values with disclaimer note for omitted start/end values.
  - Live XML preview with validation banner and `Ctrl+F` search bar.

### 2. `ShareWeightMetadata.java`
- **Location:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/ShareWeightMetadata.java`
- Encodes and decodes `ShareWeightSpec` in a leading human-readable XML comment (`#GLIMPSE ShareWeightSpecifierWidget metadata v1`).
- Matches `NewTechnologyMetadata` conventions for escaping, XML comment safety, and best-effort recovery warnings.

### 3. Menu & Component Library Integration
- **`SetupMenuTools.java`:** Registered **Tech Share Weight Specifier** under **Tools** → **Additional Tools**.
- **`PaneComponentLibrary.java`:** Detects `ShareWeightMetadata` XML files on edit and opens them directly in `ShareWeightSpecifierWidget`.

## Verification
- Compiled `ShareWeightMetadata.java`, `ShareWeightSpecifierWidget.java`, `SetupMenuTools.java`, and `PaneComponentLibrary.java` cleanly into `GLIMPSE-ScenarioBuilder/bin`.
- Verified XML output for regional overrides, nested subsectors, global tech database placement, `<overwrite-policy warn="0">`, expected values table calculations, and metadata round-trip/recovery via temporary headless smoke tests.
