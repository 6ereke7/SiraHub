<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- The applications of the company with filters, newest first (FR-27). Employers only read them:
     decisions belong to HR Managers. From a vacancy, "job" shows the applications for that vacancy. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="applications.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/employer/applications?${filterQuery}&page=${applications.page}"/>
<c:set var="filtered" value="${not empty filter.status or filter.jobId ne 0 or not empty filter.name}"/>
<c:set var="workNav" value="applications"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <c:if test="${not empty vacancy}"><p class="area__back"><a href="${ctx}/employer/vacancy?id=${vacancy.jobId}"><fmt:message key="vacancy.back"/></a></p></c:if>
    <h1><fmt:message key="applications.title"/></h1>
    <p class="area__intro"><fmt:message key="applications.readonly"/></p>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading"><fmt:message key="hr.filter"/></h2>
        <form method="get" action="${ctx}/employer/applications" class="area__form">
            <div class="form__pair">
                <div class="form__field">
                    <label for="name"><fmt:message key="hr.filter.name"/></label>
                    <input type="search" id="name" name="name" maxlength="100" value="<c:out value='${filter.name}'/>">
                </div>
                <div class="form__field">
                    <label for="status"><fmt:message key="vacancy.state"/></label>
                    <select id="status" name="status">
                        <option value=""><fmt:message key="hr.filter.all"/></option>
                        <c:forEach var="status" items="${statuses}"><option value="${status}" <c:if test="${status eq filter.status}">selected</c:if>><fmt:message key="application.status.${status}"/></option></c:forEach>
                    </select>
                </div>
                <div class="form__field">
                    <label for="job"><fmt:message key="hr.filter.job"/></label>
                    <select id="job" name="job">
                        <option value=""><fmt:message key="hr.filter.all"/></option>
                        <c:forEach var="title" items="${vacancyTitles}"><option value="${title.key}" <c:if test="${title.key eq filter.jobId}">selected</c:if>><c:out value="${title.value}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="hr.filter.apply"/></button>
                <c:if test="${filtered}"><a class="btn btn--line" href="${ctx}/employer/applications"><fmt:message key="hr.filter.clear"/></a></c:if>
            </div>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="applications-heading">
        <h2 id="applications-heading"><c:choose>
            <c:when test="${applications.total eq 0}"><fmt:message key="${filtered ? 'hr.filter.none' : 'applications.none'}"/></c:when>
            <c:otherwise>${applications.total} <fmt:message key="${applications.total eq 1 ? 'applications.count.one' : 'applications.count.many'}"/></c:otherwise>
        </c:choose></h2>
        <c:if test="${applications.total gt 0}">
            <c:set var="items" value="${applications.applications}"/>
            <c:set var="appBase" value="/employer/application"/>
            <%@ include file="/WEB-INF/views/hr/application-list.jspf" %>
            <c:set var="pagesPath" value="/employer/applications?${fn:escapeXml(filterQuery)}&amp;page="/>
            <%@ include file="/WEB-INF/views/common/application-pages.jspf" %>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
