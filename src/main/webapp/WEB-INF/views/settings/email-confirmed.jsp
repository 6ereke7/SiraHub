<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The page an email change link opens (ConfirmEmailServlet): "result" is CHANGED, INVALID or TAKEN. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="email.confirm.${result}.title" var="pageTitle"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="mainClass" value="auth auth--blue"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth__card auth__card--done" aria-labelledby="confirmed-heading">
    <c:choose>
        <c:when test="${result eq 'CHANGED'}"><div class="alert alert--success" role="status"><fmt:message key="email.confirm.CHANGED"/></div></c:when>
        <c:otherwise><div class="alert alert--error" role="alert"><fmt:message key="email.confirm.${result}"/></div></c:otherwise>
    </c:choose>
    <h1 id="confirmed-heading"><c:out value="${pageTitle}"/></h1>
    <p class="auth__lead"><fmt:message key="email.confirm.${result}.text"/></p>
    <a class="btn btn--primary btn--block" href="${ctx}${empty currentUser ? '/login' : '/settings/security'}"><fmt:message key="${empty currentUser ? 'nav.login' : 'settings.back.settings'}"/></a>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
