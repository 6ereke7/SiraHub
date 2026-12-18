<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Shown by AccessFilter when the user's role may not open a page (FR-08). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="denied.title" var="pageTitle"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth-card" aria-labelledby="denied-heading">
    <h1 id="denied-heading"><fmt:message key="denied.title"/></h1>
    <p class="auth-card__intro"><fmt:message key="denied.text"/></p>
    <a class="btn btn--primary btn--block" href="${ctx}/"><fmt:message key="denied.action"/></a>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
