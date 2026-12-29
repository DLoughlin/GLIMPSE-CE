# GLIMPSE-CE Copilot Instructions

## Building / Compiling `GLIMPSE-ScenarioBuilder`

The JDK in this environment does **not** bundle JavaFX. Do not run plain `javac` without specifying the JavaFX 21.0.4 jars located in `GLIMPSE-ScenarioBuilder/libs/javafx-21/`.

- **Windows jars:** `GLIMPSE-ScenarioBuilder/libs/javafx-21/win/`
  - `javafx-base-21.0.4-win.jar`
  - `javafx-controls-21.0.4-win.jar`
  - `javafx-fxml-21.0.4-win.jar`
  - `javafx-graphics-21.0.4-win.jar`
- **Other platforms:** sibling directories `linux/`, `mac/`, and `mac-aarch64/` under `GLIMPSE-ScenarioBuilder/libs/javafx-21/`.
- **Additional libraries:** `GLIMPSE-ScenarioBuilder/libs/` (`controlsfx-11.2.1.jar`, `CSVToXML.jar`, `java-diff-utils-4.0.jar`, `rocket-table.jar`).

### Example `javac` command (PowerShell)

```powershell
$sb = "C:\Users\danlo\git\GLIMPSE-CE\GLIMPSE-ScenarioBuilder"
$cp = "$sb\bin;$sb\libs\*;$sb\libs\javafx-21\win\*"
javac -cp $cp -d "$sb\bin" "$sb\src\gui\PaneCreateScenario.java"
```

When modifying CSS or resource files under `GLIMPSE-ScenarioBuilder/src/resources/`, remember to sync them to `GLIMPSE-ScenarioBuilder/bin/resources/` if running from `bin`.
