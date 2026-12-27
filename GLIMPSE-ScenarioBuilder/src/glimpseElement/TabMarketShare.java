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

package glimpseElement;

import java.io.BufferedWriter;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.controlsfx.control.CheckComboBox;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/**
 * TabMarketShare is a GUI tab that provides the UI and logic for creating,
 * editing, validating, and saving market-share style policies used by GLIMPSE.
 * <p>
 * This class encapsulates the JavaFX widgets (ComboBoxes, CheckComboBoxes,
 * TextFields, tables, and region tree) and contains the export logic that
 * converts user selections into the CSV input tables consumed by GLIMPSE.
 * <p>
 * Notes:
 * - This class is intended to be used only on the JavaFX Application Thread.
 * - All file-writing and I/O performed by this class delegates to helper
 *   utilities (files, utils, vars) that live elsewhere in the project.
 *
 * @author GLIMPSE Team
 * @since 1.0
 */
public class TabMarketShare extends PolicyTab implements Runnable {
    // === Constants for UI text and options ===
	// Quick global switch for transport market-share scaling experiments.
	private static final boolean ENABLE_TRN_MARKET_SHARE_SCALING = true;
    private static final double MIN_WIDTH = 175;
    private static final String SELECT_ONE = "Select One";
    private static final String[] POLICY_TYPE_OPTIONS = { "All","Renewable Portfolio Standard (RPS)",
            "Clean Energy Standard (CES)", "EV passenger cars (LDV-EV-Car)","EV passenger trucks (LDV-EV-Truck)","EV passenger cars and trucks (LDV-EV)", "EV passenger cars trucks and MCs (LDV-EV-All)",
            "EV freight light truck (HDV-Lt)", "EV freight medium truck (HDV-Med)", "EV freight heavy truck (HDV-Hvy)", 
            "EV freight all trucks (HDV-EV)","LED lights (LED)", "Heat pumps (HP)", "Biofuels (BioF)", "Other (OTH)", 
            "Sector:EGU (EGU)", "Sector:Industry (IND)", "Sector:Industry-fuels (Fuels)","Sector:Buildings (BLD)", 
            "Sector:Trn-Onroad (Onroad)", "Sector:Trn-ALM (ALM)", "Sector:Other (OTH)" };
    private static final String[] APPLIED_TO_OPTIONS = { "All Stock", "Sales" };
    private static final String[] CONSTRAINT_OPTIONS = { "Lower", "Upper", "Fixed" };
    private static final String[] TREATMENT_OPTIONS = { "Each Selected Region", "Across Selected Regions" };
    private static final String[] MODIFICATION_TYPE_OPTIONS = { "Initial and Final %", "Initial w/% Growth/yr",
             "Initial w/% Growth/pd", "Initial w/Delta/yr", "Initial w/Delta/pd" };
 	private static final String SELECT_ONE_OR_MORE = "Select One or More";
 	private final PauseTransition filterUpdateDelay = createFilterUpdateDelay(this::setupCheckComboBoxes);

    // === Labels and Controls ===
    private final Label labelSubsetFilter = createLabel("Subset Filter:", LABEL_WIDTH);
    private final TextField textFieldSubsetFilter = createTextField();
    private final Label labelSupersetFilter = createLabel("Superset Filter:", LABEL_WIDTH);
    private final TextField textFieldSupersetFilter = createTextField();
    private final Label labelPolicyType = createLabel("Type?", LABEL_WIDTH);
    private final ComboBox<String> comboBoxPolicyType = createComboBoxString();
    private final Label labelSubset = createLabel("Subset: ", LABEL_WIDTH);
    private final CheckComboBox<String> checkComboBoxSubset = createCheckComboBox();
    private final Label labelSuperset = createLabel("Superset: ", LABEL_WIDTH);
    private final CheckComboBox<String> checkComboBoxSuperset = createCheckComboBox();
    private final Label labelAppliedTo = createLabel("Applied to: ", LABEL_WIDTH);
    private final ComboBox<String> comboBoxAppliedTo = createComboBoxString();
    private final Label labelConstraint = createLabel("Constraint: ", LABEL_WIDTH);
    private final ComboBox<String> comboBoxConstraint = createComboBoxString();
    private final Label labelTreatment = createLabel("Treatment: ", LABEL_WIDTH);
    private final ComboBox<String> comboBoxTreatment = createComboBoxString();
    private final HBox hBoxAutoUnique = new HBox(8);

    // === Constants for Metadata ===
    private static final String METADATA_HEADER = "########## Scenario Component Metadata ##########";
    private static final String METADATA_FOOTER = "#################################################";
    private static final String METADATA_TYPE = "#Type: ";
    private static final String METADATA_SUBSET = "#Subset: ";
    private static final String METADATA_SUPERSET = "#Superset: ";
    private static final String METADATA_APPLIED_TO = "#Applied to: ";
    private static final String METADATA_TREATMENT = "#Treatment: ";
    private static final String METADATA_CONSTRAINT = "#Constraint: ";
    private static final String METADATA_POLICY_NAME = "#Policy name: ";
    private static final String METADATA_MARKET_NAME = "#Market name: ";
    private static final String METADATA_REGIONS = "#Regions: ";
    private static final String METADATA_TABLE_DATA = "#Table data:";
    private static final String NOTICE_RPS_CES_HEADER = "RPS/CES Auto-Selection";
    private static final String NOTICE_RPS_CES_CONTENT = "For RPS and CES options:\nTechnology selections are chosen automatically. Modify as needed.";


    private boolean isEditing = false;

    /**
     * Constructs a TabMarketShare instance for the given scenario builder tab.
     * @param title  the tab title
     * @param stageX the JavaFX Stage used by the dialog
     */
    public TabMarketShare(String title, Stage stageX) {
        this.setText(title);
        this.setStyle(styles.getFontStyle());
        super.setupEventHandlers();
        setupUIControls();
        setupUIComponents();
        setComponentWidths();
        setupUILayout();
        setPolicyAndMarketNames();
        customize();
    }

    /**
     * Initialize UI controls and default values, and wire basic listeners.
     * This only configures widgets and does not perform expensive I/O.
     */
    private void setupUIControls() {
		 // Checkbox defaults and policy/market field enablement are managed in PolicyTab.
         // Populate ComboBox options
         resetComboBoxItems(comboBoxPolicyType, java.util.Arrays.asList(POLICY_TYPE_OPTIONS));
		 setComboBoxPrompt(comboBoxPolicyType, SELECT_ONE);
		 configureCheckComboBoxSelectionTitle(checkComboBoxSubset, SELECT_ONE_OR_MORE, "Selected");
		 configureCheckComboBoxSelectionTitle(checkComboBoxSuperset, SELECT_ONE_OR_MORE, "Selected");
         checkComboBoxSubset.setPrefWidth(70);
         checkComboBoxSuperset.setPrefWidth(70);
         checkComboBoxSubset.setMaxWidth(70);
         checkComboBoxSuperset.setMaxWidth(70);
         resetComboBoxItems(comboBoxAppliedTo, java.util.Arrays.asList(APPLIED_TO_OPTIONS));
 		setComboBoxPrompt(comboBoxAppliedTo, SELECT_ONE);
         resetComboBoxItems(comboBoxConstraint, java.util.Arrays.asList(CONSTRAINT_OPTIONS));
		 setComboBoxPrompt(comboBoxConstraint, SELECT_ONE);
         resetComboBoxItems(comboBoxTreatment, java.util.Arrays.asList(TREATMENT_OPTIONS));
 		setComboBoxPrompt(comboBoxTreatment, SELECT_ONE);
 		setModificationTypeOptions(MODIFICATION_TYPE_OPTIONS);
         // Widget actions and event handlers
         setupWidgetActions();

         // Update policy and market names when the selected region tree changes
         paneForCountryStateTree.getTree().addEventHandler(ActionEvent.ACTION, e -> {
             setPolicyAndMarketNames();
         });
     }

    /**
      * Complete additional simple UI customizations such as prompt text and
      * default combo selections. This is separated from setupUIControls because
      * these adjustments are non-critical defaults.
      */
     public void customize() {

         // Set prompt text for subset and superset filter text fields
         textFieldSubsetFilter.setPromptText("Filter techs in numerator");
         textFieldSupersetFilter.setPromptText("Filter techs in denominator");

         // Select sensible defaults for modification type, treatment, and applied-to
         this.comboBoxModificationType.getSelectionModel().select("Initial and Final %");
         this.comboBoxTreatment.getSelectionModel().clearSelection();
         this.comboBoxAppliedTo.getSelectionModel().clearSelection();        
     }

	/**
	 * sets up the UI components for the tab, including left, center, and right columns.
	 */
    public void setupUIComponents() {
        setupLeftColumn();
        setupCenterColumn();
        setupRightColumn();    	
    }	
	
	/**
	 * Sets the min and max widths for all ComboBoxes and CheckComboBoxes in the tab.
	 * Ensures consistent sizing for UI elements.
	 */
    private void setComponentWidths() {
        Object[] comboBoxes = { comboBoxPolicyType, checkComboBoxSubset, checkComboBoxSuperset, comboBoxAppliedTo,
				comboBoxModificationType, comboBoxConstraint, comboBoxTreatment };
		for (Object cb : comboBoxes) {
			if (cb instanceof ComboBox) {
				((ComboBox<?>) cb).setMaxWidth(MAX_WIDTH);
				((ComboBox<?>) cb).setMinWidth(MIN_WIDTH);
			} else if (cb instanceof CheckComboBox) {
				((CheckComboBox<?>) cb).setMaxWidth(MAX_WIDTH);
				((CheckComboBox<?>) cb).setMinWidth(MIN_WIDTH);
			}
		}

		// Apply modern style to ComboBoxes
		comboBoxPolicyType.getStyleClass().add("combo-box");
		comboBoxAppliedTo.getStyleClass().add("combo-box");
		comboBoxConstraint.getStyleClass().add("combo-box");
		comboBoxTreatment.getStyleClass().add("combo-box");
		comboBoxModificationType.getStyleClass().add("combo-box");
	}


	/**
	 * Sets the min and max widths for all ComboBoxes.
	 * (Legacy method, not used in current workflow.)
	 */
	private void setComboBoxWidths() {
		Object[] comboBoxes = { comboBoxPolicyType, checkComboBoxSubset, checkComboBoxSuperset, comboBoxAppliedTo,
				comboBoxModificationType, comboBoxConstraint, comboBoxTreatment };
		for (Object cb : comboBoxes) {
			if (cb instanceof ComboBox) {
				((ComboBox<?>) cb).setMaxWidth(MAX_WIDTH);
				((ComboBox<?>) cb).setMinWidth(MIN_WIDTH);
			} else if (cb instanceof CheckComboBox) {
				((CheckComboBox<?>) cb).setMaxWidth(MAX_WIDTH);
				((CheckComboBox<?>) cb).setMinWidth(MIN_WIDTH);
			}
		}
	}

	/**
	 * Sets up the left column of the UI with labels and input controls for policy
	 * specification and population.
	 * Arranges all relevant controls for user input.
	 */
	private void setupLeftColumn() {
		gridPaneLeft.add(utils.createLabel("Specification:"), 0, 0, 2, 1);
		hBoxAutoUnique.getChildren().clear();
		hBoxAutoUnique.getChildren().addAll(checkBoxUseAutoNames, checkBoxUseUniqueNames);
		gridPaneLeft.addColumn(0, labelPolicyType, labelSubsetFilter, labelSubset, labelSupersetFilter, labelSuperset,
				labelConstraint, labelAppliedTo, labelTreatment, new Separator(), new Label("Names:"), labelPolicyName,
				labelMarketName, new Separator(), utils.createLabel("Populate:"), labelModificationType, labelStartYear,
				labelEndYear, labelInitialAmount, labelGrowth);
		gridPaneLeft.addColumn(1, comboBoxPolicyType, textFieldSubsetFilter, checkComboBoxSubset,
				textFieldSupersetFilter, checkComboBoxSuperset, comboBoxConstraint, comboBoxAppliedTo,
				comboBoxTreatment, new Separator(), hBoxAutoUnique, textFieldPolicyName, textFieldMarketName,
				new Separator(), new Label(), comboBoxModificationType, textFieldStartYear, textFieldEndYear,
				textFieldInitialAmount, textFieldGrowth);
		gridPaneLeft.setAlignment(Pos.TOP_LEFT);
		gridPaneLeft.setVgap(3.);
		scrollPaneLeft.setContent(gridPaneLeft);
	}

	/**
	 * Sets up widget actions and event handlers for UI controls.
	 * Handles double-click, selection, and action events for all major controls.
	 */
	private void setupWidgetActions() {
		setOnMouseClicked(labelSubset, e -> {
			if (!checkComboBoxSubset.isDisabled()) {
				boolean isFirstItemChecked = checkComboBoxSubset.getCheckModel().isChecked(0);
				if (e.getClickCount() == 2) {
					if (isFirstItemChecked) {
						checkComboBoxSubset.getCheckModel().clearChecks();
					} else {
						checkComboBoxSubset.getCheckModel().checkAll();
					}
				}
			}
		});
		setOnMouseClicked(labelSuperset, e -> {
			if (!checkComboBoxSuperset.isDisabled()) {
				boolean isFirstItemChecked = checkComboBoxSuperset.getCheckModel().isChecked(0);
				if (e.getClickCount() == 2) {
					if (isFirstItemChecked) {
						checkComboBoxSuperset.getCheckModel().clearChecks();
					} else {
						checkComboBoxSuperset.getCheckModel().checkAll();
					}
				}
			}
		});
		setOnAction(comboBoxPolicyType, e -> {
			String selectedItem = comboBoxPolicyType.getValue();
			applyPolicyTypeSelection(selectedItem, !isEditing);
		});
		setOnAction(textFieldSubsetFilter, e -> setupCheckComboBoxes());
		setOnAction(textFieldSupersetFilter, e -> setupCheckComboBoxes());
 		textFieldSubsetFilter.textProperty().addListener((obs, oldVal, newVal) -> filterUpdateDelay.playFromStart());
 		textFieldSupersetFilter.textProperty().addListener((obs, oldVal, newVal) -> filterUpdateDelay.playFromStart());
 		setOnAction(comboBoxAppliedTo, e -> setPolicyAndMarketNames());
		setOnAction(comboBoxTreatment, e -> setPolicyAndMarketNames());
		setOnAction(comboBoxConstraint, e -> setPolicyAndMarketNames());

	}

	/**
	 * Apply policy-type dependent defaults and dependent control state without
	 * relying on synthetic action events.
	 */
	private void applyPolicyTypeSelection(String selectedItem, boolean showRpsCesNotice) {
		if (selectedItem == null || selectedItem.equals(SELECT_ONE)) {
			resetCheckComboBoxItems(checkComboBoxSubset, null);
			resetCheckComboBoxItems(checkComboBoxSuperset, null);
			checkComboBoxSubset.setDisable(true);
			checkComboBoxSuperset.setDisable(true);
			setPolicyAndMarketNames();
			return;
		}

		resetCheckComboBoxItems(checkComboBoxSubset, null);
		resetCheckComboBoxItems(checkComboBoxSuperset, null);
		setupCheckComboBoxes(selectedItem);
		checkComboBoxSubset.setDisable(false);
		checkComboBoxSuperset.setDisable(false);

		if ((selectedItem.contains("RPS")) || (selectedItem.contains("CES"))) {
			if (showRpsCesNotice) {
				utils.showInformationDialog("Notice", NOTICE_RPS_CES_HEADER, NOTICE_RPS_CES_CONTENT);
			}
			this.comboBoxAppliedTo.getSelectionModel().select("All Stock");
			this.comboBoxTreatment.getSelectionModel().select("Across Selected Regions");
			this.comboBoxModificationType.getSelectionModel().select("Initial and Final %");
		} else {
			this.comboBoxAppliedTo.getSelectionModel().select("Sales");
			this.comboBoxTreatment.getSelectionModel().clearSelection();
		}

		setPolicyAndMarketNames();
	}

	/**
	 * Sets up the subset and superset check combo boxes based on the selected
	 * policy type and filters. Calls overloaded method with selected item.
	 */
	private void setupCheckComboBoxes() {
		String item = comboBoxPolicyType.getSelectionModel().getSelectedItem();
		setupCheckComboBoxes(item);
	}

	/**
	 * Sets up the subset and superset check combo boxes for a given policy type.
	 * Filters and populates the available technology options for subset and superset.
	 * @param selectedItem The selected policy type.
	 */
	private void setupCheckComboBoxes(String selectedItem) {
		String[][] techInfo = vars.getTechInfo();
		if (techInfo == null)
			return;
		try {
			List<String> techListSub = new ArrayList<>();
			List<String> techListSuper = new ArrayList<>();
			// Preserve currently checked items so we can restore them after rebuilding filtered lists.
			List<String> prevCheckedSub = new ArrayList<>(checkComboBoxSubset.getCheckModel().getCheckedItems());
			List<String> prevCheckedSuper = new ArrayList<>(checkComboBoxSuperset.getCheckModel().getCheckedItems());
			String filterTextSub = textFieldSubsetFilter.getText() != null ? textFieldSubsetFilter.getText().trim()
					: "";
			String filterTextSuper = textFieldSupersetFilter.getText() != null ? textFieldSupersetFilter.getText().trim()
					: "";
			String filterTextSubLc = filterTextSub.toLowerCase();
			String filterTextSuperLc = filterTextSuper.toLowerCase();
			boolean useFilterSub = !filterTextSub.isEmpty(); // true if not empty
			boolean useFilterSuper = !filterTextSuper.isEmpty(); // true if not empty
			String lastLine = "";
			for (String[] tech : techInfo) {
				// Build the display string from metadata columns used by the selector UI.
				String line = tech[0].trim() + " : " + tech[1] + " : " + tech[2];
				if (line.equals(lastLine))
					continue; // skip duplicate entries
				lastLine = line;
				if (tech.length >= 8) {
					line += " : " + tech[6] + " : " + tech[7];
				}
				boolean showSub = !useFilterSub;
				if (useFilterSub) {
					showSub = matchesAllFilterTerms(tech, filterTextSubLc);
				}
				if (showSub)
					techListSub.add(line.trim());
				boolean showSuper = !useFilterSuper;
				if (useFilterSuper) {
					showSuper = matchesAllFilterTerms(tech, filterTextSuperLc);
				}
				if (showSuper)
					techListSuper.add(line.trim());
			}

			// Rebuild both lists on each call so text filters actually limit options.
			checkComboBoxSubset.getCheckModel().clearChecks();
			checkComboBoxSubset.getItems().clear();
			checkComboBoxSuperset.getCheckModel().clearChecks();
			checkComboBoxSuperset.getItems().clear();

			String policyType = comboBoxPolicyType.getValue();
			// Apply the same policy-specific predicate to both lists. Keeping this
			// logic shared prevents subset and superset technology counts diverging.
			for (String techLine : techListSub) {
				if (shouldShowTechLine(techLine, policyType)) {
					checkComboBoxSubset.getItems().add(techLine);
				}
			}
			for (String techLine : techListSuper) {
				if (shouldShowTechLine(techLine, policyType)) {
					checkComboBoxSuperset.getItems().add(techLine);
				}
			}

			// Restore prior checks where items still exist after filtering/policy narrowing.
			for (String item : prevCheckedSub) {
				if (checkComboBoxSubset.getItems().contains(item)) {
					checkComboBoxSubset.getCheckModel().check(item);
				}
			}
			for (String item : prevCheckedSuper) {
				if (checkComboBoxSuperset.getItems().contains(item)) {
					checkComboBoxSuperset.getCheckModel().check(item);
				}
			}

			// Policy-specific auto-selection defaults.
			if ((policyType.contains("RPS")) || (policyType.contains("CES"))) {
				// RPS/CES: pre-check common zero/low-carbon generation in numerator.
				for (int i = 0; i < checkComboBoxSubset.getItems().size(); i++) {
					String itemText = checkComboBoxSubset.getItems().get(i).toLowerCase();
					if ((itemText.indexOf("solar") >= 0) || (itemText.indexOf("csp") >= 0)
							|| (itemText.indexOf("pv") >= 0))
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("wind") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
					if ((itemText.indexOf("hydro") >= 0) && (itemText.indexOf("hydrogen") < 0))
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("geothermal") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("biomass") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
				}
				// Net own-use consumes generated electricity, so counting it alongside
				// generators would count the same electricity twice. Leave it available
				// for explicit selection, including selections restored from metadata.
				for (int i = 0; i < checkComboBoxSuperset.getItems().size(); i++) {
					String sector = checkComboBoxSuperset.getItems().get(i).split(":", 2)[0].trim();
					if (!sector.equalsIgnoreCase("electricity_net_ownuse")) {
						checkComboBoxSuperset.getCheckModel().check(i);
					}
				}
			}
			if (policyType.contains("CES")) {
				// CES adds CCS and nuclear to the pre-selected numerator technologies.
				for (int i = 0; i < checkComboBoxSubset.getItems().size(); i++) {
					String itemText = checkComboBoxSubset.getItems().get(i).toLowerCase();
					if (itemText.indexOf("ccs") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("nuclear") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("lwr") >= 0) //nuclear
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("smr") >= 0) //nuclear
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("uranium") >= 0) //nuclear
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("large reactor") >= 0) //nuclear
						checkComboBoxSubset.getCheckModel().check(i);
				}
			}
			if (policyType.contains("EV")) {
				// EV: numerator defaults to BEVs; denominator defaults to all candidates.
				for (int i = 0; i < checkComboBoxSubset.getItems().size(); i++) {
					String itemText = checkComboBoxSubset.getItems().get(i).toLowerCase();
					if (itemText.indexOf("bev") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
				}
				checkComboBoxSuperset.getCheckModel().checkAll();
			}

			if (policyType.contains("LED")) {
				// LED: pre-select solid-state lighting technologies.
				for (int i = 0; i < checkComboBoxSubset.getItems().size(); i++) {
					String itemText = checkComboBoxSubset.getItems().get(i).toLowerCase();
					if (itemText.indexOf("solid state") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
					if (itemText.indexOf("led") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
				}
				checkComboBoxSuperset.getCheckModel().checkAll();
			}
			if (policyType.contains("Heat pumps")) {
				// Heat pumps: pre-select heat-pump technologies.
				for (int i = 0; i < checkComboBoxSubset.getItems().size(); i++) {
					String itemText = checkComboBoxSubset.getItems().get(i).toLowerCase();
					if (itemText.indexOf("heat pump") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
				}
				checkComboBoxSuperset.getCheckModel().checkAll();
			}
			if (policyType.contains("Biofuels")) {
				// Biofuels: pre-select biofuel-related technologies.
				for (int i = 0; i < checkComboBoxSubset.getItems().size(); i++) {
					String itemText = checkComboBoxSubset.getItems().get(i).toLowerCase();
					if (itemText.indexOf("bio") >= 0)
						checkComboBoxSubset.getCheckModel().check(i);
				}
				checkComboBoxSuperset.getCheckModel().checkAll();
			}
		} catch (Exception e) {
			utils.warningMessage("Problem reading tech list.");
			System.out.println("Error reading tech list from " + vars.getTchBndListFilename() + ":");
			System.out.println("  ---> " + e);
		}
	}

	/**
	 * Returns whether a technology line belongs to the selected policy type.
	 * This predicate is intentionally shared by the subset and superset lists so
	 * both controls expose the same technology universe for a given policy.
	 */
	private boolean shouldShowTechLine(String techLine, String policyType) {
		if (techLine == null || policyType == null) {
			return false;
		}

		String techLineLc = techLine.toLowerCase();
		boolean showEgu = policyType.contains("CES") || policyType.contains("RPS");
		boolean showLdvTruck = policyType.contains("LDV-EV-Truck");
		boolean showLdvCar = policyType.contains("LDV-EV-Car");
		boolean showLdv4w = policyType.contains("LDV-EV");
		boolean showLdvAll = policyType.contains("LDV-EV-All");
		boolean showHdvAll = policyType.contains("HDV-EV");
		boolean showHdvLight = policyType.contains("HDV-Lt");
		boolean showHdvMedium = policyType.contains("HDV-Med");
		boolean showHdvHeavy = policyType.contains("HDV-Hvy");
		boolean showLighting = policyType.contains("LED lights");
		boolean showHeating = policyType.contains("Heat pumps");
		boolean showRefining = policyType.contains("Biofuels");
		boolean showSectorEgu = policyType.contains("EGU (EGU)");
		boolean showSectorBuildings = policyType.contains("Buildings (BLD)");
		boolean showSectorIndustry = policyType.contains("Industry (IND)");
		boolean showSectorIndustryFuels = policyType.contains("Industry-fuels (Fuels)");
		boolean showSectorTrnOnroad = policyType.contains("Trn-Onroad (Onroad)");
		boolean showSectorTrnAlm = policyType.contains("Trn-ALM (ALM)");
		boolean showSectorOther = policyType.contains("Other (OTH)");

		if (showEgu) {
			// Do not require a space: the technology metadata uses more than one
			// delimiter after the electricity prefix.
			return techLineLc.startsWith("electricity") || techLineLc.startsWith("base load")
					|| techLineLc.startsWith("intermediate") || techLineLc.startsWith("peak")
					|| techLineLc.startsWith("subpeak") || techLineLc.startsWith("elec_")
					|| techLineLc.contains("cogen");
		} else if (showLdvTruck) {
			return techLineLc.contains("large car and truck");
		} else if (showLdvCar) {
			return techLineLc.contains(": car :");
		} else if (showLdv4w) {
			return techLineLc.contains("ldv_4w");
		} else if (showLdvAll) {
			return techLineLc.contains("ldv");
		} else if (showHdvLight) {
			return techLineLc.startsWith("trn_freight_road") && techLineLc.contains("light");
		} else if (showHdvMedium) {
			return techLineLc.startsWith("trn_freight_road") && techLineLc.contains("medium");
		} else if (showHdvHeavy) {
			return techLineLc.startsWith("trn_freight_road") && techLineLc.contains("heavy");
		} else if (showHdvAll) {
			return techLineLc.startsWith("trn_freight_road");
		} else if (showLighting) {
			return techLineLc.startsWith("resid lighting") || techLineLc.startsWith("comm lighting");
		} else if (showHeating) {
			return techLineLc.startsWith("resid heating") || techLineLc.startsWith("comm heating");
		} else if (showRefining) {
			return techLineLc.startsWith("oil refining") || techLineLc.startsWith("biomass liquids");
		} else if (showSectorEgu) {
			return techLineLc.endsWith("egu");
		} else if (showSectorIndustry) {
			return techLineLc.endsWith("industry");
		} else if (showSectorIndustryFuels) {
			return techLineLc.endsWith("industry-fuels");
		} else if (showSectorBuildings) {
			return techLineLc.endsWith("buildings");
		} else if (showSectorBuildings) {
			return techLineLc.endsWith("buildings-comm");
		} else if (showSectorBuildings) {
			return techLineLc.endsWith("buildings-resid");
		} else if (showSectorTrnOnroad) {
			return techLineLc.endsWith("trn-onroad");
		} else if (showSectorTrnAlm) {
			return techLineLc.endsWith("-alm") || techLineLc.endsWith("-nonroad");
		} else if (showSectorOther) {
			return true;
		}

		// Default policy type: show every technology.
		return true;
	}

    /**
     * Automatically set the policy and market name fields based on the current
     * UI selections and the currently selected regions. Auto-naming is only
     * performed when the "use auto names" checkbox is selected.
     */
    protected void setPolicyAndMarketNames() {
        Platform.runLater(() -> {
            if (checkBoxUseAutoNames.isSelected()) {
                String policyType = comboBoxPolicyType.getValue() != null ? comboBoxPolicyType.getValue()
                        .replace(" ", "-").replace(":", "") : "--";
                if (policyType.contains("Other"))
                    policyType = "Share";
                if (policyType.contains("Select"))
                    policyType = "---";
                if ((policyType.contains("("))&&((policyType.contains(")")))) {
                    policyType = utils.getTextBetweenParen(policyType);
                }

                String toWhich = "--";
                String state = "--";
                String treatment = "--";
                String constraint = "--";

                try {
                    String s = comboBoxAppliedTo.getValue();
                    if (s != null && s.contains("Sales"))
                        toWhich = "_sales";
                    if (s != null && s.contains("All"))
                        toWhich = "_stock";

                    s = comboBoxTreatment.getValue();
                    if (s != null && s.contains("Each"))
                        treatment = "_Ea";
                    if (s != null && s.contains("Acr"))
                        treatment = "_Acr";

                    s = comboBoxConstraint.getValue();
                    if (s != null && s.contains("Lo")) {
                        constraint = "_Lo";
                    }
                    if (s != null && (s.contains("Hi") || s.contains("Up"))) {
                        constraint = "_Hi";
                    }
                    if (s != null && s.contains("Fix")) {
                        constraint = "_Fx";
                    }

					String[] listOfSelectedLeaves = vars.normalizeSelectedRegionsForSubregions(
							utils.removeUSADuplicate(utils.getAllSelectedRegions(paneForCountryStateTree.getTree())));
                    String stateStr = utils.returnAppendedString(listOfSelectedLeaves).replace(",", "");
                    if (stateStr.length() < 9) {
                        state = "_" + normalizeNamePart(stateStr);
                    } else {
                        state = "_Reg";
                    }
                    String name = normalizeNamePart("mktShr_" + policyType + constraint + treatment + toWhich + state);
                    textFieldMarketName.setText(name + "_Mkt");
                    textFieldPolicyName.setText(name);
                } catch (Exception e) {
                    // Ignore auto-naming errors silently (non-fatal for user interaction)
                }
            }
        });
    }

    /**
     * Runs background tasks or updates for this tab. Implementation of Runnable
     * interface. Triggers saveScenarioComponent on the JavaFX Application Thread.
     */
	@Override
	public void run() {
		Platform.runLater(this::saveScenarioComponent);
	}

	/**
	 * Saves the scenario component using the selected regions from the
	 * country/state tree. Calls overloaded saveScenarioComponent(TreeView).
	 */
	@Override
	public void saveScenarioComponent() {
		saveScenarioComponent(paneForCountryStateTree.getTree());
	}

	/**
	 * Saves the scenario component using the provided tree of selected regions.
	 * Writes all necessary files and metadata for the market share policy.
	 * @param tree The TreeView containing selected regions.
	 */
	private void saveScenarioComponent(TreeView<String> tree) {
		
		boolean debug = vars.getDebugTrnConversionSkips();
		
		// 1. Early exit on failed QA
		if (!qaInputs()) {
			try {
				Thread.currentThread().interrupt();
			} catch (Exception ignored) {}
			return;
		}

		// 2. Gather all required values up front
		String which = this.comboBoxConstraint.getValue().toLowerCase();
		String ID = resolveUniqueSuffix(checkBoxUseUniqueNames.isSelected(), this.textFieldMarketName.getText());
		String policy_name = this.textFieldPolicyName.getText() + ID;
		String market_name = this.textFieldMarketName.getText() + ID;
		filenameSuggestion = this.textFieldPolicyName.getText().replaceAll("[^a-zA-Z0-9_]", "_") + ".csv";

		String tempDirName = vars.getGlimpseDir() + File.separator + "GLIMPSE-Data" + File.separator + "temp";
		File test = new File(tempDirName);
		if (!test.exists())
			test.mkdir();
		String tempFilename0 = "temp_policy_file0.txt";
		String tempFilename1 = "temp_policy_file1.txt";
		String tempFilename2 = "temp_policy_file2.txt";
		
		BufferedWriter bw0 = files.initializeBufferedFile(tempDirName, tempFilename0);
		BufferedWriter bw1 = files.initializeBufferedFile(tempDirName, tempFilename1);
		BufferedWriter bw2 = files.initializeBufferedFile(tempDirName, tempFilename2);

		fileContent = "use temp file";
		files.writeToBufferedFile(bw0, getMetaDataContent(tree, market_name, policy_name));
		
		int num_nested = 0;
		int num_non_nested = 0;

		String treatment = comboBoxTreatment.getValue().toLowerCase().trim();
		String[] listOfSelectedLeaves = vars.normalizeSelectedRegionsForSubregions(
				utils.removeUSADuplicate(utils.getAllSelectedRegions(tree)));
		utils.returnAppendedString(listOfSelectedLeaves);
		
		ObservableList<String> subset_list = checkComboBoxSubset.getCheckModel().getCheckedItems();
		ObservableList<String> superset_list = checkComboBoxSuperset.getCheckModel().getCheckedItems();
		boolean isUpperBound = which.equals("upper");
		List<String> effectiveSubsetList = new ArrayList<>();
		if (isUpperBound) {
			java.util.Set<String> subsetKeys = new java.util.HashSet<>();
			for (String item : subset_list) {
				if (item != null) {
					subsetKeys.add(item.trim());
				}
			}
			for (String item : superset_list) {
				if (item != null && !subsetKeys.contains(item.trim())) {
					effectiveSubsetList.add(item);
				}
			}
			if (effectiveSubsetList.isEmpty()) {
				try {
					files.closeBufferedFile(bw0);
					files.closeBufferedFile(bw1);
					files.closeBufferedFile(bw2);
				} catch (Exception ignored) {}
				fileContent = null;
				utils.warningMessage("Upper bound requires at least one technology in the Superset that is not in the Subset.");
				return;
			}
		} else {
			effectiveSubsetList.addAll(subset_list);
		}
		
		String applied_to = comboBoxAppliedTo.getSelectionModel().getSelectedItem().toLowerCase().trim();
		
		ArrayList<String> dataArrayList = this.paneForComponentDetails.getDataYrValsArrayList();
		
		//String[] year_list = new String[dataArrayList.size()];
		String[] year_list = new String[dataArrayList.size()];
		String[] value_list = new String[dataArrayList.size()];
		double[] valuef_list = new double[dataArrayList.size()];
		
		for (int i = 0; i < dataArrayList.size(); i++) {
			String str = dataArrayList.get(i).replaceAll(" ", "").trim();
			year_list[i] = utils.splitString(str, ",")[0];
			value_list[i] = utils.splitString(str, ",")[1];
			double rawVal = Double.parseDouble(value_list[i]);
			// For an Upper bound (subset/superset <= f), enforce the equivalent RES lower bound
			// on the complement set: (superset \ subset)/superset >= 1 - f.
			valuef_list[i] = isUpperBound ? (1.0 - rawVal) : rawVal;
		}
		
		int start_year = vars.getCalibrationYear();
		
		List<Integer> years=vars.getAllYears();
		
		ArrayList<String> list_of_policy_sector_combos = new ArrayList<>();
		Map<String, Double> trnScalingByPolicy = ENABLE_TRN_MARKET_SHARE_SCALING
				? TrnMarketShareScalingPlanner.resolveScalingByPolicy(
						policy_name,
						treatment,
						applied_to,
						listOfSelectedLeaves,
						years,
						start_year,
						year_list,
						valuef_list,
						effectiveSubsetList,
						superset_list,
						utils::getUnscaledTrnOutputRatio)
				: java.util.Collections.emptyMap();
		boolean applyTrnMarketScaling = ENABLE_TRN_MARKET_SHARE_SCALING && !trnScalingByPolicy.isEmpty();
		if (debug && applyTrnMarketScaling) {
			System.out.println("Resolved transport market-share scaling factors K by policy: " + trnScalingByPolicy);
		}

		// 3. Write part 1: constraint fraction targets
		files.writeToBufferedFile(bw1, vars.getEol());
		files.writeToBufferedFile(bw1, "INPUT_TABLE" + vars.getEol());
		files.writeToBufferedFile(bw1, "Variable ID" + vars.getEol());
		files.writeToBufferedFile(bw1, "GLIMPSEPFStdAdjCoef-v2" + vars.getEol() + vars.getEol());
		files.writeToBufferedFile(bw1,
				"region,sector,subsector,tech,year,policy,adjcoef-year,adjcoef,unit-price-conv" + vars.getEol());
		files.writeToBufferedFile(bw2, vars.getEol());
		files.writeToBufferedFile(bw2, "INPUT_TABLE" + vars.getEol());
		files.writeToBufferedFile(bw2, "Variable ID" + vars.getEol());
		files.writeToBufferedFile(bw2, "GLIMPSEPFStdAdjCoef-Nest" + vars.getEol() + vars.getEol());
		files.writeToBufferedFile(bw2,
				"region,sector,nested-subsector,subsector,tech,year,policy,adjcoef-year,adjcoef" + vars.getEol());

		for (int s = 0; s < listOfSelectedLeaves.length; s++) {
			String state = listOfSelectedLeaves[s];
			if (debug) System.out.println("Creating part 1 of 3 of csv file for " + state + " : " + s + " of "
					+ (listOfSelectedLeaves.length - 1));

			for (int t : years) {
				String use_this_policy_name = TrnMarketShareScalingPlanner.buildPolicyInstanceName(
						policy_name, treatment, listOfSelectedLeaves.length, state, applied_to, t);

				String last_subsector = "";
				boolean is_subsector_in_region = true;
				
				for (int i = 0; i < year_list.length; i++) {
					if (((t <= Integer.parseInt(year_list[i])) && (applied_to.equals("all stock")))
							|| ((t == Integer.parseInt(year_list[i])) && (applied_to.equals("sales")))) {
						for (int j = 0; j < superset_list.size(); j++) {
							String temp = superset_list.get(j);
							if (temp.indexOf(":") >= 0) {
								String[] tempi = utils.splitString(temp, ":");
								String sector_name = tempi[0].trim();
								String subsector_name = tempi[1].trim();
								String tech_name = tempi[2].trim();
								if (sector_name.startsWith("trn")) {
									if (last_subsector.equals(subsector_name)) {
										is_subsector_in_region = true;
									} else {
										is_subsector_in_region = utils.isSubsectorInRegion(state, sector_name,
												subsector_name);
									}
								}
								last_subsector = subsector_name;
								String ss = use_this_policy_name + ":" + sector_name;
								list_of_policy_sector_combos = utils
										.addToArrayListIfUnique(list_of_policy_sector_combos, ss);
								BufferedWriter bw = bw1;
								boolean isNestedRow = (subsector_name.indexOf("=>")>-1)||(tech_name.indexOf("=>")> -1);
								if (isNestedRow) {
									bw = bw2;
									//subsector_name = subsector_name.replace("=>", ",");
									num_nested++;
								} else {
									num_non_nested++;
								}
																	if (is_subsector_in_region) {
																		Double val = valuef_list[i];
																		String conv = "1.0";
																		// Combine any pre-GCAM 8.5 unit conversion (1000x / 1e-3) with the dynamic per-market
																		// scaling factor K so market residuals stay well above the solver floor without extreme prices.
																		if (!isNestedRow && sector_name.startsWith("trn")) {
																			double scalingFactor = (applyTrnMarketScaling && utils.shouldApplyTrnMarketShareScaling(sector_name))
																					? TrnMarketShareScalingPlanner.getScalingFactorForPolicy(trnScalingByPolicy, use_this_policy_name)
																					: 1.0;
																			double effectiveMultiplier = utils.getEffectiveTrnPart1Multiplier(sector_name, scalingFactor);
																			if (effectiveMultiplier != 1.0) {
																				conv = utils.formatTrnPriceUnitConversion(effectiveMultiplier);
																				val *= effectiveMultiplier;
																			}
																		}
																String formattedVal = formatDisplayValue(val);
												String line = state + "," + sector_name + "," + subsector_name.replace("=>", ",") + "," + tech_name.replace("=>", ",")
																	+ "," + t + "," + use_this_policy_name + "," + year_list[i] + "," + formattedVal
														+ "," + conv + vars.getEol();
												files.writeToBufferedFile(bw, line);
											}
							}
						}
					}
				}
			}
			updateProgressBar((double) s / (listOfSelectedLeaves.length - 1));
		}

		int max_year = utils.getMaxValFromStringArray(year_list);
		int min_year = utils.getMinValFromStringArray(year_list);

		// 4. Write part 2: secondary output ratio and p-multiplier
		files.writeToBufferedFile(bw1, vars.getEol());
		files.writeToBufferedFile(bw1, "INPUT_TABLE" + vars.getEol());
		files.writeToBufferedFile(bw1, "Variable ID" + vars.getEol());
		files.writeToBufferedFile(bw1, "GLIMPSEPFStd2ndOut" + vars.getEol() + vars.getEol());
		files.writeToBufferedFile(bw1,
				"region,sector,subsector,tech,year,policy,output-ratio,pMultiplier" + vars.getEol());
		files.writeToBufferedFile(bw2, vars.getEol());
		files.writeToBufferedFile(bw2, "INPUT_TABLE" + vars.getEol());
		files.writeToBufferedFile(bw2, "Variable ID" + vars.getEol());
		files.writeToBufferedFile(bw2, "GLIMPSEPFStd2ndOut-Nest" + vars.getEol() + vars.getEol());
		files.writeToBufferedFile(bw2,
				"region,sector,nested-subsector,subsector,tech,year,policy,output-ratio,pMultiplier" + vars.getEol());
		int skippedConversionRows = 0;

		for (int s = 0; s < listOfSelectedLeaves.length; s++) {
			String state = listOfSelectedLeaves[s];
			if (debug) System.out.println("Creating part 2 of 3 of csv file for " + state + " : " + s + " of "
					+ (listOfSelectedLeaves.length - 1));
			for (int t : years) {
				String use_this_policy_name = TrnMarketShareScalingPlanner.buildPolicyInstanceName(
						policy_name, treatment, listOfSelectedLeaves.length, state, applied_to, t);

				if (((t <= max_year) && (applied_to.equals("all stock")) && ( t >= start_year))
						|| ((t <= max_year) && (t >= min_year) && (applied_to.equals("sales")))) {
					
					for (int j = 0; j < effectiveSubsetList.size(); j++) {
						
						String temp = effectiveSubsetList.get(j);
						if (temp.indexOf(":") >= 0) {
							String sector_name = utils.splitString(temp, ":")[0].trim();
							String subsector_name = utils.splitString(temp, ":")[1].trim();
							String tech_name = utils.splitString(temp, ":")[2].trim();
							BufferedWriter bw = bw1;
							
							if ((subsector_name.indexOf("=>")>-1)||(tech_name.indexOf("=>")> -1)) {
								bw = bw2;
								//subsector_name = subsector_name.replace("=>", ",");
								num_nested++;
							} else {
								num_non_nested++;
							}
							
							String conversions;
							if (sector_name.startsWith("trn")) {
								double scalingFactor = (applyTrnMarketScaling && utils.shouldApplyTrnMarketShareScaling(sector_name))
										? TrnMarketShareScalingPlanner.getScalingFactorForPolicy(trnScalingByPolicy, use_this_policy_name)
										: 1.0;
								conversions = utils.getSubsectorConversions(state, sector_name, subsector_name,
										tech_name, t, scalingFactor);
							} else {
								conversions = utils.getSubsectorConversions(state, sector_name, subsector_name,
										tech_name, t);
							}
							
							if (conversions != null) {
								if (conversions.startsWith(","))
									conversions = conversions.substring(1);
								String line = state + "," + sector_name + "," + subsector_name.replace("=>", ",") + "," + tech_name.replace("=>", ",") + ","
										+ t + "," + use_this_policy_name + "," + conversions + vars.getEol();
								files.writeToBufferedFile(bw, line);
							} else {
								skippedConversionRows++;
								if (debug) {
									System.out.println("Skipping 2ndOut row due to missing conversion metadata: region=" + state
											+ ", sector=" + sector_name + ", subsector=" + subsector_name + ", year=" + t);
								}
							}
						}
					}
				}
			}
			updateProgressBar((double) s / (listOfSelectedLeaves.length - 1));
		}
		if (debug && skippedConversionRows > 0) {
			System.out.println("Skipped GLIMPSEPFStd2ndOut rows due to missing conversions: " + skippedConversionRows);
		}

		// 5. Write part 3: activate markets
		files.writeToBufferedFile(bw0, "INPUT_TABLE" + vars.getEol());
		files.writeToBufferedFile(bw0, "Variable ID" + vars.getEol());

		String header = "GLIMPSEPFStdActivate";
		String colnames = "region,policy,market,type,year,constrained";
		
		if (which.equals("fixed")) {
			header += "Fx";
			colnames += ",min-price-yr,min-price";
		}
		
		files.writeToBufferedFile(bw0, header + vars.getEol() + vars.getEol());
		files.writeToBufferedFile(bw0, colnames + vars.getEol());
		
		for (int s = 0; s < listOfSelectedLeaves.length; s++) {
			String state = listOfSelectedLeaves[s];
			if (debug) System.out.println("Creating part 3  of 3 of csv file for " + state + " : " + s + " of "
					+ (listOfSelectedLeaves.length - 1));
			
			for (int i = 0; i < year_list.length; i++) {
				String use_this_market_name = market_name;
				String use_this_policy_name = policy_name;
				
				if (treatment.equals("each selected region") && listOfSelectedLeaves.length >= 2) {
					use_this_market_name = state + "_" + market_name;
					use_this_policy_name = state + "_" + policy_name;
				}
				if (applied_to.equals("sales")) {
					use_this_market_name += "-" + year_list[i];
				 use_this_policy_name += "-" + year_list[i];
				}
				String line = "";
				if (which.equals("fixed")) {
					line = state + "," + use_this_policy_name + "," + use_this_market_name + ",RES," + year_list[i]
							+ ",1," + year_list[i] + ",-100" + vars.getEol();
				} else {
					line = state + "," + use_this_policy_name + "," + use_this_market_name + ",RES," + year_list[i]
							+ ",1" + vars.getEol();
				}
				files.writeToBufferedFile(bw0, line);
			}
			updateProgressBar((double) s / (listOfSelectedLeaves.length - 1));
		}

		// 6. Close all writers in finally block for safety
		try {
			files.closeBufferedFile(bw0);
			files.closeBufferedFile(bw1);
			files.closeBufferedFile(bw2);
		} catch (Exception e) {
			System.out.println("Error closing buffered writers: " + e.getMessage());
		}

		// 7. Concatenate temp files
		String temp_file = tempDirName + File.separator + "temp_policy_file.txt";
		files.deleteFile(tempDirName);
		
		String temp_file0 = tempDirName + File.separator + tempFilename0;
		String temp_file1 = tempDirName + File.separator + tempFilename1;
		String temp_file2 = tempDirName + File.separator + tempFilename2;
		
		ArrayList<String> tempfiles = new ArrayList<>();
		tempfiles.add(temp_file0);
		
		if (num_non_nested > 0)
			tempfiles.add(temp_file1);
		if (num_nested > 0)
			tempfiles.add(temp_file2);
		
		files.concatDestSources(temp_file, tempfiles);
		
		System.out.println("Done");
	}

	/**
     * Build a short metadata string that documents the selections in the GUI.
     * The metadata is written to the temporary metadata file and stored with the
     * generated policy files for reproducibility.
     *
     * @param tree   tree containing the selected regions
     * @param market the market name to record
     * @param policy the policy name to record
     * @return a formatted metadata string
     */
    public String getMetaDataContent(TreeView<String> tree, String market, String policy) {
        StringBuilder rtnStr = new StringBuilder();

        ObservableList<String> subset_list = checkComboBoxSubset.getCheckModel().getCheckedItems();
        String subset = utils.getStringFromList(subset_list, ";");
        ObservableList<String> superset_list = checkComboBoxSuperset.getCheckModel().getCheckedItems();
        String superset = utils.getStringFromList(superset_list, ";");

        rtnStr.append(METADATA_HEADER).append(vars.getEol());
        rtnStr.append("#Scenario component type: ").append(this.getText()).append(vars.getEol());
        rtnStr.append(METADATA_TYPE).append(this.comboBoxPolicyType.getSelectionModel().getSelectedItem()).append(vars.getEol());
        rtnStr.append(METADATA_SUBSET).append(subset).append(vars.getEol());
        rtnStr.append(METADATA_SUPERSET).append(superset).append(vars.getEol());
        rtnStr.append(METADATA_APPLIED_TO).append(this.comboBoxAppliedTo.getSelectionModel().getSelectedItem()).append(vars.getEol());
        rtnStr.append(METADATA_TREATMENT).append(this.comboBoxTreatment.getSelectionModel().getSelectedItem()).append(vars.getEol());
        rtnStr.append(METADATA_CONSTRAINT).append(this.comboBoxConstraint.getSelectionModel().getSelectedItem()).append(vars.getEol());
        // Use the provided parameters rather than querying UI fields directly
        rtnStr.append(METADATA_POLICY_NAME).append(policy).append(vars.getEol());
        rtnStr.append(METADATA_MARKET_NAME).append(market).append(vars.getEol());
		appendTransportConversionMetadata(rtnStr);

		String[] listOfSelectedLeaves = vars.normalizeSelectedRegionsForSubregions(
				utils.removeUSADuplicate(utils.getAllSelectedRegions(tree)));
        String states = utils.returnAppendedString(listOfSelectedLeaves);
        rtnStr.append(METADATA_REGIONS).append(states).append(vars.getEol());

        ArrayList<String> tableContent = this.paneForComponentDetails.getDataYrValsArrayList();
        for (String row : tableContent) {
            rtnStr.append(METADATA_TABLE_DATA).append(row).append(vars.getEol());
        }

        rtnStr.append(METADATA_FOOTER).append(vars.getEol());
        return rtnStr.toString();
    }

    /**
     * Load a scenario component from a list of metadata lines and populate the
     * UI fields accordingly. This method expects the format written by
     * getMetaDataContent and tolerates a subset of entries.
     *
     * @param content the metadata/content lines to parse
     */
    @Override
    public void loadContent(ArrayList<String> content) {
        if (content == null) {
            return;
        }

        // Editing a loaded component should preserve names on save.
        disableAutoAndUniqueNamingForLoadedComponent();

		ArrayList<String> transportWarnings = new ArrayList<>();

        // Process "Type" first to ensure dependent controls are set up correctly
        for (String line : content) {
            if (line.startsWith(METADATA_TYPE)) {
                String value = line.substring(METADATA_TYPE.length()).trim();
                comboBoxPolicyType.getSelectionModel().select(value);
				applyPolicyTypeSelection(value, false);
                break; // Process only the first occurrence
            }
        }

        // Now process other fields
        for (String line : content) {
			String transportWarning = getTransportConversionMetadataMismatchWarning(line);
			if (transportWarning != null) {
				transportWarnings = utils.addToArrayListIfUnique(transportWarnings, transportWarning);
			}

            if (line.startsWith(METADATA_SUBSET)) {
                setCheckComboBoxItems(checkComboBoxSubset, line.substring(METADATA_SUBSET.length()));
            } else if (line.startsWith(METADATA_SUPERSET)) {
                setCheckComboBoxItems(checkComboBoxSuperset, line.substring(METADATA_SUPERSET.length()));
            } else if (line.startsWith(METADATA_APPLIED_TO)) {
                comboBoxAppliedTo.getSelectionModel().select(line.substring(METADATA_APPLIED_TO.length()).trim());
            } else if (line.startsWith(METADATA_TREATMENT)) {
                comboBoxTreatment.getSelectionModel().select(line.substring(METADATA_TREATMENT.length()).trim());
            } else if (line.startsWith(METADATA_CONSTRAINT)) {
                comboBoxConstraint.getSelectionModel().select(line.substring(METADATA_CONSTRAINT.length()).trim());
            } else if (line.startsWith(METADATA_POLICY_NAME)) {
                textFieldPolicyName.setText(line.substring(METADATA_POLICY_NAME.length()).trim());
            } else if (line.startsWith(METADATA_MARKET_NAME)) {
				textFieldMarketName.setText(stripUniqueSuffixFromLoadedMarketName(line.substring(METADATA_MARKET_NAME.length()).trim()));
            } else if (line.startsWith(METADATA_REGIONS)) {
                String regions = line.substring(METADATA_REGIONS.length()).trim();
                this.paneForCountryStateTree.setSelectedNodes(regions);
            } else if (line.startsWith(METADATA_TABLE_DATA)) {
                String tableData = line.substring(METADATA_TABLE_DATA.length()).trim();
                this.paneForComponentDetails.populateTableFromCSV(tableData);
            }
        }

		showTransportConversionMetadataWarnings(transportWarnings);
    }

    private void disableAutoAndUniqueNamingForLoadedComponent() {
        checkBoxUseAutoNames.setSelected(false);
        checkBoxUseUniqueNames.setSelected(false);
        textFieldPolicyName.setDisable(false);
        textFieldMarketName.setDisable(false);
    }

    /**
     * Sets the editing flag.
     * @param isEditing true if the component is being edited, false otherwise.
     */
    public void setEditing(boolean isEditing) {
        this.isEditing = isEditing;
    }

    /**
     * Sets the checked items in a CheckComboBox from a comma-separated string.
     * @param checkComboBox The CheckComboBox to update.
     * @param value The comma-separated string of items to check.
     */
    private void setCheckComboBoxItems(CheckComboBox<String> checkComboBox, String value) {
        checkComboBox.getCheckModel().clearChecks();
        String[] items = utils.splitString(value, ";");
        for (String item : items) {
            checkComboBox.getCheckModel().check(item.trim());
        }
    }

    /**
     * Validate that the years entered in the data table intersect the allowable
     * policy years. Returns true if at least one table year is within the
     * allowed set.
     *
     * @return true when the table contains at least one allowable year; false otherwise
     */
    private boolean validateTableDataYears() {
        List<Integer> listOfAllowableYears = vars.getAllowablePolicyYears();
        // paneForComponentDetails is always initialized; directly fetch items
        ObservableList<DataPoint> data = this.paneForComponentDetails.table.getItems();
        if (data == null || data.isEmpty())
            return false;
        for (DataPoint dp : data) {
            try {
                Integer year = Integer.parseInt(dp.getYear().trim());
                if (listOfAllowableYears.contains(year)) {
                    return true;
                }
            } catch (NumberFormatException nfe) {
                // ignore rows with invalid year formatting
            }
        }
        return false;
    }

    /**
     * Perform QA checks for required inputs before saving. This includes checking
     * region selection, data table content, technology selections, combo box
     * values, and consistency of units where applicable.
     *
     * @return true when inputs pass validation; false otherwise
     */
     protected boolean qaInputs() {

         TreeView<String> tree = paneForCountryStateTree.getTree();

         int error_count = 0;
		 StringBuilder message = new StringBuilder();

         try {
			 error_count += validateRegionSelection(tree, message);
			 boolean hasRows = paneForComponentDetails != null && !paneForComponentDetails.table.getItems().isEmpty();
			 boolean yearsMatch = !hasRows || validateTableDataYears();
			 error_count += validateTableEntries(message, hasRows, yearsMatch);
			 error_count += validateRequiredSelection(message, checkComboBoxSubset, "Subset");
			 error_count += validateRequiredSelection(message, checkComboBoxSuperset, "Superset");
			 error_count += validateRequiredSelection(message, comboBoxConstraint, "Constraint");
			 error_count += validateRequiredSelection(message, comboBoxAppliedTo, "Application");
			 error_count += validateRequiredSelection(message, comboBoxTreatment, "Treatment");
			 error_count += validateRequiredText(message, textFieldMarketName, "market name");
			 error_count += validateRequiredText(message, textFieldPolicyName, "policy name");

             // If both subset and superset have selections, attempt to verify that their units match
             if ((checkComboBoxSubset.getCheckModel().getCheckedItems().size() >= 1)
                     && (checkComboBoxSuperset.getCheckModel().getCheckedItems().size() >= 1)) {
                 try {
                     ObservableList<String> checkBoxSubsetItems = checkComboBoxSubset.getCheckModel().getCheckedItems();
                     ObservableList<String> checkBoxSupersetItems = checkComboBoxSuperset.getCheckModel()
                             .getCheckedItems();

                     // Derive units from the first subset item if present (format: sector:subsector:tech[:unit])
                     String[] items = checkBoxSubsetItems.get(0).split(":");
                     String units = null;
                     if (items.length == 4)
                         units = items[3].trim();

                     if (units != null) {
                         // Check all checked subset items
                         for (String it : checkBoxSubsetItems) {
                             String[] itParts = it.split(":");
                             if (itParts.length >= 4 && !itParts[3].trim().equals(units)) {
								 message.append("Units of selected items must match: e.g., ")
										 .append(itParts[3]).append("!=").append(units).append(vars.getEol());
                                 error_count++;
                             }
                         }
                         // Check all checked superset items
                         for (String it : checkBoxSupersetItems) {
                             String[] itParts = it.split(":");
                             if (itParts.length >= 4 && !itParts[3].trim().equals(units)) {
								 message.append("Units of selected items must match: e.g., ")
										 .append(itParts[3]).append("!=").append(units).append(vars.getEol());
                                 error_count++;
                             }
                         }
                     }
                 } catch (Exception except) {
                     System.out.println("Unable to verify that units of selected items match");
                 }
             }

         } catch (Exception e1) {
             // Catch-all for unexpected errors during QA
             error_count++;
			 message.append("Error in QA of entries").append(vars.getEol());
         }
		 return finalizeQaValidation(error_count, message);
     }

	/**
     * Return the suggested filename that was created when saving the component.
     *
     * @return filename suggestion or null if none exists
     */
	@Override
	public String getFilenameSuggestion() {
		return filenameSuggestion;
	}

	/**
	 * Resets the filename suggestion to null. Should be called after saving or discarding the scenario component.
	 */
	@Override
	public void resetFilenameSuggestion() {
		filenameSuggestion = null;
	}

	/**
	 * Returns the file content for the scenario component. Used when saving the scenario component to disk.
	 * @return The file content as a String.
	 */
	@Override
	public String getFileContent() {
		return fileContent;
	}

	/**
	 * Resets the file content to null. Should be called after saving or discarding the scenario component.
	 */
	@Override
	public void resetFileContent() {
		fileContent = null;
	}

	/**
     * Update the progress bar value safely on the JavaFX Application Thread.
     * @param progress a value between 0.0 and 1.0
     */
    private void updateProgressBar(double progress) {
        Platform.runLater(() -> progressBar.setProgress(progress));
    }
}
