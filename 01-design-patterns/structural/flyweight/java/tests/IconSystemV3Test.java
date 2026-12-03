import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class IconSystemV3Test {

    @BeforeEach
    void resetFactory() {
        IconAssetFactory.reset();
    }

    @Test
    @DisplayName("Toolbar reuses icon assets with extrinsic button state")
    void testToolbarReuse() {
        Toolbar toolbar = new Toolbar();
        toolbar.addButton("save", 0, 0, 24, "blue", true);
        toolbar.addButton("save", 32, 0, 32, "gray", false);
        toolbar.addButton("search", 64, 0, 24, "blue", true);
        assertEquals(3, toolbar.getButtonCount());
        assertEquals(2, toolbar.getAssetCount());
        assertEquals("save at (0,0), size=24, tint=blue, enabled=true", toolbar.render().get(0));
        assertEquals("save at (32,0), size=32, tint=gray, enabled=false", toolbar.render().get(1));
        assertEquals("search at (64,0), size=24, tint=blue, enabled=true", toolbar.render().get(2));
    }

    @Test
    @DisplayName("Factory loads each asset once and returns the same object")
    void testFactoryIdentity() {
        assertSame(IconAssetFactory.getAsset("save"), IconAssetFactory.getAsset("save"));
        assertEquals(1, IconAssetFactory.getAssetCount());
    }

    @Test
    @DisplayName("Known icons get their registered path")
    void testKnownPath() {
        assertEquals("M4,4 L20,4 L20,20 L4,20 Z", IconAssetFactory.getAsset("save").getVectorPath());
    }

    @Test
    @DisplayName("Unknown icon gets a shared placeholder path")
    void testUnknownIcon() {
        IconAsset asset = IconAssetFactory.getAsset("mystery");
        // Python v3 appends a comment with the icon name; Java uses the bare placeholder.
        assertEquals("M0,0 L1,1", asset.getVectorPath());
        assertSame(asset, IconAssetFactory.getAsset("mystery"));
    }

    @Test
    @DisplayName("Empty toolbar renders nothing")
    void testEmptyToolbar() {
        Toolbar toolbar = new Toolbar();
        assertTrue(toolbar.render().isEmpty());
        assertEquals(0, toolbar.getButtonCount());
        assertEquals(0, toolbar.getAssetCount());
    }

    @Test
    @DisplayName("Asset count is shared across toolbars until reset")
    void testAssetPoolIsGlobal() {
        // Pinned as current behavior: the Java factory is static; Python keeps one pool per toolbar.
        Toolbar a = new Toolbar();
        Toolbar b = new Toolbar();
        a.addButton("save", 0, 0, 24, "blue", true);
        assertEquals(1, b.getAssetCount());
        IconAssetFactory.reset();
        assertEquals(0, a.getAssetCount());
    }

    @Test
    @DisplayName("Rendering a button reads the asset name and extrinsic state")
    void testRenderUsesButtonState() {
        Toolbar toolbar = new Toolbar();
        toolbar.addButton("settings", 5, 6, 16, "red", false);
        assertEquals("settings at (5,6), size=16, tint=red, enabled=false", toolbar.render().get(0));
    }
}
