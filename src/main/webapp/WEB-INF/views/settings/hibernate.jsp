<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Hides the account until its owner signs in again with the password. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.hibernate.title"/>
<c:set var="settingsBack" value="account"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<form method="post" action="${ctx}/settings/hibernate" class="set__group set__form" novalidate>
    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
    <p class="set__intro"><fmt:message key="settings.hibernate.intro"/></p>
    <ul class="set__list">
        <li><fmt:message key="settings.hibernate.what1"/></li>
        <li><fmt:message key="settings.hibernate.what2"/></li>
        <li><fmt:message key="settings.hibernate.what3"/></li>
    </ul>
    <s:field name="password" label="settings.password.label" type="password" autocomplete="current-password" required="true"/>
    <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.hibernate.button"/></button>
</form>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
