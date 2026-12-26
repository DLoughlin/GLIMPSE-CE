# Log Configurator - Quick Start Guide

## Launch

- **From ScenarioBuilder:** **Tools** → **Additional Tools** → **Log Configurator**
- **Standalone JAR:**
  ```powershell
  java -jar LogConfigEditor.jar
  ```
  Optional arguments: `-options <options_.txt>` or `<log_conf.xml>` to open directly.

## Basic Workflow

1. **Open** a GCAM `log_conf.xml` file (if not already loaded).
2. Filter loggers using **Search logger name or output file** on the left, then select a logger.
3. On the **Logger Details** tab:
   - Toggle **Enable logger** (disabling sets `P/M/S` to `0/6/6`).
   - Optionally pick a per-logger **Presets** value (`Debug`, `Quiet`, `Default`).
   - Edit **FileName**, `printLogWarningLevel`, `minLogWarningLevel`, `minToScreenWarningLevel`, or header prefix text.
4. Or use the **Set globally:** buttons under the logger list:
   - **Debug** — enables verbose diagnostics on `main_log`, `solver_log`, `single_market_log`, and `worst_market_log`.
   - **Quiet** — reduces output on `single_market_log`, `worst_market_log`, `dependency_finder_log`, `solver-data-log`, and `solver-data-key`.
   - **Default** — restores built-in GCAM defaults across loggers.
5. Check the **Preview** tab for **Warnings** and the generated **XML preview**.
6. Click **Save** or **Save As**.

## Handy Controls

- **Compare to Default** — view differences from the baseline/loaded state.
- **Open in Text Editor** — inspect the underlying file directly.
- **Revert** — reload from disk (confirms if there are unsaved changes).
- **Details** — appears next to the validation status when issues are detected.

## More Details

- `LogConfigEditor-UserGuide.md`
- `LogConfigEditor-DeveloperGuide.md`
- `LogConfigEditor-Implementation-Summary.md`
