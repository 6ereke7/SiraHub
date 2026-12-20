<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- A vacancy and the form to apply for it with a CV and a cover letter (FR-14). Without "vacancy", it is not open (FR-16). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${empty vacancy ? 'apply.closed' : 'apply.title'}" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="pageJs" value="upload.js"/>
<c:set var="activeNav" value="seeker"/>
<c:set var="languagePath" value="${empty vacancy ? '/seeker' : '/seeker/apply?job='.concat(vacancy.jobId)}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/?q="><fmt:message key="apply.back"/></a></p>
    <c:choose>
        <c:when test="${empty vacancy}">
            <h1><fmt:message key="apply.closed"/></h1>
            <p class="area__intro"><fmt:message key="apply.closed.text"/></p>
        </c:when>
        <c:otherwise>
            <h1><c:out value="${vacancy.title}"/></h1>
            <p class="area__intro"><c:out value="${vacancy.companyName}"/></p>

            <%@ include file="/WEB-INF/views/common/vacancy-details.jspf" %>

            <section class="area__panel" id="apply" aria-labelledby="apply-heading">
                <h2 id="apply-heading"><fmt:message key="apply.title"/></h2>
                <p class="area__intro"><fmt:message key="apply.intro"/></p>
                <form method="post" action="${ctx}/seeker/apply?job=${vacancy.jobId}" enctype="multipart/form-data" class="area__form" novalidate>
                    <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <h3><fmt:message key="cv.title"/></h3>
                    <%@ include file="/WEB-INF/views/seeker/current-cv.jspf" %>
                    <c:set var="cvLabel" value="${empty profile.cvFile ? 'cv.choose' : 'cv.replace.optional'}"/>
                    <%@ include file="/WEB-INF/views/common/cv-field.jspf" %>
                    <s:field name="coverLetter" label="apply.letter" type="textarea" maxlength="5000" hint="apply.letter.hint" required="true"/>
                    <p class="form__note"><fmt:message key="apply.shared"/> <a href="${ctx}/seeker/profile"><fmt:message key="seeker.profile"/></a></p>
                    <button type="submit" class="btn btn--primary"><fmt:message key="apply.send"/></button>
                </form>
            </section>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
