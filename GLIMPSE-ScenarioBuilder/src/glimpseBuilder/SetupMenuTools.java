/*
* LEGAL NOTICE
* This computer software was prepared by US EPA.
* THE GOVERNMENT MAKES NO WARRANTY, EXPRESS OR IMPLIED, OR ASSUMES ANY
* LIABILITY FOR THE USE OF THIS SOFTWARE. This notice including this
* sentence must appear on any copies of this computer software.
* 
* EXPORT CONTROL
* User agrees that the Software will not be shipped, transferred or
* exported into any country or used in any manner prohibited by the
* United States Export Administration Act or any other applicable
* export laws, restrictions or regulations (collectively the "Export Laws").
* Export of the Software may require some form of license or other
* authority from the U.S. Government, and failure to obtain such
* export control license may result in criminal liability under
* U.S. laws. In addition, if the Software is identified as export controlled
* items under the Export Laws, User represents and warrants that User
* is not a citizen, or otherwise located within, an embargoed nation
* (including without limitation Iran, Syria, Sudan, Cuba, and North Korea)
*     and that User is not otherwise prohibited
* under the Export Laws from receiving the Software.
*
* SUPPORT
* GLIMPSE-CE is a derivative of the open-source USEPA GLIMPSE software.
* For the GLIMPSE project, GCAM development, data processing, and support for 
* policy implementations has been led by Dr. Steven J. Smith of PNNL, via Interagency 
* Agreements 89-92423101 and 89-92549601. Contributors from PNNL include 
* Maridee Weber, Catherine Ledna, Gokul Iyer, Page Kyle, Marshall Wise, Matthew 
* Binsted, and Pralit Patel. 
* The lead GLIMPSE & GLIMPSE- CE developer is Dr. Dan Loughlin (formerly USEPA). 
* Contributors include Tai Wu (USEPA), Farid Alborzi (ORISE), and Aaron Parks and 
* Yadong Xu of ARA through the EPA Environmental Modeling and Visualization 
* Laboratory contract.  
* 
*/
package glimpseBuilder;

import glimpseElement.ConversionFactorsWidget;
import glimpseElement.CsvToXmlWidget;
import glimpseElement.LogConfigEditorWidget;
import glimpseElement.NewTechnologyWidget;
import glimpseElement.ShareWeightSpecifierWidget;
import glimpseElement.TargetFinderSetupWidget;
import glimpseElement.XmlHeaderInspectorWidget;
import glimpseUtil.GLIMPSEFiles;
import glimpseUtil.GLIMPSEUtils;
import glimpseUtil.GLIMPSEVariables;
import glimpseUtil.UtilsDialogs;
import gui.Client;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.layout.VBox;

/**
 * Manages the setup of the "Tools" menu in the GLIMPSE application.
 */
public final class SetupMenuTools {

    private final GLIMPSEVariables vars = GLIMPSEVariables.getInstance();
    private final GLIMPSEUtils utils = GLIMPSEUtils.getInstance();
    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();

    public void setup(Menu menuTools) {
        Menu menuAdditionalTools = new Menu("Additional Tools");
        
        // --- Main Tools ---
        menuTools.getItems().addAll(
            createMenuItem("Check Installation", () -> utils.displayStringWithActions(
                vars.examineGLIMPSESetup(), "Analysis of GLIMPSE setup", "glimpse_setup_analysis.txt")),
            createMenuItem("Archive Scenario", () -> Client.buttonArchiveScenario.fire()),
            createMenuItem("Fix Lost Handle", () -> {
                utils.fixLostHandle();
                Client.buttonRefreshScenarioStatus.fire();
            }),
            new SeparatorMenuItem(),
            createMenuItem("Browse Trash", () -> files.openFileExplorer(vars.getTrashDir())),
            createMenuItem("Empty Trash", this::emptyTrashAction),
            createMenuItem("Cleanup Saved Files", this::cleanupSavedFilesAction),
            new SeparatorMenuItem(),
            createMenuItem("Stop ModelInterface Jobs", () -> {
                try {
                    if (Client.modelInterfaceExecutionThread != null) {
                        String summary = Client.modelInterfaceExecutionThread.stopAllSpawnedProcessesAndClearQueue();
                        System.out.println(summary);
                    }
                } catch (Throwable t) {
                    System.err.println("Error stopping ModelInterface jobs: " + t);
                }
            }),
            new SeparatorMenuItem()
        );

        // --- Additional Tools Submenu ---
        menuAdditionalTools.getItems().addAll(
            createMenuItem("New Technology Specifier", () -> new NewTechnologyWidget().createAndShow()),
            createMenuItem("Tech Share Weight Specifier", () -> new ShareWeightSpecifierWidget().createAndShow()),
            createMenuItem("XML Header Inspector", () -> new XmlHeaderInspectorWidget().createAndShow()),
            createMenuItem("Log Configurator", () -> new LogConfigEditorWidget().createAndShow()),
            createMenuItem("Target Finder Setup", () -> new TargetFinderSetupWidget().createAndShow()),
            new SeparatorMenuItem(),
            createMenuItem("CSV to XML Tool", () -> new CsvToXmlWidget().createAndShow()),
            createMenuItem("GCAM Conversion Factors", () -> new ConversionFactorsWidget().createAndShow())
        );
        
        menuTools.getItems().add(menuAdditionalTools);
    }

    private void cleanupSavedFilesAction() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Cleanup Saved Files");
        dialog.setHeaderText("Select the items to clean up:");
        UtilsDialogs.initDialogOwner(dialog);

        ButtonType cleanupButtonType = new ButtonType("Clean Up", ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(cleanupButtonType, ButtonType.CANCEL);

        CheckBox cbDebug = new CheckBox("Debug files (moved to trash)");
        cbDebug.setSelected(true);
        CheckBox cbSolverLogs = new CheckBox("Solver Logs (moved to trash)");
        cbSolverLogs.setSelected(true);
        CheckBox cbWorstMarketLogs = new CheckBox("Worst Market Logs (moved to trash)");
        cbWorstMarketLogs.setSelected(true);
        CheckBox cbCalibrationLogs = new CheckBox("Calibration Logs (moved to trash)");
        cbCalibrationLogs.setSelected(true);
        CheckBox cbFailureLog = new CheckBox("GCAM Failure Log (deleted)");
        cbFailureLog.setSelected(true);
        CheckBox cbPriorSessionLog = new CheckBox("Prior Session Log (deleted)");
        cbPriorSessionLog.setSelected(true);
        CheckBox cbEmptyTrash = new CheckBox("Empty Trash (permanently deleted)");
        cbEmptyTrash.setSelected(true);

        Label scenarioLabel = new Label("Saved files in scenario folders:");
        scenarioLabel.setStyle("-fx-font-weight: bold;");
        Label appLogLabel = new Label("GLIMPSE logs:");
        appLogLabel.setStyle("-fx-font-weight: bold;");
        Label trashLabel = new Label("Trash:");
        trashLabel.setStyle("-fx-font-weight: bold;");

        VBox content = new VBox(8,
            scenarioLabel,
            cbDebug,
            cbSolverLogs,
            cbWorstMarketLogs,
            cbCalibrationLogs,
            new Separator(),
            appLogLabel,
            cbFailureLog,
            cbPriorSessionLog,
            new Separator(),
            trashLabel,
            cbEmptyTrash
        );
        content.setPadding(new Insets(10, 12, 6, 12));
        dialog.getDialogPane().setContent(content);
        UtilsDialogs.applyDialogTheme(dialog);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != cleanupButtonType) {
            return;
        }

        boolean cleanDebug = cbDebug.isSelected();
        boolean cleanSolver = cbSolverLogs.isSelected();
        boolean cleanWorstMarket = cbWorstMarketLogs.isSelected();
        boolean cleanCalibration = cbCalibrationLogs.isSelected();
        boolean cleanFailureLog = cbFailureLog.isSelected();
        boolean cleanPriorLog = cbPriorSessionLog.isSelected();
        boolean cleanTrash = cbEmptyTrash.isSelected();

        if (!cleanDebug && !cleanSolver && !cleanWorstMarket && !cleanCalibration
                && !cleanFailureLog && !cleanPriorLog && !cleanTrash) {
            utils.warningMessage("No cleanup options were selected.");
            return;
        }

        List<String> summary = new ArrayList<>();

        if (cleanDebug || cleanSolver || cleanWorstMarket || cleanCalibration) {
            int trashedCount = trashScenarioSavedFiles(cleanDebug, cleanSolver, cleanWorstMarket, cleanCalibration);
            summary.add("Scenario files moved to trash: " + trashedCount);
        }

        if (cleanFailureLog) {
            Path failureLog = Paths.get(vars.getGlimpseLogDir(), "failures", "gcam_failures.log");
            boolean deleted = deleteFileQuietly(failureLog);
            summary.add("GCAM Failure Log: " + (deleted ? "deleted" : "not found or could not delete"));
        }

        if (cleanPriorLog) {
            Path priorLog = Paths.get(vars.getGlimpseLogDir(), "glimpse_log_prior.txt");
            boolean deleted = deleteFileQuietly(priorLog);
            summary.add("Prior Session Log: " + (deleted ? "deleted" : "not found or could not delete"));
        }

        if (cleanTrash) {
            int failed = emptyTrashContents();
            summary.add(failed == 0
                ? "Trash emptied."
                : "Trash emptied (skipped " + failed + " item(s)).");
        }

        Alert info = new Alert(AlertType.INFORMATION, String.join("\n", summary), ButtonType.OK);
        UtilsDialogs.initDialogOwner(info);
        UtilsDialogs.applyDialogTheme(info);
        info.setTitle("Cleanup Complete");
        info.setHeaderText("Cleanup summary");
        info.showAndWait();
    }

    private int trashScenarioSavedFiles(boolean debug, boolean solverLogs, boolean worstMarketLogs, boolean calibrationLogs) {
        int[] count = { 0 };
        File[] scenarioSubFolders = new File(vars.getScenarioDir()).listFiles(File::isDirectory);
        if (scenarioSubFolders == null) {
            return 0;
        }

        Arrays.stream(scenarioSubFolders).forEach(folder -> {
            File[] contents = folder.listFiles(File::isFile);
            if (contents == null) {
                return;
            }
            Arrays.stream(contents)
                .filter(file -> {
                    String name = file.getName();
                    return (debug && name.contains("debug"))
                        || (solverLogs && name.contains("solver_log"))
                        || (worstMarketLogs && name.contains("worst_market_log"))
                        || (calibrationLogs && name.contains("calibration_log"));
                })
                .forEach(file -> {
                    files.trash(file);
                    count[0]++;
                });
        });
        return count[0];
    }

    private boolean deleteFileQuietly(Path path) {
        try {
            return Files.deleteIfExists(path);
        } catch (IOException ex) {
            System.err.println("Could not delete " + path + ": " + ex.getMessage());
            return false;
        }
    }

    private void emptyTrashAction() {
        if (confirmDeleteTrash()) {
            emptyTrashContents();
        }
    }

    private int emptyTrashContents() {
        System.out.println("Attempting to delete files from trash: " + vars.getTrashDir());
        Path trashPath = new File(vars.getTrashDir()).toPath();
        List<Path> failedDeletes = new ArrayList<>();
        try {
            Files.createDirectories(trashPath);
            try (Stream<Path> paths = Files.walk(trashPath)) {
                paths
                    .filter(path -> !path.equals(trashPath))
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ex) {
                            failedDeletes.add(path);
                        }
                    });
            }
            if (!failedDeletes.isEmpty()) {
                System.err.println("Trash cleanup skipped " + failedDeletes.size() + " item(s). First failure: " + failedDeletes.get(0));
            }
        } catch (IOException e) {
            System.err.println("Error while deleting trash contents: " + e.getMessage());
        }
        return failedDeletes.size();
    }

    private boolean confirmDeleteTrash() {
        Alert alert = new Alert(AlertType.CONFIRMATION, "This will permanently delete all items from the trash folder.", ButtonType.OK, ButtonType.CANCEL);
        UtilsDialogs.initDialogOwner(alert);
        UtilsDialogs.applyDialogTheme(alert);
        alert.setTitle("Confirmation Dialog");
        alert.setHeaderText("Permanently delete all items from trash?");
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private MenuItem createMenuItem(String title, Runnable action) {
        MenuItem menuItem = new MenuItem(title);
        menuItem.setOnAction(e -> action.run());
        return menuItem;
    }
}