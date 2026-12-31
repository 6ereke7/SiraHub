<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Vacancy approval history: every approval and rejection, stored in vacancy_reviews when it is made.
     A record keeps the title, company and Admin name of that moment, so it stays when the vacancy is closed or deleted. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.history.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/vacancies/history${empty decisionFilter ? '' : '?decision='.concat(decisionFilter)}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.history.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.history.intro"/></p>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading" class="visually-hidden"><fmt:message key="admin.filter"/></h2>
        <form method="get" action="${ctx}/admin/vacancies/history" class="area__form" role="search">
            <div class="form__pair">
                <div class="form__field">
                    <label for="q"><fmt:message key="admin.open.search"/></label>
                    <input type="search" id="q" name="q" value="<c:out value='${q}'/>" maxlength="100">
                </div>
                <div class="form__field">
                    <label for="decision"><fmt:message key="admin.history.decision"/></label>
                    <select id="decision" name="decision">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="d" items="${['APPROVED', 'REJECTED']}"><option value="${d}" <c:if test="${d eq decisionFilter}">selected</c:if>><fmt:message key="admin.history.decision.${d}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="history-heading">
        <h2 id="history-heading"><fmt:message key="admin.history.count"><fmt:param value="${reviews.total}"/></fmt:message></h2>
        <c:if test="${reviews.total eq 0}"><p class="area__intro"><fmt:message key="admin.history.none"/></p></c:if>
        <c:if test="${reviews.total gt 0}">
            <ul class="vacancies admin-log">
                <c:forEach var="r" items="${reviews.items}">
                    <li>
                        <h3><c:choose>
                            <c:when test="${r.deleted}"><c:out value="${r.jobTitle}"/></c:when>
                            <c:otherwise><a href="${ctx}/admin/vacancy?id=${r.jobId}"><c:out value="${r.jobTitle}"/></a></c:otherwise>
                        </c:choose></h3>
                        <p class="state state--${r.approved ? 'APPROVED' : 'REJECTED'}"><fmt:message key="admin.history.decision.${r.approved ? 'APPROVED' : 'REJECTED'}"/></p>
                        <p class="vacancies__dates">
                            <span><c:out value="${r.companyName}"/></span>
                            <span><fmt:message key="admin.history.submitted"/> <s:date value="${r.submittedAt}" time="true"/></span>
                            <span><fmt:message key="admin.history.reviewed"/> <s:date value="${r.reviewedAt}" time="true"/></span>
                            <span><fmt:message key="admin.activity.by"><fmt:param><c:out value="${empty r.adminName ? '—' : r.adminName}"/></fmt:param></fmt:message></span>
                            <span><fmt:message key="admin.history.now"/> <fmt:message key="admin.history.state.${r.currentState}"/></span>
                        </p>
                        <c:if test="${not empty r.note}"><p class="area__intro admin-log__detail"><fmt:message key="admin.history.note"/> <c:out value="${r.note}"/></p></c:if>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${reviews.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <c:url var="prev" value="/admin/vacancies/history"><c:param name="q" value="${q}"/><c:param name="decision" value="${decisionFilter}"/><c:param name="page" value="${reviews.page - 1}"/></c:url>
                <c:url var="next" value="/admin/vacancies/history"><c:param name="q" value="${q}"/><c:param name="decision" value="${decisionFilter}"/><c:param name="page" value="${reviews.page + 1}"/></c:url>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${reviews.page gt 1}"><a class="btn btn--line" href="${prev}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${reviews.page}"/><fmt:param value="${reviews.pageCount}"/></fmt:message></span>
                    <c:if test="${reviews.page lt reviews.pageCount}"><a class="btn btn--line" href="${next}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
