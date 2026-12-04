import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

class TwoWayAdapterV3Test {

    @Test
    @DisplayName("XML-backed adapter converts XML to typed JSON")
    void testXmlToJson() {
        TwoWayDataAdapter adapter = new TwoWayDataAdapter(new LegacyXMLDatabase());
        Map<String, Object> json = adapter.fetchAsJSON("user_1");
        assertEquals(Map.of("id", 1, "name", "Alice", "email", "alice@test.com"), json);
    }

    @Test
    @DisplayName("JSON-backed adapter converts JSON to XML")
    void testJsonToXml() {
        TwoWayDataAdapter adapter = new TwoWayDataAdapter(new ModernJSONAPI());
        String xml = adapter.fetchAsXML("product_1");
        assertTrue(xml.startsWith("<item>") && xml.endsWith("</item>"));
        assertTrue(xml.contains("<id>1</id>"));
        assertTrue(xml.contains("<price>999.99</price>"));
    }

    @Test
    @DisplayName("Missing records become empty values")
    void testMissingRecords() {
        TwoWayDataAdapter xmlBacked = new TwoWayDataAdapter(new LegacyXMLDatabase());
        TwoWayDataAdapter jsonBacked = new TwoWayDataAdapter(new ModernJSONAPI());
        assertTrue(xmlBacked.fetchAsJSON("nope").isEmpty());
        assertEquals("<empty/>", jsonBacked.fetchAsXML("nope"));
    }

    @Test
    @DisplayName("Decimal values parse as double and integers as int")
    void testNumberTypes() {
        ModernJSONAPI api = new ModernJSONAPI();
        new TwoWayDataAdapter(api).saveFromXML("<item><id>3</id><price>79.99</price></item>");
        Map<String, Object> saved = api.fetchAsJSON("item_3");
        assertEquals(Integer.valueOf(3), saved.get("id"));
        assertEquals(Double.valueOf(79.99), saved.get("price"));
    }

    @Test
    @DisplayName("saveFromJSON into an XML system stores under the user key")
    void testSaveJsonIntoXml() {
        LegacyXMLDatabase db = new LegacyXMLDatabase();
        new TwoWayDataAdapter(db).saveFromJSON(Map.of("id", 99, "name", "Test"));
        assertTrue(db.fetchAsXML("user_99").contains("<id>99</id>"));
    }

    @Test
    @DisplayName("A source of the matching format is used directly")
    void testDirectPassThrough() {
        LegacyXMLDatabase db = new LegacyXMLDatabase();
        assertEquals(db.fetchAsXML("user_2"), new TwoWayDataAdapter(db).fetchAsXML("user_2"));
    }

    @Test
    @DisplayName("Saving XML without an id tag fails in the legacy database")
    void testSaveXmlWithoutId() {
        LegacyXMLDatabase db = new LegacyXMLDatabase();
        assertThrows(StringIndexOutOfBoundsException.class, () -> db.saveFromXML("<user></user>"));
    }

    @Test
    @DisplayName("Adapter with a null XML source fails on fetch")
    void testNullSource() {
        TwoWayDataAdapter adapter = new TwoWayDataAdapter((XMLDataSource) null);
        assertThrows(NullPointerException.class, () -> adapter.fetchAsXML("x"));
    }
}
