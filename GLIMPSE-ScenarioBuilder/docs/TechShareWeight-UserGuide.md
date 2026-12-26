# Tech Share Weight Specifier - User Guide

## Overview

**Tech Share Weight Specifier** is a GLIMPSE-CE ScenarioBuilder tool for overriding share weights and interpolation rules for an existing GCAM technology. It generates an XML add-on file for the Scenario Component Library, with a live XML preview, an expected model values table, and embedded round-trip metadata so saved files can be reopened and edited directly from the Component Library.

## Opening the Tool

1. Open GLIMPSE-CE ScenarioBuilder.
2. Click **Tools** → **Additional Tools** → **Tech Share Weight Specifier**.

The dialog opens non-modally, so you can click back to ScenarioBuilder to inspect other settings or components while it stays open.

## Editing an Existing Component

To reopen a saved Tech Share Weight XML component, select it in the **Scenario Component Library** and click **Edit** (or double-click). ScenarioBuilder detects the embedded metadata comment and opens it in **Tech Share Weight Specifier** with all saved settings and region selections restored.

## Form Sections

Only **1. Technology Selection** starts expanded. Use the **+/-** button in the header to expand or collapse all sections at once. Sections show a checkmark (`✓`) when complete.

### 1. Technology Selection

- **Placement \*:** Choose between:
  - **Selected Regions (stub-technology override)** — emits a `<stub-technology>` override under each selected `<region>` (default).
  - **Global Tech Database (all regions)** — emits a single `<global-technology-database>/<location-info>` override.
- **Search tech_bnds:** Type text to filter the quick-pick list by sector, subsector, or technology name.
- **Quick Pick:** Select an entry from the `tech_bnds` file to populate **Sector**, **Subsector**, and **Technology** automatically.
- **Sector \*, Subsector \*, Technology \*:** Cascading editable dropdowns populated from `tech_bnds`. You can also type values manually. Use `=>` to separate nested subsectors (for example, `solar => PV_int`).

### 2. Regions

Use the region tree to check one or more regions that should receive the share-weight override. This section is disabled when **Global Tech Database (all regions)** is selected.

### 3. Share Weight Rule

- **Start Year \* / Value:** Starting year for `<interpolation-rule>` (`from-year`). **Value** is optional; leave blank to omit `<period>/<share-weight>` at the start year.
- **End Year \* / Value:** Ending year for `<interpolation-rule>` (`to-year`). **Value** is optional; leave blank to omit `<period>/<share-weight>` at the end year.
- **Interpolation \*:** GCAM `<interpolation-function>` name: `linear`, `fixed`, or `s-curve`.
- **Overwrite Policy \*:** GCAM `<overwrite-policy warn="0">` value inside `<interpolation-rule>`:
  - `ALWAYS` (default)
  - `NEVER`
  - `INTERPOLATED`
- **Override Mode:** Check **Delete existing interpolation rules (`delete="1"`)** (enabled by default) to replace existing share-weight interpolation rules for the target technology.

### 4. Advanced XML Structure

- **Sector XML class:** Defaults to `supplysector` (also offers `pass-through-sector`, `tranSupplysector`, or custom input).
- **Technology XML class:** Defaults to `stub-technology` (also offers `technology`, `tranTechnology`, or custom input). Selecting `tranTechnology` emits `<tranSubsector>` for the leaf subsector.

### 5. Expected Model Values

Displays a read-only table (**Year**, **Expected Share Weight**) estimating the values the model is expected to use across 5-year model periods from **Start Year** through **End Year** (inclusive).

> **Note:** Values shown are an estimate of what the model is expected to use and may be different than shown if starting and ending values are not specified (or for `s-curve` interpolation).

## Live XML Preview & Saving

- The right pane displays the live-generated GCAM XML and any validation issues.
- Click **Find** (or press **Ctrl+F**) to search inside the XML preview.
- Click **Save XML...** to save the file (defaults to the Scenario Component Library directory as `{technology}_share_weight.xml`). After saving, you can optionally open the file in the XML editor.
