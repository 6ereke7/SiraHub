<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The Admin activity log: every recorded Admin action (admin_actions), newest first, optionally of one kind of target. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.activity.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/activity${empty typeFilter ? '' : '?type='.concat(typeFilter)}${idFilter gt 0 ? '&id='.concat(idFilter) : ''}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.activity.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.activity.intro"/></p>
    <p class="area__intro"><a href="${ctx}/admin/users/activity"><fmt:message key="admin.events.link"/></a></p>
    <c:if test="${idFilter gt 0}">
        <div class="alert alert--success" role="status"><fmt:message key="admin.activity.one.${typeFilter}"><fmt:param value="${idFilter}"/></fmt:message>
            <a href="${ctx}/admin/activity"><fmt:message key="admin.activity.showAll"/></a></div>
    </c:if>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading" class="visually-hidden"><fmt:message key="admin.filter"/></h2>
        <form method="get" action="${ctx}/admin/activity" class="area__form">
            <div class="form__pair">
                <div class="form__field">
                    <label for="type"><fmt:message key="admin.activity.type"/></label>
                    <select id="type" name="type">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="t" items="${types}"><option value="${t}" <c:if test="${t eq typeFilter}">selected</c:if>><fmt:message key="admin.activity.type.${t}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="activity-heading">
        <h2 id="activity-heading"><fmt:message key="admin.activity.count"><fmt:param value="${actions.total}"/></fmt:message></h2>
        <c:set var="actionsLinked" value="${true}"/>
        <%@ include file="/WEB-INF/views/admin/actions.jspf" %>
        <c:if test="${actions.pageCount gt 1}">
            <fmt:message key="jobs.pages" var="pagesLabel"/>
            <c:url var="prev" value="/admin/activity"><c:param name="type" value="${typeFilter}"/><c:if test="${idFilter gt 0}"><c:param name="id" value="${idFilter}"/></c:if><c:param name="page" value="${actions.page - 1}"/></c:url>
            <c:url var="next" value="/admin/activity"><c:param name="type" value="${typeFilter}"/><c:if test="${idFilter gt 0}"><c:param name="id" value="${idFilter}"/></c:if><c:param name="page" value="${actions.page + 1}"/></c:url>
            <nav class="pages" aria-label="${pagesLabel}">
                <c:if test="${actions.page gt 1}"><a class="btn btn--line" href="${prev}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                <span><fmt:message key="jobs.page"><fmt:param value="${actions.page}"/><fmt:param value="${actions.pageCount}"/></fmt:message></span>
                <c:if test="${actions.page lt actions.pageCount}"><a class="btn btn--line" href="${next}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
            </nav>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
