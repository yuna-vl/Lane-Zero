package com.lanezero.logic;

import java.util.stream.IntStream;

/**
 * Orders race participants by finish time using plain arrays.
 */
public class LeaderboardService {

    /**
     * Returns player indices sorted from fastest to slowest finish time.
     * Players with a finish time {@code <= 0} (did not finish) are placed last.
     */
    public static int[] sortByTime(String[] names, double[] times) {
        if (names == null || times == null) {
            throw new IllegalArgumentException("Names and times must not be null");
        }
        if (names.length != times.length) {
            throw new IllegalArgumentException("Names and times must have the same length");
        }

        return IntStream.range(0, times.length)
                .boxed()
                .sorted((a, b) -> compareTimes(times[a], times[b]))
                .mapToInt(Integer::intValue)
                .toArray();
    }

    private static int compareTimes(double timeA, double timeB) {
        boolean dnfA = timeA <= 0.0;
        boolean dnfB = timeB <= 0.0;
        if (dnfA != dnfB) {
            return dnfA ? 1 : -1;
        }
        if (dnfA) {
            return 0;
        }
        return Double.compare(timeA, timeB);
    }
}
