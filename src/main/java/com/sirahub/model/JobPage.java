package com.sirahub.model;

import java.util.List;

/** One page of vacancy search results (NFR-12). */
public class JobPage {

    private final List<Job> jobs;
    private final int total;
    private final int page;
    private final int pageCount;

    public JobPage(List<Job> jobs, int total, int page, int pageCount) {
        this.jobs = List.copyOf(jobs);
        this.total = total;
        this.page = page;
        this.pageCount = pageCount;
    }

    public List<Job> getJobs() {
        return jobs;
    }

    /** Number of matching vacancies on all pages together. */
    public int getTotal() {
        return total;
    }

    /** Current page, starting at 1. */
    public int getPage() {
        return page;
    }

    public int getPageCount() {
        return pageCount;
    }
}
