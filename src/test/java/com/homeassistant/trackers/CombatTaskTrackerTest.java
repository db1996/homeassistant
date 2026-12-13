package com.homeassistant.trackers;

import org.junit.Test;

import java.util.regex.Matcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CombatTaskTrackerTest {
    private static Matcher match(String message) {
        Matcher matcher = CombatTaskTracker.COMBAT_TASK_PATTERN.matcher(message);
        assertTrue(message, matcher.matches());
        return matcher;
    }

    @Test
    public void taskNameWithoutPointsSuffix() {
        Matcher m = match("Congratulations, you've completed an easy combat task: A Slow Death (1 point).");
        assertEquals("A Slow Death", m.group("task"));
        assertEquals("easy", m.group("tier"));
    }

    @Test
    public void pluralPointsAndHigherTiers() {
        Matcher m = match("Congratulations, you've completed a grandmaster combat task: Perfect Olm (Trio) (6 points).");
        assertEquals("Perfect Olm (Trio)", m.group("task"));
        assertEquals("grandmaster", m.group("tier"));
    }
}
