import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import chainofresponsibility.v3.SecurityFilterChainDemo.*;

/**
 * Tests for the v3-advanced priority-ordered security filter chain.
 */
public class SecurityFilterChainV3Test {

    private SecurityFilterChain buildChain(String requiredRole) {
        // Insert in reverse priority order; the chain must re-sort by order.
        return new SecurityFilterChain()
                .addFilter(new RoleValidationFilter(requiredRole))
                .addFilter(new BlacklistFilter());
    }

    @Test
    @DisplayName("Filters run in priority order and an all-pass context is allowed")
    void testPriorityOrderAndAllPass() {
        SecurityFilterChain chain = buildChain("OPERATOR");
        SecurityContext ctx = new SecurityContext("charlie", List.of("OPERATOR"));
        assertTrue(chain.execute(ctx));

        // BlacklistFilter (order 10) must audit before RoleValidationFilter (order 20),
        // even though it was added second.
        List<String> audit = ctx.getAuditTrail();
        assertEquals(2, audit.size());
        assertTrue(audit.get(0).contains("not in blacklist"));
        assertTrue(audit.get(1).contains("Role verified"));
        assertTrue(audit.stream().allMatch(a -> a.contains("PASSED")));
    }

    @Test
    @DisplayName("Blacklisted user is blocked and later filters never run")
    void testBlacklistedUserBlocked() {
        SecurityFilterChain chain = buildChain("OPERATOR");
        SecurityContext ctx = new SecurityContext("banned_user_1", List.of("OPERATOR"));
        assertFalse(chain.execute(ctx));
        assertTrue(ctx.getAuditTrail().stream().anyMatch(a -> a.contains("BLOCKED: User is blacklisted")));
        // The block short-circuits: the role filter never runs.
        assertEquals(1, ctx.getAuditTrail().size());
    }

    @Test
    @DisplayName("Context missing the required role is blocked")
    void testMissingRoleBlocked() {
        SecurityFilterChain chain = buildChain("ADMIN");
        SecurityContext ctx = new SecurityContext("bob", List.of("GUEST"));
        assertFalse(chain.execute(ctx));
        assertTrue(ctx.getAuditTrail().stream().anyMatch(a -> a.contains("Missing required role: ADMIN")));
    }

    @Test
    @DisplayName("An empty chain allows every context")
    void testEmptyChainAllows() {
        SecurityFilterChain chain = new SecurityFilterChain();
        SecurityContext ctx = new SecurityContext("banned_user_1", List.of());
        assertTrue(chain.execute(ctx));
        assertTrue(ctx.getAuditTrail().isEmpty());
    }
}
