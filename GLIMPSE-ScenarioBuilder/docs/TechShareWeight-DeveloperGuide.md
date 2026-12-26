# Tech Share Weight Specifier - Developer Guide

## Architecture & Key Files

- **Widget:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/ShareWeightSpecifierWidget.java`
- **Metadata codec:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/ShareWeightMetadata.java`
- **Menu integration:** `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java` (`Tools` → `Additional Tools` → `Tech Share Weight Specifier`)
- **Component Library edit hook:** `GLIMPSE-ScenarioBuilder/src/gui/PaneComponentLibrary.java`

## UI Structure

- Non-modal `Stage` (`Modality.NONE`) owned by `UtilsDialogs.getPrimaryOwnerWindow()`, allowing interaction with ScenarioBuilder while open.
- Uses `Client.applyPersistedDialogBounds` / `Client.persistDialogBounds` with preference key prefix `share.weight.specifier.widget.window`.
- Root `BorderPane`:
  - **Top:** Title (`Tech Share Weight Specifier (GCAM XML)`), **+/-** expand/collapse button, and summary description.
  - **Center:** `SplitPane` with scrollable form sections on the left (only Section 1 starts expanded) and the live XML preview with `Ctrl+F` search on the right.
  - **Bottom:** Status label, **Save XML...** button, and **Close** button (with dirty-state confirmation).

## Headless API

`ShareWeightSpecifierWidget` exposes static, JavaFX-free helpers for testing and reuse:

- `ShareWeightSpec`: Data container for placement, technology path, regions, years, optional values, interpolation function, overwrite policy, `deleteExisting`, and XML classes.
- `validateSpec(ShareWeightSpec)`: Returns a list of human-readable validation errors.
- `computeExpectedValues(ShareWeightSpec)`: Computes preview `ExpectedValueRow` entries across 5-year model periods from `startYear` through `endYear`.
- `generateXml(ShareWeightSpec)`: Builds a DOM document with the leading `ShareWeightMetadata` comment and returns formatted UTF-8 XML.

## Generated XML Format

```xml
<!--
########## Scenario Component Metadata ##########
#GLIMPSE ShareWeightSpecifierWidget metadata v1
#Scenario component type: Tech Share Weight
...
#################################################
-->
<scenario>
    <world>
        <region name="USA">
            <supplysector name="electricity" nocreate="1">
                <subsector name="solar" nocreate="1">
                    <stub-technology name="PV">
                        <interpolation-rule apply-to="share-weight" delete="1" from-year="2025" to-year="2050">
                            <interpolation-function name="linear"/>
                            <overwrite-policy warn="0">ALWAYS</overwrite-policy>
                        </interpolation-rule>
                        <period year="2025">
                            <share-weight>0.2</share-weight>
                        </period>
                        <period year="2050">
                            <share-weight>1.0</share-weight>
                        </period>
                    </stub-technology>
                </subsector>
            </supplysector>
        </region>
    </world>
</scenario>
```

Nested subsectors separated by `=>` emit `<nesting-subsector name="..." nocreate="1">` wrappers around the leaf `<subsector>` (or `<tranSubsector>` when `technologyClass` is `tranTechnology`).

## Metadata Format (`ShareWeightMetadata`)

- Marker: `#GLIMPSE ShareWeightSpecifierWidget metadata v1`
- Escapes `\`, `\r`, `\n`, `,`, and `--` (for XML comment safety).
- `decode(String xml, List<String> warnings)` returns `null` for plain XML and performs best-effort recovery with warnings for missing, outdated, or invalid entries.
- `PaneComponentLibrary` checks `ShareWeightMetadata.decode(...)` after `NewTechnologyMetadata.decode(...)` and invokes `new ShareWeightSpecifierWidget().showEdit(...)`.
