import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class Base62EncoderV2Test {

    @Test
    public void testEncodeAndDecodeNormalCase() {
        long original = 123456789L;
        String encoded = Base62EncoderV2.encode(original);
        long decoded = Base62EncoderV2.decode(encoded);
        
        Assertions.assertEquals(original, decoded, "Decoding the encoded value should return the original number.");
        Assertions.assertNotNull(encoded, "Encoded string should not be null.");
    }

    @Test
    public void testZeroInputReturnsFirstAlphabetCharacter() {
        String encoded = Base62EncoderV2.encode(0L);
        
        Assertions.assertEquals("0", encoded, "Encoding 0 should return the first character of the alphabet.");
        Assertions.assertEquals(0L, Base62EncoderV2.decode("0"), "Decoding '0' should return 0.");
    }

    @Test
    public void testNegativeInputThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62EncoderV2.encode(-1L);
        }, "Encoding a negative number should throw an IllegalArgumentException.");
    }

    @Test
    public void testInvalidCharacterThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62EncoderV2.decode("!");
        }, "Decoding a string with invalid characters should throw an IllegalArgumentException.");
    }
}
