<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The CV (FR-13) and the profile (FR-07) of a Job Seeker. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="seeker.profile" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="pageJs" value="upload.js"/>
<c:set var="activeNav" value="seeker"/>
<c:set var="languagePath" value="/seeker/profile"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/seeker"><fmt:message key="seeker.back"/></a></p>
    <h1><fmt:message key="seeker.profile"/></h1>
    <p class="area__intro"><fmt:message key="seeker.profile.intro"/></p>

    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'saved' or param.notice eq 'cv-saved' or param.notice eq 'cv-deleted'}"><div class="alert alert--success" role="status"><fmt:message key="seeker.notice.${param.notice}"/></div></c:when>
    </c:choose>

    <section class="area__panel" id="cv-section" aria-labelledby="cv-heading">
        <h2 id="cv-heading"><fmt:message key="cv.title"/></h2>
        <%@ include file="/WEB-INF/views/seeker/current-cv.jspf" %>
        <form method="post" action="${ctx}/seeker/cv" enctype="multipart/form-data" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <c:set var="cvLabel" value="${empty profile.cvFile ? 'cv.choose' : 'cv.replace'}"/>
            <%@ include file="/WEB-INF/views/common/cv-field.jspf" %>
            <button type="submit" class="btn btn--primary"><fmt:message key="cv.upload"/></button>
        </form>
        <c:if test="${not empty profile.cvFile}">
            <%-- Two steps, so one wrong click does not delete the CV. This works without JavaScript. --%>
            <details class="area__close">
                <summary><fmt:message key="cv.delete"/></summary>
                <p class="area__intro"><fmt:message key="cv.delete.text"/></p>
                <form method="post" action="${ctx}/seeker/cv/delete">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <button type="submit" class="btn btn--danger"><fmt:message key="cv.delete.confirm"/></button>
                </form>
            </details>
        </c:if>
    </section>

    <section class="area__panel" aria-labelledby="details-heading">
        <h2 id="details-heading"><fmt:message key="seeker.details"/></h2>
        <p class="area__intro"><fmt:message key="form.required"/></p>
        <form method="post" action="${ctx}/seeker/profile" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="fullName" label="register.fullName" maxlength="100" autocomplete="name" required="true"/>
            <div class="form__pair">
                <s:field name="phone" label="company.phone" type="tel" maxlength="20" autocomplete="tel"/>
                <s:field name="experienceYears" label="seeker.experience" maxlength="2" inputmode="numeric"/>
            </div>
            <s:field name="education" label="seeker.education" maxlength="100" hint="seeker.education.hint"/>
            <s:field name="skills" label="seeker.skills" type="textarea" maxlength="2000" hint="seeker.skills.hint"/>
            <p class="form__note"><fmt:message key="seeker.email"/> <strong><c:out value="${profile.email}"/></strong></p>
            <button type="submit" class="btn btn--primary"><fmt:message key="company.save"/></button>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
