<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- First page of a Job Seeker: the applications with their status (FR-17). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="seeker.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="seeker"/>
<c:set var="languagePath" value="/seeker?page=${applications.page}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <div class="area__head">
        <div>
            <p class="area__back"><fmt:message key="seeker.title"/></p>
            <h1><c:out value="${profile.fullName}"/></h1>
        </div>
        <div class="area__actions">
            <a class="btn btn--line" href="${ctx}/seeker/profile"><fmt:message key="seeker.profile"/></a>
            <a class="btn btn--line" href="${ctx}/seeker/interviews"><fmt:message key="seeker.interviews"/></a>
            <a class="btn btn--primary" href="${ctx}/?q="><fmt:message key="seeker.find"/></a>
        </div>
    </div>

    <c:if test="${empty profile.cvFile}">
        <div class="area__panel">
            <p class="area__notice"><fmt:message key="seeker.cv.missing"/> <a href="${ctx}/seeker/profile#cv-section"><fmt:message key="seeker.cv.add"/></a></p>
        </div>
    </c:if>

    <section class="area__panel" aria-labelledby="applications-heading">
        <h2 id="applications-heading"><fmt:message key="seeker.applications"/></h2>
        <c:choose>
            <c:when test="${applications.total eq 0}">
                <p class="area__intro"><fmt:message key="seeker.applications.empty"/></p>
            </c:when>
            <c:otherwise>
                <ul class="vacancies">
                    <c:forEach var="item" items="${applications.applications}">
                        <li>
                            <h3><a href="${ctx}/seeker/application?id=${item.applicationId}"><c:out value="${item.jobTitle}"/></a></h3>
                            <p class="state state--${item.status}"><fmt:message key="application.status.${item.status}"/></p>
                            <p class="vacancies__dates">
                                <span><c:out value="${item.companyName}"/></span>
                                <span><fmt:message key="application.sent"/> ${item.appliedOn.dayOfMonth} <fmt:message key="month.${item.appliedOn.monthValue}"/> ${item.appliedOn.year}</span>
                            </p>
                        </li>
                    </c:forEach>
                </ul>
                <c:set var="pagesPath" value="/seeker?page="/>
                <%@ include file="/WEB-INF/views/common/application-pages.jspf" %>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
