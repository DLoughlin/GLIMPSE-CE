# New Scenario Component Creator - Developer Guide

## Architecture & Key Files

- **Dialog controller:** `GLIMPSE-ScenarioBuilder/src/gui/ScenarioComponentCreatorDialog.java`
- **Caller / library integration:** `GLIMPSE-ScenarioBuilder/src/gui/PaneComponentLibrary.java`
- **Base tab interface/class:** `GLIMPSE-ScenarioBuilder/src/glimpseElement/PolicyTab.java`
- **Tab implementations (`glimpseElement/`):**
  - `TabPollutantTaxCap` (`"Pollutant Tax/Cap"`)
  - `TabMarketShare` (`"Market Share"`, legacy alias `"Flex Share"`)
  - `TabTechBound` (`"Tech Bound"`)
  - `TabTechTax` (`"Tech Tax/Subsidy"`)
  - `TabCafeStd` (`"CAFE Std"`)
  - `TabTechParam` (`"Tech Param"`)
  - `TabFuelPriceAdj` (`"Fuel Price Adj"`)
  - `TabModifyDemand` (`"Modify Demand"`, legacy alias `"Fixed Demand"`)
  - `TabTechAvailable` (`"Tech Avail"`)
  - `TabXMLList` (`"XML List"`)

## Entry Points

- `new ScenarioComponentCreatorDialog(Runnable onSaveSuccess)`
- `showNew(Stage ownerStage)` — opens with no preselected tab or loaded content.
- `showEdit(Stage ownerStage, String whichTab, ArrayList<String> contentToLoad)` — preselects the matching tab and calls `PolicyTab.loadContent(...)`.

`PaneComponentLibrary` handles routing when editing a component:
- `.xml` files are first checked with `NewTechnologyMetadata.decode(...)`, then `ShareWeightMetadata.decode(...)`.
- Remaining `.xml` files extract leading metadata comment lines and route to `ScenarioComponentCreatorDialog.showEdit(...)` if a tab type is found, or fall back to the XML editor.
- `.csv` / `.txt` files check for the `xmllist` keyword or metadata tab type and call `showEdit(...)`.

## Lifecycle, Modality & Persistence

- **Modality:** Non-modal (`Modality.NONE`) owned by `mainStage` (or `UtilsDialogs.getPrimaryOwnerWindow()`).
- **Styling & Font Scaling:** Applies `CSSResourceManager.getModernCssUrl()` and registers the scene via `Client.registerSceneForRuntimeFontSize(scene)`.
- **Bounds Persistence:** Restores size/position with `Client.applyScenarioComponentCreatorStageBounds(...)` (session fallback `1190 × 750`, min `500 × 400`) and persists on close via `Client.persistScenarioComponentCreatorStageBounds(...)`. Centers relative to owner if no saved location exists.
- **Tech-Bounds Cache:** Lazily calls `files.ensureTechBoundFileContentLoaded()` on open and clears the cache via `files.clearTechBoundFileContentCache()` in `cleanupOnClose()`.

## Async Save Workflow

1. Clicking **Save** guards against duplicate clicks with `saveInProgress` (`AtomicBoolean`) and `saveThread.isAlive()`.
2. Disables the **Save** button and binds the dialog `ProgressBar` to `currentTab.getProgressBar().progressProperty()`.
3. Runs `currentTab.saveScenarioComponent()` on a daemon `Thread` via a JavaFX `Task<Integer>`.
4. On success (`Platform.runLater`), `saveComponentFile(PolicyTab)` chooses `*.txt` if content contains `xmllist`, otherwise `*.csv`, prompts via `FileChooserPlus.showSaveDialog(...)` in `vars.getScenarioComponentsDir()`, and writes either the in-memory string or moves `GLIMPSE-Data/temp/temp_policy_file.txt`.
5. Updates `ComponentLibraryTable.addOrUpdateFiles(...)`, invokes `onSaveSuccess`, and resets tab buffers and progress bar.
6. On cancel or failure, resets buffers/progress, shows a warning dialog, and re-enables **Save**.
7. `cleanupOnClose()` cancels any active `saveTask`, interrupts `saveThread`, persists bounds, hides the stage, and clears the tech-bound cache.

## Legacy Compatibility Notes

- `getTabByName(String)` maps `"Flex Share"` → `TabMarketShare` and `"Fixed Demand"` → `TabModifyDemand`.
- `selectTabAndLoadContent(...)` calls `((TabMarketShare) policyTab).setEditing(true)` when restoring a `TabMarketShare` component to suppress new-component notices.
