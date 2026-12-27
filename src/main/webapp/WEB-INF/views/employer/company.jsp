<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The company profile as it is saved (FR-21). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="company.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/employer/company"/>
<c:set var="workNav" value="company"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/employer/jobs"><fmt:message key="employer.back"/></a></p>
    <div class="area__head">
        <h1><fmt:message key="company.title"/></h1>
        <div class="area__actions"><a class="btn btn--primary" href="${ctx}/employer/company/edit"><fmt:message key="company.edit"/></a></div>
    </div>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>
    <c:if test="${param.notice eq 'saved'}"><div class="alert alert--success" role="status"><fmt:message key="company.saved"/></div></c:if>

    <section class="area__panel" aria-labelledby="company-name">
        <h2 id="company-name"><c:out value="${company.name}"/></h2>
        <%@ include file="/WEB-INF/views/common/company-details.jspf" %>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
