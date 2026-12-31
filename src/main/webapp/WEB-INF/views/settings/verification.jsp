<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Email verification: "account" and "mailAvailable" (whether SiraHub can send mail). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.row.verification"/>
<c:set var="settingsBack" value="account"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<c:choose>
    <c:when test="${param.notice eq 'sent'}"><div class="alert alert--success set__alert" role="status"><fmt:message key="settings.verification.sent"><fmt:param><c:out value="${account.email}"/></fmt:param></fmt:message></div></c:when>
    <c:when test="${param.notice eq 'verified'}"><div class="alert alert--success set__alert" role="status"><fmt:message key="settings.verification.already"/></div></c:when>
    <c:when test="${param.notice eq 'wait' or param.notice eq 'failed' or param.notice eq 'unavailable'}"><div class="alert alert--error set__alert" role="alert"><fmt:message key="settings.verification.${param.notice}"/></div></c:when>
</c:choose>
<section class="set__group">
    <ul class="set__rows">
        <li class="set__row set__row--static"><span class="set__row-text"><span><fmt:message key="settings.row.email"/></span>
            <span class="set__value"><c:out value="${account.email}"/></span></span>
            <span class="set__badge${account.emailVerified ? ' is-ok' : ''}"><fmt:message key="${account.emailVerified ? 'settings.verified' : 'settings.notVerified'}"/></span></li>
    </ul>
    <c:choose>
        <c:when test="${account.emailVerified}"><p class="set__intro"><fmt:message key="settings.verification.done"/></p></c:when>
        <c:when test="${not mailAvailable}"><p class="set__intro"><fmt:message key="settings.verification.unavailable"/></p></c:when>
        <c:otherwise>
            <p class="set__intro"><fmt:message key="settings.verification.intro"/></p>
            <form method="post" action="${ctx}/settings/verification">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.verification.send"/></button>
            </form>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
