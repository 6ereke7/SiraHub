package com.sirahub.model;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * A vacancy as shown to visitors: a row of the jobs table with the names of
 * its company and category.
 */
public class Job {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private int jobId;
    private String title;
    private String companyName;
    private String categoryName;
    private String location;
    private String employmentType;
    private BigDecimal salaryMin;
    private BigDecimal salaryMax;
    private LocalDate deadline;
    private String description;
    private String requirements;
    private String responsibilities;

    public int getJobId() {
        return jobId;
    }

    public void setJobId(int jobId) {
        this.jobId = jobId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public void setEmploymentType(String employmentType) {
        this.employmentType = employmentType;
    }

    public BigDecimal getSalaryMin() {
        return salaryMin;
    }

    public void setSalaryMin(BigDecimal salaryMin) {
        this.salaryMin = salaryMin;
    }

    public BigDecimal getSalaryMax() {
        return salaryMax;
    }

    public void setSalaryMax(BigDecimal salaryMax) {
        this.salaryMax = salaryMax;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequirements() {
        return requirements;
    }

    public void setRequirements(String requirements) {
        this.requirements = requirements;
    }

    public String getResponsibilities() {
        return responsibilities;
    }

    public void setResponsibilities(String responsibilities) {
        this.responsibilities = responsibilities;
    }

    /** The deadline as text, for example "5 Jan 2027". JSTL cannot format a LocalDate. */
    public String getDeadlineText() {
        return deadline == null ? "" : DATE.format(deadline);
    }

    /** The salary range as text, or null when the employer gave no salary. */
    public String getSalaryText() {
        if (salaryMin == null && salaryMax == null) {
            return null;
        }
        DecimalFormat number = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.ENGLISH));
        if (salaryMax == null) {
            return "From ETB " + number.format(salaryMin);
        }
        if (salaryMin == null) {
            return "Up to ETB " + number.format(salaryMax);
        }
        if (salaryMin.compareTo(salaryMax) == 0) {
            return "ETB " + number.format(salaryMin);
        }
        return "ETB " + number.format(salaryMin) + " \u2013 " + number.format(salaryMax);
    }

    /** First letter of the company name, shown in place of a logo. */
    public String getCompanyInitial() {
        if (companyName == null || companyName.isBlank()) {
            return "?";
        }
        String name = companyName.strip();
        return name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
    }
}
