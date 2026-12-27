<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Companies: the active companies on SiraHub with their open vacancies, most vacancies first.
     Only what the companies show publicly; their open vacancies are on the public job search. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.companies" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="workNav" value="companies"/>
<c:set var="languagePath" value="/hr/companies"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <div class="area__head">
        <div>
            <h1><fmt:message key="work.nav.companies"/></h1>
            <p class="area__intro"><fmt:message key="work.companies.intro"/></p>
        </div>
    </div>
    <form class="area__panel area__form wd-filter" method="get" action="${ctx}/hr/companies" role="search">
        <div class="form__field">
            <label for="companies-q"><fmt:message key="work.companies.find"/></label>
            <input id="companies-q" type="search" name="q" maxlength="100" value="<c:out value='${query}'/>">
        </div>
        <div class="area__actions">
            <button type="submit" class="btn btn--primary"><fmt:message key="hr.filter.apply"/></button>
            <c:if test="${not empty query}"><a class="btn btn--line" href="${ctx}/hr/companies"><fmt:message key="hr.filter.clear"/></a></c:if>
        </div>
    </form>
    <section class="area__panel" aria-labelledby="companies-heading">
        <h2 id="companies-heading"><fmt:message key="work.companies.count"><fmt:param value="${total}"/></fmt:message></h2>
        <c:choose>
            <c:when test="${empty companies}"><p class="area__intro"><fmt:message key="work.search.none"/></p></c:when>
            <c:otherwise>
                <ul class="wd-people">
                    <c:forEach var="co" items="${companies}">
                        <li>
                            <span class="wd-avatar wd-avatar--initials wd-avatar--square" aria-hidden="true"><c:out value="${co.initials()}"/></span>
                            <div class="wd-people__text">
                                <h3><c:out value="${co.name()}"/><c:if test="${co.own()}"> <span class="wd-pill wd-pill--SELECTED"><fmt:message key="work.companies.own"/></span></c:if></h3>
                                <p class="wd-people__meta">
                                    <c:if test="${not empty co.industry()}"><span><c:out value="${co.industry()}"/></span></c:if>
                                    <c:if test="${not empty co.city()}"><span><c:out value="${co.city()}"/></span></c:if>
                                    <span><fmt:message key="${co.openJobs() eq 1 ? 'work.companies.open.one' : 'work.companies.open.many'}"><fmt:param value="${co.openJobs()}"/></fmt:message></span>
                                </p>
                                <c:if test="${not empty co.description()}"><p class="wd-people__about"><c:out value="${fn:length(co.description()) gt 220 ? fn:substring(co.description(), 0, 217).concat('…') : co.description()}"/></p></c:if>
                            </div>
                            <div class="wd-people__actions">
                                <c:if test="${co.openJobs() gt 0}"><c:url var="jobsUrl" value="/"><c:param name="q" value="${co.name()}"/></c:url><a class="btn btn--line" href="${jobsUrl}"><fmt:message key="work.companies.jobs"/></a></c:if>
                                <c:if test="${not empty co.website() and (fn:startsWith(co.website(), 'https://') or fn:startsWith(co.website(), 'http://'))}"><a class="btn btn--line" href="<c:out value='${co.website()}'/>" rel="noopener noreferrer nofollow" target="_blank"><fmt:message key="work.companies.website"/></a></c:if>
                            </div>
                        </li>
                    </c:forEach>
                </ul>
                <c:set var="pageCount" value="${(total + pageSize - 1) / pageSize}"/>
                <%@ include file="/WEB-INF/views/hr/list-pages.jspf" %>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
