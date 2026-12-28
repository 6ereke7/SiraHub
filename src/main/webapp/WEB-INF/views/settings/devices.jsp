<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Settings > Security > Signed-in devices (SettingsServlet): "devices" and "currentDevice" (this browser). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.devices.title"/>
<c:set var="settingsBack" value="security"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<c:choose>
    <c:when test="${param.notice eq 'revoked' or param.notice eq 'others'}"><div class="alert alert--success set__alert" role="status"><fmt:message key="settings.devices.${param.notice eq 'others' ? 'othersDone' : 'revoked'}"/></div></c:when>
    <c:when test="${param.notice eq 'gone'}"><div class="alert alert--error set__alert" role="alert"><fmt:message key="settings.devices.gone"/></div></c:when>
</c:choose>
<section class="set__group">
    <p class="set__intro"><fmt:message key="settings.devices.intro"/></p>
    <ul class="set__rows">
        <c:forEach var="device" items="${devices}">
            <li class="set__row set__row--static set__device"><span class="set__row-text">
                <span><c:out value="${device.browser}"/><c:if test="${not empty device.system}"> <fmt:message key="settings.devices.on"/> <c:out value="${device.system}"/></c:if></span>
                <span class="set__value">
                    <c:choose>
                        <c:when test="${device.sessionId eq currentDevice}"><fmt:message key="settings.devices.this"/></c:when>
                        <c:otherwise><fmt:message key="settings.devices.lastActive"/> <s:ago minutes="${device.minutesAgo}"/></c:otherwise>
                    </c:choose>
                </span>
                <span class="set__note"><fmt:message key="settings.devices.since"/> <s:date value="${device.signedInAt.toLocalDate()}"/><c:if test="${not empty device.ipAddress}"> · <c:out value="${device.ipAddress}"/></c:if><c:if test="${device.remembered}"> · <fmt:message key="settings.devices.remembered"/></c:if></span></span>
                <c:if test="${device.sessionId ne currentDevice}">
                    <form method="post" action="${ctx}/settings/devices">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="id" value="${device.sessionId}">
                        <button type="submit" class="btn btn--line set__device-out"><fmt:message key="settings.devices.signOut"/><span class="visually-hidden">: <c:out value="${device.browser}"/> <c:out value="${device.system}"/></span></button>
                    </form>
                </c:if>
            </li>
        </c:forEach>
    </ul>
    <c:if test="${fn:length(devices) gt 1}">
        <form method="post" action="${ctx}/settings/devices">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="action" value="others">
            <button type="submit" class="btn btn--danger set__save"><fmt:message key="settings.devices.others"/></button>
        </form>
    </c:if>
    <p class="set__note"><fmt:message key="settings.devices.note"/></p>
</section>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
