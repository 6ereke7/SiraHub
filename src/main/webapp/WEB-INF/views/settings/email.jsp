<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Settings > Security > Email address (SettingsServlet): "account", "pendingEmail" (waiting for its link)
     and "mailAvailable" (whether SiraHub can send mail). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.email.title"/>
<c:set var="settingsBack" value="security"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<c:choose>
    <c:when test="${param.notice eq 'sent'}"><div class="alert alert--success set__alert" role="status"><fmt:message key="settings.email.sent"><fmt:param><c:out value="${pendingEmail}"/></fmt:param></fmt:message></div></c:when>
    <c:when test="${param.notice eq 'cancelled'}"><div class="alert alert--success set__alert" role="status"><fmt:message key="settings.email.cancelled"/></div></c:when>
    <c:when test="${param.notice eq 'wait' or param.notice eq 'failed' or param.notice eq 'unavailable'}"><div class="alert alert--error set__alert" role="alert"><fmt:message key="settings.email.${param.notice}"/></div></c:when>
</c:choose>
<section class="set__group">
    <ul class="set__rows">
        <li class="set__row set__row--static"><span class="set__row-text"><span><fmt:message key="settings.email.current"/></span>
            <span class="set__value"><c:out value="${account.email}"/></span></span>
            <span class="set__badge${account.emailVerified ? ' is-ok' : ''}"><fmt:message key="${account.emailVerified ? 'settings.verified' : 'settings.notVerified'}"/></span></li>
        <c:if test="${not empty pendingEmail}">
            <li class="set__row set__row--static"><span class="set__row-text"><span><fmt:message key="settings.email.pending"/></span>
                <span class="set__value"><c:out value="${pendingEmail}"/></span>
                <span class="set__note"><fmt:message key="settings.email.pending.note"/></span></span></li>
        </c:if>
    </ul>
    <c:if test="${not empty pendingEmail}">
        <form method="post" action="${ctx}/settings/email">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="action" value="cancel">
            <button type="submit" class="btn btn--line set__save"><fmt:message key="settings.email.cancel"/></button>
        </form>
    </c:if>
</section>
<c:choose>
    <c:when test="${not mailAvailable}"><p class="set__intro"><fmt:message key="settings.email.unavailable"/></p></c:when>
    <c:otherwise>
        <form method="post" action="${ctx}/settings/email" class="set__group set__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="action" value="change">
            <p class="set__intro"><fmt:message key="settings.email.intro"/></p>
            <s:field name="email" label="settings.email.new" type="email" maxlength="100" autocomplete="email" required="true"/>
            <s:field name="password" label="settings.password.label" type="password" autocomplete="current-password" required="true"/>
            <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.email.send"/></button>
        </form>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
