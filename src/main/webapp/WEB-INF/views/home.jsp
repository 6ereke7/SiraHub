<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${searching ? 'Find Jobs' : 'Find Your Dream Job'}"/>
<c:set var="pageCss" value="home.css"/>
<c:set var="mainClass" value="home"/>
<c:set var="activeNav" value="${searching ? 'jobs' : 'home'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="hero">
    <div class="container hero__inner">
        <h1>Find Your Dream Job <span class="hero__line">with <span class="hero__accent">SiraHub</span></span></h1>
        <p>Explore job opportunities and build a better career future.</p>
        <form class="search" action="${ctx}/#jobs" method="get" role="search">
            <div class="search__fields">
                <label class="search__field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#briefcase"/></svg>
                    <span class="visually-hidden">Job title or company</span>
                    <input type="search" name="q" maxlength="100" placeholder="Job title or company..." value="<c:out value='${q}'/>">
                </label>
                <label class="search__field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#pin"/></svg>
                    <span class="visually-hidden">Location</span>
                    <input type="search" name="location" maxlength="100" placeholder="Location..." value="<c:out value='${location}'/>">
                </label>
            </div>
            <c:if test="${not empty selectedCategory}"><input type="hidden" name="category" value="${selectedCategory.categoryId}"></c:if>
            <button class="btn btn--lime" type="submit"><svg class="icon" aria-hidden="true"><use href="${icons}#search"/></svg>Search Jobs</button>
        </form>
    </div>
</section>

<div class="container home__sections">
    <section id="jobs" aria-labelledby="jobs-heading">
        <div class="section-head">
            <h2 id="jobs-heading">${searching ? 'Open Jobs' : 'Featured Jobs'}</h2>
            <c:choose>
                <c:when test="${searching}"><a href="${ctx}/#jobs">Clear search</a></c:when>
                <c:otherwise><a href="${ctx}/?q=#jobs">View All Jobs <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a></c:otherwise>
            </c:choose>
        </div>

        <c:choose>
            <c:when test="${jobsUnavailable}">
                <p class="notice" role="status">Jobs can't be shown right now. Please try again later.</p>
            </c:when>
            <c:when test="${searching}">
                <p class="results-summary" role="status">
                    <strong>${results.total}</strong> open ${results.total eq 1 ? 'job' : 'jobs'}<c:if test="${not empty q}"> matching &ldquo;<c:out value="${q}"/>&rdquo;</c:if><c:if test="${not empty location}"> in &ldquo;<c:out value="${location}"/>&rdquo;</c:if><c:if test="${not empty selectedCategory}"> under <c:out value="${selectedCategory.name}"/></c:if>
                </p>
                <c:choose>
                    <c:when test="${empty results.jobs}">
                        <p class="notice">No open jobs match your search. Try another word, location or category.</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="job-grid">
                            <c:forEach var="job" items="${results.jobs}"><%@ include file="/WEB-INF/views/common/job-card.jspf" %></c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
                <c:if test="${results.pageCount gt 1}">
                    <nav class="pager" aria-label="Result pages">
                        <c:if test="${results.page gt 1}">
                            <c:url var="previousUrl" value="/"><c:param name="q" value="${q}"/><c:param name="location" value="${location}"/><c:param name="category" value="${selectedCategory.categoryId}"/><c:param name="page" value="${results.page - 1}"/></c:url>
                            <a href="<c:out value='${previousUrl}'/>#jobs" rel="prev">Previous</a>
                        </c:if>
                        <span>Page ${results.page} of ${results.pageCount}</span>
                        <c:if test="${results.page lt results.pageCount}">
                            <c:url var="nextUrl" value="/"><c:param name="q" value="${q}"/><c:param name="location" value="${location}"/><c:param name="category" value="${selectedCategory.categoryId}"/><c:param name="page" value="${results.page + 1}"/></c:url>
                            <a href="<c:out value='${nextUrl}'/>#jobs" rel="next">Next</a>
                        </c:if>
                    </nav>
                </c:if>
            </c:when>
            <c:when test="${empty featuredJobs}">
                <p class="notice">There are no open jobs yet. New jobs appear here once they are approved.</p>
            </c:when>
            <c:otherwise>
                <ul class="job-grid">
                    <c:forEach var="job" items="${featuredJobs}"><%@ include file="/WEB-INF/views/common/job-card.jspf" %></c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>

    <c:if test="${not empty categories}">
        <section aria-labelledby="categories-heading">
            <div class="section-head"><h2 id="categories-heading">Browse by Category</h2></div>
            <ul class="category-grid">
                <c:forEach var="category" items="${categories}">
                    <c:choose>
                        <c:when test="${category.name eq 'Information Technology'}"><c:set var="icon" value="laptop"/></c:when>
                        <c:when test="${category.name eq 'Engineering'}"><c:set var="icon" value="gear"/></c:when>
                        <c:when test="${category.name eq 'Healthcare'}"><c:set var="icon" value="health"/></c:when>
                        <c:when test="${category.name eq 'Education'}"><c:set var="icon" value="education"/></c:when>
                        <c:when test="${category.name eq 'Finance and Accounting'}"><c:set var="icon" value="chart"/></c:when>
                        <c:when test="${category.name eq 'Sales and Marketing'}"><c:set var="icon" value="megaphone"/></c:when>
                        <c:when test="${category.name eq 'Administration'}"><c:set var="icon" value="clipboard"/></c:when>
                        <c:when test="${category.name eq 'Hospitality and Tourism'}"><c:set var="icon" value="bed"/></c:when>
                        <c:when test="${category.name eq 'Agriculture'}"><c:set var="icon" value="leaf"/></c:when>
                        <c:when test="${category.name eq 'Construction'}"><c:set var="icon" value="building"/></c:when>
                        <%-- Categories the Admin adds later (FR-43) --%>
                        <c:otherwise><c:set var="icon" value="briefcase"/></c:otherwise>
                    </c:choose>
                    <li><a href="${ctx}/?category=${category.categoryId}#jobs" <c:if test="${category.categoryId eq selectedCategory.categoryId}">aria-current="true"</c:if>>
                        <svg class="icon" aria-hidden="true"><use href="${icons}#${icon}"/></svg>
                        <span><c:out value="${category.name}"/></span>
                        <small>${category.openJobs} open</small>
                    </a></li>
                </c:forEach>
            </ul>
        </section>
    </c:if>

    <section id="about" aria-labelledby="how-heading">
        <div class="section-head"><h2 id="how-heading">How It Works</h2></div>
        <p class="about-text">SiraHub is a job recruitment platform for job seekers looking for work, employers posting vacancies, HR managers reviewing applications and administrators running the platform.</p>
        <%-- The drawings here and in the hero are placeholders until original photos are approved. --%>
        <div class="how-grid">
            <article class="how-card">
                <img src="${ctx}/assets/img/job-seeker.svg" alt="" width="147" height="129">
                <div>
                    <h3>For Job Seekers</h3>
                    <p>Find a job and follow your application from start to finish.</p>
                    <ol class="steps">
                        <li>Create your account</li>
                        <li>Search for jobs</li>
                        <li>Apply and track progress <span class="soon">Soon</span></li>
                    </ol>
                </div>
                <a class="btn btn--navy" href="${ctx}/?q=#jobs">Find Jobs <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
            </article>
            <article class="how-card">
                <img src="${ctx}/assets/img/employer.svg" alt="" width="147" height="129">
                <div>
                    <h3>For Employers</h3>
                    <p>Post vacancies and find the best talent.</p>
                    <ol class="steps">
                        <li>Create an employer account</li>
                        <li>Post your job for approval</li>
                        <li>View applications</li>
                    </ol>
                </div>
                <%-- Becomes a link when employer registration and posting (FR-20, FR-23) are built. --%>
                <span class="btn btn--navy btn--soon">Post a Job <span class="soon">Soon</span></span>
            </article>
        </div>
    </section>

    <section class="employer-cta" aria-labelledby="employer-heading">
        <svg class="employer-cta__icon" aria-hidden="true"><use href="${icons}#logo"/></svg>
        <div>
            <h2 id="employer-heading">Are you an employer?</h2>
            <p>Reach qualified candidates by posting your vacancies on SiraHub.</p>
        </div>
        <span class="btn btn--lime btn--soon">Post a Vacancy <span class="soon">Coming soon</span></span>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
