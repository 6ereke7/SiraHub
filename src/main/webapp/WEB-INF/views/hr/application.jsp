<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- One application: profile, CV and letter (FR-30), interviews, and the decisions that are possible now (FR-31 to FR-36). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${application.seekerName}"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/hr/application?id=${application.applicationId}"/>
<c:set var="workNav" value="applications"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/hr/applications"><fmt:message key="applications.back"/></a></p>
    <div class="area__head">
        <div>
            <h1><c:out value="${application.seekerName}"/></h1>
            <p class="area__intro"><c:out value="${application.jobTitle}"/></p>
        </div>
        <p class="state state--${application.status}"><fmt:message key="application.status.${application.status}"/></p>
    </div>

    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'status'}"><div class="alert alert--success" role="status"><fmt:message key="hr.notice.status"/> <fmt:message key="application.status.${application.status}"/></div></c:when>
        <c:when test="${param.notice eq 'interview-new' or param.notice eq 'interview-edit' or param.notice eq 'interview-cancel' or param.notice eq 'interview-evaluation'}"><div class="alert alert--success" role="status"><fmt:message key="hr.notice.${param.notice}"/></div></c:when>
        <c:when test="${param.notice eq 'changed' or param.notice eq 'not_interviewed' or param.notice eq 'interview_open' or param.notice eq 'not_started'}"><div class="alert alert--error" role="alert"><fmt:message key="hr.notice.${param.notice}"/></div></c:when>
    </c:choose>
    <c:if test="${suspended}"><div class="alert alert--error" role="status"><fmt:message key="hr.suspended"/></div></c:if>

    <c:set var="cvPath" value="/hr/application/cv"/>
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

    <c:forEach var="interview" items="${interviews}">
        <section class="area__panel" aria-labelledby="interview-${interview.interviewId} date-${interview.interviewId} time-${interview.interviewId}">
            <div class="area__head">
                <h2 id="interview-${interview.interviewId}"><fmt:message key="interview.title"/></h2>
                <p class="state state--INTERVIEW_${interview.status}"><fmt:message key="interview.status.${interview.status}"/></p>
            </div>
            <%@ include file="/WEB-INF/views/hr/interview-facts.jspf" %>
            <c:if test="${not empty interview.score}">
                <h3><fmt:message key="interview.score"/>: ${interview.score} / 10</h3>
                <p class="area__intro"><fmt:message key="interview.private"/></p>
                <c:if test="${not empty interview.notes}"><p class="area__text"><c:out value="${interview.notes}"/></p></c:if>
            </c:if>
            <c:set var="evaluable" value="${false}"/>
            <c:forEach var="id" items="${canEvaluate}"><c:if test="${id eq interview.interviewId}"><c:set var="evaluable" value="${true}"/></c:if></c:forEach>
            <c:if test="${evaluable or (interview.planned and not suspended)}">
                <div class="area__actions area__form">
                    <c:if test="${evaluable}"><a class="btn btn--primary" href="${ctx}/hr/interview/evaluation?id=${interview.interviewId}"><fmt:message key="${empty interview.score ? 'interview.evaluate' : 'interview.evaluate.edit'}"/></a></c:if>
                    <c:if test="${interview.planned}"><a class="btn btn--line" href="${ctx}/hr/interview/edit?id=${interview.interviewId}"><fmt:message key="interview.edit"/></a></c:if>
                </div>
            </c:if>
            <c:if test="${interview.planned and not suspended}">
                <%-- Two steps, so one wrong click cancels nothing. This works without JavaScript. --%>
                <details class="area__close">
                    <summary><fmt:message key="interview.cancel"/></summary>
                    <p class="area__intro"><fmt:message key="interview.cancel.text"/></p>
                    <form method="post" action="${ctx}/hr/interview/cancel">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="id" value="${interview.interviewId}">
                        <button type="submit" class="btn btn--danger"><fmt:message key="interview.cancel.confirm"/></button>
                    </form>
                </details>
            </c:if>
        </section>
    </c:forEach>

    <c:if test="${canSchedule or not empty nextStatuses}">
        <section class="area__panel" aria-labelledby="decision-heading">
            <h2 id="decision-heading"><fmt:message key="hr.next"/></h2>
            <p class="area__intro"><fmt:message key="hr.next.text"/></p>
            <c:if test="${canSchedule or fn:length(nextStatuses) gt 1}"><div class="area__actions area__form">
                <c:if test="${canSchedule}"><a class="btn btn--primary" href="${ctx}/hr/interview/new?application=${application.applicationId}"><fmt:message key="interview.new"/></a></c:if>
                <c:forEach var="next" items="SHORTLISTED,SELECTED,ON_HOLD">
                    <c:forEach var="possible" items="${nextStatuses}"><c:if test="${possible eq next}">
                        <form method="post" action="${ctx}/hr/application/status">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="id" value="${application.applicationId}">
                            <input type="hidden" name="seen" value="${application.status}">
                            <input type="hidden" name="status" value="${next}">
                            <button type="submit" class="btn ${next eq 'ON_HOLD' ? 'btn--line' : 'btn--primary'}"><fmt:message key="hr.to.${next}"/></button>
                        </form>
                    </c:if></c:forEach>
                </c:forEach>
            </div></c:if>
            <c:forEach var="possible" items="${nextStatuses}"><c:if test="${possible eq 'REJECTED'}">
                <details class="area__close">
                    <summary><fmt:message key="hr.to.REJECTED"/></summary>
                    <p class="area__intro"><fmt:message key="hr.reject.text"/></p>
                    <form method="post" action="${ctx}/hr/application/status">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="id" value="${application.applicationId}">
                        <input type="hidden" name="seen" value="${application.status}">
                        <input type="hidden" name="status" value="REJECTED">
                        <button type="submit" class="btn btn--danger"><fmt:message key="hr.reject.confirm"/></button>
                    </form>
                </details>
            </c:if></c:forEach>
        </section>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
