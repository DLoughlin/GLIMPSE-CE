# Tech Share Weight Specifier - Quick Start Guide

## Open the Tool

1. Launch GLIMPSE-CE ScenarioBuilder.
2. Click **Tools** → **Additional Tools** → **Tech Share Weight Specifier**.

## Create a Share-Weight Override XML File

1. **Select a technology (Section 1):**
   - Keep **Placement** as **Selected Regions (stub-technology override)** (or switch to **Global Tech Database (all regions)**).
   - Use **Search tech_bnds** and **Quick Pick** (or the **Sector / Subsector / Technology** dropdowns) to select the technology.
2. **Choose regions (Section 2):**
   - Expand Section 2 and check the regions to override (skipped for Global Tech Database).
3. **Configure the rule (Section 3):**
   - Set **Start Year** and **End Year**.
   - Optionally enter **Start Value** and/or **End Value** (leave blank to emit only the interpolation rule).
   - Choose **Interpolation** (`linear`, `fixed`, or `s-curve`) and **Overwrite Policy** (`ALWAYS`, `NEVER`, or `INTERPOLATED`).
   - Keep **Delete existing interpolation rules (`delete="1"`)** checked to replace prior rules.
4. **Check expected values (Section 5, optional):**
   - Expand Section 5 to preview the estimated 5-year share-weight values. Note that values may differ when start/end values are omitted.
5. **Save:**
   - Review the **Live GCAM XML Preview** (use **Ctrl+F** to search).
   - Click **Save XML...** to write the add-on file into your Scenario Component Library.

## Reopen and Edit

Select a saved Tech Share Weight XML file in the **Scenario Component Library** and click **Edit** (or double-click) to reload it with all settings and regions restored.
