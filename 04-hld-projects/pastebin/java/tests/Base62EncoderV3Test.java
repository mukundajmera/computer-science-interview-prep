import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class Base62EncoderV3Test {

    @Test
    public void testPermutationIsReversible() {
        long originalId = 12345L;
        long key = Base62EncoderV3.DEFAULT_FEISTEL_KEY;
        
        long permuted = Base62EncoderV3.permuteId(originalId, key);
        long restored = Base62EncoderV3.unpermuteId(permuted, key);
        
        Assertions.assertEquals(originalId, restored, "Permutation should be reversible");
    }

    @Test
    public void testPermuteIdBoundaryConditions() {
        long key = Base62EncoderV3.DEFAULT_FEISTEL_KEY;
        
        // Test lower bound
        long minId = 0L;
        long permutedMin = Base62EncoderV3.permuteId(minId, key);
        Assertions.assertEquals(minId, Base62EncoderV3.unpermuteId(permutedMin, key));
        
        // Test upper bound (32-bit mask)
        long maxId = 0xFFFFFFFFL;
        long permutedMax = Base62EncoderV3.permuteId(maxId, key);
        Assertions.assertEquals(maxId, Base62EncoderV3.unpermuteId(permutedMax, key));
    }

    @Test
    public void testPermuteIdRejectsOutOfRange() {
        long key = Base62EncoderV3.DEFAULT_FEISTEL_KEY;
        long tooLarge = 0xFFFFFFFFL + 1L;
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62EncoderV3.permuteId(tooLarge, key);
        }, "Should reject ID larger than 32-bit range");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Base62EncoderV3.permuteId(-1L, key);
        }, "Should reject negative ID");
    }
}
