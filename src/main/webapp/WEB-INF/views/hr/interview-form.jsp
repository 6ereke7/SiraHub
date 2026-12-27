<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Plans an interview, or moves one when "interview" is set (FR-33, FR-34). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${empty interview ? 'interview.new' : 'interview.edit'}" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="formPath" value="${empty interview ? '/hr/interview/new?application='.concat(application.applicationId) : '/hr/interview/edit?id='.concat(interview.interviewId)}"/>
<c:set var="languagePath" value="${formPath}"/>
<c:set var="workNav" value="interviews"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/hr/application?id=${application.applicationId}"><fmt:message key="hr.back.application"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>
    <p class="area__intro"><c:out value="${application.seekerName}"/>, <c:out value="${application.jobTitle}"/></p>

    <section class="area__panel" aria-labelledby="interview-heading">
        <h2 id="interview-heading"><fmt:message key="interview.title"/></h2>
        <p class="area__intro"><fmt:message key="interview.form.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <div class="form__pair">
                <s:field name="date" label="interview.date" type="date" required="true"/>
                <s:field name="time" label="interview.time" type="time" hint="interview.time.hint" required="true"/>
            </div>
            <div class="form__field">
                <label for="mode"><fmt:message key="interview.mode"/> <span class="required" aria-hidden="true">*</span></label>
                <select id="mode" name="mode" required <c:if test="${not empty errors.mode}">aria-invalid="true" aria-describedby="mode-error"</c:if>>
                    <option value=""><fmt:message key="interview.mode.choose"/></option>
                    <c:forEach var="mode" items="${modes}"><option value="${mode}" <c:if test="${mode.name() eq form.mode}">selected</c:if>><fmt:message key="interview.mode.${mode}"/></option></c:forEach>
                </select>
                <c:if test="${not empty errors.mode}"><p class="form__error" id="mode-error"><fmt:message key="${errors.mode}"/></p></c:if>
            </div>
            <s:field name="link" label="interview.link" type="url" maxlength="255" hint="interview.link.hint"/>
            <s:field name="location" label="interview.location" maxlength="255" hint="interview.location.hint"/>
            <button type="submit" class="btn btn--primary"><fmt:message key="interview.save"/></button>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
