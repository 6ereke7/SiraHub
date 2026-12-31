<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Adds or changes one link. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${entryId eq 0 ? 'member.link.add' : 'member.link.edit'}" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/link${entryId eq 0 ? '' : '?id='.concat(entryId)}"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="member.form.link"/></h2>
        <p class="area__intro"><fmt:message key="member.form.link.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <div class="form__field">
                <label for="type"><fmt:message key="member.link.type"/> <span class="required" aria-hidden="true">*</span></label>
                <select id="type" name="type" required <c:if test="${not empty errors.type}">aria-invalid="true" aria-describedby="type-error"</c:if>>
                    <option value=""><fmt:message key="member.link.choose"/></option>
                    <c:forEach var="value" items="PORTFOLIO,GITHUB,LINKEDIN,WEBSITE,OTHER"><option value="${value}" <c:if test="${value eq form.type}">selected</c:if>><fmt:message key="member.link.${value}"/></option></c:forEach>
                </select>
                <c:if test="${not empty errors.type}"><p class="form__error" id="type-error"><fmt:message key="${errors.type}"/></p></c:if>
            </div>
            <s:field name="url" label="member.link.url" type="url" maxlength="255" hint="member.link.url.hint" required="true"/>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
