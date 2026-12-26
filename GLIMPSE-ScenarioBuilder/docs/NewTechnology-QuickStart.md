# New Technology Specifier - Quick Start Guide

## Launch

1. Open **GLIMPSE-CE ScenarioBuilder**.
2. Click **Tools** → **Additional Tools** → **New Technology Specifier**.
3. The window opens as a split pane:
   - **Left pane:** 9 collapsible form sections (use the **+/-** button in the header to expand or collapse all sections at once).
   - **Right pane:** **Live GCAM 9.1 XML Preview** with a **Find** bar (**Ctrl+F**, **Find Next**, **Match case**, **Esc** to close).
   - **Bottom bar:** Status indicator, **Save XML...**, and **Close** (with unsaved-changes confirmation).

## Workflow Overview

1. **1. Placement & Identity**
   - Choose **Placement**:
     - **Global Tech Database (all regions):** writes one `<global-technology-database>/<location-info>` template plus optional `<stub-technology>` pointers for checked regions.
     - **Selected Regions (full definition):** writes the full `<technology>` definition under each checked region (at least 1 region required).
   - Select or type **Sector** and **Subsector** (loaded from `tech_bnd_list`; use `nesting => leaf` syntax for nested subsectors, e.g., `solar => PV_int`).
   - Enter **Technology Name**, **Technology Type** (`Conversion` or `End-Use`), **Technology Family** (`General / Industrial`, `Electricity Generation`, or `Transportation`), and optional **Primary Output** / **Output Units**.
2. **2. Regions**
   - Check the target regions in the region tree.
3. **3. Energy Inputs**
   - Add one or more rows of **Year, Energy Input Name, Efficiency/Coefficient** (values must be positive; duplicate input-name/year pairs are rejected).
   - Select **Efficiency:** (output per unit input) or **Coefficient:** (input per unit output) from the metric dropdown — independent of Technology Type.
4. **4. Costs (Year, Cost, optional O&M)**
   - Add rows of **Year, Cost[, OM-fixed[, OM-var]]**.
5. **5. Availability & Vintage**
   - Set **First Available Year**, **Vintaged** flag, **Lifetime**, **Half-life**, and **Steepness**.
6. **6. Share Weight**
   - Set **Start Year**, **Start Value**, **End Year**, **End Value**, and **Interpolation Function** (`linear`, etc.).
7. **7. Optional Emissions**
   - Add rows of **Year, Pollutant, Value**.
8. **8. Optional Secondary Outputs**
   - Add rows of **Year, Output Name, Ratio**.
9. **9. GCAM Structure & Performance**
   - Configure family-specific settings (electricity capacity factor, intermittency, value-factor calculator, electric grid market with GCAM-USA state/DC auto-resolution, or transportation load factor and Freight/Passenger service — for vehicles, units are `EJ/billion-service-km`), common options (capital cost/financing, resource input, regional input market), and **Advanced GCAM Structure** class overrides.
10. **Save XML...**
    - Review the live preview and click **Save XML...**. A suggested filename (`<Tech_Name>_technology.xml`) is provided, and a readable **v4 metadata comment** is embedded so the file can be reopened and edited later in the dialog.

## Table Editing Shortcuts

The **Energy Inputs**, **Costs**, **Emissions**, and **Secondary Outputs** tables all support:
- **Ctrl+V** or **Paste** button — paste tab- or comma-separated rows from Excel/CSV (a header row starting with `Year` is skipped automatically).
- **Double-click** inline cell editing.
- **Add / Add Row**, **Remove**, and **Clear** buttons.

## Carry-Forward Behavior (Inputs & Costs)

- Values carry forward unchanged from each specified year into subsequent model periods until another entry is given (no interpolation between rows).
- The earliest specified row also fills earlier periods (including calibration periods where share-weight is zero).

## GCAM-USA Grid Market Auto-Resolution

For intermittent electricity technologies in **Selected Regions** mode, leaving **Electric Sector Market** blank or setting it to `auto` automatically maps all 50 U.S. states and DC to their GCAM-USA grid market (e.g., `AL` → `Southeast grid`, `CA` → `California grid`, `TX` → `Texas grid`).

## More Details

- **Full User Guide:** `NewTechnology-UserGuide.md`
- **Technical Architecture:** `NewTechnology-DeveloperGuide.md`
- **Implementation Summary:** `NewTechnology-Implementation-Summary.md`
