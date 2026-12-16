package ModelInterface;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.BorderLayout;
import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.jfree.chart.ChartFactory;
import org.jfree.data.category.DefaultCategoryDataset;

import chart.Chart;
import graphDisplay.Breakout;
import graphDisplay.OptionsArea;
import graphDisplay.ThumbnailUtil;
import graphDisplay.WrappingPanel;
import listener.ThumbnailBoxPopup;

/** Run with -Djava.awt.headless=true after compiling the application sources. */
public final class ThumbnailSettingsTest {
	public static void main(String[] args) throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			try {
				testPreferences();
				testOptionPrecedence();
				testMenuFonts();
				testMenu();
				testBreakoutFillBehavior();
				testChartPane();
				testSingleColumnFill();
				testScaling();
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		});
		System.out.println("Thumbnail settings tests passed");
	}

	private static void testPreferences() throws Exception {
		PreferenceDialog dialog = new PreferenceDialog(null);
		Properties props = new Properties();
		props.setProperty(InterfaceMain.GRAPHICS_THUMBNAIL_SAME_SCALE_PROPERTY, "true");
		props.setProperty(InterfaceMain.GRAPHICS_THUMBNAIL_FILL_AREA_PROPERTY, "true");
		Method build = PreferenceDialog.class.getDeclaredMethod("buildGraphicsScroll", Properties.class);
		build.setAccessible(true);
		Container panel = (Container) build.invoke(dialog, props);
		JCheckBox same = (JCheckBox) field(dialog, "graphicsThumbnailSameScaleCheckbox");
		JCheckBox fill = (JCheckBox) field(dialog, "graphicsThumbnailFillAreaCheckbox");
		check(same.isSelected() && fill.isSelected(), "Preferences did not load properties");
		same.setSelected(false);
		Method save = PreferenceDialog.class.getDeclaredMethod("saveGraphicsSpinners", Properties.class);
		save.setAccessible(true);
		Properties saved = new Properties();
		save.invoke(dialog, saved);
		check("false".equals(saved.getProperty(InterfaceMain.GRAPHICS_THUMBNAIL_SAME_SCALE_PROPERTY)), "Same Scale not saved");
		check("true".equals(saved.getProperty(InterfaceMain.GRAPHICS_THUMBNAIL_FILL_AREA_PROPERTY)), "Fill not saved");
		JButton reset = findButton(panel, "Reset Defaults");
		check(reset != null, "Reset Defaults not found");
		reset.doClick();
		check(!same.isSelected() && !fill.isSelected(), "Reset did not restore thumbnail defaults");
	}

	private static void testOptionPrecedence() throws Exception {
		Class<?> type = Class.forName("graphDisplay.ThumbnailUtil");
		Method resolve = type.getDeclaredMethod("thumbnailBooleanPreference", Properties.class, String.class, boolean.class, Object.class);
		resolve.setAccessible(true);
		Properties props = new Properties();
		String key = InterfaceMain.GRAPHICS_THUMBNAIL_FILL_AREA_PROPERTY;
		check(!(Boolean) resolve.invoke(null, props, key, false, null), "Missing property did not use fallback");
		props.setProperty(key, "TRUE");
		check((Boolean) resolve.invoke(null, props, key, false, null), "Saved default was not used");
		check(!(Boolean) resolve.invoke(null, props, key, false, Boolean.FALSE), "Result override did not take precedence");
		props.setProperty(key, "invalid");
		check(!(Boolean) resolve.invoke(null, props, key, false, null), "Invalid property did not use fallback");
	}

	private static void testMenuFonts() {
		Object oldMenuFont = UIManager.get("MenuItem.font");
		Object oldCheckBoxFont = UIManager.get("CheckBox.font");
		try {
			Font menuFont = new Font(Font.DIALOG, Font.BOLD, 18);
			UIManager.put("MenuItem.font", menuFont);
			UIManager.put("CheckBox.font", new Font(Font.MONOSPACED, Font.PLAIN, 10));
			for (boolean hideOptions : new boolean[] { false, true }) {
				ThumbnailBoxPopup popup = new ThumbnailBoxPopup(null, 100, 2, false, null, () -> {}, hideOptions);
				int checkBoxes = 0;
				for (Component component : popup.getComponents()) {
					if (component instanceof JMenuItem || component instanceof JCheckBox) {
						check(menuFont.equals(component.getFont()), "Popup fonts do not match menu items");
						if (component instanceof JCheckBox) checkBoxes++;
					}
				}
				check(checkBoxes == 2, "Expected two thumbnail option checkboxes");
			}
		} finally {
			UIManager.put("MenuItem.font", oldMenuFont);
			UIManager.put("CheckBox.font", oldCheckBoxFont);
		}
	}

	private static void testMenu() {
		AtomicReference<Boolean> same = new AtomicReference<>();
		AtomicReference<Boolean> fill = new AtomicReference<>();
		AtomicInteger refreshes = new AtomicInteger();
		ThumbnailBoxPopup popup = new ThumbnailBoxPopup(null, 100, 2, true, null,
				refreshes::incrementAndGet, false, same::set, false, fill::set);
		JCheckBox sameItem = null;
		JCheckBox fillItem = null;
		for (Component component : popup.getComponents()) {
			if (component instanceof JCheckBox) {
				JCheckBox item = (JCheckBox) component;
				if ("Same Scale".equals(item.getText())) sameItem = item;
				if ("Fill Thumbnail Area".equals(item.getText())) fillItem = item;
			}
		}
		check(sameItem != null && sameItem.isSelected(), "Same Scale menu default incorrect");
		check(fillItem != null && !fillItem.isSelected(), "Fill menu default incorrect");
		int sameIndex = popup.getComponentIndex(sameItem);
		int fillIndex = popup.getComponentIndex(fillItem);
		check(fillIndex == sameIndex + 1, "Checkboxes are not grouped together");
		check(popup.getComponent(sameIndex - 1) instanceof JPopupMenu.Separator, "Missing separator before checkboxes");
		check(popup.getComponent(fillIndex + 1) instanceof JPopupMenu.Separator, "Missing separator after checkboxes");
		check(sameItem.getToolTipText().contains("Preferences") && fillItem.getToolTipText().contains("Preferences"), "Menu tooltips missing");
		sameItem.doClick();
		fillItem.doClick();
		check(Boolean.FALSE.equals(same.get()) && Boolean.TRUE.equals(fill.get()), "Menu overrides not delivered");
		check(refreshes.get() == 2, "Menu overrides did not refresh");
		ThumbnailBoxPopup noRefresh = new ThumbnailBoxPopup(null, 100, 2, false, null);
		check(!(noRefresh.getComponent(noRefresh.getComponentCount() - 1) instanceof JPopupMenu.Separator),
				"Unexpected trailing separator without Refresh");
	}

	private static void testChartPane() {
		Chart[] charts = { new TestChart() };
		JPanel normal = ThumbnailUtil.setChartPane(charts, 120, 1, false, false, false);
		JPanel filled = ThumbnailUtil.setChartPane(charts, 120, 1, true, false, true);
		Icon normalIcon = ((JButton) normal.getComponent(0)).getIcon();
		Icon filledIcon = ((JButton) filled.getComponent(0)).getIcon();
		check(normalIcon instanceof ImageIcon, "Normal thumbnail image missing");
		check(filledIcon != null && filledIcon.getClass().getName().endsWith("$FitThumbnailIcon"), "Fill option not applied to thumbnail");
		check(charts[0].getChart().getCategoryPlot().getRangeAxis().isAutoRange(), "Thumbnail scaling modified the source chart");
	}

	private static void testBreakoutFillBehavior() throws Exception {
		Chart[] charts = { new TestChart(), new TestChart() };
		JSplitPane split = new JSplitPane();
		split.setSize(1000, 600);
		JPanel breakoutPanel = new JPanel();
		Method dialogOptions = Breakout.class.getDeclaredMethod("createDialogOptions", JPanel.class,
				Chart[].class, int.class, boolean.class, JSplitPane.class);
		dialogOptions.setAccessible(true);
		OptionsArea breakout = (OptionsArea) dialogOptions.invoke(null, breakoutPanel, charts, 2, false, split);
		ThumbnailBoxPopup popup = optionsPopup(breakout);
		check(findCheckBox(popup, "Fill Thumbnail Area") == null, "Breakout must not offer fill");
		JCheckBox sameScale = findCheckBox(popup, "Same Scale");
		check(sameScale != null, "Breakout must retain Same Scale");
		check(chartView(breakoutPanel) instanceof WrappingPanel, "Breakout should use the wrapping layout");
		sameScale.doClick();
		check(chartView(breakoutPanel) instanceof WrappingPanel, "Same Scale refresh enabled fill in breakout");
		Method update = OptionsArea.class.getDeclaredMethod("updateCharts", Chart[].class, boolean.class);
		update.setAccessible(true);
		update.invoke(breakout, charts, true);
		check(chartView(breakoutPanel) instanceof WrappingPanel, "Chart update enabled fill in breakout");

		JPanel transposePanel = new JPanel();
		OptionsArea transpose = (OptionsArea) dialogOptions.invoke(null, transposePanel, charts, 0, false, split);
		check(findCheckBox(optionsPopup(transpose), "Fill Thumbnail Area") == null, "Transpose must not offer fill");
		check(chartView(transposePanel) instanceof WrappingPanel, "Transpose should use the wrapping layout");
		findCheckBox(optionsPopup(transpose), "Same Scale").doClick();
		check(chartView(transposePanel) instanceof WrappingPanel, "Same Scale refresh enabled fill in transpose");
		update.invoke(transpose, charts, true);
		check(chartView(transposePanel) instanceof WrappingPanel, "Chart update enabled fill in transpose");

		JPanel mainPanel = new JPanel();
		OptionsArea main = new OptionsArea(mainPanel, charts, 2, false, split, false, true);
		JCheckBox mainFill = findCheckBox(optionsPopup(main), "Fill Thumbnail Area");
		check(mainFill != null && mainFill.isSelected(), "Main view should retain fill");
		mainFill.doClick();
		check(((JPanel) chartView(mainPanel)).getLayout() instanceof GridLayout, "Main view should restore its grid");
		findCheckBox(optionsPopup(main), "Fill Thumbnail Area").doClick();
		check(!(((JPanel) chartView(mainPanel)).getLayout() instanceof GridLayout), "Main view should retain single-column fill");
	}

	private static ThumbnailBoxPopup optionsPopup(OptionsArea options) throws Exception {
		Method create = OptionsArea.class.getDeclaredMethod("createPopup");
		create.setAccessible(true);
		return (ThumbnailBoxPopup) create.invoke(options);
	}

	private static JCheckBox findCheckBox(ThumbnailBoxPopup popup, String text) {
		for (Component component : popup.getComponents()) {
			if (component instanceof JCheckBox && text.equals(((JCheckBox) component).getText())) return (JCheckBox) component;
		}
		return null;
	}

	private static Component chartView(JPanel panel) {
		JScrollPane scroll = (JScrollPane) ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.CENTER);
		return scroll.getViewport().getView();
	}

	private static void testSingleColumnFill() {
		Chart[] charts = { new TestChart(), new TestChart(), new Chart(new String[] { "Test", "No data" }) };
		JPanel grid = ThumbnailUtil.setChartPane(charts, 120, 2, false, false, false);
		check(grid.getLayout() instanceof GridLayout && ((GridLayout) grid.getLayout()).getColumns() == 2,
				"Normal thumbnails should retain their grid");
		JPanel filled = ThumbnailUtil.setChartPane(charts, 120, 2, false, false, true);
		JScrollPane scroll = new JScrollPane(filled);
		scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		checkColumnLayout(scroll, filled, 420, 230);
		int wideWidth = filled.getComponent(0).getWidth();
		checkColumnLayout(scroll, filled, 210, 230);
		check(filled.getComponent(0).getWidth() < wideWidth, "Thumbnails did not resize with the viewport");
		checkColumnLayout(scroll, filled, 650, 230);
		check(filled.getComponent(0).getWidth() > wideWidth, "Thumbnails did not grow with the viewport");
		JPanel filledFlow = ThumbnailUtil.createFlowChartPane(charts, false, true);
		JScrollPane filledFlowScroll = new JScrollPane(filledFlow);
		checkColumnLayout(filledFlowScroll, filledFlow, 500, 220);
		JPanel single = ThumbnailUtil.setChartPane(new Chart[] { new TestChart() }, 120, 1, false, false, true);
		JScrollPane singleScroll = new JScrollPane(single);
		singleScroll.setSize(300, 600);
		singleScroll.doLayout();
		singleScroll.getViewport().doLayout();
		single.doLayout();
		check(single.getComponent(0).getHeight() == single.getComponent(0).getWidth(),
				"A single thumbnail should not stretch to the viewport height");
		singleScroll.setSize(600, 300);
		for (int i = 0; i < 3; i++) {
			singleScroll.doLayout();
			singleScroll.getViewport().doLayout();
		}
		single.doLayout();
		check(singleScroll.getVerticalScrollBar().isVisible(), "Scrollbar should appear when the column grows taller");
		JButton button = (JButton) single.getComponent(0);
		button.setIcon(new ImageIcon(new BufferedImage(40, 20, BufferedImage.TYPE_INT_ARGB)));
		single.doLayout();
		java.awt.Insets insets = button.getInsets();
		int expectedHeight = (int) Math.round((button.getWidth() - insets.left - insets.right) / 2.0)
				+ insets.top + insets.bottom;
		check(button.getHeight() == expectedHeight, "Non-square thumbnail aspect ratio was not preserved");
	}

	private static void checkColumnLayout(JScrollPane scroll, JPanel panel, int width, int height) {
		scroll.setSize(width, height);
		for (int i = 0; i < 3; i++) {
			scroll.doLayout();
			scroll.getViewport().doLayout();
		}
		panel.doLayout();
		int viewWidth = scroll.getViewport().getExtentSize().width;
		check(scroll.getVerticalScrollBar().isVisible(), "Fill column should scroll vertically");
		check(panel.getWidth() == viewWidth, "Fill column does not track viewport width");
		int y = 0;
		for (Component component : panel.getComponents()) {
			check(component.getX() == 0 && component.getY() == y, "Thumbnails are not in a single column");
			check(component.getWidth() == viewWidth && component.getHeight() == viewWidth,
					"Thumbnail is not fitted to width with its original square aspect ratio");
			y += component.getHeight();
		}
		check(panel.getPreferredSize().height == y, "Scrollable height does not match the thumbnails");
		scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum());
		check(scroll.getViewport().getViewPosition().y + scroll.getViewport().getExtentSize().height >= y,
				"Last thumbnail is not reachable by scrolling");
		scroll.getVerticalScrollBar().setValue(0);
	}

	private static final class TestChart extends Chart {
		TestChart() {
			super(new String[] { "Test", "Region" });
			DefaultCategoryDataset data = new DefaultCategoryDataset();
			data.addValue(10, "Series", "2020");
			data.addValue(20, "Series", "2030");
			chart = ChartFactory.createLineChart("Test", "Year", "Value", data);
			chartClassName = "chart.CategoryLineChart";
			meta = "Region";
		}
	}

	private static void testScaling() throws Exception {
		BufferedImage source = new BufferedImage(20, 10, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = source.createGraphics();
		graphics.setColor(Color.RED);
		graphics.fillRect(0, 0, 20, 10);
		graphics.dispose();
		Class<?> type = Class.forName("graphDisplay.ThumbnailUtil$FitThumbnailIcon");
		Constructor<?> constructor = type.getDeclaredConstructor(ImageIcon.class);
		constructor.setAccessible(true);
		Icon icon = (Icon) constructor.newInstance(new ImageIcon(source));
		JButton button = new JButton(icon);
		button.setBorder(BorderFactory.createEmptyBorder());
		button.setContentAreaFilled(false);
		button.setOpaque(false);
		checkPaintedBounds(button, 100, 100, 0, 25, 99, 74);
		checkPaintedBounds(button, 10, 20, 0, 7, 9, 11);
	}

	private static void checkPaintedBounds(JButton button, int width, int height, int left, int top, int right, int bottom) {
		button.setSize(width, height);
		BufferedImage painted = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = painted.createGraphics();
		button.paint(graphics);
		graphics.dispose();
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				boolean expected = x >= left && x <= right && y >= top && y <= bottom;
				check(((painted.getRGB(x, y) >>> 24) != 0) == expected, "Unexpected scaled image bounds at " + x + "," + y);
			}
		}
	}

	private static Object field(Object target, String name) throws Exception {
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(target);
	}

	private static JButton findButton(Container parent, String text) {
		for (Component child : parent.getComponents()) {
			if (child instanceof JButton && text.equals(((JButton) child).getText())) return (JButton) child;
			if (child instanceof Container) {
				JButton found = findButton((Container) child, text);
				if (found != null) return found;
			}
		}
		return null;
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}