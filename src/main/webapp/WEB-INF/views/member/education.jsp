<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Adds or changes one education entry. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${entryId eq 0 ? 'member.education.add' : 'member.education.edit'}" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/education${entryId eq 0 ? '' : '?id='.concat(entryId)}"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="member.form.education"/></h2>
        <p class="area__intro"><fmt:message key="member.form.education.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="institution" label="member.institution" maxlength="150" required="true"/>
            <div class="form__pair">
                <s:field name="degree" label="member.degree" maxlength="150" hint="member.degree.hint"/>
                <s:field name="fieldOfStudy" label="member.field" maxlength="150"/>
            </div>
            <div class="form__pair">
                <s:field name="startYear" label="member.startYear" maxlength="4" inputmode="numeric" hint="member.year.hint"/>
                <s:field name="endYear" label="member.endYear" maxlength="4" inputmode="numeric" hint="member.endYear.hint"/>
            </div>
            <s:field name="description" label="member.description" type="textarea" maxlength="2000" hint="member.description.hint"/>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
