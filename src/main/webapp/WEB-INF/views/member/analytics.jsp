<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Profile analytics ("Show all"): only the owner reaches this page. Every figure is counted
     from what members really did; nothing is estimated. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="pf.analytics" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="languagePath" value="/seeker/me/analytics"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="figures-heading">
        <h2 id="figures-heading"><fmt:message key="pf.analytics.figures"/></h2>
        <p class="area__intro pf-private"><svg class="pf-eye" aria-hidden="true" viewBox="0 0 24 24"><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="3"/></svg><fmt:message key="pf.analytics.intro"/></p>
        <div class="pf-table-wrap">
            <table class="pf-table">
                <thead>
                    <tr><th scope="col"><span class="visually-hidden"><fmt:message key="pf.analytics.figure"/></span></th>
                        <c:forEach var="days" items="${analytics.periods}"><th scope="col"><fmt:message key="pf.stat.days"><fmt:param value="${days}"/></fmt:message></th></c:forEach></tr>
                </thead>
                <tbody>
                    <c:forEach var="row" items="${analytics.rows}">
                        <tr><th scope="row"><fmt:message key="pf.analytics.${row.key}"/></th>
                            <c:forEach var="count" items="${row.counts}"><td>${count}</td></c:forEach></tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
        <ul class="pf-explain">
            <li><fmt:message key="pf.analytics.views.how"/></li>
            <li><fmt:message key="pf.analytics.impressions.how"/></li>
            <li><fmt:message key="pf.analytics.searches.how"/></li>
        </ul>
    </section>

    <section class="area__panel" aria-labelledby="viewers-heading">
        <h2 id="viewers-heading"><fmt:message key="pf.analytics.viewers"/></h2>
        <c:choose>
            <c:when test="${empty analytics.viewerRoles}"><p class="area__intro"><fmt:message key="pf.analytics.viewers.none"/></p></c:when>
            <c:otherwise>
                <p class="area__intro"><fmt:message key="pf.analytics.viewers.intro"/></p>
                <dl class="pf-facts">
                    <c:forEach var="entry" items="${analytics.viewerRoles}">
                        <div><dt><fmt:message key="pf.role.${entry.key eq 'Job Seeker' ? 'seeker' : entry.key eq 'HR Manager' ? 'hr' : entry.key eq 'Employer' ? 'employer' : 'admin'}"/></dt><dd>${entry.value}</dd></div>
                    </c:forEach>
                </dl>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
