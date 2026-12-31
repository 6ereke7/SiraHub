<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Settings > Security > Two-step login (SettingsServlet). "twoStepOn"; while it is being turned on,
     "newSecret" and "newSecretUri"; right after turning on or making new codes, "recoveryCodes" (shown once). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="settingsTitle" value="settings.twostep.title"/>
<c:set var="settingsBack" value="security"/>
<%@ include file="/WEB-INF/views/settings/top.jspf" %>
<c:if test="${param.notice eq 'off'}"><div class="alert alert--success set__alert" role="status"><fmt:message key="settings.twostep.offDone"/></div></c:if>
<section class="set__group">
    <ul class="set__rows">
        <li class="set__row set__row--static"><span class="set__row-text"><span><fmt:message key="settings.twostep.title"/></span>
            <span class="set__value"><fmt:message key="${twoStepOn ? 'settings.twostep.on' : 'settings.twostep.off'}"/></span></span>
            <span class="set__badge${twoStepOn ? ' is-ok' : ''}"><fmt:message key="${twoStepOn ? 'settings.twostep.on' : 'settings.twostep.off'}"/></span></li>
    </ul>
</section>

<c:choose>
    <c:when test="${not empty recoveryCodes}">
        <section class="set__group" aria-labelledby="codes-heading">
            <div class="alert alert--success set__alert" role="status"><fmt:message key="settings.twostep.codes.${codesNotice}"/></div>
            <h2 id="codes-heading"><fmt:message key="settings.twostep.codes.title"/></h2>
            <p class="set__intro"><fmt:message key="settings.twostep.codes.intro"/></p>
            <ul class="set__codes">
                <c:forEach var="code" items="${recoveryCodes}"><li><code><c:out value="${code}"/></code></li></c:forEach>
            </ul>
            <a class="btn btn--primary set__save" href="${ctx}/settings/two-step"><fmt:message key="settings.twostep.codes.done"/></a>
        </section>
    </c:when>

    <c:when test="${twoStepOn}">
        <section class="set__group" aria-labelledby="codes-left-heading">
            <h2 id="codes-left-heading"><fmt:message key="settings.twostep.codes.title"/></h2>
            <p class="set__intro"><fmt:message key="settings.twostep.codesLeft"><fmt:param value="${codesLeft}"/></fmt:message></p>
            <form method="post" action="${ctx}/settings/two-step" class="set__form" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="codes">
                <s:field name="password" label="settings.password.label" type="password" autocomplete="current-password" required="true"/>
                <button type="submit" class="btn btn--line set__save"><fmt:message key="settings.twostep.codes.new"/></button>
            </form>
        </section>
        <section class="set__group" aria-labelledby="off-heading">
            <h2 id="off-heading"><fmt:message key="settings.twostep.turnOff"/></h2>
            <p class="set__intro"><fmt:message key="settings.twostep.off.intro"/></p>
            <form method="post" action="${ctx}/settings/two-step" class="set__form" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="off">
                <s:field name="offPassword" label="settings.password.label" type="password" autocomplete="current-password" required="true"/>
                <s:field name="code" label="twostep.code.label" hint="settings.twostep.off.hint" autocomplete="one-time-code" maxlength="12" required="true"/>
                <button type="submit" class="btn btn--danger set__save"><fmt:message key="settings.twostep.turnOff"/></button>
            </form>
        </section>
    </c:when>

    <c:when test="${not empty newSecret}">
        <section class="set__group" aria-labelledby="setup-heading">
            <h2 id="setup-heading"><fmt:message key="settings.twostep.setup.title"/></h2>
            <ol class="set__list">
                <li><fmt:message key="settings.twostep.setup.step1"/></li>
                <li><fmt:message key="settings.twostep.setup.step2"/>
                    <p class="set__secret"><code><c:out value="${newSecret}"/></code></p>
                    <p class="set__note"><fmt:message key="settings.twostep.setup.phone"/> <a href="<c:out value='${newSecretUri}'/>"><fmt:message key="settings.twostep.setup.link"/></a></p></li>
                <li><fmt:message key="settings.twostep.setup.step3"/></li>
            </ol>
            <form method="post" action="${ctx}/settings/two-step" class="set__form" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="confirm">
                <s:field name="code" label="twostep.code.label" inputmode="numeric" autocomplete="one-time-code" maxlength="7" required="true"/>
                <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.twostep.setup.confirm"/></button>
            </form>
            <form method="post" action="${ctx}/settings/two-step">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="cancel">
                <button type="submit" class="btn btn--line set__save"><fmt:message key="settings.twostep.setup.cancel"/></button>
            </form>
        </section>
    </c:when>

    <c:otherwise>
        <form method="post" action="${ctx}/settings/two-step" class="set__group set__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="action" value="start">
            <p class="set__intro"><fmt:message key="settings.twostep.intro"/></p>
            <s:field name="password" label="settings.password.label" type="password" autocomplete="current-password" required="true"/>
            <button type="submit" class="btn btn--primary set__save"><fmt:message key="settings.twostep.turnOn"/></button>
        </form>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/settings/bottom.jspf" %>
