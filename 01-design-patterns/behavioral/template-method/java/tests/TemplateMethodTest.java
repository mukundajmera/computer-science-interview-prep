import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class TemplateMethodTest {

    @Test
    @DisplayName("CSVProcessor executes full template workflow without throwing")
    void testCSVProcessorExecution() {
        DataProcessor processor = new CSVProcessor();
        assertDoesNotThrow(() -> processor.processData());
    }

    @Test
    @DisplayName("JSONProcessor executes full template workflow without throwing")
    void testJSONProcessorExecution() {
        DataProcessor processor = new JSONProcessor();
        assertDoesNotThrow(() -> processor.processData());
    }

    @Test
    @DisplayName("XMLProcessor executes template workflow including custom report")
    void testXMLProcessorExecution() {
        DataProcessor processor = new XMLProcessor();
        assertDoesNotThrow(() -> processor.processData());
    }
}
