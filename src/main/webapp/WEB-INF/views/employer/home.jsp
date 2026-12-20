<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- First page of an Employer: the vacancies of the company and how many are in each state (FR-23 to FR-25). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="employer.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="employer"/>
<c:set var="languagePath" value="/employer?page=${vacancies.page}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <div class="area__head">
        <div>
            <p class="area__back"><fmt:message key="employer.title"/></p>
            <h1><c:out value="${company.name}"/></h1>
        </div>
        <div class="area__actions">
            <a class="btn btn--line" href="${ctx}/employer/company"><fmt:message key="company.title"/></a>
            <a class="btn btn--line" href="${ctx}/employer/hr-managers"><fmt:message key="hrm.title"/></a>
            <c:if test="${not company.suspended}"><a class="btn btn--primary" href="${ctx}/employer/vacancy/new"><fmt:message key="vacancy.new"/></a></c:if>
        </div>
    </div>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>

    <section class="area__panel" aria-labelledby="vacancies-heading">
        <h2 id="vacancies-heading"><fmt:message key="employer.vacancies"/></h2>
        <c:choose>
            <c:when test="${vacancies.total eq 0}">
                <p class="area__intro"><fmt:message key="employer.empty"/></p>
            </c:when>
            <c:otherwise>
                <dl class="counts">
                    <div><dt><fmt:message key="employer.total"/></dt><dd>${vacancies.total}</dd></div>
                    <c:forEach var="entry" items="${counts}">
                        <%-- Rejected and expired are shown only when there are some. --%>
                        <c:if test="${entry.value gt 0 or (entry.key ne 'REJECTED' and entry.key ne 'EXPIRED')}">
                            <div><dt><fmt:message key="state.${entry.key}"/></dt><dd>${entry.value}</dd></div>
                        </c:if>
                    </c:forEach>
                </dl>
                <ul class="vacancies">
                    <c:forEach var="job" items="${vacancies.jobs}">
                        <li>
                            <h3><a href="${ctx}/employer/vacancy?id=${job.jobId}"><c:out value="${job.title}"/></a></h3>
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
                        <c:if test="${vacancies.page gt 1}"><a class="btn btn--line" href="${ctx}/employer?page=${vacancies.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                        <span><fmt:message key="jobs.page"><fmt:param value="${vacancies.page}"/><fmt:param value="${vacancies.pageCount}"/></fmt:message></span>
                        <c:if test="${vacancies.page lt vacancies.pageCount}"><a class="btn btn--line" href="${ctx}/employer?page=${vacancies.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                    </nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
