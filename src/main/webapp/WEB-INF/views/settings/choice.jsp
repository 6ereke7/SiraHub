<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- One setting with a few options (SettingsServlet.Choice): "choice" and "current" (the saved value). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.${choice.path()}.title"/>
<c:set var="settingsBack" value="${choice.parent()}"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<form method="post" action="${ctx}/settings/${choice.path()}" class="set__group">
    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
    <fieldset class="set__choices">
        <legend><fmt:message key="settings.${choice.path()}.intro"/></legend>
        <c:forEach var="option" items="${choice.values()}">
            <label class="set__choice">
                <input type="radio" name="value" value="${option}" <c:if test="${option eq current}">checked</c:if>>
                <span><span><fmt:message key="settings.${choice.path()}.${option}"/></span></span>
            </label>
        </c:forEach>
    </fieldset>
    <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.save"/></button>
</form>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
