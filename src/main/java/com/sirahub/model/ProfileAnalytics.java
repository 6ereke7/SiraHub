package com.sirahub.model;

import java.util.List;
import java.util.Map;

/**
 * The "Show all" page of the profile analytics: each figure over the last 7,
 * 28 and 90 days, and who viewed the profile, by role. Only the owner sees it.
 */
public class ProfileAnalytics {

    /** The periods, in days. */
    public static final List<Integer> PERIODS = List.of(7, 28, 90);

    /** One figure over the periods above. */
    public static class Row {

        private final String key;
        private final List<Integer> counts;

        public Row(String key, List<Integer> counts) {
            this.key = key;
            this.counts = List.copyOf(counts);
        }

        /** "views", "impressions" or "searches". */
        public String getKey() {
            return key;
        }

        public List<Integer> getCounts() {
            return counts;
        }
    }

    private final List<Row> rows;
    private final Map<String, Integer> viewerRoles;

    public ProfileAnalytics(List<Row> rows, Map<String, Integer> viewerRoles) {
        this.rows = List.copyOf(rows);
        this.viewerRoles = Map.copyOf(viewerRoles);
    }

    public List<Row> getRows() {
        return rows;
    }

    public List<Integer> getPeriods() {
        return PERIODS;
    }

    /** Distinct viewers of the last 90 days by the role of their account: "Job Seeker", "Employer" and so on. */
    public Map<String, Integer> getViewerRoles() {
        return viewerRoles;
    }
}
