package com.k2.firetvoverlay;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class SportsPreviewTest {
    @Test public void choosesSportsNotWeatherAndPreservesProfile() {
        OverlayConfig.Profile weather=OverlayConfig.preset(OverlayConfig.WEATHER,0);
        OverlayConfig.Profile sports=OverlayConfig.preset(OverlayConfig.TICKER,1)
            .put("enabled",false).put("days",0).put("position","Top center")
            .put("leagueMask",6).put("duration",12);
        OverlayConfig.Profile second=OverlayConfig.preset(OverlayConfig.TICKER,2);
        OverlayConfig.Profile selected=OverlayConfig.sportsPreview(Arrays.asList(weather,sports,second));
        assertEquals(sports.s("id"),selected.s("id"));
        assertEquals(6,selected.n("leagueMask"));
        assertEquals("Top center",selected.s("position"));
        assertEquals(12,selected.n("duration"));
        assertFalse(selected.b("enabled"));
        assertEquals(0,selected.n("days"));
        assertNotSame(sports,selected);
        selected.put("enabled",true);
        assertFalse(sports.b("enabled"));
    }

    @Test public void missingSportsUsesTemporaryDefault() {
        OverlayConfig.Profile weather=OverlayConfig.preset(OverlayConfig.WEATHER,0);
        assertTrue(OverlayConfig.sportsPreview(Collections.singletonList(weather)).ticker());
        assertTrue(OverlayConfig.sportsPreview(Collections.emptyList()).ticker());
        assertEquals(1,OverlayConfig.sportsPreview(Collections.emptyList()).n("leagueMask"));
    }
}
