package com.sirahub.model;

/**
 * Profile analytics of one Job Seeker, counted from profile_views,
 * post_impressions and search_appearances: one count per person and day.
 * Only the owner sees them.
 */
public class ProfileStats {

    /** The periods of the summary on the profile, in days. */
    public static final int VIEW_DAYS = 90;
    public static final int IMPRESSION_DAYS = 7;
    public static final int SEARCH_DAYS = 7;

    private final int profileViews;
    private final int postImpressions;
    private final int searchAppearances;

    public ProfileStats(int profileViews, int postImpressions, int searchAppearances) {
        this.profileViews = profileViews;
        this.postImpressions = postImpressions;
        this.searchAppearances = searchAppearances;
    }

    public int getProfileViews() {
        return profileViews;
    }

    public int getPostImpressions() {
        return postImpressions;
    }

    public int getSearchAppearances() {
        return searchAppearances;
    }

    public int getViewDays() {
        return VIEW_DAYS;
    }

    public int getImpressionDays() {
        return IMPRESSION_DAYS;
    }

    public int getSearchDays() {
        return SEARCH_DAYS;
    }
}
