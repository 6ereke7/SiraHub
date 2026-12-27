<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Adds a vacancy (FR-23), or changes one when "vacancy" is set (FR-24). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${empty vacancy ? 'vacancy.new' : 'vacancy.edit'}" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<%-- HRJobServlet shows this form to HR Managers with their own links (jobBase, jobsPath). --%>
<c:set var="jobBase" value="${empty jobBase ? '/employer/vacancy' : jobBase}"/>
<c:set var="jobsPath" value="${empty jobsPath ? '/employer/jobs' : jobsPath}"/>
<c:set var="formPath" value="${empty vacancy ? jobBase.concat('/new') : jobBase.concat('/edit?id=').concat(vacancy.jobId)}"/>
<c:set var="languagePath" value="${formPath}"/>
<c:set var="workNav" value="${empty vacancy and not currentUser.hrManager ? 'post' : 'jobs'}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="backPath" value="${empty vacancy ? jobsPath : jobBase.concat('?id=').concat(vacancy.jobId)}"/>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}${backPath}"><fmt:message key="${empty vacancy ? 'employer.back' : 'vacancy.back'}"/></a></p>
    <h1>${pageTitle}</h1>
    <p class="area__intro"><fmt:message key="${empty vacancy ? 'vacancy.new.intro' : 'vacancy.edit.'.concat(vacancy.state)}"/> <fmt:message key="form.required"/></p>

    <c:if test="${not empty rejection}"><%@ include file="/WEB-INF/views/common/rejection.jspf" %></c:if>
    <c:if test="${vacancy.state eq 'OPEN'}">
        <%-- The rules of VacancyChangePolicy --%>
        <section class="area__panel" aria-labelledby="policy-heading">
            <h2 id="policy-heading"><fmt:message key="policy.title"/></h2>
            <dl class="policy">
                <div><dt><fmt:message key="policy.minor"/></dt><dd><fmt:message key="policy.minor.text"/></dd></div>
                <div><dt><fmt:message key="policy.major"/></dt><dd><fmt:message key="policy.major.text"/></dd></div>
            </dl>
            <p class="area__intro"><fmt:message key="policy.unsure"/></p>
        </section>
    </c:if>

    <form method="post" action="${ctx}${formPath}" class="area__panel" novalidate>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <s:field name="title" label="vacancy.title" maxlength="150" required="true"/>
        <div class="form__pair">
            <div class="form__field">
                <label for="type"><fmt:message key="jobs.type.label"/> <span class="required" aria-hidden="true">*</span></label>
                <select id="type" name="type" required <c:if test="${not empty errors.type}">aria-invalid="true" aria-describedby="type-error"</c:if>>
                    <option value=""><fmt:message key="vacancy.choose"/></option>
                    <c:forEach var="option" items="${employmentTypes}"><option value="${option}" <c:if test="${option eq form.type}">selected</c:if>><fmt:message key="type.${option}"/></option></c:forEach>
                </select>
                <c:if test="${not empty errors.type}"><p class="form__error" id="type-error"><fmt:message key="${errors.type}"/></p></c:if>
            </div>
            <div class="form__field">
                <label for="category"><fmt:message key="vacancy.category"/></label>
                <select id="category" name="category" <c:if test="${not empty errors.category}">aria-invalid="true" aria-describedby="category-error"</c:if>>
                    <option value=""><fmt:message key="vacancy.choose"/></option>
                    <c:forEach var="option" items="${categories}">
                        <fmt:message key="category.${option.name}" var="categoryLabel"/>
                        <option value="${option.categoryId}" <%-- Compared as text, because the submitted value may not be a number. --%><c:if test="${''.concat(option.categoryId) eq form.category}">selected</c:if>><c:out value="${fn:startsWith(categoryLabel, '???') ? option.name : categoryLabel}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty errors.category}"><p class="form__error" id="category-error"><fmt:message key="${errors.category}"/></p></c:if>
            </div>
        </div>
        <s:field name="location" label="job.location" maxlength="150" hint="vacancy.location.hint"/>
        <div class="form__pair">
            <s:field name="deadline" label="vacancy.deadline" type="date" min="${today}" hint="vacancy.deadline.hint" required="true"/>
            <s:field name="openings" label="vacancy.openings" maxlength="4" inputmode="numeric" required="true"/>
        </div>
        <div class="form__pair">
            <s:field name="salaryMin" label="vacancy.salaryMin" maxlength="20" inputmode="decimal" hint="vacancy.salary.hint"/>
            <s:field name="salaryMax" label="vacancy.salaryMax" maxlength="20" inputmode="decimal"/>
        </div>
        <s:field name="description" label="job.description" type="textarea" maxlength="5000" required="true"/>
        <s:field name="responsibilities" label="job.responsibilities" type="textarea" maxlength="5000"/>
        <s:field name="requirements" label="job.requirements" type="textarea" maxlength="5000"/>
        <div class="form__pair">
            <s:field name="experience" label="vacancy.experience" maxlength="100"/>
            <s:field name="education" label="vacancy.education" maxlength="100"/>
        </div>
        <div class="area__actions">
            <button type="submit" class="btn btn--primary"><fmt:message key="${empty vacancy ? 'vacancy.send' : 'vacancy.save'}"/></button>
            <a class="btn btn--line" href="${ctx}${backPath}"><fmt:message key="form.cancel"/></a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
