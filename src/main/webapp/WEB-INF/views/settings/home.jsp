<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Settings & Privacy (SettingsServlet): "section" is index (the list, with Account preferences beside it on
     wide screens), account, security, visibility, privacy or notifications. Every row opens a page that works. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="${section eq 'index' ? 'settings.title' : 'settings.'.concat(section)}"/>
<c:set var="settingsBack" value=""/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<%-- Beside the list (wide screens) the page heading is an h2, so its groups are h3. --%>
<c:set var="groupTag" value="${section eq 'index' ? 'h3' : 'h2'}"/>
<c:set var="chevron"><svg class="set__chevron" aria-hidden="true" viewBox="0 0 24 24"><path d="m9.5 6 6 6-6 6"/></svg></c:set>
<c:set var="outside"><svg class="set__chevron" aria-hidden="true" viewBox="0 0 24 24"><path d="M14 4.5h5.5V10M19.5 4.5 11 13M17.5 14v4.5a1 1 0 0 1-1 1h-11a1 1 0 0 1-1-1v-11a1 1 0 0 1 1-1H10"/></svg></c:set>

<c:choose>
    <c:when test="${section eq 'index' or section eq 'account'}">
        <section class="set__group" aria-labelledby="set-profile">
            <${groupTag} id="set-profile"><fmt:message key="settings.group.profile"/></${groupTag}>
            <ul class="set__rows">
                <li><a class="set__row" href="${ctx}/settings/name"><span class="set__row-text"><span><fmt:message key="settings.row.name"/></span>
                    <span class="set__value"><c:out value="${currentUser.fullName}"/></span></span>${chevron}</a></li>
                <c:if test="${currentUser.jobSeeker}">
                    <li><a class="set__row" href="${ctx}/seeker/me/about"><span class="set__row-text"><span><fmt:message key="settings.row.intro"/></span>
                        <span class="set__value"><fmt:message key="settings.row.intro.hint"/></span></span>${chevron}</a></li>
                </c:if>
                <li><a class="set__row" href="${ctx}/settings/verification"><span class="set__row-text"><span><fmt:message key="settings.row.verification"/></span>
                    <span class="set__value"><fmt:message key="${account.emailVerified ? 'settings.verified' : 'settings.notVerified'}"/></span></span>${chevron}</a></li>
            </ul>
        </section>
        <section class="set__group" aria-labelledby="set-display">
            <${groupTag} id="set-display"><fmt:message key="settings.group.display"/></${groupTag}>
            <ul class="set__rows">
                <li><a class="set__row" href="${ctx}/settings/dark-mode"><span class="set__row-text"><span><fmt:message key="settings.dark-mode.title"/></span>
                    <span class="set__value"><fmt:message key="settings.dark-mode.${settings.theme}"/></span></span>${chevron}</a></li>
            </ul>
        </section>
        <section class="set__group" aria-labelledby="set-general">
            <${groupTag} id="set-general"><fmt:message key="settings.group.general"/></${groupTag}>
            <ul class="set__rows">
                <li><a class="set__row" href="${ctx}/settings/language"><span class="set__row-text"><span><fmt:message key="settings.language.title"/></span>
                    <span class="set__value"><fmt:message key="settings.language.${empty settings.language ? 'device' : settings.language}"/></span></span>${chevron}</a></li>
                <li><a class="set__row" href="${ctx}/settings/email-language"><span class="set__row-text"><span><fmt:message key="settings.email-language.title"/></span>
                    <span class="set__value"><fmt:message key="settings.email-language.${empty settings.emailLanguage ? 'page' : settings.emailLanguage}"/></span></span>${chevron}</a></li>
                <c:if test="${isMember}">
                    <li><a class="set__row" href="${ctx}/settings/feed"><span class="set__row-text"><span><fmt:message key="settings.feed.title"/></span>
                        <span class="set__value"><fmt:message key="settings.feed.${settings.feedOrder}"/></span></span>${chevron}</a></li>
                </c:if>
            </ul>
        </section>
        <section class="set__group" aria-labelledby="set-manage">
            <${groupTag} id="set-manage"><fmt:message key="settings.group.manage"/></${groupTag}>
            <ul class="set__rows">
                <li><a class="set__row" href="${ctx}/account/accounts"><span class="set__row-text"><span><fmt:message key="settings.row.accounts"/></span>
                    <span class="set__value"><fmt:message key="settings.row.accounts.count"><fmt:param value="${fn:length(sessionAccounts)}"/></fmt:message></span></span>${chevron}</a></li>
                <c:if test="${isMember}">
                    <li><a class="set__row" href="${ctx}/settings/hibernate"><span class="set__row-text"><span><fmt:message key="settings.hibernate.title"/></span>
                        <span class="set__value"><fmt:message key="settings.hibernate.hint"/></span></span>${chevron}</a></li>
                    <li><a class="set__row" href="${ctx}/settings/close"><span class="set__row-text"><span><fmt:message key="settings.close.title"/></span>
                        <span class="set__value"><fmt:message key="${currentUser.jobSeeker ? 'settings.close.hint' : 'settings.close.hint.company'}"/></span></span>${chevron}</a></li>
                </c:if>
            </ul>
        </section>
    </c:when>

    <c:when test="${section eq 'security'}">
        <section class="set__group" aria-labelledby="set-signin">
            <${groupTag} id="set-signin"><fmt:message key="settings.group.signin"/></${groupTag}>
            <ul class="set__rows">
                <li><a class="set__row" href="${ctx}/settings/email"><span class="set__row-text"><span><fmt:message key="settings.row.email"/></span>
                    <span class="set__value"><c:out value="${account.email}"/> · <fmt:message key="${account.emailVerified ? 'settings.verified' : 'settings.notVerified'}"/></span></span>${chevron}</a></li>
                <c:if test="${not account.emailVerified}">
                    <li><a class="set__row" href="${ctx}/settings/verification"><span class="set__row-text"><span><fmt:message key="settings.row.verification"/></span>
                        <span class="set__value"><fmt:message key="settings.verification.send"/></span></span>${chevron}</a></li>
                </c:if>
                <li><a class="set__row" href="${ctx}/account/password"><span class="set__row-text"><span><fmt:message key="settings.row.password"/></span>
                    <span class="set__value"><fmt:message key="settings.row.password.hint"/></span></span>${chevron}</a></li>
                <li><a class="set__row" href="${ctx}/settings/two-step"><span class="set__row-text"><span><fmt:message key="settings.twostep.title"/></span>
                    <span class="set__value"><fmt:message key="settings.twostep.hint"/></span></span>${chevron}</a></li>
                <li><a class="set__row" href="${ctx}/settings/devices"><span class="set__row-text"><span><fmt:message key="settings.devices.title"/></span>
                    <span class="set__value"><fmt:message key="settings.devices.hint"/></span></span>${chevron}</a></li>
                <li><a class="set__row" href="${ctx}/account/accounts"><span class="set__row-text"><span><fmt:message key="settings.row.sessions"/></span>
                    <span class="set__value"><fmt:message key="settings.row.accounts.count"><fmt:param value="${fn:length(sessionAccounts)}"/></fmt:message></span></span>${chevron}</a></li>
            </ul>
        </section>
    </c:when>

    <c:when test="${section eq 'visibility'}">
        <section class="set__group" aria-labelledby="set-profile-vis">
            <${groupTag} id="set-profile-vis"><fmt:message key="settings.group.visibility"/></${groupTag}>
            <ul class="set__rows">
                <c:if test="${currentUser.jobSeeker}">
                    <li><a class="set__row" href="${ctx}/settings/profile-visibility"><span class="set__row-text"><span><fmt:message key="settings.profile-visibility.title"/></span>
                        <span class="set__value"><fmt:message key="settings.profile-visibility.${settings.profileVisibility}"/></span></span>${chevron}</a></li>
                </c:if>
                <li><a class="set__row" href="${ctx}/settings/active-status"><span class="set__row-text"><span><fmt:message key="settings.active-status.title"/></span>
                    <span class="set__value"><fmt:message key="settings.active-status.${settings.showOnline ? 'on' : 'off'}"/></span></span>${chevron}</a></li>
            </ul>
        </section>
    </c:when>

    <c:when test="${section eq 'privacy'}">
        <section class="set__group" aria-labelledby="set-data">
            <${groupTag} id="set-data"><fmt:message key="settings.group.data"/></${groupTag}>
            <ul class="set__rows">
                <li><a class="set__row" href="${ctx}/settings/data"><span class="set__row-text"><span><fmt:message key="settings.data.title"/></span>
                    <span class="set__value"><fmt:message key="settings.data.hint"/></span></span>${chevron}</a></li>
                <c:if test="${isMember}">
                    <li><a class="set__row" href="${ctx}/settings/read-receipts"><span class="set__row-text"><span><fmt:message key="settings.read-receipts.title"/></span>
                        <span class="set__value"><fmt:message key="settings.read-receipts.${settings.readReceipts ? 'on' : 'off'}"/></span></span>${chevron}</a></li>
                </c:if>
                <li><a class="set__row" href="${ctx}/privacy"><span class="set__row-text"><span><fmt:message key="settings.privacyPolicy"/></span>
                    <span class="set__value"><fmt:message key="settings.privacyPolicy.hint"/></span></span>${chevron}</a></li>
            </ul>
        </section>
    </c:when>

    <c:when test="${section eq 'notifications'}">
        <%-- Three groups of kinds, as in the reference; each row opens the page of its kinds. Only kinds that
             SiraHub really makes are listed: there are no games, news or reports. --%>
        <c:forEach var="notifySection" items="${notifySections}">
            <section class="set__group" aria-labelledby="set-notify-${notifySection}">
                <${groupTag} id="set-notify-${notifySection}"><fmt:message key="settings.notify.section.${notifySection}"/></${groupTag}>
                <ul class="set__rows">
                    <c:forEach var="category" items="${notifyCategories}">
                        <c:if test="${category.section() eq notifySection}">
                            <li><a class="set__row" href="${ctx}/settings/notifications/${category.id()}"><span class="set__row-text"><span><fmt:message key="settings.notify.${category.id()}"/></span>
                                <span class="set__value"><fmt:message key="settings.notify.${category.id()}.hint"/></span></span><svg class="set__arrow" aria-hidden="true" viewBox="0 0 24 24"><path d="M4.5 12h15M13.5 6l6 6-6 6"/></svg></a></li>
                        </c:if>
                    </c:forEach>
                </ul>
            </section>
        </c:forEach>
        <p class="set__note"><fmt:message key="settings.notifications.note"/></p>
    </c:when>
</c:choose>

<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
