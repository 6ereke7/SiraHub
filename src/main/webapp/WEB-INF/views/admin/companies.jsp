<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Registered companies with search; the Admin suspends or reactivates them (FR-41). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.companies.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/companies${empty filterQuery ? '' : '?'.concat(filterQuery)}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.companies.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.companies.intro"/></p>
    <c:choose>
        <c:when test="${param.notice eq 'suspended' or param.notice eq 'reactivated'}"><div class="alert alert--success" role="status"><fmt:message key="admin.companies.${param.notice}"/></div></c:when>
        <c:when test="${param.notice eq 'unchanged'}"><div class="alert alert--error" role="alert"><fmt:message key="admin.companies.unchanged"/></div></c:when>
    </c:choose>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading" class="visually-hidden"><fmt:message key="admin.filter"/></h2>
        <form method="get" action="${ctx}/admin/companies" class="area__form" role="search">
            <div class="form__pair">
                <div class="form__field">
                    <label for="q"><fmt:message key="admin.companies.search"/></label>
                    <input type="search" id="q" name="q" value="<c:out value='${q}'/>" maxlength="100">
                </div>
                <div class="form__field">
                    <label for="status"><fmt:message key="admin.users.status"/></label>
                    <select id="status" name="status">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="s" items="${['ACTIVE', 'SUSPENDED']}"><option value="${s}" <c:if test="${s eq statusFilter}">selected</c:if>><fmt:message key="admin.company.${s}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="companies-heading">
        <h2 id="companies-heading"><fmt:message key="admin.companies.count"><fmt:param value="${companies.total}"/></fmt:message></h2>
        <c:if test="${companies.total eq 0}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:if>
        <c:if test="${companies.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="co" items="${companies.items}">
                    <li>
                        <h3><a href="${ctx}/admin/company?id=${co.companyId}"><c:out value="${co.name}"/></a></h3>
                        <p class="state state--${co.suspended ? 'REJECTED' : 'OPEN'}"><fmt:message key="admin.company.${co.suspended ? 'SUSPENDED' : 'ACTIVE'}"/></p>
                        <p class="vacancies__dates">
                            <c:if test="${not empty co.industry or not empty co.city}"><span><c:out value="${co.industry}"/><c:if test="${not empty co.industry and not empty co.city}">, </c:if><c:out value="${co.city}"/></span></c:if>
                            <span><fmt:message key="admin.companies.facts"><fmt:param value="${co.members}"/><fmt:param value="${co.openJobs}"/><fmt:param value="${co.applications}"/></fmt:message></span>
                            <span><fmt:message key="admin.joined"/> ${co.joinedOn.dayOfMonth} <fmt:message key="month.${co.joinedOn.monthValue}"/> ${co.joinedOn.year}</span>
                        </p>
                        <div class="area__actions">
                            <form method="post" action="${ctx}/admin/companies/status">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="id" value="${co.companyId}">
                                <input type="hidden" name="to" value="${co.suspended ? 'ACTIVE' : 'SUSPENDED'}">
                                <input type="hidden" name="q" value="<c:out value='${q}'/>">
                                <input type="hidden" name="status" value="${statusFilter}">
                                <input type="hidden" name="page" value="${companies.page}">
                                <button type="submit" class="btn ${co.suspended ? 'btn--line' : 'btn--danger'}"><fmt:message key="${co.suspended ? 'admin.companies.reactivate' : 'admin.companies.suspend'}"/><span class="visually-hidden">: <c:out value="${co.name}"/></span></button>
                            </form>
                        </div>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${companies.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <c:url var="prev" value="/admin/companies"><c:param name="q" value="${q}"/><c:param name="status" value="${statusFilter}"/><c:param name="page" value="${companies.page - 1}"/></c:url>
                <c:url var="next" value="/admin/companies"><c:param name="q" value="${q}"/><c:param name="status" value="${statusFilter}"/><c:param name="page" value="${companies.page + 1}"/></c:url>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${companies.page gt 1}"><a class="btn btn--line" href="${prev}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${companies.page}"/><fmt:param value="${companies.pageCount}"/></fmt:message></span>
                    <c:if test="${companies.page lt companies.pageCount}"><a class="btn btn--line" href="${next}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
