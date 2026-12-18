package com.sirahub.model;

/** A row of the job_categories table, with its number of open vacancies. */
public class JobCategory {

    private final int categoryId;
    private final String name;
    private final int openJobs;

    public JobCategory(int categoryId, String name, int openJobs) {
        this.categoryId = categoryId;
        this.name = name;
        this.openJobs = openJobs;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public int getOpenJobs() {
        return openJobs;
    }
}
