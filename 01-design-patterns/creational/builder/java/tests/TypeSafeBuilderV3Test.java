import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import builder.v3.TypeSafeBuilderDemo.*;

public class TypeSafeBuilderV3Test {

    @Test
    @DisplayName("Full query renders all clauses in order")
    void testFullQuery() {
        SqlQuery query = SqlQuery.builder().select("id", "name").from("users")
            .where("age > 18").limit(25).build();
        assertEquals("SELECT id, name FROM users WHERE age > 18 LIMIT 25", query.toSql());
        assertEquals(List.of("id", "name"), query.getColumns());
        assertEquals("users", query.getTable());
        assertEquals(Integer.valueOf(25), query.getLimit());
    }

    @Test
    @DisplayName("Optional clauses can be skipped (limit needs the where stage; a blank where is ignored)")
    void testOptionalClausesSkipped() {
        assertEquals("SELECT id FROM t", SqlQuery.builder().select("id").from("t").build().toSql());
        assertEquals("SELECT id FROM t LIMIT 5",
            SqlQuery.builder().select("id").from("t").where("").limit(5).build().toSql());
    }

    @Test
    @DisplayName("Blank inputs are trimmed or rejected")
    void testBlankInputs() {
        assertThrows(IllegalArgumentException.class, () -> SqlQuery.builder().select());
        assertThrows(IllegalArgumentException.class, () -> SqlQuery.builder().select("id", " "));
        assertThrows(IllegalArgumentException.class, () -> SqlQuery.builder().select("id").from("   "));
        SqlQuery query = SqlQuery.builder().select(" id ").from(" users ").where("   ").build();
        assertEquals("SELECT id FROM users", query.toSql());
    }

    @Test
    @DisplayName("Limit must be positive including zero")
    void testLimitMustBePositive() {
        for (int bad : new int[] {0, -1}) {
            assertThrows(IllegalArgumentException.class,
                () -> SqlQuery.builder().select("id").from("t").where("").limit(bad));
        }
    }

    @Test
    @DisplayName("Where is trimmed and the column list is unmodifiable")
    void testWhereTrimmedAndColumnsImmutable() {
        SqlQuery query = SqlQuery.builder().select("a").from("t").where("  x = 1  ").build();
        assertEquals("SELECT a FROM t WHERE x = 1", query.toSql());
        assertThrows(UnsupportedOperationException.class, () -> query.getColumns().add("b"));
    }
}
