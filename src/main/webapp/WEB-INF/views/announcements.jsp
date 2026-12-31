<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Announcements from SiraHub (the Admin) to all members or to the member's role (FR-45), newest first.
     The notification of each announcement opens this page at it (#announcement-id). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="announcements.title" var="pageTitle"/>
<c:set var="pageCss" value="announcements.css"/>
<c:set var="languagePath" value="/announcements?page=${announcements.page}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <h1><fmt:message key="announcements.title"/></h1>
    <p class="area__intro"><fmt:message key="announcements.intro"/></p>

    <c:if test="${announcements.total eq 0}">
        <section class="area__panel"><p class="area__intro"><fmt:message key="announcements.none"/></p></section>
    </c:if>
    <c:forEach var="a" items="${announcements.items}">
        <section class="area__panel" id="announcement-${a.id}" aria-labelledby="announcement-title-${a.id}">
            <h2 id="announcement-title-${a.id}"><c:out value="${a.subject}"/></h2>
            <p class="area__back"><fmt:message key="announcements.from"/> · <s:date value="${a.sentAt}" time="${true}"/></p>
            <p class="announcement__text"><c:out value="${a.message}"/></p>
        </section>
    </c:forEach>
    <c:if test="${announcements.pageCount gt 1}">
        <fmt:message key="jobs.pages" var="pagesLabel"/>
        <nav class="pages" aria-label="${pagesLabel}">
            <c:if test="${announcements.page gt 1}"><a class="btn btn--line" href="${ctx}/announcements?page=${announcements.page - 1}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
            <span><fmt:message key="jobs.page"><fmt:param value="${announcements.page}"/><fmt:param value="${announcements.pageCount}"/></fmt:message></span>
            <c:if test="${announcements.page lt announcements.pageCount}"><a class="btn btn--line" href="${ctx}/announcements?page=${announcements.page + 1}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
        </nav>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
