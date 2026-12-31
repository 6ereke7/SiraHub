<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="register.done.title" var="pageTitle"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="mainClass" value="auth auth--blue"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth__card auth__card--done" aria-labelledby="success-heading">
    <div class="alert alert--success" role="status"><fmt:message key="register.done"/></div>
    <h1 id="success-heading"><fmt:message key="register.welcome"><fmt:param value="${fn:escapeXml(registeredName)}"/></fmt:message></h1>
    <p class="auth__lead"><fmt:message key="register.done.text.${registeredRole}"/></p>
    <a class="btn btn--primary btn--block" href="${ctx}/login${chosenJob gt 0 ? '?job='.concat(chosenJob) : ''}"><fmt:message key="nav.login"/></a>
    <p class="auth__other"><a href="${ctx}/?q="><fmt:message key="register.done.action"/></a></p>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
