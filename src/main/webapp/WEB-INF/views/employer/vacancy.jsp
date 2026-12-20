<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One vacancy with its state, and the actions that this state allows (FR-24, FR-25). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${vacancy.title}"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="employer"/>
<c:set var="languagePath" value="/employer/vacancy?id=${vacancy.jobId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/employer"><fmt:message key="employer.back"/></a></p>
    <div class="area__head">
        <h1><c:out value="${vacancy.title}"/></h1>
        <c:if test="${vacancy.editable and not company.suspended}">
            <div class="area__actions"><a class="btn btn--primary" href="${ctx}/employer/vacancy/edit?id=${vacancy.jobId}"><fmt:message key="vacancy.edit"/></a></div>
        </c:if>
    </div>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>
    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'created' or param.notice eq 'unchanged' or param.notice eq 'closed'}"><div class="alert alert--success" role="status"><fmt:message key="vacancy.notice.${param.notice}"/></div></c:when>
        <%-- The state comes from the database, so the message always says what is true now. --%>
        <c:when test="${param.notice eq 'saved' and (vacancy.state eq 'OPEN' or vacancy.state eq 'PENDING_APPROVAL')}"><div class="alert alert--success" role="status"><fmt:message key="vacancy.notice.saved.${vacancy.state}"/></div></c:when>
        <c:when test="${param.notice eq 'locked'}"><div class="alert alert--error" role="alert"><fmt:message key="vacancy.notice.locked"/></div></c:when>
    </c:choose>

    <section class="area__panel area__state" aria-labelledby="state-heading">
        <h2 id="state-heading" class="visually-hidden"><fmt:message key="vacancy.state"/></h2>
        <p class="state state--${vacancy.state}"><fmt:message key="state.${vacancy.state}"/></p>
        <p><fmt:message key="state.${vacancy.state}.text"/></p>
    </section>
    <c:if test="${not empty rejection}"><%@ include file="/WEB-INF/views/common/rejection.jspf" %></c:if>

    <section class="area__panel area__state" aria-labelledby="applications-heading">
        <c:set var="count" value="${applicationCounts[vacancy.jobId] + 0}"/>
        <h2 id="applications-heading"><fmt:message key="applications.title"/>: ${count}</h2>
        <c:if test="${count gt 0}"><a class="btn btn--line" href="${ctx}/employer/applications?job=${vacancy.jobId}"><fmt:message key="applications.open"/></a></c:if>
    </section>

    <%@ include file="/WEB-INF/views/common/vacancy-details.jspf" %>

    <c:if test="${vacancy.closable}">
        <%-- Closing is final, so it takes two steps. This works without JavaScript. --%>
        <details class="area__panel area__close">
            <summary><fmt:message key="vacancy.close"/></summary>
            <p class="area__intro"><fmt:message key="vacancy.close.text"/></p>
            <form method="post" action="${ctx}/employer/vacancy/close">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${vacancy.jobId}">
                <button type="submit" class="btn btn--danger"><fmt:message key="vacancy.close.confirm"/></button>
            </form>
        </details>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
