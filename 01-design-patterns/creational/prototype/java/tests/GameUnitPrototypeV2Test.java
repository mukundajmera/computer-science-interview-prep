import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import prototype.v2.GameUnitPrototypeDemo.*;

class GameUnitPrototypeV2Test {

    @Test
    @DisplayName("Clone is a separate object of the same class")
    void testCloneIsSeparateSameClass() {
        Mage mage = new Mage("Wizard", 70, List.of("Fireball"));
        GameUnit clone = mage.cloneUnit();
        assertNotSame(mage, clone);
        assertEquals(Mage.class, clone.getClass());
        assertEquals("Wizard", clone.getName());
        assertEquals(70, clone.getHealth());
    }

    @Test
    @DisplayName("Clone abilities do not share state with the original")
    void testCloneAbilitiesIndependent() {
        Warrior warrior = new Warrior("Knight", 100, List.of("Cleave"));
        GameUnit clone = warrior.cloneUnit();
        clone.addAbility("Rally");
        assertEquals(List.of("Cleave", "Rally"), clone.getAbilities());
        assertEquals(List.of("Cleave"), warrior.getAbilities());
    }

    @Test
    @DisplayName("Constructor copies the ability list")
    void testConstructorCopiesList() {
        List<String> source = new ArrayList<>(List.of("Cleave"));
        Warrior warrior = new Warrior("Knight", 100, source);
        source.add("Other");
        assertEquals(List.of("Cleave"), warrior.getAbilities());
    }

    @Test
    @DisplayName("Damage clamps health at zero")
    void testDamageClamps() {
        Warrior warrior = new Warrior("Knight", 30, List.of());
        warrior.takeDamage(10);
        assertEquals(20, warrior.getHealth());
        warrior.takeDamage(500);
        assertEquals(0, warrior.getHealth());
    }

    @Test
    @DisplayName("Registry spawns independent units and tracks keys")
    void testRegistrySpawn() {
        UnitSpawnerRegistry registry = new UnitSpawnerRegistry();
        assertFalse(registry.hasPrototype("mage"));
        registry.registerPrototype("mage", new Mage("Wizard", 70, List.of("Fireball")));
        assertTrue(registry.hasPrototype("mage"));
        GameUnit first = registry.spawn("mage");
        GameUnit second = registry.spawn("mage");
        first.takeDamage(20);
        assertEquals(50, first.getHealth());
        assertEquals(70, second.getHealth());
    }

    @Test
    @DisplayName("Spawning an unknown key throws")
    void testUnknownKey() {
        UnitSpawnerRegistry registry = new UnitSpawnerRegistry();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> registry.spawn("ghost"));
        assertTrue(error.getMessage().contains("Unknown unit prototype: ghost"));
    }
}
