<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Job Seekers: the people who applied to the company, latest application first, with their newest status.
     Only applicants are listed: their applications are already shared with the company. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.seekers" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="workNav" value="seekers"/>
<c:set var="languagePath" value="/hr/seekers"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area">
    <h1><fmt:message key="work.nav.seekers"/></h1>
    <p class="area__intro"><fmt:message key="work.seekers.intro"/></p>
    <form class="area__panel area__form wd-filter" method="get" action="${ctx}/hr/seekers" role="search">
        <div class="form__field">
            <label for="seekers-q"><fmt:message key="hr.filter.name"/></label>
            <input id="seekers-q" type="search" name="q" maxlength="100" value="<c:out value='${query}'/>">
        </div>
        <div class="area__actions">
            <button type="submit" class="btn btn--primary"><fmt:message key="hr.filter.apply"/></button>
            <c:if test="${not empty query}"><a class="btn btn--line" href="${ctx}/hr/seekers"><fmt:message key="hr.filter.clear"/></a></c:if>
        </div>
    </form>
    <section class="area__panel" aria-labelledby="seekers-heading">
        <h2 id="seekers-heading"><fmt:message key="work.seekers.count"><fmt:param value="${total}"/></fmt:message></h2>
        <c:choose>
            <c:when test="${empty seekers}"><p class="area__intro"><fmt:message key="${empty query ? 'hr.empty' : 'work.search.none'}"/></p></c:when>
            <c:otherwise>
                <ul class="wd-people">
                    <c:forEach var="p" items="${seekers}">
                        <li>
                            <c:choose>
                                <c:when test="${p.photo()}"><img class="wd-avatar" src="${ctx}/member/photo?id=${p.seekerId()}" alt="" width="44" height="44" loading="lazy"></c:when>
                                <c:otherwise><span class="wd-avatar wd-avatar--initials" aria-hidden="true"><c:out value="${p.initials()}"/></span></c:otherwise>
                            </c:choose>
                            <div class="wd-people__text">
                                <h3><a href="${ctx}/member?id=${p.seekerId()}"><c:out value="${p.name()}"/></a></h3>
                                <c:if test="${not empty p.headline()}"><p class="wd-people__about"><c:out value="${p.headline()}"/></p></c:if>
                                <p class="wd-people__meta">
                                    <c:if test="${not empty p.location()}"><span><c:out value="${p.location()}"/></span></c:if>
                                    <span><fmt:message key="${p.applications() eq 1 ? 'work.seekers.apps.one' : 'work.seekers.apps.many'}"><fmt:param value="${p.applications()}"/></fmt:message></span>
                                    <span><fmt:message key="application.sent"/> ${p.lastApplied().dayOfMonth} <fmt:message key="month.${p.lastApplied().monthValue}"/> ${p.lastApplied().year}</span>
                                </p>
                            </div>
                            <div class="wd-people__actions">
                                <p class="state state--${p.lastStatus()}"><fmt:message key="application.status.${p.lastStatus()}"/></p>
                                <c:url var="appsUrl" value="/hr/applications"><c:param name="name" value="${p.name()}"/></c:url>
                                <a class="btn btn--line" href="${appsUrl}"><fmt:message key="work.seekers.applications"/></a>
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
