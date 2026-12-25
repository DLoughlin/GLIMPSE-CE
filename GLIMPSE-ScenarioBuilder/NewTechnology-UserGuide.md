# Specify New Technology - User Guide

## Overview

**Specify New Technology** is a GLIMPSE-CE tool that simplifies the process of defining new GCAM technologies and generating XML add-on files. This tool supports both conversion technologies (e.g., power plants) and end-use technologies (e.g., appliances).

## Accessing the Tool

1. Open GLIMPSE-CE ScenarioBuilder
2. Click **Tools** menu → **Specify New Technology**
3. The Specify New Technology window opens with a split-pane layout: form on the left, live GCAM XML preview on the right

## Technology Families and GCAM Structure

Select **Technology Family** in **1. Placement & Identity**. Family selection is
independent of Conversion/End-Use classification and the Efficiency/Coefficient
input metric. It controls the default technology XML class and which settings
appear in **9. GCAM Structure & Performance**:

| Family | Settings | Default technology XML class |
|---|---|---|
| General / Industrial | Common settings only | `technology` |
| Electricity Generation | Optional capacity factor and Intermittent generation checkbox | `technology`, or `intermittent-technology` when intermittent is selected |
| Transportation | Required positive load factor and Freight/Passenger service | `tranTechnology` (with `tranSubsector`) |

**Capacity factor is separate from intermittency.** Conventional generators may
specify capacity factor without enabling intermittency. If supplied, capacity
factor must be greater than zero and at most one. Intermittent generation requires
capacity factor, electric sector name, trial market name, and electric grid market.
The optional **Include value-factor calculator** checkbox enables intercept and
slope fields; both must be numeric when enabled.

Transportation load factor represents freight carried or passenger occupancy,
depending on the selected service and the model's units. It must be positive and
may exceed one; changing service changes guidance, not numeric values or units.

**Common settings** retain cost interpretation, resource flags, and regional input
markets. Capital financing fields appear only when the cost table contains capital
overnight costs; interest rate must be non-negative and payback years positive.
No cost or performance benchmarks are automatically filled in.

Under **Advanced GCAM Structure**, select the actual sector XML class manually.
Enable **Override family-based technology XML class** to select a supported
technology class explicitly. The override controls applicable specialized settings;
the resolved class is displayed above the panels. While overriding, the
intermittency checkbox is disabled and the selected XML class determines whether
intermittent settings apply. Turning off the override restores family-based behavior.

Switching families, disabling intermittency/calculator options, or changing cost
interpretation retains all entered values and option selections. Inactive panels
are hidden and disabled, and their fields are **neither validated nor emitted in
XML**. Metadata retains the values for switching back, including after reopening.
Older metadata missing family settings is restored on a best-effort basis with
recovery warnings. Performance values still apply to every model period; use
separate components for selected regions with different electricity grid markets.

## Yearly Inputs and Costs

In **3. Energy Inputs**, specify **Year, Energy Input Name, Coefficient/Efficiency**.
Choose **Efficiency:** (output per unit input) or **Coefficient:** (input per unit
output) from the dropdown beside the value field. This choice applies to all energy
input rows, updates the table heading, and controls the XML tag independently of
Technology Type. Changing the dropdown does not convert existing numeric values.
The selection is saved as **Input metric** in the metadata. Older metadata without
this setting infers efficiency for End-Use and coefficient for Conversion, with a
recovery warning. Values must be positive. Add another row
with the same input name and a different year to change that input's value.
Duplicate input-name/year pairs are rejected. Rows can be entered in any order.

Use **Paste** or **Ctrl+V** to paste three tab- or comma-separated columns from
Excel/CSV: **Year, Input Name, Value**. A `Year` header row is skipped.
Double-click cells to edit them; **Remove** deletes selected rows and **Clear**
removes all rows.

In **4. Costs**, specify **Year, Cost[, OM-fixed[, OM-var]]** as before.
For both inputs and costs, the most recent specified value/row continues into
later model periods until another value/row is specified, including periods after
the last entered year. There is **no interpolation** of inputs or costs. Each
energy input has its own schedule. For example, a coefficient of 1.8 in 2025 and
1.4 in 2040 means 1.8 is used in intervening periods and 1.4 in 2040 and all later
periods. Cost and optional O&M fields carry forward together as a row; a blank
O&M field omits that O&M input for that row and subsequent periods.

The earliest input values and cost row also supply periods before their first
specified year, including calibration periods where technology share-weight is
zero. Configured model years are used; when no future model-year schedule is
available, the generator uses five-year steps through 2100 (or the share-weight
end year, if later).

**Save XML...** always opens a file chooser. Keep the filename to update the
component, or select a new filename to save a copy. The readable XML-comment
metadata now records input years (v4). If the metadata version differs, the dialog
loads as much recognizable data as possible rather than rejecting the component.
Missing or invalid scalar settings use dialog defaults; unreadable entries are
skipped without discarding other settings or rows. Older inputs without a year use
the restored First Available Year. A warning summarizes recovery issues and asks
you to review all settings before saving. Saving writes the current metadata format.

## Basic Information Tab

The "Basic Information" tab contains the core technology parameters:

### Required Fields

- **Technology Name**: A descriptive name for the technology (e.g., "Gas CC - New", "Solar PV Gen5")
  - This will be used in the generated XML and suggested filename

- **Technology Type**: Choose between:
  - **Conversion**: For technologies that convert one fuel to another (e.g., power plants)
  - **End-Use**: For technologies used by end consumers (e.g., heat pumps, electric vehicles)

- **Primary Output**: The primary product/fuel this technology produces
  - Examples: "electricity", "refined liquids", "heat"

- **Cost per Unit Output**: The levelized cost of the technology output
  - Numeric value with appropriate units (e.g., 85.5 for $/MWh)

- **Coefficient**: Technology efficiency or conversion coefficient
  - Typically a value between 0.1 and 2.0
  - For example: 0.35 (35% efficiency) or 1.0 (perfect conversion)

### Share Weight Configuration

This section defines how the technology's market share evolves over time:

- **Start Year**: The initial year for technology deployment (e.g., 2020)
- **Start Value**: The initial share weight (e.g., 0.1 for 10%)
- **End Year**: The final year for the projection (e.g., 2050)
- **End Value**: The final share weight (optional)
  - Leave blank or enter 0 to allow automatic interpolation between start and end years

- **Interpolation Function**: How market share changes over time
  - **linear**: Straight line interpolation
  - **exponential**: Exponential growth or decline
  - **s-curve**: Sigmoid curve (slow start, rapid middle, slow end)

### Technology Settings

- **Vintaged Technology**: Check this box if the technology uses vintage-specific tracking
  - Vintaged technologies maintain separate cost/efficiency data for different build years

## Advanced Tab

The "Advanced" tab contains optional configurations:

### Technology Inputs

Define what fuel/resources this technology consumes:

1. Enter an input name in the "Input Name" field
   - Examples: "natural gas", "coal", "electricity", "biomass"
2. Click **Add Input** to add it to the list
3. Add multiple inputs as needed (e.g., a hybrid vehicle needs both "electricity" and "gasoline")
4. Select an input and click **Remove Selected** to delete it

**Note**: At least one input is required.

### Air Pollutant Emission Factors (Optional)

If this technology emits pollutants, you can specify emission factors:

1. Enter a **Pollutant** name (e.g., "NOx", "CO2", "PM2.5", "SO2")
2. Enter the **Emission Factor** value (e.g., 0.0001 for 0.0001 kg/MWh)
3. Click **Add Factor** to add it
4. Repeat for each pollutant the technology emits
5. Select a factor and click **Remove Selected** to delete it

**Note**: This is optional - leave empty if the technology has negligible emissions.

## XML Preview Tab

This tab shows the generated XML that will be saved:

- The XML preview auto-updates when you click **Generate XML** or **Refresh Preview**
- You can review the structure before saving
- The XML follows GCAM conventions for technology definitions

## Saving Your Technology

### Generate XML

1. Fill in all required fields on the Basic Information tab
2. Add at least one input on the Advanced tab
3. Click the **Generate XML** button
4. The status bar will show "XML generated successfully" (green) or list validation errors (red)
5. Review the XML in the XML Preview tab

### Save XML File

1. After generating valid XML, click the **Save XML** button
2. A file browser dialog will appear with a suggested filename (e.g., "Gas_CC_New_technology.xml")
3. Choose a location and filename
4. Click **Save**
5. The file is now ready to be used as a GCAM technology add-on

## Validation

The tool validates your inputs before generating XML. Required fields that must be valid:

- ✓ Technology name (non-empty)
- ✓ Primary output (non-empty)
- ✓ Cost per unit output (valid number)
- ✓ Coefficient (valid number)
- ✓ Start year (valid integer)
- ✓ Start value (valid number)
- ✓ End year (valid integer)
- ✓ At least one input (required)

## Example: Creating a New Solar PV Technology

### Scenario
You want to add a new, more efficient solar PV technology (Gen 5) to GCAM for the global electricity sector.

### Steps

1. **Basic Information Tab**:
   - Technology Name: `Solar PV Gen5`
   - Technology Type: `Conversion`
   - Primary Output: `electricity`
   - Cost per Unit Output: `35.5` ($/MWh in 2020)
   - Coefficient: `0.22` (22% capacity factor)
   - Start Year: `2020`
   - Start Value: `0.05` (5% initial share weight)
   - End Year: `2050`
   - End Value: `0.25` (25% final share weight)
   - Interpolation Function: `s-curve`
   - Vintaged Technology: ✓ (checked)

2. **Advanced Tab**:
   - Add Inputs: 
     - `solar` (the solar resource)
   - Add Emission Factors: (optional)
     - `CO2`: `0.015` (small lifecycle emissions)
     - `PM2.5`: `0.0001` (manufacturing dust)

3. **XML Preview Tab**:
   - Review the generated XML structure

4. **Save**:
   - Click "Save XML"
   - Save as `Solar_PV_Gen5_technology.xml`

## Tips & Best Practices

1. **Use meaningful names**: Technology names should be unique and descriptive
2. **Realistic costs**: Use current or projected costs for the technology
3. **Efficiency values**: Ensure coefficient values are realistic for the technology type
4. **Share weights**: Start values are typically 0.01-0.1, end values 0.1-0.5
5. **Inputs validation**: Ensure input names match GCAM commodity names (e.g., "electricity", "natural gas", "coal")
6. **Emission factors**: Include only major pollutants; use lifecycle or operational emissions as appropriate
7. **Interpolation choice**: 
   - Use "linear" for gradual, steady growth
   - Use "exponential" for rapidly emerging technologies
   - Use "s-curve" for most realistic market adoption patterns

## Troubleshooting

| Issue | Solution |
|-------|----------|
| "Validation errors:" message | Review the error list at the bottom of the window and correct the indicated fields |
| Cannot save XML | Ensure all required fields are filled and validation passes |
| Unexpected XML format | Verify that input names and other fields match GCAM conventions |
| File not saving | Ensure you have write permissions to the chosen directory |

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
