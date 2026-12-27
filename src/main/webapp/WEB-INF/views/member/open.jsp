<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- "Open to work": which positions, where, and who may see it. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="pf.open.edit" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/open"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="pf.open.title"/></h2>
        <p class="area__intro"><fmt:message key="pf.open.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <p class="form__note pf-switch"><label><input type="checkbox" name="open" value="on" <c:if test="${form.open eq 'on'}">checked</c:if>> <fmt:message key="pf.open.on"/></label></p>
            <s:field name="roles" label="pf.open.roles" maxlength="150" hint="pf.open.roles.hint"/>
            <s:field name="locations" label="pf.open.locations" maxlength="150" hint="pf.open.locations.hint"/>
            <fieldset class="form__field pf-fieldset">
                <legend><fmt:message key="pf.open.workplaces"/></legend>
                <c:forEach var="place" items="On-site,Hybrid,Remote">
                    <c:set var="placeField" value="place${place}"/>
                    <label class="pf-check"><input type="checkbox" name="place${place}" value="on" <c:if test="${form[placeField] eq 'on'}">checked</c:if>> <fmt:message key="pf.place.${place}"/></label>
                </c:forEach>
            </fieldset>
            <fieldset class="form__field pf-fieldset" <c:if test="${not empty errors.audience}">aria-describedby="audience-error"</c:if>>
                <legend><fmt:message key="pf.open.audience"/></legend>
                <c:forEach var="who" items="Recruiters,Everyone">
                    <label class="pf-check"><input type="radio" name="audience" value="${who}" <c:if test="${form.audience eq who or (empty form.audience and who eq 'Recruiters')}">checked</c:if>> <span><strong><fmt:message key="pf.open.audience.${who}"/></strong><br><span class="form__hint"><fmt:message key="pf.open.audience.${who}.hint"/></span></span></label>
                </c:forEach>
                <c:if test="${not empty errors.audience}"><p class="form__error" id="audience-error"><fmt:message key="${errors.audience}"/></p></c:if>
            </fieldset>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
