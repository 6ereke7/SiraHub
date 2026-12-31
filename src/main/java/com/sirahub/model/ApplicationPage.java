package com.sirahub.model;

import java.util.List;

/** One page of a list of applications (NFR-12). */
public class ApplicationPage {

    private final List<Application> applications;
    private final int total;
    private final int page;
    private final int pageCount;

    public ApplicationPage(List<Application> applications, int total, int page, int pageCount) {
        this.applications = List.copyOf(applications);
        this.total = total;
        this.page = page;
        this.pageCount = pageCount;
    }

    public List<Application> getApplications() {
        return applications;
    }

    /** Number of applications on all pages together. */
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
