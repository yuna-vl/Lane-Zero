package com.lanezero.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LeaderboardServiceTest {

    @Test
    void sortByTimeOrdersFastestFirst() {
        String[] names = { "Alice", "Bob", "Cara" };
        double[] times = { 45.2, 38.5, 51.0 };

        int[] order = LeaderboardService.sortByTime(names, times);

        assertArrayEquals(new int[] { 1, 0, 2 }, order);
    }

    @Test
    void didNotFinishWithZeroTimeGoesLast() {
        String[] names = { "Alice", "Bob", "Cara" };
        double[] times = { 0.0, 42.0, 39.0 };

        int[] order = LeaderboardService.sortByTime(names, times);

        assertArrayEquals(new int[] { 2, 1, 0 }, order);
    }

    @Test
    void negativeTimeAlsoGoesLast() {
        String[] names = { "Alice", "Bob", "Cara" };
        double[] times = { -1.0, 35.0, 40.0 };

        int[] order = LeaderboardService.sortByTime(names, times);

        assertArrayEquals(new int[] { 1, 2, 0 }, order);
    }

    @Test
    void emptyInputsReturnEmptyOrder() {
        int[] order = LeaderboardService.sortByTime(new String[0], new double[0]);
        assertArrayEquals(new int[0], order);
    }
}
