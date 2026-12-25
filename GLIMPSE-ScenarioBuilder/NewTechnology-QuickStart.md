# Specify New Technology - Quick Start Guide

## 🚀 Launch in 30 Seconds

1. **Open GLIMPSE-CE** ScenarioBuilder
2. Click: **Tools** → **Specify New Technology**
3. Fill in the form on the left (Placement, Sector/Subsector, Tech Name, Energy Inputs, Costs table, Share Weight, optional Emissions table)
   - Both **Costs** (`Year, Cost`) and **Emission Factors** (`Year, Pollutant, Value`) tables support **Ctrl+V** paste from Excel/CSV and double-click inline editing.
4. Select regions in the **middle Regions tree** (includes Presets dropdown):
   - In **Global Tech Database** mode, checked regions get `<stub-technology>` pointers (optional).
   - In **Selected Regions (full definition)** mode, checked regions each get a full `<technology>` definition (at least 1 required).
5. Watch the live GCAM 9.1 XML preview on the right
6. Click: **Save XML...**

## 📋 Minimum Required Inputs

To create a valid technology, you MUST fill in:

| Field | Example | Notes |
|-------|---------|-------|
| Technology Name | `Gas CC - New` | Will be used in filename |
| Technology Type | `Conversion` or `End-Use` | Required dropdown |
| Primary Output | `electricity` | What does it produce? |
| Cost per Unit Output | `85.5` | Must be a number |
| Coefficient | `0.45` | Efficiency/conversion factor |
| Start Year | `2020` | Integer year |
| Start Value | `0.1` | Share weight (0-1 range) |
| End Year | `2050` | Integer year |
| Interpolation | `linear` | Growth pattern |
| Inputs | `natural gas`, `coal` | Add at least 1 |

## 🎯 50-Second Example: Create a Wind Turbine

**Step 1**: Fill Basic Information tab
```
Technology Name:        Wind Turbine - Gen 5
Technology Type:        Conversion
Primary Output:         electricity
Cost per Unit Output:   55.0
Coefficient:            0.35
Start Year:             2020
Start Value:            0.05
End Year:               2050
End Value:              [leave blank]
Interpolation Function: s-curve
Vintaged Technology:    ☑ (checked)
```

**Step 2**: Fill Advanced tab
```
Add Inputs:
  - wind
```

**Step 3**: Click "Save XML"
```
Suggested filename: Wind_Turbine_Gen_5_technology.xml
Choose location → Save
```

✅ **Done!** Your technology XML is created.

## 🔍 Field Guide (Quick Reference)

### Technology Type
- **Conversion**: Power plants, refineries, hydrogen plants (convert fuel → product)
- **End-Use**: Appliances, vehicles, heating systems (use fuel → service)

### Coefficient
- **Power plant**: 0.3-0.5 (efficiency)
- **Heat pump**: 2.0-4.0 (coefficient of performance)
- **Vehicle**: 0.8-1.0 (conversion efficiency)

### Share Weight Values
- **Starting value**: 0.01 to 0.1 (early adoption)
- **Ending value**: 0.1 to 0.5 (mature technology)
- **Leave end value blank**: Auto-interpolates between start and end years

### Interpolation Function
- **linear**: 📈 Steady, predictable growth
- **exponential**: 📊 Rapid acceleration
- **s-curve**: ⌈⌉ Realistic market adoption (slow → fast → slow)

### Common Inputs (Fuel Types)
```
Natural gas               Coal                  Electricity
Biomass                   Nuclear               Wind
Solar                     Hydrogen              Oil
Refined liquids           Geothermal            Diesel
Gasoline                  Corn Ethanol          etc.
```

## ⚡ Common Technologies to Create

### 🔌 Electricity Sector
```json
{
  "Wind Offshore": "wind, 0.45, $80/MWh, s-curve growth",
  "Solar PV Gen5": "solar, 0.22, $35/MWh, exponential",
  "Nuclear Advanced": "uranium, 0.33, $120/MWh, linear",
  "Geothermal": "geothermal, 0.75, $95/MWh, linear"
}
```

### 🚗 Transportation Sector
```json
{
  "EV Sedan Gen6": "electricity, 0.85, $200/kWh battery, s-curve",
  "H2 Fuel Cell": "hydrogen, 0.60, $150/kWh, exponential",
  "SAF Jet": "advanced biofuel, 0.90, $3/gallon, linear"
}
```

### 🏠 Buildings Sector
```json
{
  "Heat Pump Premium": "electricity, 3.5, $5000/home, s-curve",
  "Ground Source HP": "electricity, 4.0, $8000/home, linear",
  "Solar Thermal": "solar, 0.80, $3000/home, exponential"
}
```

## 🎨 Tips for Better Results

✅ **DO**:
- Use realistic technology names
- Research actual cost/efficiency data
- Use s-curve for most realistic market adoption
- Include major pollutant emissions if applicable
- Test with small share weights first (0.01-0.1)

❌ **DON'T**:
- Use empty fields for required parameters
- Use unrealistic efficiency values (>1.0 for conversion, >5 for heat pumps)
- Mix different technology types in one file
- Forget to add at least one input
- Save without reviewing XML preview

## 🆘 If Something Goes Wrong

| Error | Fix |
|-------|-----|
| "Validation errors" in red | Check status bar for specific errors |
| Cannot find file after save | File browser should still be open; check that location |
| XML looks wrong in preview | Edit fields and click "Generate XML" button again |
| Numbers not accepted | Remove letters/symbols, use only 0-9 and decimal point |
| Inputs not saving | Click "Add Input" button; must see it in list |

## 📚 Need More Details?

- **Full User Guide**: `NewTechnology-UserGuide.md`
- **Technical Details**: `NewTechnology-DeveloperGuide.md`
- **Implementation Info**: `NewTechnology-Implementation-Summary.md`

## 🎓 Next Steps After Creating XML

1. **Locate your XML file** (wherever you saved it)
2. **Place in GCAM model**:
   ```
   GCAM-Model/gcam-v8.2/input/gcamdata/xml/
   ```
3. **Update GCAM configuration** to include the file
4. **Run GCAM** with your new technology
5. **Use GLIMPSE-CE** to run scenarios with it

## 🚀 That's It!

You now have a custom GCAM technology. For more advanced features (multiple cost curves, regional parameters, etc.), refer to full documentation or consult GCAM model team.

---

**Happy technology creation!** 🎉
