<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One company (FR-41): its profile, members and vacancies, the suspend or reactivate button, and every
     action the Admin recorded on it. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${company.name}"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/company?id=${company.companyId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin/companies"><fmt:message key="admin.company.back"/></a></p>
    <div class="area__head">
        <div>
            <h1><c:out value="${company.name}"/></h1>
        </div>
        <p class="state state--${company.suspended ? 'REJECTED' : 'OPEN'}"><fmt:message key="admin.company.${company.suspended ? 'SUSPENDED' : 'ACTIVE'}"/></p>
    </div>
    <c:choose>
        <c:when test="${param.notice eq 'suspended' or param.notice eq 'reactivated'}"><div class="alert alert--success" role="status"><fmt:message key="admin.companies.${param.notice}"/></div></c:when>
        <c:when test="${param.notice eq 'unchanged'}"><div class="alert alert--error" role="alert"><fmt:message key="admin.companies.unchanged"/></div></c:when>
    </c:choose>

    <section class="area__panel" aria-labelledby="profile-heading">
        <h2 id="profile-heading"><fmt:message key="company.title"/></h2>
        <%@ include file="/WEB-INF/views/common/company-details.jspf" %>
    </section>

    <section class="area__panel" aria-labelledby="status-heading">
        <h2 id="status-heading"><fmt:message key="${company.suspended ? 'admin.companies.reactivate' : 'admin.companies.suspend'}"/></h2>
        <p class="area__intro"><fmt:message key="${company.suspended ? 'admin.company.reactivate.text' : 'admin.company.suspend.text'}"/></p>
        <form method="post" action="${ctx}/admin/companies/status" class="area__form">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="id" value="${company.companyId}">
            <input type="hidden" name="to" value="${company.suspended ? 'ACTIVE' : 'SUSPENDED'}">
            <input type="hidden" name="back" value="detail">
            <button type="submit" class="btn ${company.suspended ? 'btn--primary' : 'btn--danger'}"><fmt:message key="${company.suspended ? 'admin.companies.reactivate' : 'admin.companies.suspend'}"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="members-heading">
        <h2 id="members-heading"><fmt:message key="admin.company.members"><fmt:param value="${members.size()}"/></fmt:message></h2>
        <c:if test="${empty members}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:if>
        <ul class="vacancies">
            <c:forEach var="u" items="${members}">
                <li>
                    <h3><a href="${ctx}/admin/user?id=${u.userId}"><c:out value="${u.fullName}"/></a></h3>
                    <p class="state state--${u.status eq 'ACTIVE' ? (u.invited ? 'PENDING_APPROVAL' : 'OPEN') : u.status eq 'BLOCKED' ? 'REJECTED' : 'CLOSED'}"><fmt:message key="${u.invited and u.status eq 'ACTIVE' ? 'admin.status.INVITED' : 'admin.status.'.concat(u.status)}"/></p>
                    <p class="vacancies__dates"><span><fmt:message key="admin.role.${u.role}"/></span><span><c:out value="${u.email}"/></span></p>
                </li>
            </c:forEach>
        </ul>
    </section>

    <section class="area__panel" aria-labelledby="vacancies-heading">
        <h2 id="vacancies-heading"><fmt:message key="admin.company.vacancies"><fmt:param value="${vacancies.size()}"/></fmt:message></h2>
        <c:if test="${empty vacancies}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:if>
        <ul class="vacancies">
            <c:forEach var="job" items="${vacancies}">
                <li>
                    <h3><a href="${ctx}/admin/vacancy?id=${job.jobId}"><c:out value="${job.title}"/></a></h3>
                    <p class="state state--${job.state}"><fmt:message key="state.${job.state}"/></p>
                    <p class="vacancies__dates">
                        <span><fmt:message key="vacancy.posted"/> <s:date value="${job.postedOn}"/></span>
                        <span><fmt:message key="job.deadline"/> <s:date value="${job.deadline}"/></span>
                        <span><fmt:message key="admin.open.applications"><fmt:param value="${job.applications}"/></fmt:message></span>
                    </p>
                </li>
            </c:forEach>
        </ul>
    </section>

    <section class="area__panel" aria-labelledby="actions-heading">
        <h2 id="actions-heading"><fmt:message key="admin.activity.ofCompany"/></h2>
        <c:set var="actionsLinked" value="${false}"/>
        <c:set var="actionsPath" value="/admin/company?id=${company.companyId}"/>
        <c:set var="actionsType" value="COMPANY"/><c:set var="actionsId" value="${company.companyId}"/>
        <%@ include file="/WEB-INF/views/admin/actions.jspf" %>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
