package v2_extended;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class AbrTranscoderLadderTest {

    @Test
    public void testTranscodeSegmentResilientNormalCase() {
        List<String> nodes = Arrays.asList("gpu-1", "gpu-2");
        AbrTranscoderLadder ladder = new AbrTranscoderLadder(nodes);
        
        Map<String, AbrTranscoderLadder.RenditionOutput> result = ladder.transcodeSegmentResilient("stream1", 10, 2.0);
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals(4, result.size());
        Assertions.assertTrue(result.containsKey("1080p"));
        // 10 * 2.0 = 20.0, floor(20.0/2.0)*2.0 = 20.0
        Assertions.assertEquals(20.0, result.get("1080p").keyframeTs);
    }

    @Test
    public void testTranscodeSegmentResilientHandlesNodeFailure() {
        List<String> nodes = Arrays.asList("gpu-1", "gpu-2");
        AbrTranscoderLadder ladder = new AbrTranscoderLadder(nodes);
        
        ladder.failNode("gpu-1");
        ladder.failNode("gpu-2");
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            ladder.transcodeSegmentResilient("stream1", 1);
        });
    }

    @Test
    public void testTranscodeSegmentResilientKeyframeAlignment() {
        List<String> nodes = Arrays.asList("gpu-1");
        AbrTranscoderLadder ladder = new AbrTranscoderLadder(nodes);
        
        // segmentId 5, interval 3.0 -> 5 * 3.0 = 15.0. floor(15.0/3.0)*3.0 = 15.0
        Map<String, AbrTranscoderLadder.RenditionOutput> result = ladder.transcodeSegmentResilient("s1", 5, 3.0);
        
        double ts = result.get("360p").keyframeTs;
        Assertions.assertEquals(15.0, ts);
        
        // Verify all renditions share the same timestamp
        for (AbrTranscoderLadder.RenditionOutput output : result.values()) {
            Assertions.assertEquals(ts, output.keyframeTs);
        }
    }
}
