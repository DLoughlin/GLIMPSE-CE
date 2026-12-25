import glimpseElement.NewTechnologyMetadata;
import glimpseElement.NewTechnologyWidget;
import glimpseElement.NewTechnologyWidget.TechnologySpec;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.layout.VBox;

/** Exercises the real form controls on the JavaFX thread without opening a window. */
public class NewTechnologyStructureUiSelfTest {
    public static void main(String[] args) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            Platform.startup(() -> {
                try {
                    verifyControls();
                } catch (Throwable ex) {
                    failure.set(ex);
                } finally {
                    done.countDown();
                }
            });
            if (!done.await(30, TimeUnit.SECONDS)) throw new AssertionError("JavaFX test timed out");
            if (failure.get() != null) throw new AssertionError("JavaFX control test failed", failure.get());
            System.out.println("NewTechnologyStructureUiSelfTest: PASS");
        } finally {
            Platform.exit();
        }
    }

    @SuppressWarnings("unchecked")
    private static void verifyControls() throws Exception {
        NewTechnologyWidget widget = new NewTechnologyWidget();
        field("suppressDirtyTracking").set(widget, true);
        invoke(widget, "buildPlacementSection");
        invoke(widget, "buildGcamStructureSection");
        ComboBox<String> family = (ComboBox<String>) get(widget, "technologyFamilyCombo");
        ComboBox<String> xmlClass = (ComboBox<String>) get(widget, "technologyClassCombo");
        ComboBox<String> service = (ComboBox<String>) get(widget, "transportServiceCombo");
        family.setSkin(new ComboBoxListViewSkin<>(family));
        xmlClass.setSkin(new ComboBoxListViewSkin<>(xmlClass));
        service.setSkin(new ComboBoxListViewSkin<>(service));
        CheckBox intermittent = (CheckBox) get(widget, "intermittentCheckBox");
        CheckBox calculator = (CheckBox) get(widget, "valueFactorCheckBox");
        CheckBox override = (CheckBox) get(widget, "overrideTechnologyClassCheckBox");
        CheckBox capital = (CheckBox) get(widget, "capitalCostCheckBox");
        Map<String, TextField> values = (Map<String, TextField>) get(widget, "performanceFields");
        values.get("capacity-factor").setText("0.35");
        values.get("loadFactor").setText("1.83");
        values.get("value-factor-intercept").setText("0.9");
        values.get("value-factor-slope").setText("-1.2");
        active(widget, "electricitySettingsPane", false);
        active(widget, "transportationSettingsPane", false);
        active(widget, "financingSettingsPane", false);
        check(xmlClass.isDisable(), "Automatic XML class must not be editable");

        family.setValue(NewTechnologyWidget.FAMILY_ELECTRICITY);
        active(widget, "electricitySettingsPane", true);
        active(widget, "intermittentSettingsPane", false);
        intermittent.fire();
        active(widget, "intermittentSettingsPane", true);
        calculator.fire();
        active(widget, "valueFactorSettingsPane", true);
        capital.fire();
        active(widget, "financingSettingsPane", true);

        family.setValue(NewTechnologyWidget.FAMILY_TRANSPORTATION);
        active(widget, "electricitySettingsPane", false);
        active(widget, "intermittentSettingsPane", false);
        active(widget, "valueFactorSettingsPane", false);
        active(widget, "transportationSettingsPane", true);
        service.setValue("Passenger");
        check(((Label) get(widget, "loadFactorHint")).getText().contains("passenger occupancy"), "Passenger guidance missing");
        check(intermittent.isSelected() && calculator.isSelected(), "Switching family cleared options");
        check(values.get("capacity-factor").getText().equals("0.35"), "Switching family cleared capacity factor");

        family.setValue(NewTechnologyWidget.FAMILY_GENERAL);
        active(widget, "transportationSettingsPane", false);
        TechnologySpec captured = new TechnologySpec();
        Method capture = NewTechnologyWidget.class.getDeclaredMethod("captureStructureSettings", TechnologySpec.class);
        capture.setAccessible(true);
        capture.invoke(widget, captured);
        TechnologySpec restored = NewTechnologyMetadata.decode("<!--" + NewTechnologyMetadata.encode(captured) + "-->");
        check(restored.technologyFamily.equals(NewTechnologyWidget.FAMILY_GENERAL)
                && Boolean.TRUE.equals(restored.intermittent) && Boolean.TRUE.equals(restored.valueFactor)
                && restored.performance.get("loadFactor").equals("1.83"), "Inactive UI settings not captured in metadata");

        family.setValue(NewTechnologyWidget.FAMILY_ELECTRICITY);
        active(widget, "intermittentSettingsPane", true);
        active(widget, "valueFactorSettingsPane", true);
        intermittent.fire();
        active(widget, "intermittentSettingsPane", false);
        active(widget, "valueFactorSettingsPane", false);
        active(widget, "electricitySettingsPane", true);
        intermittent.fire();
        calculator.fire();
        active(widget, "valueFactorSettingsPane", false);
        check(values.get("value-factor-slope").getText().equals("-1.2"), "Disabling calculator cleared values");

        override.fire();
        check(!xmlClass.isDisable() && intermittent.isDisable(), "Override controls not enabled/disabled correctly");
        xmlClass.setValue("tranTechnology");
        active(widget, "transportationSettingsPane", true);
        active(widget, "electricitySettingsPane", false);
        xmlClass.setValue("intermittent-technology");
        active(widget, "intermittentSettingsPane", true);
        override.fire();
        check(xmlClass.isDisable() && !intermittent.isDisable(), "Disabling override did not restore automatic controls");
        capital.fire();
        active(widget, "financingSettingsPane", false);
        check(values.get("loadFactor").getText().equals("1.83"), "Override cleared transportation values");
    }

    private static void active(NewTechnologyWidget widget, String name, boolean expected) throws Exception {
        VBox pane = (VBox) get(widget, name);
        check(pane.isVisible() == expected && pane.isManaged() == expected && pane.isDisable() != expected,
                name + " has incorrect visibility/management/disabled state");
    }

    private static Field field(String name) throws Exception {
        Field field = NewTechnologyWidget.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Object get(NewTechnologyWidget widget, String name) throws Exception {
        return field(name).get(widget);
    }

    private static Object invoke(NewTechnologyWidget widget, String name) throws Exception {
        Method method = NewTechnologyWidget.class.getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(widget);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
