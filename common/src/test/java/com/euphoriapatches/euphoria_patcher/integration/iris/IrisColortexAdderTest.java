package com.euphoriapatches.euphoria_patcher.integration.iris;

import com.euphoriapatches.euphoria_patcher.TestEnvironment;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IrisColortexAdderTest {

    @BeforeAll
    static void setUp() {
        TestEnvironment.init();
    }

    private static Set<Integer> targets(int count) {
        Set<Integer> targets = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) {
            targets.add(i);
        }
        return targets;
    }

    private static List<Integer> asList(Set<Integer> targets) {
        return new ArrayList<>(targets);
    }

    @Test
    void sixteenMoreAreAddedToTheOldIrisAmount() {
        assertEquals(asList(targets(32)), asList(IrisColortexAdder.withAdditionalRenderTargets(targets(16))));
    }

    @Test
    void sixteenMoreAreAddedToTheModernIrisAmount() {
        assertEquals(asList(targets(48)), asList(IrisColortexAdder.withAdditionalRenderTargets(targets(32))));
    }

    @Test
    void whatAnotherModAddedIsKeptAndExtended() {
        Set<Integer> first = IrisColortexAdder.withAdditionalRenderTargets(targets(16));

        assertEquals(asList(targets(48)), asList(IrisColortexAdder.withAdditionalRenderTargets(first)));
    }

    @Test
    void theNewTargetsStartAboveTheHighestOneEvenIfSomeAreMissing() {
        Set<Integer> extended = IrisColortexAdder.withAdditionalRenderTargets(new LinkedHashSet<>(Arrays.asList(5, 0)));

        assertEquals(18, extended.size());
        assertTrue(extended.containsAll(Arrays.asList(0, 5, 6, 21)));
        assertFalse(extended.contains(22));
    }

    @Test
    void theSetIsMadeOfJdkClassesOnly() {
        Set<Integer> extended = IrisColortexAdder.withAdditionalRenderTargets(targets(32));

        assertTrue(extended.getClass().getName().startsWith("java."), extended.getClass().getName());
    }

    @Test
    void theSetCanNotBeChangedAndTheOriginalIsLeftAlone() {
        Set<Integer> original = targets(16);
        Set<Integer> extended = IrisColortexAdder.withAdditionalRenderTargets(original);

        assertThrows(UnsupportedOperationException.class, () -> extended.add(100));
        assertEquals(16, original.size());
    }
}
