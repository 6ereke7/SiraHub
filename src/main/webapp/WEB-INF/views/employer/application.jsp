<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One application with the applicant's profile. Employers only read it (FR-27). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${application.seekerName}"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/employer/application?id=${application.applicationId}"/>
<c:set var="workNav" value="applications"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/employer/applications?job=${application.jobId}"><fmt:message key="applications.back"/></a></p>
    <div class="area__head">
        <div>
            <h1><c:out value="${application.seekerName}"/></h1>
            <p class="area__intro"><c:out value="${application.jobTitle}"/></p>
        </div>
        <p class="state state--${application.status}"><fmt:message key="application.status.${application.status}"/></p>
    </div>

    <c:set var="cvPath" value="/employer/application/cv"/>
    <%@ include file="/WEB-INF/views/common/application-details.jspf" %>

    <section class="area__panel" aria-labelledby="applicant-heading">
        <h2 id="applicant-heading"><fmt:message key="applicant.title"/></h2>
        <p class="area__intro"><fmt:message key="applicant.text"/></p>
        <fmt:message key="company.empty" var="nothing"/>
        <dl class="facts">
            <div><dt><fmt:message key="register.email"/></dt><dd><a href="mailto:<c:out value='${applicant.email}'/>"><c:out value="${applicant.email}"/></a></dd></div>
            <div><dt><fmt:message key="company.phone"/></dt><dd><c:out value="${applicant.phone}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="seeker.education"/></dt><dd><c:out value="${applicant.education}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="seeker.experience"/></dt><dd>${applicant.experienceYears}</dd></div>
        </dl>
        <h3><fmt:message key="seeker.skills"/></h3>
        <p class="area__text"><c:out value="${applicant.skills}" default="${nothing}"/></p>
        <p><a class="btn btn--line" href="${ctx}/member?id=${application.seekerId}"><fmt:message key="member.view"/></a></p>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
