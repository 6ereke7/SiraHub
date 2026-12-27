<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One vacancy with its company and Employer. While it waits for approval, the Admin approves or rejects it here;
     once approved, the Admin closes, reopens or deletes it (FR-42). Below: its approval history and the actions recorded on it. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${vacancy.title}"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/vacancy?id=${vacancy.jobId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><c:choose>
        <c:when test="${vacancy.pending}"><a href="${ctx}/admin/vacancies"><fmt:message key="approval.back"/></a></c:when>
        <c:otherwise><a href="${ctx}/admin/vacancies/open"><fmt:message key="admin.open.back"/></a></c:otherwise>
    </c:choose></p>
    <div class="area__head">
        <div>
            <h1><c:out value="${vacancy.title}"/></h1>
            <p class="area__intro"><c:out value="${company.name}"/></p>
        </div>
        <p class="state state--${vacancy.state}"><fmt:message key="state.${vacancy.state}"/></p>
    </div>

    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <%-- The state comes from the database, so the message always says what is true now. --%>
        <c:when test="${param.notice eq 'done' and vacancy.state eq 'OPEN'}"><div class="alert alert--success" role="status"><fmt:message key="approval.approved"/></div></c:when>
        <c:when test="${param.notice eq 'done' and vacancy.state eq 'REJECTED'}"><div class="alert alert--success" role="status"><fmt:message key="approval.rejected"/></div></c:when>
        <c:when test="${param.notice eq 'closed' and vacancy.state eq 'CLOSED'}"><div class="alert alert--success" role="status"><fmt:message key="admin.close.done"/></div></c:when>
        <c:when test="${param.notice eq 'reopened' and vacancy.state eq 'OPEN'}"><div class="alert alert--success" role="status"><fmt:message key="admin.reopen.done"/></div></c:when>
    </c:choose>

    <c:if test="${not empty rejection}"><%@ include file="/WEB-INF/views/common/rejection.jspf" %></c:if>
    <%@ include file="/WEB-INF/views/common/vacancy-details.jspf" %>

    <section class="area__panel" aria-labelledby="company-heading">
        <h2 id="company-heading"><fmt:message key="company.title"/>: <c:out value="${company.name}"/></h2>
        <c:if test="${company.suspended}"><p class="area__intro"><fmt:message key="approval.company.suspended"/></p></c:if>
        <%@ include file="/WEB-INF/views/common/company-details.jspf" %>
        <h3><fmt:message key="approval.employer"/></h3>
        <dl class="facts">
            <div><dt><fmt:message key="register.fullName"/></dt><dd><c:out value="${employer.fullName}"/></dd></div>
            <div><dt><fmt:message key="register.email"/></dt><dd><c:out value="${employer.email}"/></dd></div>
            <div><dt><fmt:message key="company.phone"/></dt><dd><c:out value="${employer.phone}" default="${nothing}"/></dd></div>
        </dl>
    </section>

    <c:if test="${vacancy.status eq 'OPEN'}">
        <section class="area__panel" aria-labelledby="close-heading">
            <h2 id="close-heading"><fmt:message key="admin.close"/></h2>
            <p class="area__intro"><fmt:message key="admin.close.text"/></p>
            <form method="post" action="${ctx}/admin/vacancy/close" class="area__form">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${vacancy.jobId}">
                <button type="submit" class="btn btn--danger"><fmt:message key="admin.close"/></button>
            </form>
        </section>
    </c:if>

    <c:if test="${vacancy.status eq 'CLOSED'}">
        <section class="area__panel" aria-labelledby="reopen-heading">
            <h2 id="reopen-heading"><fmt:message key="admin.reopen"/></h2>
            <p class="area__intro"><fmt:message key="${vacancy.expired ? 'admin.reopen.expired' : 'admin.reopen.text'}"/></p>
            <c:if test="${not vacancy.expired}">
                <form method="post" action="${ctx}/admin/vacancy/reopen" class="area__form">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="id" value="${vacancy.jobId}">
                    <button type="submit" class="btn btn--primary"><fmt:message key="admin.reopen"/></button>
                </form>
            </c:if>
        </section>
    </c:if>

    <c:if test="${vacancy.pending}">
        <section class="area__panel" aria-labelledby="approve-heading">
            <h2 id="approve-heading"><fmt:message key="approval.approve"/></h2>
            <p class="area__intro"><fmt:message key="approval.approve.text"/></p>
            <form method="post" action="${ctx}/admin/vacancy/approve" class="area__form">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${vacancy.jobId}">
                <input type="hidden" name="version" value="${version}">
                <button type="submit" class="btn btn--primary"><fmt:message key="approval.approve"/></button>
            </form>
        </section>
        <section class="area__panel" aria-labelledby="reject-heading">
            <h2 id="reject-heading"><fmt:message key="approval.reject"/></h2>
            <form method="post" action="${ctx}/admin/vacancy/reject" class="area__form" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${vacancy.jobId}">
                <input type="hidden" name="version" value="${version}">
                <s:field name="reason" label="approval.reason" type="textarea" maxlength="1000" hint="approval.reason.hint" required="true"/>
                <button type="submit" class="btn btn--danger"><fmt:message key="approval.reject"/></button>
            </form>
        </section>
    </c:if>

    <c:if test="${not vacancy.pending}">
        <section class="area__panel" aria-labelledby="delete-heading">
            <h2 id="delete-heading"><fmt:message key="admin.delete"/></h2>
            <p class="area__intro"><fmt:message key="${applicationCount gt 0 ? 'admin.delete.blocked' : 'admin.delete.text'}"><fmt:param value="${applicationCount}"/></fmt:message></p>
            <c:if test="${applicationCount eq 0}"><p class="area__actions"><a class="btn btn--danger" href="${ctx}/admin/vacancy/delete?id=${vacancy.jobId}"><fmt:message key="admin.delete"/></a></p></c:if>
        </section>
    </c:if>

    <section class="area__panel" aria-labelledby="reviews-heading">
        <h2 id="reviews-heading"><fmt:message key="admin.history.ofVacancy"/></h2>
        <c:choose>
            <c:when test="${empty reviews}"><p class="area__intro"><fmt:message key="admin.history.noneVacancy"/></p></c:when>
            <c:otherwise>
                <ul class="vacancies admin-log">
                    <c:forEach var="r" items="${reviews}">
                        <li>
                            <p class="admin-log__what"><strong><fmt:message key="admin.history.decision.${r.approved ? 'APPROVED' : 'REJECTED'}"/></strong></p>
                            <c:if test="${not empty r.note}"><p class="area__intro admin-log__detail"><c:out value="${r.note}"/></p></c:if>
                            <p class="vacancies__dates">
                                <span><fmt:message key="admin.activity.by"><fmt:param><c:out value="${empty r.adminName ? '—' : r.adminName}"/></fmt:param></fmt:message></span>
                                <span><fmt:message key="admin.history.submitted"/> <s:date value="${r.submittedAt}" time="true"/></span>
                                <span><fmt:message key="admin.history.reviewed"/> <s:date value="${r.reviewedAt}" time="true"/></span>
                            </p>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="area__panel" aria-labelledby="actions-heading">
        <h2 id="actions-heading"><fmt:message key="admin.activity.ofVacancy"/></h2>
        <c:set var="actionsLinked" value="${false}"/>
        <c:set var="actionsPath" value="/admin/vacancy?id=${vacancy.jobId}"/>
        <c:set var="actionsType" value="VACANCY"/><c:set var="actionsId" value="${vacancy.jobId}"/>
        <%@ include file="/WEB-INF/views/admin/actions.jspf" %>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
