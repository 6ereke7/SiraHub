<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The interviews of the company, planned ones first (FR-33, FR-34). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="interviews.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/hr/interviews?status=${status}&page=${interviews.page}"/>
<c:set var="workNav" value="interviews"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/hr"><fmt:message key="hr.back"/></a></p>
    <h1><fmt:message key="interviews.title"/></h1>
    <p class="area__intro"><fmt:message key="interview.zone"/></p>

    <section class="area__panel" aria-labelledby="interviews-heading">
        <h2 id="interviews-heading"><c:choose>
            <c:when test="${interviews.total eq 0}"><fmt:message key="interviews.none"/></c:when>
            <c:otherwise>${interviews.total} <fmt:message key="${interviews.total eq 1 ? 'interviews.count.one' : 'interviews.count.many'}"/></c:otherwise>
        </c:choose></h2>
        <form method="get" action="${ctx}/hr/interviews" class="area__form">
            <div class="form__field">
                <label for="status"><fmt:message key="vacancy.state"/></label>
                <select id="status" name="status">
                    <option value=""><fmt:message key="hr.filter.all"/></option>
                    <c:forEach var="value" items="${statuses}"><option value="${value}" <c:if test="${value eq status}">selected</c:if>><fmt:message key="interview.status.${value}"/></option></c:forEach>
                </select>
            </div>
            <button type="submit" class="btn btn--line"><fmt:message key="hr.filter.apply"/></button>
        </form>
        <c:if test="${interviews.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="interview" items="${interviews.interviews}">
                    <li>
                        <h3><a href="${ctx}/hr/application?id=${interview.applicationId}#interview-${interview.interviewId}"><c:out value="${interview.seekerName}"/></a></h3>
                        <p class="state state--INTERVIEW_${interview.status}"><fmt:message key="interview.status.${interview.status}"/></p>
                        <p class="vacancies__dates">
                            <span><c:out value="${interview.jobTitle}"/></span>
                            <span>${interview.startsAt.dayOfMonth} <fmt:message key="month.${interview.startsAt.monthValue}"/> ${interview.startsAt.year}, ${interview.time}</span>
                            <span><fmt:message key="interview.mode.${interview.mode}"/></span>
                            <c:if test="${not empty interview.location}"><span><c:out value="${interview.location}"/></span></c:if>
                            <c:if test="${not empty interview.meetingLink}"><span><c:out value="${interview.meetingLink}"/></span></c:if>
                        </p>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${interviews.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${interviews.page gt 1}"><a class="btn btn--line" href="${ctx}/hr/interviews?status=${status}&amp;page=${interviews.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${interviews.page}"/><fmt:param value="${interviews.pageCount}"/></fmt:message></span>
                    <c:if test="${interviews.page lt interviews.pageCount}"><a class="btn btn--line" href="${ctx}/hr/interviews?status=${status}&amp;page=${interviews.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
