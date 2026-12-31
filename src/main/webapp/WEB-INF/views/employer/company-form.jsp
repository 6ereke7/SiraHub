<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Changes the company profile (FR-21), or creates it for an Employer without a company (FR-20). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${empty company ? 'company.create' : 'company.edit'}" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/employer/company/edit"/>
<c:set var="workNav" value="company"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area area--form">
    <c:if test="${not empty company}"><p class="area__back"><a href="${ctx}/employer/company"><fmt:message key="company.back"/></a></p></c:if>
    <h1>${pageTitle}</h1>
    <p class="area__intro"><fmt:message key="${empty company ? 'company.create.intro' : 'form.required'}"/></p>

    <form method="post" action="${ctx}/employer/company/edit" class="area__panel" novalidate>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <s:field name="companyName" label="company.name" maxlength="150" autocomplete="organization" required="true"/>
        <s:field name="industry" label="company.industry" maxlength="100" hint="company.industry.hint"/>
        <s:field name="description" label="company.description" type="textarea" maxlength="5000" hint="company.description.hint"/>
        <div class="form__pair">
            <s:field name="email" label="company.email" type="email" maxlength="100" hint="company.email.hint"/>
            <s:field name="phone" label="company.phone" type="tel" maxlength="20"/>
        </div>
        <s:field name="website" label="company.website" type="url" maxlength="255" hint="company.website.hint"/>
        <div class="form__pair">
            <s:field name="city" label="company.city" maxlength="100"/>
            <s:field name="address" label="company.address" maxlength="255"/>
        </div>
        <div class="area__actions">
            <button type="submit" class="btn btn--primary"><fmt:message key="company.save"/></button>
            <c:if test="${not empty company}"><a class="btn btn--line" href="${ctx}/employer/company"><fmt:message key="form.cancel"/></a></c:if>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
