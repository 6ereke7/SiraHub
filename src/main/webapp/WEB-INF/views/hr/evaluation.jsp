<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Score and notes after an interview (FR-35). Only HR Managers of the company see them. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="interview.evaluate" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/hr/interview/evaluation?id=${interview.interviewId}"/>
<c:set var="workNav" value="interviews"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/hr/application?id=${application.applicationId}"><fmt:message key="hr.back.application"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>
    <p class="area__intro"><c:out value="${application.seekerName}"/>, <c:out value="${application.jobTitle}"/></p>

    <section class="area__panel" aria-labelledby="interview-heading">
        <h2 id="interview-heading"><fmt:message key="interview.title"/></h2>
        <%@ include file="/WEB-INF/views/hr/interview-facts.jspf" %>
    </section>

    <section class="area__panel" aria-labelledby="evaluation-heading">
        <h2 id="evaluation-heading"><fmt:message key="interview.evaluation"/></h2>
        <p class="area__intro"><fmt:message key="interview.private"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}/hr/interview/evaluation?id=${interview.interviewId}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="score" label="interview.score" maxlength="2" inputmode="numeric" hint="interview.score.hint" required="true"/>
            <s:field name="notes" label="interview.notes" type="textarea" maxlength="5000" hint="interview.notes.hint"/>
            <button type="submit" class="btn btn--primary"><fmt:message key="interview.evaluate.save"/></button>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
