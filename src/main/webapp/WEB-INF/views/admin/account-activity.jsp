<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The account activity log (FR-44): sign-ins and account changes of members (account_events), newest first.
     AdminUserServlet sets events (a page), q, eventFilter, userFilter and, for one member, account. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.events.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/users/activity${userFilter gt 0 ? '?user='.concat(userFilter) : ''}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.events.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.events.intro"/></p>
    <p class="area__intro"><a href="${ctx}/admin/activity"><fmt:message key="admin.events.adminLog"/></a></p>
    <c:if test="${not empty account}">
        <div class="alert alert--success" role="status">
            <fmt:message key="admin.events.one"><fmt:param><c:out value="${account.fullName}"/></fmt:param></fmt:message>
            <a href="${ctx}/admin/user?id=${account.userId}"><fmt:message key="admin.events.account"/></a> ·
            <a href="${ctx}/admin/users/activity"><fmt:message key="admin.activity.showAll"/></a>
        </div>
    </c:if>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading" class="visually-hidden"><fmt:message key="admin.filter"/></h2>
        <form method="get" action="${ctx}/admin/users/activity" class="area__form" role="search">
            <c:if test="${userFilter gt 0}"><input type="hidden" name="user" value="${userFilter}"></c:if>
            <div class="form__pair">
                <c:if test="${userFilter eq 0}">
                    <div class="form__field">
                        <label for="q"><fmt:message key="admin.events.search"/></label>
                        <input type="search" id="q" name="q" value="<c:out value='${q}'/>" maxlength="100">
                    </div>
                </c:if>
                <div class="form__field">
                    <label for="event"><fmt:message key="admin.events.kind"/></label>
                    <select id="event" name="event">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="t" items="${eventTypes}"><option value="${t}" <c:if test="${t eq eventFilter}">selected</c:if>><fmt:message key="admin.event.${t}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="events-heading">
        <h2 id="events-heading"><fmt:message key="admin.events.count"><fmt:param value="${events.total}"/></fmt:message></h2>
        <c:if test="${events.total eq 0}"><p class="area__intro"><fmt:message key="admin.events.none"/></p></c:if>
        <c:if test="${events.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="e" items="${events.items}">
                    <li>
                        <h3><fmt:message key="admin.event.${e.event}"/></h3>
                        <p class="vacancies__dates">
                            <span><a href="${ctx}/admin/user?id=${e.userId}"><c:out value="${e.fullName}"/></a> (<fmt:message key="admin.role.${e.role}"/>)</span>
                            <span><c:out value="${e.email}"/></span>
                            <span><s:date value="${e.at}" time="${true}"/></span>
                            <c:if test="${not empty e.device}"><span><c:out value="${e.device}"/></span></c:if>
                            <c:if test="${not empty e.ip}"><span><fmt:message key="admin.events.ip"/> <c:out value="${e.ip}"/></span></c:if>
                        </p>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${events.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <c:url var="prev" value="/admin/users/activity"><c:param name="q" value="${q}"/><c:param name="event" value="${eventFilter}"/><c:if test="${userFilter gt 0}"><c:param name="user" value="${userFilter}"/></c:if><c:param name="page" value="${events.page - 1}"/></c:url>
                <c:url var="next" value="/admin/users/activity"><c:param name="q" value="${q}"/><c:param name="event" value="${eventFilter}"/><c:if test="${userFilter gt 0}"><c:param name="user" value="${userFilter}"/></c:if><c:param name="page" value="${events.page + 1}"/></c:url>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${events.page gt 1}"><a class="btn btn--line" href="${prev}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${events.page}"/><fmt:param value="${events.pageCount}"/></fmt:message></span>
                    <c:if test="${events.page lt events.pageCount}"><a class="btn btn--line" href="${next}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
