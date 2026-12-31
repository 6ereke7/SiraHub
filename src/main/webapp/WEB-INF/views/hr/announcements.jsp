<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Announcements: a message from the company to the people who applied (to all its vacancies, or to one).
     Each person gets it as a notification, and by email if they chose email for job news. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.announcements" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="workNav" value="announcements"/>
<c:set var="languagePath" value="/hr/announcements"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <h1><fmt:message key="work.nav.announcements"/></h1>
    <p class="area__intro"><fmt:message key="work.announce.intro"/></p>
    <c:choose>
        <c:when test="${param.notice eq 'sent'}"><div class="alert alert--success" role="status"><fmt:message key="work.announce.sent"><fmt:param value="${param.count + 0}"/></fmt:message></div></c:when>
        <c:when test="${param.notice eq 'nobody'}"><div class="alert alert--error" role="status"><fmt:message key="work.announce.nobody"/></div></c:when>
    </c:choose>

    <c:choose>
        <c:when test="${company.suspended}"><div class="alert alert--error" role="status"><fmt:message key="hr.suspended"/></div></c:when>
        <c:otherwise>
            <form class="area__panel area__form" method="post" action="${ctx}/hr/announcements" novalidate>
                <h2><fmt:message key="work.announce.new"/></h2>
                <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <div class="form__field">
                    <label for="job"><fmt:message key="work.announce.to"/></label>
                    <select id="job" name="job">
                        <option value="0"><fmt:message key="work.announce.everyone"><fmt:param value="${everyone}"/></fmt:message></option>
                        <c:forEach var="title" items="${vacancyTitles}"><option value="${title.key}" <c:if test="${title.key eq formJob}">selected</c:if>><fmt:message key="work.announce.vacancy"><fmt:param><c:out value="${title.value}"/></fmt:param></fmt:message></option></c:forEach>
                    </select>
                </div>
                <div class="form__field${not empty errors.subject ? ' form__field--error' : ''}">
                    <label for="subject"><fmt:message key="work.announce.subject"/> <span class="required" aria-hidden="true">*</span></label>
                    <input id="subject" name="subject" maxlength="${maxSubject}" required value="<c:out value='${formSubject}'/>"<c:if test="${not empty errors.subject}"> aria-invalid="true" aria-describedby="subject-error"</c:if>>
                    <c:if test="${not empty errors.subject}"><p class="field-error" id="subject-error"><fmt:message key="${errors.subject}"><fmt:param value="${maxSubject}"/></fmt:message></p></c:if>
                </div>
                <div class="form__field${not empty errors.text ? ' form__field--error' : ''}">
                    <label for="text"><fmt:message key="work.announce.text"/> <span class="required" aria-hidden="true">*</span></label>
                    <textarea id="text" name="text" rows="5" maxlength="${maxText}" required<c:if test="${not empty errors.text}"> aria-invalid="true" aria-describedby="text-error"</c:if>><c:out value="${formText}"/></textarea>
                    <c:if test="${not empty errors.text}"><p class="field-error" id="text-error"><fmt:message key="${errors.text}"><fmt:param value="${maxText}"/></fmt:message></p></c:if>
                </div>
                <div class="area__actions"><button type="submit" class="btn btn--primary"><fmt:message key="work.announce.send"/></button></div>
            </form>
        </c:otherwise>
    </c:choose>

    <section class="area__panel" aria-labelledby="sent-heading">
        <h2 id="sent-heading"><fmt:message key="work.announce.list"/></h2>
        <c:choose>
            <c:when test="${empty announcements}"><p class="area__intro"><fmt:message key="work.announce.none"/></p></c:when>
            <c:otherwise>
                <ul class="wd-notes">
                    <c:forEach var="a" items="${announcements}">
                        <li>
                            <h3><c:out value="${a.subject()}"/></h3>
                            <p class="wd-notes__meta"><fmt:message key="work.announce.meta"><fmt:param><c:out value="${a.sender()}"/></fmt:param><fmt:param value="${a.sentAt().dayOfMonth}"/><fmt:param><fmt:message key="month.${a.sentAt().monthValue}"/></fmt:param><fmt:param value="${a.sentAt().year}"/><fmt:param value="${a.recipients()}"/></fmt:message></p>
                            <p class="wd-notes__text"><c:out value="${a.text()}"/></p>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
