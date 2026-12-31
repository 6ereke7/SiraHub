<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Approved vacancies (open, past their deadline, or closed), newest first, with search and filters (FR-42).
     Each one opens its page, where the Admin closes, reopens or deletes it. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.open.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/vacancies/open${empty filterQuery ? '' : '?'.concat(filterQuery)}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.open.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.open.intro"/></p>
    <c:if test="${param.notice eq 'deleted'}"><div class="alert alert--success" role="status"><fmt:message key="admin.vacancy.deleted"/></div></c:if>
    <p class="admin-tools-links"><a class="btn btn--line" href="${ctx}/admin/vacancies/history"><fmt:message key="admin.history.title"/></a></p>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading" class="visually-hidden"><fmt:message key="admin.filter"/></h2>
        <form method="get" action="${ctx}/admin/vacancies/open" class="area__form" role="search">
            <div class="form__pair">
                <div class="form__field">
                    <label for="q"><fmt:message key="admin.open.search"/></label>
                    <input type="search" id="q" name="q" value="<c:out value='${q}'/>" maxlength="100">
                </div>
                <div class="form__field">
                    <label for="company"><fmt:message key="admin.open.company"/></label>
                    <select id="company" name="company">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="co" items="${companies}"><option value="${co.companyId}" <c:if test="${co.companyId eq companyFilter}">selected</c:if>><c:out value="${co.name}"/></option></c:forEach>
                    </select>
                </div>
                <div class="form__field">
                    <label for="category"><fmt:message key="admin.open.category"/></label>
                    <select id="category" name="category">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="cat" items="${categories}"><option value="${cat.categoryId}" <c:if test="${cat.categoryId eq categoryFilter}">selected</c:if>><c:out value="${cat.name}"/></option></c:forEach>
                    </select>
                </div>
                <div class="form__field">
                    <label for="status"><fmt:message key="admin.users.status"/></label>
                    <select id="status" name="status">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="st" items="${['OPEN', 'EXPIRED', 'CLOSED']}"><option value="${st}" <c:if test="${st eq statusFilter}">selected</c:if>><fmt:message key="state.${st}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <div class="admin-filter__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
                <c:if test="${not empty filterQuery}"><a class="btn btn--line" href="${ctx}/admin/vacancies/open"><fmt:message key="admin.clear"/></a></c:if>
            </div>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="open-heading">
        <h2 id="open-heading"><fmt:message key="admin.open.count"><fmt:param value="${vacancies.total}"/></fmt:message></h2>
        <c:if test="${vacancies.total eq 0}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:if>
        <c:if test="${vacancies.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="job" items="${vacancies.items}">
                    <li>
                        <h3><a href="${ctx}/admin/vacancy?id=${job.jobId}"><c:out value="${job.title}"/></a></h3>
                        <p class="state state--${job.state}"><fmt:message key="state.${job.state}"/></p>
                        <p class="vacancies__dates">
                            <span><c:out value="${job.companyName}"/><c:if test="${job.companySuspended}"> (<fmt:message key="admin.company.SUSPENDED"/>)</c:if></span>
                            <c:if test="${not empty job.categoryName}"><span><c:out value="${job.categoryName}"/></span></c:if>
                            <span><fmt:message key="vacancy.posted"/> <s:date value="${job.postedOn}"/></span>
                            <span><fmt:message key="job.deadline"/> <s:date value="${job.deadline}"/></span>
                            <span><fmt:message key="admin.open.applications"><fmt:param value="${job.applications}"/></fmt:message></span>
                        </p>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${vacancies.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <c:set var="pageBase" value="${ctx}/admin/vacancies/open?${empty filterQuery ? '' : filterQuery.concat('&')}page="/>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${vacancies.page gt 1}"><a class="btn btn--line" href="<c:out value='${pageBase}${vacancies.page - 1}'/>" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${vacancies.page}"/><fmt:param value="${vacancies.pageCount}"/></fmt:message></span>
                    <c:if test="${vacancies.page lt vacancies.pageCount}"><a class="btn btn--line" href="<c:out value='${pageBase}${vacancies.page + 1}'/>" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
