<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- One page of Settings > Notifications (SettingsServlet): "category" (NotificationTypes.Category) and
     "choices" (type -> shown in SiraHub, emailed). Email is offered only when SiraHub can send email
     (emailAvailable). SiraHub has no push notifications, so there is no such switch. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.notify.${category.id()}"/>
<c:set var="settingsBack" value="notifications"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<c:if test="${param.notice eq 'expired'}"><div class="alert alert--error set__alert" role="alert"><fmt:message key="error.form.expired"/></div></c:if>
<form method="post" action="${ctx}/settings/notifications/${category.id()}" class="set__group set-notify">
    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
    <p class="set__intro"><fmt:message key="settings.notify.${category.id()}.intro"/></p>
    <c:forEach var="type" items="${category.types()}">
        <c:set var="typeChoice" value="${choices[type]}"/>
        <fieldset class="set-notify__type">
            <legend><span class="set-notify__name"><fmt:message key="settings.notify.type.${type}"/></span>
                <span class="set__value"><fmt:message key="settings.notify.type.${type}.hint"/></span></legend>
            <label class="set-switch">
                <span><fmt:message key="settings.notify.inApp"/></span>
                <c:choose>
                    <%-- Recruitment news is part of recruitment: always shown. --%>
                    <c:when test="${type eq 'jobs'}"><input type="checkbox" checked disabled aria-describedby="jobs-always"><span class="set-switch__track" aria-hidden="true"></span></c:when>
                    <c:otherwise><input type="checkbox" name="app-${type}" value="1" <c:if test="${typeChoice.inApp()}">checked</c:if>><span class="set-switch__track" aria-hidden="true"></span></c:otherwise>
                </c:choose>
            </label>
            <c:if test="${type eq 'jobs'}"><p class="set__note" id="jobs-always"><fmt:message key="settings.notify.jobs.always"/></p></c:if>
            <c:if test="${emailAvailable}">
                <label class="set-switch">
                    <span><fmt:message key="settings.notify.email"/></span>
                    <input type="checkbox" name="email-${type}" value="1" <c:if test="${typeChoice.email()}">checked</c:if>><span class="set-switch__track" aria-hidden="true"></span>
                </label>
            </c:if>
        </fieldset>
    </c:forEach>
    <p class="set__note">
        <c:choose>
            <c:when test="${emailAvailable}"><fmt:message key="settings.notify.email.to"><fmt:param><c:out value="${account.email}"/></fmt:param></fmt:message></c:when>
            <c:otherwise><fmt:message key="settings.notify.email.off"/></c:otherwise>
        </c:choose>
        <fmt:message key="settings.notify.push"/>
    </p>
    <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.save"/></button>
</form>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
