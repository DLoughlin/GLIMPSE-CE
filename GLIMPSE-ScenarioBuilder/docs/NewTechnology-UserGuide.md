# New Technology Specifier - User Guide

## Overview

**New Technology Specifier** is a GLIMPSE-CE ScenarioBuilder tool for defining new GCAM 9.1 technologies and generating XML add-on files. It supports conversion and end-use technologies across general/industrial, electricity generation, and transportation sectors, with live XML preview and round-trip metadata so saved components can be reopened and edited later.

## Accessing the Tool

1. Open **GLIMPSE-CE ScenarioBuilder**.
2. Click **Tools** → **Additional Tools** → **New Technology Specifier**.
3. The dialog opens as a split pane:
   - **Header:** Title, **+/-** button to expand all sections (or collapse all when all are expanded), and a brief description.
   - **Left pane (scrollable):** Nine collapsible sections numbered **1** through **9**.
   - **Right pane:** **Live GCAM 9.1 XML Preview** with an inline search bar (**Find** button or **Ctrl+F**, **Find Next**, **Match case**, **Esc** to close).
   - **Bottom bar:** Color-coded status label, **Save XML...**, and **Close** (prompts for confirmation if there are unsaved changes).

Window size and position are persisted between sessions.

## Form Sections

### 1. Placement & Identity
- **Placement:**
  - **Global Tech Database (all regions):** Writes one `<global-technology-database>/<location-info>` template plus optional `<stub-technology>` pointers for each checked region.
  - **Selected Regions (full definition):** Writes a full `<technology>` definition inside each checked region (at least one region required).
- **Supply Sector / Subsector:** Editable dropdowns populated at runtime from `tech_bnd_list`. Selecting a sector filters the subsector list. For nested subsectors (e.g., GCAM-USA electricity segments), use `nesting => leaf` syntax such as `solar => PV_int`.
- **Subsector Exists:** Indicates whether the target subsector already exists in the base model XML.
- **Technology Name:** Unique name written to XML and used to build the default filename (`<Tech_Name>_technology.xml`).
- **Technology Type:** `Conversion` or `End-Use`.
- **Technology Family:** `General / Industrial`, `Electricity Generation`, or `Transportation` (controls **Section 9**).
- **Primary Output & Output Units:** Optional metadata and XML comment note (in GCAM, the output market itself is governed by the supplysector name).

### 2. Regions
- Check target regions in the region tree.
- In **Global Tech Database** mode, checked regions receive `<stub-technology>` pointers (optional).
- In **Selected Regions** mode, each checked region receives a full `<technology>` definition (at least one region required).

### 3. Energy Inputs
- Specify **Year, Energy Input Name, Coefficient/Efficiency**.
- Choose **Efficiency:** (output per unit input) or **Coefficient:** (input per unit output) from the dropdown beside the value field. This choice applies to all energy input rows, updates the table heading, and controls the XML tag independently of Technology Type. Changing the dropdown does not convert existing numeric values.
- Values must be positive. Duplicate input-name/year pairs are rejected. Rows can be entered in any order.
- Use **Paste** or **Ctrl+V** to paste three tab- or comma-separated columns from Excel/CSV: **Year, Input Name, Value**. A `Year` header row is skipped. Double-click cells to edit them; **Remove** deletes selected rows and **Clear** removes all rows.

### 4. Costs (Year, Cost, optional O&M)
- Specify **Year, Cost[, OM-fixed[, OM-var]]**.
- Cost and optional O&M fields carry forward together as a row; a blank O&M field omits that O&M input for that row and subsequent periods.
- For both **inputs** and **costs**, the most recent specified value/row continues into later model periods until another value/row is specified, including periods after the last entered year. There is **no interpolation** of inputs or costs. The earliest values also supply periods before their first specified year, including calibration periods where share-weight is zero.
- Supports **Add Row**, **Paste** (**Ctrl+V**), **Remove**, **Clear**, and double-click inline editing.

### 5. Availability & Vintage
- **First Available Year** (default `2025`)
- **Vintaged** checkbox (default checked)
- **Lifetime** (default `30`), **Half-life** (default `15`), **Steepness** (default `0.1`)

### 6. Share Weight
- **Start Year** (default `2025`), **Start Value** (default `0`)
- **End Year** (default `2050`), **End Value** (default `1`; blank defaults to `0` in XML)
- **Interpolation Function** (default `linear`)

### 7. Optional Emissions
- Specify **Year, Pollutant, Value** rows for non-CO2 emissions.
- **Include CO2** option emits `<CO2 name="CO2"/>` handling where applicable.
- Supports **Add Row**, **Paste** (**Ctrl+V**), **Remove**, **Clear**, and double-click inline editing.

### 8. Optional Secondary Outputs
- Specify **Year, Output Name, Ratio** rows for secondary outputs.
- Supports **Add Row**, **Paste** (**Ctrl+V**), **Remove**, **Clear**, and double-click inline editing.

### 9. GCAM Structure & Performance

Select **Technology Family** in **1. Placement & Identity**. Family selection is independent of Conversion/End-Use classification and the Efficiency/Coefficient input metric. It controls the default technology XML class and which settings appear in **9. GCAM Structure & Performance**:

| Family | Settings | Default technology XML class |
|---|---|---|
| General / Industrial | Common settings only | `technology` |
| Electricity Generation | Optional capacity factor and Intermittent generation checkbox | `technology`, or `intermittent-technology` when intermittent is selected |
| Transportation | Required positive load factor and Freight/Passenger service | `tranTechnology` |

- **Capacity factor is separate from intermittency.** Conventional generators may specify capacity factor without enabling intermittency. If supplied, capacity factor must be greater than zero and at most one.
- **Intermittent generation** requires capacity factor, electric sector name, trial market name, and electric grid market.
  - **GCAM-USA grid market auto-resolution:** When **Electric Sector Market** is left blank or set to `auto`, all 50 U.S. states and DC automatically resolve to their GCAM-USA `<electric-sector-market>` (from `elec_segments_water_USA.xml`, e.g., `CA` → `California grid`, `NY` → `New York grid`, `TX` → `Texas grid`).
  - The optional **Include value-factor calculator** checkbox enables intercept and slope fields; both must be numeric when enabled.
- **Transportation load factor** represents freight carried or passenger occupancy, depending on the selected service and the model's units. For vehicles, units are `EJ/billion-service-km`. Load factor must be positive and may exceed one; changing service changes guidance, not numeric values or units.
- **Common settings** retain cost interpretation, resource flags, and regional input markets. Capital financing fields appear only when capital cost interpretation is enabled; interest rate must be non-negative and payback years positive. No cost or performance benchmarks are automatically filled in.
- Under **Advanced GCAM Structure**, select the actual sector XML class manually. Enable **Override family-based technology XML class** to select a supported technology class explicitly. The override controls applicable specialized settings; the resolved class is displayed above the panels. While overriding, the intermittency checkbox is disabled and the selected XML class determines whether intermittent settings apply. Turning off the override restores family-based behavior.
- **State retention:** Switching families, disabling intermittency/calculator options, or changing cost interpretation retains all entered values and option selections. Inactive panels are hidden and disabled, and their fields are **neither validated nor emitted in XML**. Metadata retains the values for switching back, including after reopening.

## Saving, Metadata, and Reopening

- **Save XML...** runs validation and always opens a file chooser. Keep the filename to update the component (with overwrite confirmation), or select a new filename to save a copy.
- The readable XML-comment metadata records input years and structure settings (**v4**). If the metadata version differs, the dialog loads as much recognizable data as possible rather than rejecting the component:
  - Missing or invalid scalar settings use dialog defaults (or best-effort inference for `inputMetric` and `technologyFamily`).
  - Unreadable entries are skipped without discarding other settings or rows.
  - Older inputs without a year use the restored **First Available Year**.
  - A warning summarizes recovery issues and asks you to review all settings before saving.
- Saving writes the current **v4** metadata format.

## Configured Model Years

Configured model years from `GLIMPSEVariables.getAllYears()` are used; when no schedule is available, the generator uses five-year steps through `2100` (or the share-weight end year, if later).

## XML Format Reference

The generated XML follows this structure:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<scenario>
    <world>
        <global-technology-database>
            <location-info sector-name="electricity" subsector-name="gas">
                <technology name="gas (CC advanced)">
                    <interpolation-rule apply-to="share-weight" from-year="2025" to-year="2050">
                        <interpolation-function name="linear"/>
                    </interpolation-rule>
                    <period year="2025">
                        <minicam-energy-input name="regional natural gas">
                            <coefficient>1.6</coefficient>
                        </minicam-energy-input>
                        <minicam-non-energy-input name="non-energy">
                            <input-cost>12.5</input-cost>
                        </minicam-non-energy-input>
                        <share-weight>0</share-weight>
                        <lifetime>30</lifetime>
                        <CO2 name="CO2"/>
                        <Non-CO2 name="NOx">
                            <emiss-coef>0.0005</emiss-coef>
                            <output-driver/>
                        </Non-CO2>
                    </period>
                    <period year="2050">
                        <minicam-energy-input name="regional natural gas">
                            <coefficient>1.6</coefficient>
                        </minicam-energy-input>
                        <minicam-non-energy-input name="non-energy">
                            <input-cost>12.5</input-cost>
                        </minicam-non-energy-input>
                        <share-weight>1</share-weight>
                        <lifetime>30</lifetime>
                        <CO2 name="CO2"/>
                        <Non-CO2 name="NOx">
                            <emiss-coef>0.0005</emiss-coef>
                            <output-driver/>
                        </Non-CO2>
                    </period>
                </technology>
            </location-info>
        </global-technology-database>
        <region name="USA">
            <supplysector name="electricity" nocreate="1">
                <subsector name="gas" nocreate="1">
                    <stub-technology name="gas (CC advanced)"/>
                </subsector>
            </supplysector>
        </region>
    </world>
</scenario>
```

## Integration with GCAM

After creating your technology XML file:

1. Place the XML file in your GCAM model directory (typically under `input/gcamdata/xml/`)
2. Ensure it's referenced in the appropriate configuration file
3. Run the GCAM model with your new technology
4. Use GLIMPSE-CE's other tools to run scenarios with your new technology

For more details on GCAM input formats, refer to the GCAM documentation.

## Support

For issues or questions:
- Review this user guide
- Check the validation error messages (shown in the status bar)
- Consult GCAM model documentation for technology conventions
- Contact the GLIMPSE-CE development team
