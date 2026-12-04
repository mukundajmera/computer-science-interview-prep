import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Constructor;

class EnumSingletonV3Test {

    @AfterEach
    void disconnect() {
        DatabaseConnection.INSTANCE.disconnect();
    }

    @Test
    @DisplayName("Enum constant is created once with its default settings")
    void testDefaults() {
        assertSame(DatabaseConnection.INSTANCE, DatabaseConnection.valueOf("INSTANCE"));
        assertEquals("jdbc:mysql://localhost:3306/mydb", DatabaseConnection.INSTANCE.getUrl());
        assertEquals("admin", DatabaseConnection.INSTANCE.getUsername());
        assertEquals(1, DatabaseConnection.values().length);
    }

    @Test
    @DisplayName("Connection state lives on the single instance")
    void testStateIsShared() {
        DatabaseConnection first = DatabaseConnection.INSTANCE;
        DatabaseConnection second = DatabaseConnection.valueOf("INSTANCE");
        assertFalse(first.isConnected());
        first.connect();
        assertTrue(second.isConnected());
        second.disconnect();
        assertFalse(first.isConnected());
    }

    @Test
    @DisplayName("Query without a connection throws")
    void testQueryRequiresConnection() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
            () -> DatabaseConnection.INSTANCE.executeQuery("SELECT 1"));
        assertTrue(error.getMessage().contains("Not connected"));
    }

    @Test
    @DisplayName("Query after connect does not throw")
    void testQueryAfterConnect() {
        DatabaseConnection.INSTANCE.connect();
        assertDoesNotThrow(() -> DatabaseConnection.INSTANCE.executeQuery("SELECT 1"));
    }

    @Test
    @DisplayName("Serialization returns the same enum constant")
    void testSerializationSafe() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(DatabaseConnection.INSTANCE);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertSame(DatabaseConnection.INSTANCE, in.readObject());
        }
    }

    @Test
    @DisplayName("Reflection cannot instantiate an enum")
    void testReflectionRejected() throws Exception {
        Constructor<?>[] constructors = DatabaseConnection.class.getDeclaredConstructors();
        assertTrue(constructors.length > 0);
        constructors[0].setAccessible(true);
        assertThrows(Exception.class, () -> constructors[0].newInstance());
    }

    @Test
    @DisplayName("Bill Pugh holder returns one instance")
    void testBillPugh() {
        assertSame(BillPughSingleton.getInstance(), BillPughSingleton.getInstance());
        assertDoesNotThrow(() -> BillPughSingleton.getInstance().doSomething());
    }
}
