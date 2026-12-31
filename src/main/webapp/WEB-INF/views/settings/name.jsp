<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The name and phone number of the account ("form": fullName, phone). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.row.name"/>
<c:set var="settingsBack" value="account"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<form method="post" action="${ctx}/settings/name" class="set__group set__form" novalidate>
    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
    <p class="set__intro"><fmt:message key="settings.name.intro"/></p>
    <s:field name="fullName" label="settings.name.label" autocomplete="name" maxlength="100" required="true"/>
    <s:field name="phone" label="settings.phone.label" type="tel" autocomplete="tel" inputmode="tel" hint="settings.phone.hint"/>
    <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.save"/></button>
</form>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
