<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Vacancies that wait for the Admin's decision, longest waiting first (FR-42). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="approval.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/admin/vacancies?page=${vacancies.page}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="approval.title"/></h1>

    <section class="area__panel" aria-labelledby="pending-heading">
        <h2 id="pending-heading"><c:choose>
            <c:when test="${vacancies.total eq 0}"><fmt:message key="approval.none"/></c:when>
            <c:otherwise>${vacancies.total} <fmt:message key="${vacancies.total eq 1 ? 'approval.count.one' : 'approval.count.many'}"/></c:otherwise>
        </c:choose></h2>
        <c:if test="${vacancies.total eq 0}"><p class="area__intro"><fmt:message key="approval.none.text"/></p></c:if>
        <c:if test="${vacancies.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="job" items="${vacancies.jobs}">
                    <li>
                        <h3><a href="${ctx}/admin/vacancy?id=${job.jobId}"><c:out value="${job.title}"/></a></h3>
                        <p class="state state--${job.state}"><fmt:message key="state.${job.state}"/></p>
                        <p class="vacancies__dates">
                            <span><c:out value="${job.companyName}"/></span>
                            <span><fmt:message key="vacancy.posted"/> ${job.postedOn.dayOfMonth} <fmt:message key="month.${job.postedOn.monthValue}"/> ${job.postedOn.year}</span>
                            <span><fmt:message key="job.deadline"/> ${job.deadline.dayOfMonth} <fmt:message key="month.${job.deadline.monthValue}"/> ${job.deadline.year}</span>
                        </p>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${vacancies.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${vacancies.page gt 1}"><a class="btn btn--line" href="${ctx}/admin/vacancies?page=${vacancies.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${vacancies.page}"/><fmt:param value="${vacancies.pageCount}"/></fmt:message></span>
                    <c:if test="${vacancies.page lt vacancies.pageCount}"><a class="btn btn--line" href="${ctx}/admin/vacancies?page=${vacancies.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
