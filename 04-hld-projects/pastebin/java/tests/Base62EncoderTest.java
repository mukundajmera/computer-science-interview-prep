import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class Base62EncoderTest {

    @Test
    public void testEncodeAndDecodeNormalCase() {
        long original = 123456789L;
        String encoded = Base62Encoder.encode(original);
        long decoded = Base62Encoder.decode(encoded);
        
        Assertions.assertEquals(original, decoded, "Decoded value should match the original input");
        Assertions.assertNotNull(encoded);
    }

    @Test
    public void testEncodeZeroBoundaryCase() {
        String encodedZero = Base62Encoder.encode(0L);
        Assertions.assertEquals("0", encodedZero, "Encoding 0 should return the first character of the alphabet");
        
        long decodedZero = Base62Encoder.decode("0");
        Assertions.assertEquals(0L, decodedZero, "Decoding '0' should return 0");
    }

    @Test
    public void testInvalidInputThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62Encoder.encode(-1L);
        }, "Encoding a negative number should throw IllegalArgumentException");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62Encoder.decode("");
        }, "Decoding an empty string should throw IllegalArgumentException");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62Encoder.decode("abc!");
        }, "Decoding a string with invalid characters should throw IllegalArgumentException");
    }
}
