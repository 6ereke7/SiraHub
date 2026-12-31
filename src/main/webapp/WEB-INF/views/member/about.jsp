<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Headline, about and location of the own professional profile. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="member.edit.about" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/about"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="member.form.about"/></h2>
        <p class="area__intro"><fmt:message key="member.form.about.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="headline" label="member.headline" maxlength="150" hint="member.headline.hint"/>
            <s:field name="location" label="member.location" maxlength="100" autocomplete="address-level2" hint="member.location.hint"/>
            <s:field name="about" label="member.about" type="textarea" maxlength="2600" hint="member.about.hint"/>
            <p class="form__note"><fmt:message key="member.about.more"/> <a href="${ctx}/seeker/profile"><fmt:message key="seeker.profile"/></a></p>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
