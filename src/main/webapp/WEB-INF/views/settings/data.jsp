<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- A copy of the member's data: the POST downloads a JSON file. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.data.title"/>
<c:set var="settingsBack" value="privacy"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<section class="set__group">
    <p class="set__intro"><fmt:message key="settings.data.intro"/></p>
    <ul class="set__list">
        <li><fmt:message key="settings.data.has.account"/></li>
        <li><fmt:message key="settings.data.has.profile"/></li>
        <c:if test="${isMember}"><li><fmt:message key="settings.data.has.social"/></li></c:if>
        <c:if test="${currentUser.jobSeeker}"><li><fmt:message key="settings.data.has.applications"/></li></c:if>
    </ul>
    <p class="set__note"><fmt:message key="settings.data.note"/></p>
    <form method="post" action="${ctx}/settings/data">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.data.download"/></button>
    </form>
</section>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
