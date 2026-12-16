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
* For the GLIMPSE project, GCAM development, data processing, and support for 
* policy implementations has been led by Dr. Steven J. Smith of PNNL, via Interagency 
* Agreements 89-92423101 and 89-92549601. Contributors * from PNNL include 
* Maridee Weber, Catherine Ledna, Gokul Iyer, Page Kyle, Marshall Wise, Matthew 
* Binsted, and Pralit Patel. Coding contributions have also been made by Aaron 
* Parks and Yadong Xu of ARA through the EPA's Environmental Modeling and 
* Visualization Laboratory contract. 
* 
*/
package listener;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JCheckBox;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSplitPane;
import chart.Chart;
import graphDisplay.AChartDisplay;
import graphDisplay.DifferenceChartPane;
import graphDisplay.Breakout;
import java.util.function.Consumer;
import java.awt.Component;

/**
 * Handles Thumbnail Box Popup events for chart panels.
 * Provides menu options for chart operations such as Difference and Transpose.
 * Each menu item triggers the corresponding chart operation and displays the result.
 *
 * Author Action Date Flag
 * ======================================================================= 
 * TWU    created 1/2/2016
 */
public class ThumbnailBoxPopup extends JPopupMenu implements ActionListener {

    private static final long serialVersionUID = 1L;
    private static final String MENU_REFRESH = "Refresh";
    private static final String MENU_CLOSE = "Close";
    /** Menu options for chart operations */
    private final String[] menuOptions = { "Difference", "Transpose", "Breakout" };
    private Chart[] charts;
    private int thumbnailWidth;
    private int gridWidth;
    private boolean useSameScale;
    private JSplitPane splitPane;
    private Runnable refreshAction;
    private JCheckBox sameScaleMenuItem;
    private JCheckBox fillAreaMenuItem;
    private boolean hideOptions;
    private Consumer<Boolean> onSameScaleChange;
    private boolean fillArea;
    private Consumer<Boolean> onFillAreaChange;
    private boolean allowFillArea;

    /**
     * Constructs the popup menu for thumbnail chart operations.
     * @param charts Array of Chart objects
     * @param thumbnailWidth Width of chart thumbnails
     * @param gridWidth Number of columns in grid
     * @param useSameScale Whether to use same scale for all charts
     * @param splitPane JSplitPane containing chart panel
     */
    public ThumbnailBoxPopup(Chart[] charts, int thumbnailWidth, int gridWidth, boolean useSameScale, JSplitPane splitPane) {
        this(charts, thumbnailWidth, gridWidth, useSameScale, splitPane, null, false, null);
    }

    /**
     * Constructs the popup menu for thumbnail chart operations, with refresh capability.
     * @param charts Array of Chart objects
     * @param thumbnailWidth Width of chart thumbnails
     * @param gridWidth Number of columns in grid
     * @param useSameScale Whether to use same scale for all charts
     * @param splitPane JSplitPane containing chart panel
     * @param refreshAction Action to run when Refresh is clicked
     */
    public ThumbnailBoxPopup(Chart[] charts, int thumbnailWidth, int gridWidth, boolean useSameScale, JSplitPane splitPane, Runnable refreshAction) {
        this(charts, thumbnailWidth, gridWidth, useSameScale, splitPane, refreshAction, false, null);
    }

    public ThumbnailBoxPopup(Chart[] charts, int thumbnailWidth, int gridWidth, boolean useSameScale, JSplitPane splitPane, Runnable refreshAction, boolean hideOptions) {
        this(charts, thumbnailWidth, gridWidth, useSameScale, splitPane, refreshAction, hideOptions, null);
    }

    public ThumbnailBoxPopup(Chart[] charts, int thumbnailWidth, int gridWidth, boolean useSameScale, JSplitPane splitPane, Runnable refreshAction, boolean hideOptions, Consumer<Boolean> onSameScaleChange) {
        this(charts, thumbnailWidth, gridWidth, useSameScale, splitPane, refreshAction, hideOptions, onSameScaleChange, false, null);
    }

    public ThumbnailBoxPopup(Chart[] charts, int thumbnailWidth, int gridWidth, boolean useSameScale, JSplitPane splitPane, Runnable refreshAction, boolean hideOptions, Consumer<Boolean> onSameScaleChange, boolean fillArea, Consumer<Boolean> onFillAreaChange) {
        this(charts, thumbnailWidth, gridWidth, useSameScale, splitPane, refreshAction, hideOptions, onSameScaleChange, fillArea, onFillAreaChange, true);
    }

    public ThumbnailBoxPopup(Chart[] charts, int thumbnailWidth, int gridWidth, boolean useSameScale, JSplitPane splitPane, Runnable refreshAction, boolean hideOptions, Consumer<Boolean> onSameScaleChange, boolean fillArea, Consumer<Boolean> onFillAreaChange, boolean allowFillArea) {
        this.charts = charts;
        this.thumbnailWidth = thumbnailWidth;
        this.gridWidth = gridWidth;
        this.useSameScale = useSameScale;
        this.splitPane = splitPane;
        this.refreshAction = refreshAction;
        this.hideOptions = hideOptions;
        this.onSameScaleChange = onSameScaleChange;
        this.fillArea = allowFillArea && fillArea;
        this.onFillAreaChange = onFillAreaChange;
        this.allowFillArea = allowFillArea;
        createMenuItems();
    }

    /**
     * Creates menu items for each chart operation and adds listeners.
     */
    private void createMenuItems() {
        java.awt.Font menuFont = null;
        for (String option : menuOptions) {
            if (hideOptions && option.equals("Breakout")) {
                continue;
            }
            JMenuItem menuItem = new JMenuItem(option);
            menuFont = menuItem.getFont();
            menuItem.addActionListener(this);
            this.add(menuItem);
        }
        
        this.addSeparator();
        sameScaleMenuItem = new JCheckBox("Same Scale");
        sameScaleMenuItem.setFont(menuFont);
        sameScaleMenuItem.setSelected(useSameScale);
        sameScaleMenuItem.setOpaque(false);
        sameScaleMenuItem.setToolTipText("The default can be set in Preferences, under Text and Graphics.");
        sameScaleMenuItem.addActionListener(this);
        this.add(sameScaleMenuItem);

        if (allowFillArea) {
            fillAreaMenuItem = new JCheckBox("Fill Thumbnail Area", fillArea);
            fillAreaMenuItem.setFont(menuFont);
            fillAreaMenuItem.setOpaque(false);
            fillAreaMenuItem.setToolTipText("The default can be set in Preferences, under Text and Graphics.");
            fillAreaMenuItem.addActionListener(this);
            this.add(fillAreaMenuItem);
        }
        
        if (refreshAction != null) {
            this.addSeparator();
            JMenuItem refreshItem = new JMenuItem(MENU_REFRESH);
            refreshItem.addActionListener(this);
            this.add(refreshItem);

            if (!hideOptions) {
                JMenuItem closeItem = new JMenuItem(MENU_CLOSE);
                closeItem.addActionListener(this);
                this.add(closeItem);
            }
        }
    }

    /**
     * Handles menu item selection and triggers the corresponding chart operation.
     * Displays the result in a new chart panel or window.
     * @param e ActionEvent triggered by menu item selection
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        if (MENU_REFRESH.equals(e.getActionCommand())) {
            if (refreshAction != null) {
                refreshAction.run();
            }
        } else if (MENU_CLOSE.equals(e.getActionCommand())) {
            closeThumbnailArea();
        } else if (e.getSource() == sameScaleMenuItem) {
            useSameScale = sameScaleMenuItem.isSelected();
            if (onSameScaleChange != null) {
                onSameScaleChange.accept(useSameScale);
            }
            if (refreshAction != null) {
                refreshAction.run();
            }
        } else if (e.getSource() == fillAreaMenuItem) {
            fillArea = fillAreaMenuItem.isSelected();
            if (onFillAreaChange != null) {
                onFillAreaChange.accept(fillArea);
            }
            if (refreshAction != null) {
                refreshAction.run();
            }
        } else {
            JMenuItem source = (JMenuItem) e.getSource();
            try {
                if (charts != null) {
                    String selected = source.getText();
                    if (selected.equalsIgnoreCase("Difference")) {
                        // Show difference chart
                        new AChartDisplay(new DifferenceChartPane(charts).getChart());
                    } else if (selected.equalsIgnoreCase("Transpose")) {
                        // Show transposed chart
                        new Breakout(charts.clone(), thumbnailWidth, gridWidth, useSameScale, splitPane, false);
                    } else if (selected.equalsIgnoreCase("Breakout")) {
                        // Show breakout chart
                        new Breakout(charts.clone(), thumbnailWidth, gridWidth, useSameScale, splitPane, true);
                        closeThumbnailArea();
                    }
                }
            } catch (ClassNotFoundException | NullPointerException ex) {
                ex.printStackTrace();
            } catch (Exception ex) {
                System.out.println("Other error!");
                ex.printStackTrace();
            }
        }
        this.setVisible(false); // Hide popup after action
    }

    /**
     * Hides the thumbnail area in the source tab by removing the split pane's right component.
     */
    private void closeThumbnailArea() {
        try {
            if (splitPane != null) {
                Component currentRight = splitPane.getRightComponent();
                if (currentRight != null) {
                    try {
                        splitPane.remove(currentRight);
                    } catch (Exception ignore) {
                    }
                }
                splitPane.setRightComponent(null);
                try {
                    splitPane.setDividerLocation(1.0);
                } catch (Exception ignore) {
                    splitPane.setDividerLocation(splitPane.getWidth());
                }
                splitPane.revalidate();
                splitPane.repaint();
            }
        } catch (Exception ex) {
            // Non-fatal: keep popup action resilient even if the UI state is unexpected.
            ex.printStackTrace();
        }
    }

}
