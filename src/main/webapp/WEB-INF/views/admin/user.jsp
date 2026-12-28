<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One account (FR-38, FR-39): its details, status buttons, and every status change the Admin recorded on it. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${account.fullName}"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="pageJs" value="admin.js"/>
<c:set var="languagePath" value="/admin/user?id=${account.userId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin/users"><fmt:message key="admin.user.back"/></a></p>
    <div class="area__head">
        <div>
            <h1><c:out value="${account.fullName}"/></h1>
            <p class="area__intro"><fmt:message key="admin.role.${account.role}"/></p>
        </div>
        <p class="state state--${account.status eq 'ACTIVE' ? (account.invited ? 'PENDING_APPROVAL' : 'OPEN') : account.status eq 'BLOCKED' ? 'REJECTED' : 'CLOSED'}"><fmt:message key="${account.invited and account.status eq 'ACTIVE' ? 'admin.status.INVITED' : 'admin.status.'.concat(account.status)}"/></p>
    </div>
    <c:choose>
        <c:when test="${param.notice eq 'changed'}"><div class="alert alert--success" role="status"><fmt:message key="admin.users.changed"/></div></c:when>
        <c:when test="${param.notice eq 'unchanged'}"><div class="alert alert--error" role="alert"><fmt:message key="admin.users.unchanged"/></div></c:when>
        <c:when test="${param.role eq 'OK'}"><div class="alert alert--success" role="status"><fmt:message key="admin.user.role.OK"/></div></c:when>
        <c:when test="${not empty param.role and fn:contains('SAME NOT_ALLOWED NO_COMPANY INVITED LAST_EMPLOYER CHANGED_MEANWHILE MISSING', param.role)}"><div class="alert alert--error" role="alert"><fmt:message key="admin.user.role.${param.role}"/></div></c:when>
    </c:choose>

    <section class="area__panel" aria-labelledby="details-heading">
        <h2 id="details-heading"><fmt:message key="admin.user.details"/></h2>
        <fmt:message key="company.empty" var="nothing"/>
        <dl class="facts">
            <div><dt><fmt:message key="register.email"/></dt><dd><c:out value="${account.email}"/></dd></div>
            <div><dt><fmt:message key="company.phone"/></dt><dd><c:out value="${account.phone}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="admin.users.role"/></dt><dd><fmt:message key="admin.role.${account.role}"/></dd></div>
            <div><dt><fmt:message key="admin.open.company"/></dt><dd><c:choose>
                <c:when test="${account.companyId gt 0}"><a href="${ctx}/admin/company?id=${account.companyId}"><c:out value="${account.companyName}"/></a></c:when>
                <c:otherwise>${nothing}</c:otherwise>
            </c:choose></dd></div>
            <div><dt><fmt:message key="admin.joined"/></dt><dd><s:date value="${account.joinedOn}"/></dd></div>
            <c:if test="${account.role eq 'JOB_SEEKER'}"><div><dt><fmt:message key="admin.user.applications"/></dt><dd>${account.applications}</dd></div></c:if>
            <c:if test="${account.role eq 'EMPLOYER' or account.role eq 'HR_MANAGER'}"><div><dt><fmt:message key="admin.user.vacancies"/></dt><dd>${account.postedVacancies}</dd></div></c:if>
        </dl>
    </section>

    <c:if test="${not account.admin}">
        <section class="area__panel" aria-labelledby="status-heading">
            <h2 id="status-heading"><fmt:message key="admin.user.status"/></h2>
            <p class="area__intro"><fmt:message key="admin.user.status.text"/></p>
            <div class="area__actions">
                <c:forEach var="to" items="${['ACTIVE', 'INACTIVE', 'BLOCKED']}">
                    <c:if test="${to ne account.status}">
                        <form method="post" action="${ctx}/admin/users/status">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="id" value="${account.userId}">
                            <input type="hidden" name="from" value="${account.status}">
                            <input type="hidden" name="to" value="${to}">
                            <input type="hidden" name="back" value="detail">
                            <button type="submit" class="btn ${to eq 'BLOCKED' ? 'btn--danger' : 'btn--line'}"><fmt:message key="admin.users.to.${to}"/></button>
                        </form>
                    </c:if>
                </c:forEach>
            </div>
        </section>
    </c:if>

    <c:if test="${not account.admin}">
        <section class="area__panel" aria-labelledby="role-heading">
            <h2 id="role-heading"><fmt:message key="admin.user.role.title"/></h2>
            <c:choose>
                <c:when test="${not empty otherRole}">
                    <p class="area__intro"><fmt:message key="admin.user.role.text"/></p>
                    <form method="post" action="${ctx}/admin/users/role" data-confirm="<fmt:message key='admin.user.role.confirm.${otherRole}'/>">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="id" value="${account.userId}">
                        <input type="hidden" name="from" value="${account.role}">
                        <input type="hidden" name="to" value="${otherRole}">
                        <button type="submit" class="btn btn--line"><fmt:message key="admin.user.role.to.${otherRole}"/></button>
                    </form>
                </c:when>
                <c:otherwise><p class="area__intro"><fmt:message key="admin.user.role.fixed"/></p></c:otherwise>
            </c:choose>
        </section>
    </c:if>

    <section class="area__panel" aria-labelledby="actions-heading">
        <h2 id="actions-heading"><fmt:message key="admin.activity.ofUser"/></h2>
        <c:set var="actionsLinked" value="${false}"/>
        <c:set var="actionsPath" value="/admin/user?id=${account.userId}"/>
        <c:set var="actionsType" value="USER"/><c:set var="actionsId" value="${account.userId}"/>
        <%@ include file="/WEB-INF/views/admin/actions.jspf" %>
    </section>

    <section class="area__panel" aria-labelledby="events-heading">
        <h2 id="events-heading"><fmt:message key="admin.events.ofUser"/></h2>
        <p class="area__intro"><fmt:message key="admin.events.ofUser.intro"/></p>
        <a class="btn btn--line" href="${ctx}/admin/users/activity?user=${account.userId}"><fmt:message key="admin.events.open"/></a>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
