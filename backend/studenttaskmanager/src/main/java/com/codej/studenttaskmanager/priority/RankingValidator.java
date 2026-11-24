package com.codej.studenttaskmanager.priority;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RankingValidator {

    static final int MAX_REASON_LENGTH = 200;

    private RankingValidator() {
    }

    /** True when every id appears exactly once, ranks are exactly 1..N, and every reason is 1-200 chars. */
    public static boolean isValid(List<AiRanking> rankings, Set<String> taskIds) {
        if (rankings == null || taskIds == null || rankings.size() != taskIds.size()) {
            return false;
        }
        Set<String> seenIds = new HashSet<>();
        Set<Integer> seenRanks = new HashSet<>();
        for (AiRanking r : rankings) {
            if (r == null || r.taskId() == null || !taskIds.contains(r.taskId()) || !seenIds.add(r.taskId())) {
                return false;
            }
            if (r.rank() < 1 || r.rank() > taskIds.size() || !seenRanks.add(r.rank())) {
                return false;
            }
            if (r.reason() == null || r.reason().isBlank() || r.reason().length() > MAX_REASON_LENGTH) {
                return false;
            }
        }
        return true;
    }
}
