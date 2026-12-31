<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The interviews of the Job Seeker, planned ones first (FR-19). There is no evaluation here. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="seeker.interviews" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="seeker"/>
<c:set var="languagePath" value="/seeker/interviews?page=${interviews.page}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/seeker"><fmt:message key="seeker.back"/></a></p>
    <h1><fmt:message key="seeker.interviews"/></h1>
    <p class="area__intro"><fmt:message key="interview.zone"/></p>

    <c:if test="${interviews.total eq 0}">
        <section class="area__panel"><h2><fmt:message key="interviews.none"/></h2><p class="area__intro"><fmt:message key="seeker.interviews.empty"/></p></section>
    </c:if>
    <c:forEach var="interview" items="${interviews.interviews}">
        <section class="area__panel" aria-labelledby="interview-${interview.interviewId} date-${interview.interviewId} time-${interview.interviewId}">
            <div class="area__head">
                <h2 id="interview-${interview.interviewId}"><a href="${ctx}/seeker/application?id=${interview.applicationId}"><c:out value="${interview.jobTitle}"/></a></h2>
                <p class="state state--INTERVIEW_${interview.status}"><fmt:message key="interview.status.${interview.status}"/></p>
            </div>
            <p class="area__intro"><c:out value="${interview.companyName}"/></p>
            <%@ include file="/WEB-INF/views/hr/interview-facts.jspf" %>
        </section>
    </c:forEach>
    <c:if test="${interviews.pageCount gt 1}">
        <fmt:message key="jobs.pages" var="pagesLabel"/>
        <nav class="pages" aria-label="${pagesLabel}">
            <c:if test="${interviews.page gt 1}"><a class="btn btn--line" href="${ctx}/seeker/interviews?page=${interviews.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
            <span><fmt:message key="jobs.page"><fmt:param value="${interviews.page}"/><fmt:param value="${interviews.pageCount}"/></fmt:message></span>
            <c:if test="${interviews.page lt interviews.pageCount}"><a class="btn btn--line" href="${ctx}/seeker/interviews?page=${interviews.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
        </nav>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
