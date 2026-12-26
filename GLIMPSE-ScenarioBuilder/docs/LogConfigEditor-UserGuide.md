# Log Configurator - User Guide

The **Log Configurator** tool (`LogConfigEditorWidget`) lets you view, search, edit, validate, compare, and save GCAM `log_conf.xml` logger settings from a graphical interface instead of editing raw XML.

## 1) Starting the Tool

### From GLIMPSE-CE ScenarioBuilder
- Click **Tools** → **Additional Tools** → **Log Configurator**.

### Standalone Launcher (JAR)
```powershell
java -jar LogConfigEditor.jar
```

Optional arguments:
```powershell
java -jar LogConfigEditor.jar -options C:\path\to\options_.txt
java -jar LogConfigEditor.jar C:\path\to\log_conf.xml
```

- `-options <file>`: loads ScenarioBuilder options before opening the editor.
- `<log_conf.xml>`: directly opens the specified log configuration file.

Window size and position are persisted between sessions.

## 2) Main Layout

- **Top bar:**
  - Buttons: **Open**, **Revert**, **Compare to Default**, **Open in Text Editor**, **Save**, **Save As**.
  - Status labels: **Loaded file**, **Last saved**, **Status**, **Validation**, and a contextual **Details** button (shown when validation issues exist).
- **Left panel (`Logger list`):**
  - **Search logger name or output file** filter box.
  - Logger entries showing `name [on/off]`, output filename, and `P/M/S` (`printLogWarningLevel` / `minLogWarningLevel` / `minToScreenWarningLevel`). Enabled loggers display in green; disabled loggers display in gray.
  - Global preset buttons (**Set globally:**): **Debug**, **Quiet**, **Default**.
- **Right panel (two tabs):**
  - **Logger Details** — edit the selected logger.
  - **Preview** — read-only **Warnings** and **XML preview** panes.
- **Footer:** **Close** button (prompts for confirmation if there are unsaved changes).

## 3) Logger Details Fields

- **Enable logger**: enables or disables the logger.
  - Unchecking automatically sets `printLogWarningLevel = 0`, `minLogWarningLevel = 6`, and `minToScreenWarningLevel = 6`.
  - Re-checking a logger that was at `6/6` restores its built-in default verbosity levels.
- **Presets** (per-logger): `Debug`, `Quiet`, or `Default` (applies to the selected logger only).
- **Name** / **Type**: read-only identifiers.
- **FileName**: output log file path (relative or absolute).
- **printLogWarningLevel**: whether warning-level labels are printed in log messages.
- **minLogWarningLevel**: minimum severity retained in the log file.
- **minToScreenWarningLevel**: minimum severity printed to the console.
- **Header message**: prefix text attached to log entries (defaults to `{date}:{time}`).

## 4) Global Presets

- **Debug** — targets `main_log`, `solver_log`, `single_market_log`, and `worst_market_log`.
- **Quiet** — targets `single_market_log`, `worst_market_log`, `dependency_finder_log`, `solver-data-log`, and `solver-data-key`.
- **Default** — restores built-in defaults for known loggers.

## 5) Built-In Default Loggers

| Logger | FileName | P | M | S | Header |
|---|---|---:|---:|---:|---|
| `main_log` | `logs/main_log.txt` | 0 | 1 | 2 | `{date}:{time}` |
| `worst_market_log` | `logs/worst_market_log.txt` | 0 | 1 | 6 | `{date}:{time}` |
| `single_market_log` | `logs/single_market_log.txt` | 0 | 1 | 4 | `{date}:{time}` |
| `solver_log` | `logs/solver_log.csv` | 0 | 3 | 4 | `{date}:{time}` |
| `calibration_log` | `logs/calibration_log.txt` | 0 | 1 | 4 | `{date}:{time}` |
| `dependency_finder_log` | `logs/dependency_finder_log.txt` | 0 | 1 | 4 | `{date}:{time}` |
| `parallel-grain-log` | `logs/parallel-grain-log.txt` | 0 | 1 | 4 | `{date}:{time}` |
| `solver-data-log` | `logs/solver-data-log.txt` | 0 | 6 | 6 | `{date}:{time}` |
| `solver-data-key` | `logs/solver-data-key.txt` | 0 | 6 | 6 | `{date}:{time}` |
| `climate-log` | `logs/climate-log.txt` | 0 | 1 | 4 | `{date}:{time}` |
| `target_finder_log` | `logs/target_finder_log.txt` | 0 | 1 | 4 | `{date}:{time}` |

*(All use type `PlainTextLogger`.)*

## 6) Validation & Saving

- Required numeric fields (`printLogWarningLevel`, `minLogWarningLevel`, `minToScreenWarningLevel`) are validated as integers; any issues appear in the **Validation** status and the **Details** dialog.
- **Compare to Default** opens a diff summary comparing current logger settings against the baseline.
- **Open in Text Editor** opens the active file in GLIMPSE's text editor.
- **Revert** reloads from disk after confirmation if unsaved edits exist.
- **Save** / **Save As** writes the updated XML configuration.

## Related Documentation

- `LogConfigEditor-QuickStart.md`
- `LogConfigEditor-DeveloperGuide.md`
- `LogConfigEditor-Implementation-Summary.md`
