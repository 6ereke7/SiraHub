<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- First page of an HR Manager: figures of their company and the latest applications (FR-29). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="hr.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="hr"/>
<c:set var="languagePath" value="/hr"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <div class="area__head">
        <div>
            <p class="area__back"><fmt:message key="hr.title"/>: <c:out value="${company.name}"/></p>
            <h1><fmt:message key="hr.welcome"><fmt:param><c:out value="${currentUser.fullName}"/></fmt:param></fmt:message></h1>
        </div>
        <div class="area__actions">
            <a class="btn btn--line" href="${ctx}/account/password"><fmt:message key="password.change"/></a>
            <a class="btn btn--line" href="${ctx}/hr/interviews"><fmt:message key="interviews.title"/></a>
            <a class="btn btn--primary" href="${ctx}/hr/applications"><fmt:message key="applications.title"/></a>
        </div>
    </div>

    <c:if test="${company.suspended}"><div class="alert alert--error" role="status"><fmt:message key="hr.suspended"/></div></c:if>

    <section class="area__panel" aria-labelledby="counts-heading">
        <h2 id="counts-heading"><fmt:message key="hr.overview"/></h2>
        <c:set var="total" value="${0}"/>
        <c:forEach var="entry" items="${counts}"><c:set var="total" value="${total + entry.value}"/></c:forEach>
        <dl class="counts">
            <div><dt><fmt:message key="hr.total"/></dt><dd>${total}</dd></div>
            <c:forEach var="entry" items="${counts}">
                <c:if test="${entry.key eq 'SUBMITTED' or entry.key eq 'SHORTLISTED'}"><div><dt><fmt:message key="application.status.${entry.key}"/></dt><dd>${entry.value}</dd></div></c:if>
            </c:forEach>
            <div><dt><fmt:message key="hr.planned"/></dt><dd>${plannedInterviews}</dd></div>
            <c:forEach var="entry" items="${counts}">
                <c:if test="${entry.key eq 'SELECTED'}"><div><dt><fmt:message key="application.status.SELECTED"/></dt><dd>${entry.value}</dd></div></c:if>
            </c:forEach>
        </dl>
        <p class="area__intro"><a href="${ctx}/hr/applications?status=SHORTLISTED"><fmt:message key="hr.shortlisted"/></a></p>
    </section>

    <section class="area__panel" aria-labelledby="latest-heading">
        <h2 id="latest-heading"><fmt:message key="hr.latest"/></h2>
        <c:choose>
            <c:when test="${empty latest}"><p class="area__intro"><fmt:message key="hr.empty"/></p></c:when>
            <c:otherwise>
                <c:set var="items" value="${latest}"/>
                <%@ include file="/WEB-INF/views/hr/application-list.jspf" %>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
