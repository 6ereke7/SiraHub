<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Adds or changes one position. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${entryId eq 0 ? 'member.experience.add' : 'member.experience.edit'}" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/experience${entryId eq 0 ? '' : '?id='.concat(entryId)}"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="member.form.experience"/></h2>
        <p class="area__intro"><fmt:message key="member.form.experience.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="jobTitle" label="member.jobTitle" maxlength="150" required="true"/>
            <div class="form__pair">
                <s:field name="organization" label="member.organization" maxlength="150" required="true"/>
                <div class="form__field">
                    <label for="employmentType"><fmt:message key="pf.employmentType"/></label>
                    <select id="employmentType" name="employmentType" <c:if test="${not empty errors.employmentType}">aria-invalid="true" aria-describedby="employmentType-error"</c:if>>
                        <option value=""><fmt:message key="pf.choose"/></option>
                        <c:forEach var="value" items="Full-time,Part-time,Contract,Internship,Self-employed,Freelance,Volunteer"><option value="${value}" <c:if test="${value eq form.employmentType}">selected</c:if>><fmt:message key="pf.type.${value}"/></option></c:forEach>
                    </select>
                    <c:if test="${not empty errors.employmentType}"><p class="form__error" id="employmentType-error"><fmt:message key="${errors.employmentType}"/></p></c:if>
                </div>
            </div>
            <s:field name="location" label="member.location" maxlength="100"/>
            <div class="form__pair">
                <s:field name="startMonth" label="member.startMonth" type="month" maxlength="7" hint="member.month.hint" required="true"/>
                <s:field name="endMonth" label="member.endMonth" type="month" maxlength="7" hint="member.endMonth.hint"/>
            </div>
            <p class="form__note"><label><input type="checkbox" id="current" name="current" value="on" <c:if test="${form.current eq 'on'}">checked</c:if>> <fmt:message key="member.current"/></label></p>
            <s:field name="description" label="member.description" type="textarea" maxlength="2000" hint="member.description.hint"/>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
