package com.sirahub.model;

import java.util.List;

/** One page of a list of interviews (NFR-12). */
public class InterviewPage {

    private final List<Interview> interviews;
    private final int total;
    private final int page;
    private final int pageCount;

    public InterviewPage(List<Interview> interviews, int total, int page, int pageCount) {
        this.interviews = List.copyOf(interviews);
        this.total = total;
        this.page = page;
        this.pageCount = pageCount;
    }

    public List<Interview> getInterviews() {
        return interviews;
    }

    /** Number of interviews on all pages together. */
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
