package com.sirahub.model;

import java.util.List;

/** An open vacancy recommended to a Job Seeker, with the words of their profile that it matches. */
public class Recommendation {

    private final Job job;
    private final List<String> matches;

    public Recommendation(Job job, List<String> matches) {
        this.job = job;
        this.matches = List.copyOf(matches);
    }

    public Job getJob() {
        return job;
    }

    /** Skills and titles of the profile found in the vacancy, at most three. */
    public List<String> getMatches() {
        return matches;
    }
}
