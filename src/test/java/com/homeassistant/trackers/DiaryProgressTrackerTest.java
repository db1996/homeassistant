package com.homeassistant.trackers;

import net.runelite.api.gameval.VarbitID;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DiaryProgressTrackerTest {
    @Test
    public void completeVarbitsAreCompleteFromOne() {
        assertFalse(DiaryProgressTracker.isComplete(VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE, 0));
        assertTrue(DiaryProgressTracker.isComplete(VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE, 1));
        assertTrue(DiaryProgressTracker.isComplete(VarbitID.KARAMJA_DIARY_ELITE_COMPLETE, 1));
    }

    @Test
    public void karamjaEasyToHardAreOnlyCompleteFromTwo() {
        for (int varbit : new int[]{VarbitID.ATJUN_EASY_DONE, VarbitID.ATJUN_MED_DONE, VarbitID.ATJUN_HARD_DONE}) {
            assertFalse(DiaryProgressTracker.isComplete(varbit, 0));
            assertFalse(DiaryProgressTracker.isComplete(varbit, 1)); // started, not done
            assertTrue(DiaryProgressTracker.isComplete(varbit, 2));
        }
    }
}
