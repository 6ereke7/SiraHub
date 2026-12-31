<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Closes a Job Seeker's account for good. Employer and HR accounts belong to a company: an administrator closes them. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.close.title"/>
<c:set var="settingsBack" value="account"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<c:choose>
    <c:when test="${currentUser.jobSeeker}">
        <form method="post" action="${ctx}/settings/close" class="set__group set__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <p class="set__intro"><fmt:message key="settings.close.intro"/></p>
            <ul class="set__list">
                <li><fmt:message key="settings.close.what1"/></li>
                <li><fmt:message key="settings.close.what2"/></li>
                <li><fmt:message key="settings.close.what3"/></li>
            </ul>
            <p class="set__note"><fmt:message key="settings.close.hibernateInstead"/> <a href="${ctx}/settings/hibernate"><fmt:message key="settings.hibernate.title"/></a></p>
            <s:field name="password" label="settings.password.label" type="password" autocomplete="current-password" required="true"/>
            <label class="set__confirm">
                <input type="checkbox" name="confirm" value="1" required <c:if test="${not empty errors.confirm}">aria-invalid="true" aria-describedby="confirm-error"</c:if>>
                <span><fmt:message key="settings.close.confirm"/></span>
            </label>
            <c:if test="${not empty errors.confirm}"><p class="form__error" id="confirm-error"><fmt:message key="${errors.confirm}"/></p></c:if>
            <button type="submit" class="btn set__danger"><fmt:message key="settings.close.button"/></button>
        </form>
    </c:when>
    <c:otherwise>
        <section class="set__group">
            <p class="set__intro"><fmt:message key="settings.close.company"/></p>
            <p class="set__note"><a href="mailto:sirahub2025@gmail.com">sirahub2025@gmail.com</a></p>
            <p class="set__note"><fmt:message key="settings.close.hibernateInstead"/> <a href="${ctx}/settings/hibernate"><fmt:message key="settings.hibernate.title"/></a></p>
        </section>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
