<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One application with its status, for the Job Seeker who sent it (FR-17, FR-18). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${application.jobTitle}"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="seeker"/>
<c:set var="languagePath" value="/seeker/application?id=${application.applicationId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/seeker"><fmt:message key="seeker.back"/></a></p>
    <div class="area__head">
        <div>
            <h1><c:out value="${application.jobTitle}"/></h1>
            <p class="area__intro"><c:out value="${application.companyName}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'sent' and application.status eq 'SUBMITTED'}"><div class="alert alert--success" role="status"><fmt:message key="application.notice.sent"/></div></c:when>
        <c:when test="${param.notice eq 'withdrawn' and application.status eq 'WITHDRAWN'}"><div class="alert alert--success" role="status"><fmt:message key="application.notice.withdrawn"/></div></c:when>
        <c:when test="${param.notice eq 'exists' or param.notice eq 'locked'}"><div class="alert alert--error" role="alert"><fmt:message key="application.notice.${param.notice}"/></div></c:when>
    </c:choose>

    <section class="area__panel area__state" aria-labelledby="state-heading">
        <h2 id="state-heading" class="visually-hidden"><fmt:message key="vacancy.state"/></h2>
        <p class="state state--${application.status}"><fmt:message key="application.status.${application.status}"/></p>
        <p><fmt:message key="application.status.${application.status}.text"/><c:if test="${application.status eq 'INTERVIEW_SCHEDULED'}"> <a href="${ctx}/seeker/interviews"><fmt:message key="seeker.interviews"/></a></c:if></p>
    </section>

    <c:set var="cvPath" value="/seeker/application/cv"/>
    <%@ include file="/WEB-INF/views/common/application-details.jspf" %>

    <c:if test="${application.withdrawable}">
        <%-- Withdrawing is final, so it takes two steps. This works without JavaScript. --%>
        <details class="area__panel area__close">
            <summary><fmt:message key="application.withdraw"/></summary>
            <p class="area__intro"><fmt:message key="application.withdraw.text"/></p>
            <form method="post" action="${ctx}/seeker/application/withdraw">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${application.applicationId}">
                <button type="submit" class="btn btn--danger"><fmt:message key="application.withdraw.confirm"/></button>
            </form>
        </details>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
