<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- First page for Admins. Add a link here when an Admin feature is built (FR-38 to FR-43). --%>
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
        <a class="btn btn--line" href="${ctx}/?q="><fmt:message key="closing.browse"/></a>
    </section>

    <section class="admin__panel" aria-labelledby="development-heading">
        <h2 id="development-heading"><fmt:message key="development"/></h2>
        <p class="admin__intro"><fmt:message key="admin.development"/></p>
        <ul class="admin__list">
            <c:forEach var="n" begin="1" end="4"><li><fmt:message key="admin.development.${n}"/></li></c:forEach>
        </ul>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
