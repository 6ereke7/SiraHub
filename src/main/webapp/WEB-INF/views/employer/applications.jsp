<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The applications for one vacancy of the company, newest first (FR-27). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="applications.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="employer"/>
<c:set var="languagePath" value="/employer/applications?job=${vacancy.jobId}&page=${applications.page}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/employer/vacancy?id=${vacancy.jobId}"><fmt:message key="vacancy.back"/></a></p>
    <h1><fmt:message key="applications.title"/></h1>
    <p class="area__intro"><c:out value="${vacancy.title}"/></p>

    <section class="area__panel" aria-labelledby="applications-heading">
        <h2 id="applications-heading"><c:choose>
            <c:when test="${applications.total eq 0}"><fmt:message key="applications.none"/></c:when>
            <c:otherwise>${applications.total} <fmt:message key="${applications.total eq 1 ? 'applications.count.one' : 'applications.count.many'}"/></c:otherwise>
        </c:choose></h2>
        <p class="area__intro"><fmt:message key="applications.readonly"/></p>
        <c:if test="${applications.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="item" items="${applications.applications}">
                    <li>
                        <h3><a href="${ctx}/employer/application?id=${item.applicationId}"><c:out value="${item.seekerName}"/></a></h3>
                        <p class="state state--${item.status}"><fmt:message key="application.status.${item.status}"/></p>
                        <p class="vacancies__dates"><span><fmt:message key="application.sent"/> ${item.appliedOn.dayOfMonth} <fmt:message key="month.${item.appliedOn.monthValue}"/> ${item.appliedOn.year}</span></p>
                    </li>
                </c:forEach>
            </ul>
            <c:set var="pagesPath" value="/employer/applications?job=${vacancy.jobId}&amp;page="/>
            <%@ include file="/WEB-INF/views/common/application-pages.jspf" %>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
