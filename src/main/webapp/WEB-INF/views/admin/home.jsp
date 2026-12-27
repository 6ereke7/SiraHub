<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- First page for Admins: figures from the database and links to the Admin tools (FR-38, FR-39, FR-41 to FR-43). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.title" var="pageTitle"/>
<c:set var="pageCss" value="admin.css"/>
<c:set var="languagePath" value="/admin"/>
<c:set var="activeNav" value="admin"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container admin">
    <h1><fmt:message key="admin.title"/></h1>
    <p class="admin__intro"><fmt:message key="admin.intro"/></p>

    <section class="admin__panel" aria-labelledby="accounts-heading">
        <h2 id="accounts-heading"><fmt:message key="admin.accounts"/></h2>
        <dl class="admin__counts">
            <c:forEach var="entry" items="${usersByRole}">
                <div>
                    <dt><fmt:message key="role.${entry.key}"/></dt>
                    <dd><fmt:formatNumber value="${entry.value}"/></dd>
                </div>
            </c:forEach>
        </dl>
    </section>

    <section class="admin__panel admin__panel--row" aria-labelledby="pending-heading">
        <div>
            <h2 id="pending-heading"><fmt:message key="approval.title"/></h2>
            <p class="admin__number"><fmt:formatNumber value="${pendingJobs}"/></p>
        </div>
        <a class="btn btn--primary" href="${ctx}/admin/vacancies"><fmt:message key="approval.open"/></a>
    </section>

    <section class="admin__panel admin__panel--row" aria-labelledby="vacancies-heading">
        <div>
            <h2 id="vacancies-heading"><fmt:message key="jobs.title"/></h2>
            <p class="admin__number"><fmt:formatNumber value="${openJobs}"/></p>
        </div>
        <a class="btn btn--line" href="${ctx}/admin/vacancies/open"><fmt:message key="closing.browse"/></a>
    </section>

    <section class="admin__panel" aria-labelledby="tools-heading">
        <h2 id="tools-heading"><fmt:message key="admin.tools"/></h2>
        <ul class="admin__list">
            <li><a href="${ctx}/admin/users"><fmt:message key="admin.users.title"/></a>: <fmt:message key="admin.tools.users"/></li>
            <li><a href="${ctx}/admin/companies"><fmt:message key="admin.companies.title"/></a>: <fmt:message key="admin.tools.companies"/></li>
            <li><a href="${ctx}/admin/vacancies/open"><fmt:message key="admin.open.title"/></a>: <fmt:message key="admin.tools.open"/></li>
            <li><a href="${ctx}/admin/categories"><fmt:message key="admin.categories.title"/></a>: <fmt:message key="admin.tools.categories"/></li>
            <li><a href="${ctx}/admin/vacancies/history"><fmt:message key="admin.history.title"/></a>: <fmt:message key="admin.tools.history"/></li>
            <li><a href="${ctx}/admin/activity"><fmt:message key="admin.activity.title"/></a>: <fmt:message key="admin.tools.activity"/></li>
        </ul>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
