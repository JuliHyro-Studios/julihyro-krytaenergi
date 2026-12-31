package com.julihyro.jke.common;

import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.common.render.ProgressBarLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommonLayoutTest {

    @Test
    void singleBarCutsWhenFaceIsPort() {
        assertNotNull(ProgressBarLayout.computeSingleBar(PortMode.DISABLED));
        assertNull(ProgressBarLayout.computeSingleBar(PortMode.INPUT));
        assertNull(ProgressBarLayout.computeSingleBar(PortMode.OUTPUT));
    }

    @Test
    void multiblockBarCenteredOnOddAndEvenWidths() {
        ProgressBarLayout.BarRect even2 = ProgressBarLayout.computeMultiblockBar(2, 5);
        assertEquals(1.0f, (even2.uMin() + even2.uMax()) / 2.0f, 0.0001f);
        assertEquals(4.0f / 16.0f, even2.uMax() - even2.uMin(), 0.0001f);

        ProgressBarLayout.BarRect odd3 = ProgressBarLayout.computeMultiblockBar(3, 6);
        assertEquals(1.5f, (odd3.uMin() + odd3.uMax()) / 2.0f, 0.0001f);
        assertEquals(4.0f / 16.0f, odd3.uMax() - odd3.uMin(), 0.0001f);
    }
}
