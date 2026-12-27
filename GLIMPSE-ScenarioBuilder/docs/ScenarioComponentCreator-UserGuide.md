# New Scenario Component Creator - User Guide

## Overview

The **New Scenario Component Creator** (`ScenarioComponentCreatorDialog`) is GLIMPSE-CE ScenarioBuilder's tabbed wizard for building and editing policy and scenario-component files (`.csv` policy input tables and `.txt` XML lists) for the **Scenario Component Library**.

## Opening the Dialog

- **Create a new component:** Click the **New** (`+`) button in the **Component Library** pane.
- **Edit an existing component:** Select a component in the **Component Library** pane and click **Edit** (or double-click).
  - `.csv` and `.txt` components with recognizable metadata open directly to their matching tab with saved settings loaded.
  - Legacy `Fixed Demand` components automatically open in the **Modify Demand** tab.
  - XML components created with **New Technology Specifier** or **Tech Share Weight Specifier** open in their respective specialized dialogs instead.

The dialog opens non-modally (`Modality.NONE`), so you can return to the main ScenarioBuilder window to inspect scenarios or components while editing.

## Available Tabs

The tabs appear in the following order:

| Tab | Purpose |
| --- | --- |
| **Pollutant Tax/Cap** | Specify emissions taxes or caps by pollutant, region, and year. |
| **Market Share** | Define market-share constraints or flex-share policies (also opens legacy `Flex Share` components). |
| **Tech Bound** | Set upper/lower deployment or activity bounds on technologies. |
| **Tech Tax/Subsidy** | Apply taxes or subsidies to specific technologies. |
| **CAFE Std** | Configure vehicle efficiency / CAFE-style standards. |
| **Tech Param** | Override technology parameters (e.g., costs, efficiencies, share-weight interpolation parameters). |
| **Fuel Price Adj** | Apply price adjustments to fuels. |
| **Modify Demand** | Modify or fix sector demands (also opens legacy `Fixed Demand` components). |
| **Tech Avail** | Control technology availability years by region and technology. |
| **XML List** | Assemble an ordered list of XML add-on files saved as a `.txt` component (`xmllist`). |

## Saving Components

1. Select the desired tab and configure its settings.
2. Click **Save** at the bottom of the dialog.
   - The tab generates its component content on a background thread while updating the **Progress Bar**.
   - A Save dialog opens defaulting to the Scenario Component Library directory:
     - **XML List** components are saved as `*.txt`.
     - All other tabs are saved as `*.csv`.
3. Once saved, the file is automatically added to (or updated in) the **Component Library** table.
4. Click **Close** to dismiss the dialog; window size and position are remembered across sessions.

## Tips

- Because the dialog is non-modal, you can check other Component Library items or scenario definitions without closing your work.
- If a save is cancelled or fails, the dialog displays a warning message, resets the tab's buffered content and progress bar, and re-enables **Save**.
- Use **Tools** → **Additional Tools** → **New Technology Specifier** or **Tech Share Weight Specifier** when you want to build standalone GCAM XML add-on files directly.
