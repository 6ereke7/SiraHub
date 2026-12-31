<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- My Jobs (Employer) and Manage Jobs (HR Manager): the vacancies of the company and how many are in each
     state (FR-23 to FR-25). HRJobServlet sets jobBase, jobsPath and applicationsPath; the Employer has the defaults. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="jobBase" value="${empty jobBase ? '/employer/vacancy' : jobBase}"/>
<c:set var="jobsPath" value="${empty jobsPath ? '/employer/jobs' : jobsPath}"/>
<fmt:message key="${currentUser.hrManager ? 'work.nav.manageJobs' : 'work.nav.jobs'}" var="pageTitle"/>
<c:set var="workNav" value="jobs"/>
<c:set var="languagePath" value="${jobsPath}?page=${vacancies.page}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <div class="area__head">
        <div>
            <p class="area__back"><c:out value="${company.name}"/></p>
            <h1>${pageTitle}</h1>
        </div>
        <c:if test="${not company.suspended}">
            <div class="area__actions"><a class="btn btn--primary" href="${ctx}${jobBase}/new"><fmt:message key="vacancy.new"/></a></div>
        </c:if>
    </div>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>
    <c:if test="${currentUser.hrManager}"><p class="area__intro"><fmt:message key="work.jobs.hr.intro"/></p></c:if>

    <section class="area__panel" aria-labelledby="vacancies-heading">
        <h2 id="vacancies-heading"><fmt:message key="employer.vacancies"/></h2>
        <c:choose>
            <c:when test="${vacancies.total eq 0}">
                <p class="area__intro"><fmt:message key="employer.empty"/></p>
            </c:when>
            <c:otherwise>
                <dl class="counts">
                    <div><dt><fmt:message key="employer.total"/></dt><dd>${vacancies.total}</dd></div>
                    <c:forEach var="entry" items="${stateCounts}">
                        <%-- Rejected and expired are shown only when there are some. --%>
                        <c:if test="${entry.value gt 0 or (entry.key ne 'REJECTED' and entry.key ne 'EXPIRED')}">
                            <div><dt><fmt:message key="state.${entry.key}"/></dt><dd>${entry.value}</dd></div>
                        </c:if>
                    </c:forEach>
                </dl>
                <ul class="vacancies">
                    <c:forEach var="job" items="${vacancies.jobs}">
                        <li>
                            <h3><a href="${ctx}${jobBase}?id=${job.jobId}"><c:out value="${job.title}"/></a></h3>
                            <p class="state state--${job.state}"><fmt:message key="state.${job.state}"/></p>
                            <p class="vacancies__dates">
                                <span><fmt:message key="vacancy.posted"/> ${job.postedOn.dayOfMonth} <fmt:message key="month.${job.postedOn.monthValue}"/> ${job.postedOn.year}</span>
                                <span><fmt:message key="job.deadline"/> ${job.deadline.dayOfMonth} <fmt:message key="month.${job.deadline.monthValue}"/> ${job.deadline.year}</span>
                                <c:set var="count" value="${applicationCounts[job.jobId] + 0}"/>
                                <c:if test="${count gt 0}"><span>${count} <fmt:message key="${count eq 1 ? 'applications.count.one' : 'applications.count.many'}"/></span></c:if>
                            </p>
                        </li>
                    </c:forEach>
                </ul>
                <c:if test="${vacancies.pageCount gt 1}">
                    <fmt:message key="jobs.pages" var="pagesLabel"/>
                    <nav class="pages" aria-label="${pagesLabel}">
                        <c:if test="${vacancies.page gt 1}"><a class="btn btn--line" href="${ctx}${jobsPath}?page=${vacancies.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                        <span><fmt:message key="jobs.page"><fmt:param value="${vacancies.page}"/><fmt:param value="${vacancies.pageCount}"/></fmt:message></span>
                        <c:if test="${vacancies.page lt vacancies.pageCount}"><a class="btn btn--line" href="${ctx}${jobsPath}?page=${vacancies.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                    </nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
