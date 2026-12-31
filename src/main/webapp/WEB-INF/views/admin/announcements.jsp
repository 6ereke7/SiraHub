<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Admin announcements (FR-45): the form, and every announcement sent (table announcements), newest first.
     Each member of the audience gets a notification that opens /announcements. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.announce.title" var="pageTitle"/>
<c:set var="pageCss" value="announcements.css"/>
<c:set var="pageJs" value="admin.js"/>
<c:set var="languagePath" value="/admin/announcements"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.announce.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.announce.intro"/></p>
    <c:if test="${param.notice eq 'sent'}"><div class="alert alert--success" role="status"><fmt:message key="admin.announce.sent"><fmt:param value="${sentCount}"/></fmt:message></div></c:if>

    <fmt:message key="admin.announce.confirm" var="confirmText"/>
    <form class="area__panel area__form" method="post" action="${ctx}/admin/announcements" novalidate data-confirm="${confirmText}">
        <h2><fmt:message key="admin.announce.new"/></h2>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <div class="form__field${not empty errors.audience ? ' form__field--error' : ''}">
            <label for="audience"><fmt:message key="admin.announce.to"/></label>
            <select id="audience" name="audience"<c:if test="${not empty errors.audience}"> aria-invalid="true" aria-describedby="audience-error"</c:if>>
                <c:forEach var="a" items="${audiences}"><option value="${a}" <c:if test="${a eq formAudience}">selected</c:if>><fmt:message key="admin.announce.audience.${a}"/></option></c:forEach>
            </select>
            <c:if test="${not empty errors.audience}"><p class="field-error" id="audience-error"><fmt:message key="${errors.audience}"/></p></c:if>
        </div>
        <div class="form__field${not empty errors.subject ? ' form__field--error' : ''}">
            <label for="subject"><fmt:message key="work.announce.subject"/> <span class="required" aria-hidden="true">*</span></label>
            <input id="subject" name="subject" maxlength="${maxSubject}" required value="<c:out value='${formSubject}'/>"<c:if test="${not empty errors.subject}"> aria-invalid="true" aria-describedby="subject-error"</c:if>>
            <c:if test="${not empty errors.subject}"><p class="field-error" id="subject-error"><fmt:message key="${errors.subject}"><fmt:param value="${maxSubject}"/></fmt:message></p></c:if>
        </div>
        <div class="form__field${not empty errors.text ? ' form__field--error' : ''}">
            <label for="text"><fmt:message key="work.announce.text"/> <span class="required" aria-hidden="true">*</span></label>
            <textarea id="text" name="text" rows="6" maxlength="${maxText}" required<c:if test="${not empty errors.text}"> aria-invalid="true" aria-describedby="text-error"</c:if>><c:out value="${formText}"/></textarea>
            <c:if test="${not empty errors.text}"><p class="field-error" id="text-error"><fmt:message key="${errors.text}"><fmt:param value="${maxText}"/></fmt:message></p></c:if>
        </div>
        <div class="area__actions"><button type="submit" class="btn btn--primary"><fmt:message key="work.announce.send"/></button></div>
    </form>

    <section class="area__panel" aria-labelledby="sent-heading">
        <h2 id="sent-heading"><fmt:message key="admin.announce.count"><fmt:param value="${announcements.total}"/></fmt:message></h2>
        <c:if test="${announcements.total eq 0}"><p class="area__intro"><fmt:message key="work.announce.none"/></p></c:if>
        <c:if test="${announcements.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="a" items="${announcements.items}">
                    <li>
                        <h3><c:out value="${a.subject}"/></h3>
                        <p class="vacancies__dates">
                            <span><fmt:message key="admin.announce.audience.${a.audience}"/></span>
                            <span><fmt:message key="admin.announce.reached"><fmt:param value="${a.recipients}"/></fmt:message></span>
                            <span><c:out value="${a.adminName}"/></span>
                            <span><s:date value="${a.sentAt}" time="${true}"/></span>
                        </p>
                        <p class="announcement__text"><c:out value="${a.message}"/></p>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${announcements.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${announcements.page gt 1}"><a class="btn btn--line" href="${ctx}/admin/announcements?page=${announcements.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${announcements.page}"/><fmt:param value="${announcements.pageCount}"/></fmt:message></span>
                    <c:if test="${announcements.page lt announcements.pageCount}"><a class="btn btn--line" href="${ctx}/admin/announcements?page=${announcements.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
