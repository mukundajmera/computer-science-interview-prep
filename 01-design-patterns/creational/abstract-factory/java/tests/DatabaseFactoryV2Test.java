import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import abstractfactory.v2.DatabaseFactoryDemo.*;

public class DatabaseFactoryV2Test {

    @Test
    @DisplayName("Postgres family is dialect-coherent")
    void testPostgresFamily() {
        DatabaseFactory factory = new PostgresFactory();
        DbConnection conn = factory.createConnection();
        assertEquals("POSTGRESQL", conn.getDialect());
        assertFalse(conn.isOpen());
        conn.open();
        assertTrue(conn.isOpen());
        assertTrue(factory.createCommand().execute("SELECT 1").contains("PostgreSQL"));
        assertTrue(factory.createCommand().execute("SELECT 1").contains("SELECT 1"));
    }

    @Test
    @DisplayName("MySQL family is dialect-coherent")
    void testMySqlFamily() {
        DatabaseFactory factory = new MySqlFactory();
        assertEquals("MYSQL", factory.createConnection().getDialect());
        String result = factory.createCommand().execute("SELECT 1");
        assertTrue(result.contains("MySQL"));
        assertFalse(result.contains("PostgreSQL"));
    }

    @Test
    @DisplayName("Commit and rollback both end a transaction in each family")
    void testTransactionLifecycle() {
        DatabaseFactory[] factories = {new PostgresFactory(), new MySqlFactory()};
        for (DatabaseFactory factory : factories) {
            DbTransaction tx = factory.createTransaction();
            assertFalse(tx.isActive());
            tx.begin();
            assertTrue(tx.isActive());
            tx.commit();
            assertFalse(tx.isActive());
            tx.begin();
            tx.rollback();
            assertFalse(tx.isActive());
        }
    }

    @Test
    @DisplayName("Each create call returns a fresh independent product")
    void testFreshProducts() {
        DatabaseFactory factory = new PostgresFactory();
        DbConnection first = factory.createConnection();
        DbConnection second = factory.createConnection();
        first.open();
        assertNotSame(first, second);
        assertFalse(second.isOpen());
    }
}
