<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The company profile as it is saved (FR-21). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="company.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="employer"/>
<c:set var="languagePath" value="/employer/company"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/employer"><fmt:message key="employer.back"/></a></p>
    <div class="area__head">
        <h1><fmt:message key="company.title"/></h1>
        <div class="area__actions"><a class="btn btn--primary" href="${ctx}/employer/company/edit"><fmt:message key="company.edit"/></a></div>
    </div>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>
    <c:if test="${param.notice eq 'saved'}"><div class="alert alert--success" role="status"><fmt:message key="company.saved"/></div></c:if>

    <section class="area__panel" aria-labelledby="company-name">
        <h2 id="company-name"><c:out value="${company.name}"/></h2>
        <fmt:message key="company.empty" var="nothing"/>
        <c:choose>
            <c:when test="${empty company.description}"><p class="area__intro"><fmt:message key="company.description.empty"/></p></c:when>
            <c:otherwise><p class="area__text"><c:out value="${company.description}"/></p></c:otherwise>
        </c:choose>
        <dl class="facts">
            <div><dt><fmt:message key="company.industry"/></dt><dd><c:out value="${company.industry}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="company.website"/></dt><dd><c:choose>
                <c:when test="${empty company.website}">${nothing}</c:when>
                <c:otherwise><a href="<c:out value='${company.website}'/>" target="_blank" rel="noopener noreferrer"><c:out value="${company.website}"/></a></c:otherwise>
            </c:choose></dd></div>
            <div><dt><fmt:message key="company.email"/></dt><dd><c:out value="${company.email}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="company.phone"/></dt><dd><c:out value="${company.phone}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="company.city"/></dt><dd><c:out value="${company.city}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="company.address"/></dt><dd><c:out value="${company.address}" default="${nothing}"/></dd></div>
        </dl>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
