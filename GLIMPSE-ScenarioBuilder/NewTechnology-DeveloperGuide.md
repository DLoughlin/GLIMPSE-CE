# New Technology Creator - Developer Guide

## Architecture & Design

The New Technology Creator follows the established GLIMPSE-CE widget pattern, similar to `XmlHeaderInspectorWidget` and `CsvToXmlWidget`.

### File Location
- **Source**: `GLIMPSE-ScenarioBuilder/src/glimpseElement/NewTechnologyWidget.java`
- **Menu Integration**: `GLIMPSE-ScenarioBuilder/src/glimpseBuilder/SetupMenuTools.java`

### Key Classes

#### NewTechnologyWidget
Main controller and UI builder class that:
- Creates and displays the JavaFX Stage
- Builds the UI using GridPane, VBox, HBox layouts
- Handles form input validation
- Generates XML output
- Manages file operations

#### EmissionFactorRow
Inner data model class for emission factors:
- Extends JavaFX properties for TableView binding
- Properties: `pollutantName`, `emissionValue`

## UI Structure

### Tab 1: Basic Information
- **Purpose**: Core technology parameters
- **Components**:
  - Text fields: name, output, cost, coefficient
  - ComboBoxes: technology type, interpolation function
  - Grouped inputs for shareweight configuration
  - Checkbox for vintage flag
- **Layout**: ScrollPane with organized VBox sections

### Tab 2: Advanced
- **Purpose**: Optional and multi-value inputs
- **Components**:
  - ListView: list of technology inputs with add/remove buttons
  - TableView: emission factors with add/remove buttons
- **Layout**: Two sections with ScrollPane

### Tab 3: XML Preview
- **Purpose**: Shows generated XML output
- **Components**:
  - TextArea displaying formatted XML
  - Refresh button to regenerate

### Bottom Section
- Status label (shows validation/save status)
- Buttons: Generate XML, Save XML, Close

## Data Flow

```
User Input → Validation → XML Generation → Preview
                              ↓
                          File Save
```

### Validation Process
The `validateInputs()` method:
1. Checks all required fields are non-empty
2. Validates numeric fields (cost, coefficient, values)
3. Validates integer fields (years)
4. Ensures at least one input exists
5. Returns List<String> of error messages

### XML Generation Process
The `generateXml()` method:
1. Creates DOM Document using DocumentBuilder
2. Creates root `<technology>` element with attributes
3. Appends child elements for inputs, output, cost, coefficient, etc.
4. Adds optional emission factors if any
5. Transforms to formatted XML string with proper indentation

### File Save Process
The `saveXmlFile()` method:
1. Validates all inputs
2. Generates XML
3. Opens file chooser with suggested filename
4. Calls `GLIMPSEFiles.writeStringToFile()` to persist
5. Updates status label

## Integration with GLIMPSE-CE

### Menu Integration
Added to `SetupMenuTools.java` Advanced submenu:
```java
createMenuItem("New Technology", () -> new NewTechnologyWidget().createAndShow())
```

### Dependencies
Uses GLIMPSE-CE utilities:
- `GLIMPSEVariables`: Application configuration
- `GLIMPSEFiles`: File I/O operations
- `GLIMPSEStyles`: UI styling constants
- `GLIMPSEUtils`: Utility methods (dialogs, messages)
- `Client`: JavaFX scene registration
- `UtilsDialogs`: Dialog utilities

## XML Output Format

The generated XML follows GCAM conventions:

```xml
<technology name="..." type="Conversion|EndUse">
    <input name="..."/>
    <input name="..."/>
    <output name="..."/>
    <cost unitPerOutput="..."/>
    <coefficient>...</coefficient>
    <vintage>true|false</vintage>
    <shareWeightConfiguration>
        <start year="..." value="..."/>
        <end year="..." value="..."/>
        <interpolation>linear|exponential|s-curve</interpolation>
    </shareWeightConfiguration>
    <emissionFactors>
        <factor pollutant="...">...</factor>
    </emissionFactors>
</technology>
```

**Note**: The `emissionFactors` element is only included if factors are specified.

## UI/UX Features

### Smart Defaults
- Technology Type defaults to "Conversion"
- Interpolation Function defaults to "linear"
- Suggested filename based on technology name (spaces → underscores)

### Validation Feedback
- Real-time status label shows:
  - Green: "XML generated successfully"
  - Red: "Validation errors: ..." with specific messages
  - Blue: "Ready" initial state

### User-Friendly Input
- Placeholder text for guidance
- Organized sections with clear boundaries
- Scrollable content for small screens
- Clear button labels and tooltips

### Accessibility
- Window size persistence using Java Preferences
- Responsive layout with proper growth priorities
- Minimum window size constraints

## Extension Points

### Adding New Technology Attributes

To add a new optional attribute:

1. **Add UI Component** in appropriate tab's build method:
   ```java
   private TextField newFieldControl;
   
   // In buildBasicTab() or buildAdvancedTab()
   HBox newFieldBox = createLabeledInputBox("Label:", newFieldControl = new TextField());
   ```

2. **Add Validation** in validateInputs():
   ```java
   if (newFieldControl.getText().trim().isEmpty()) {
       errors.add("Description of error");
   }
   ```

3. **Add XML Generation** in generateXml():
   ```java
   Element newElem = doc.createElement("elementName");
   newElem.setTextContent(newFieldControl.getText().trim());
   rootElement.appendChild(newElem);
   ```

### Modifying XML Structure

To change XML format:
1. Update the `generateXml()` method's Document building logic
2. Update the XML format reference in user guide
3. Consider backward compatibility with existing tools

## Testing Considerations

### Unit Testing
- Test validation logic with boundary cases
- Test XML generation with various input combinations
- Test file I/O operations

### Integration Testing
- Verify tool appears in Tools menu
- Test full workflow: create → preview → save
- Verify saved XML is valid XML and readable
- Test with actual GCAM integration

### UI Testing
- Verify responsive layout at various window sizes
- Test all form validations with various inputs
- Test add/remove buttons in ListView and TableView
- Verify status messages appear correctly

## Performance Considerations

- **XML Generation**: Negligible overhead; uses standard DOM approach
- **Preview Updates**: Only regenerates when user clicks button
- **Large Emission Factor Lists**: TableView can handle 1000+ items without issues
- **File I/O**: Delegates to GLIMPSEFiles which handles efficiently

## Security Considerations

- **Input Validation**: All numeric inputs validated before use
- **File Operations**: Uses GLIMPSEFiles utility for safe file handling
- **XML Generation**: Uses standard DOM parser/transformer (no external XML)
- **No User Code Execution**: Tool only generates data, no dynamic code execution

## Future Enhancements

Potential improvements for future versions:

1. **Template System**: Load/save technology templates for reuse
2. **Advanced Shareweight Editing**: Visual graph editor for shareweight curves
3. **Batch Technology Creation**: Create multiple technologies in one session
4. **Input Suggestions**: Auto-complete for inputs based on GCAM commodities
5. **Validation Rules**: Tech-type specific validation rules
6. **XML Import**: Load existing XML and edit in the tool
7. **Copy/Duplicate**: Clone existing technologies with modifications
8. **Cost Curve Support**: Define multi-segment cost curves
9. **Regional Parameters**: Technology parameters by GCAM region
10. **Export Templates**: Generate tech templates for other tools

## Maintenance Notes

- Keep synchronized with GCAM input format changes
- Monitor GLIMPSE-CE version compatibility
- Review JavaFX best practices for updates
- Consider refactoring large methods if they exceed 150 lines
- Document any changes to XML output format in this file

## Related Documentation

- GCAM Technology Input Format: See GCAM model documentation
- GLIMPSE-CE Architecture: See main README.md
- JavaFX Best Practices: https://openjfx.io/
