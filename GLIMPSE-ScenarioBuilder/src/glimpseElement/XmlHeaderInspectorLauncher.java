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
 * and that User is not otherwise prohibited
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
 */
package glimpseElement;

import glimpseUtil.GLIMPSEFiles;
import glimpseUtil.GLIMPSEStyles;
import glimpseUtil.GLIMPSEUtils;
import glimpseUtil.GLIMPSEVariables;
import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.prefs.Preferences;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/**
 * Standalone launcher for the XML header inspector.
 */
public final class XmlHeaderInspectorLauncher extends Application {

    public static final String PREFS_NODE = "glimpseElement.XmlHeaderInspectorLauncher";
    public static final String PREF_KEY_LAST_HEADER_FILE = "lastHeaderFile";

    private final GLIMPSEVariables vars = GLIMPSEVariables.getInstance();
    private final GLIMPSEStyles styles = GLIMPSEStyles.getInstance();
    private final GLIMPSEFiles files = GLIMPSEFiles.getInstance();
    private final GLIMPSEUtils utils = GLIMPSEUtils.getInstance();
    private final Preferences launcherPrefs = Preferences.userRoot().node(PREFS_NODE);

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        try {
            initializeSharedServices();
            if (hasArg(getParameters().getRaw(), "-clearLastHeader")) {
                launcherPrefs.remove(PREF_KEY_LAST_HEADER_FILE);
            }
            LaunchChoice launchChoice = resolveLaunchChoice(getParameters().getRaw());
            if (launchChoice.cancelLaunch) {
                primaryStage.close();
                Platform.exit();
                return;
            }
            new XmlHeaderInspectorWidget().createAndShow(launchChoice.initialFile, launchChoice.promptForFileIfMissing);
        } catch (Throwable t) {
            System.err.println("Unable to start XML header inspector.");
            t.printStackTrace();
            primaryStage.close();
            javafx.application.Platform.exit();
        }
    }

    private void initializeSharedServices() {
        vars.init(utils, vars, styles, files);
        files.init(utils, vars, styles, files);
        utils.init(utils, vars, styles, files);

        String optionsFile = resolveOptionsFilename(getParameters().getRaw());
        if (optionsFile != null && !optionsFile.trim().isEmpty()) {
            vars.loadOptions(optionsFile.trim());
        }
    }

    private boolean hasArg(List<String> rawArgs, String target) {
        if (rawArgs == null || rawArgs.isEmpty() || target == null || target.trim().isEmpty()) {
            return false;
        }
        for (String arg : rawArgs) {
            if (arg != null && target.equalsIgnoreCase(arg.trim())) {
                return true;
            }
        }
        return false;
    }

    private String resolveOptionsFilename(List<String> rawArgs) {
        if (rawArgs == null || rawArgs.isEmpty()) {
            return null;
        }
        for (int i = 0; i < rawArgs.size(); i++) {
            String arg = rawArgs.get(i);
            if (arg == null) {
                continue;
            }
            String trimmed = arg.trim();
            if (trimmed.equalsIgnoreCase("-options") && i + 1 < rawArgs.size()) {
                return rawArgs.get(i + 1);
            }
        }
        return null;
    }

    private File resolveRequestedHeaderFile(List<String> rawArgs) {
        if (rawArgs == null || rawArgs.isEmpty()) {
            return null;
        }
        for (int i = 0; i < rawArgs.size(); i++) {
            String arg = rawArgs.get(i);
            if (arg == null) {
                continue;
            }
            String trimmed = arg.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.equalsIgnoreCase("-options")) {
                i++;
                continue;
            }
            if (trimmed.startsWith("-")) {
                continue;
            }

            File candidate = new File(trimmed);
            if (candidate.isFile()) {
                return candidate;
            }
        }
        return null;
    }

    private LaunchChoice resolveLaunchChoice(List<String> rawArgs) {
        File requested = resolveRequestedHeaderFile(rawArgs);
        if (requested != null) {
            return new LaunchChoice(requested, false, false);
        }

        File remembered = resolveRememberedHeaderFile();
        if (remembered == null) {
            return new LaunchChoice(null, true, false);
        }

        return promptHowToStart(remembered);
    }

    private File resolveRememberedHeaderFile() {
        String rememberedPath = launcherPrefs.get(PREF_KEY_LAST_HEADER_FILE, "");
        if (rememberedPath == null || rememberedPath.trim().isEmpty()) {
            return null;
        }

        File remembered = new File(rememberedPath.trim());
        if (remembered.isFile()) {
            return remembered;
        }

        launcherPrefs.remove(PREF_KEY_LAST_HEADER_FILE);
        return null;
    }

    private LaunchChoice promptHowToStart(File remembered) {
        ButtonType openLastButton = new ButtonType("Open Last");
        ButtonType chooseNewButton = new ButtonType("Find New...");
        ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert ask = new Alert(AlertType.CONFIRMATION,
                "Last header file:\n" + remembered.getAbsolutePath() + "\n\n"
                        + "Would you like to open this file or choose a new one?",
                openLastButton,
                chooseNewButton,
                cancelButton);
        ask.setTitle("XML Header Inspector");
        ask.setHeaderText("Choose startup file");

        Optional<ButtonType> result = ask.showAndWait();
        if (result.isPresent() && result.get() == openLastButton) {
            return new LaunchChoice(remembered, false, false);
        }
        if (result.isPresent() && result.get() == chooseNewButton) {
            return new LaunchChoice(null, true, false);
        }
        return new LaunchChoice(null, false, true);
    }

    private static final class LaunchChoice {
        private final File initialFile;
        private final boolean promptForFileIfMissing;
        private final boolean cancelLaunch;

        private LaunchChoice(File initialFile, boolean promptForFileIfMissing, boolean cancelLaunch) {
            this.initialFile = initialFile;
            this.promptForFileIfMissing = promptForFileIfMissing;
            this.cancelLaunch = cancelLaunch;
        }
    }
}