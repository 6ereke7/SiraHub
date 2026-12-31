<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The Employer's dashboard: summary cards, the newest applications, applications per day and a
     shortcut to post a vacancy. Every figure is of the Employer's own company (WorkDashboardService). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.dashboard" var="pageTitle"/>
<c:set var="workNav" value="dashboard"/>
<c:set var="languagePath" value="/employer?range=${range}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="d" value="${dashboard}"/>

<div class="wd">
    <section class="wd-hello" aria-labelledby="hello-heading">
        <span class="wd-hello__art" aria-hidden="true">
            <svg viewBox="0 0 64 64"><rect x="14" y="16" width="20" height="34" rx="2" fill="#1f7a4f"/><rect x="32" y="24" width="18" height="26" rx="2" fill="#2f9a63"/><rect x="21" y="9" width="6" height="8" fill="#1f7a4f"/><g fill="#e9f6ee"><rect x="18" y="21" width="4" height="4"/><rect x="26" y="21" width="4" height="4"/><rect x="18" y="29" width="4" height="4"/><rect x="26" y="29" width="4" height="4"/><rect x="18" y="37" width="4" height="4"/><rect x="26" y="37" width="4" height="4"/><rect x="36" y="29" width="4" height="4"/><rect x="43" y="29" width="4" height="4"/><rect x="36" y="37" width="4" height="4"/><rect x="43" y="37" width="4" height="4"/></g><rect x="10" y="50" width="44" height="3" rx="1.5" fill="#1f7a4f"/></svg>
        </span>
        <div class="wd-hello__text">
            <h1 id="hello-heading"><fmt:message key="work.welcome.back"><fmt:param><c:out value="${company.name}"/></fmt:param></fmt:message></h1>
            <p><fmt:message key="work.welcome.employer"/></p>
        </div>
        <c:if test="${not company.suspended}">
            <a class="wd-btn wd-btn--primary" href="${ctx}/employer/vacancy/new"><fmt:message key="work.postNew"/>
                <svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg></a>
        </c:if>
    </section>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>

    <h2 class="visually-hidden"><fmt:message key="work.summary"/></h2>
    <ul class="wd-stats">
        <li class="wd-stat wd-stat--green">
            <a href="${ctx}/employer/jobs">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M9 7V5.5c0-.8.7-1.5 1.5-1.5h3c.8 0 1.5.7 1.5 1.5V7" fill="none" stroke="currentColor" stroke-width="1.8"/><rect x="2.5" y="7" width="19" height="13.5" rx="2.4" fill="currentColor"/><path d="M2.5 12.6c2.9 1.4 6 2.1 9.5 2.1s6.6-.7 9.5-2.1" fill="none" stroke="#fff" stroke-width="1.3"/><rect x="10.3" y="13.3" width="3.4" height="2.8" rx=".6" fill="#fff"/></svg></span>
                <span class="wd-stat__value">${d.activeJobs().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.activeJobs"/></span>
            </a>
            <c:set var="stat" value="${d.activeJobs()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
        <li class="wd-stat wd-stat--blue">
            <a href="${ctx}/employer/applications">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="currentColor"><circle cx="8.5" cy="7.5" r="3.3"/><circle cx="16.5" cy="8.5" r="2.7"/><path d="M2 19.2c.4-3.8 3-6 6.5-6s6.1 2.2 6.5 6c0 .5-.4.8-.9.8H2.9c-.5 0-.9-.3-.9-.8zM15.6 13.2c3.4-.4 5.9 1.4 6.4 5 .1.5-.3.8-.8.8h-4.6c.1-2.2-.3-4.2-1-5.8z"/></svg></span>
                <span class="wd-stat__value">${d.applications().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.applications.total"/></span>
            </a>
            <c:set var="stat" value="${d.applications()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
        <li class="wd-stat wd-stat--purple">
            <a href="${ctx}/employer/applications?status=SHORTLISTED">
                <span class="wd-stat__icon wd-stat__icon--round" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="10" fill="#137a47"/><path d="m7.5 12.3 3 3 6-6.2" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg></span>
                <span class="wd-stat__value">${d.shortlisted().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.shortlisted"/></span>
            </a>
            <c:set var="stat" value="${d.shortlisted()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
        <li class="wd-stat wd-stat--orange">
            <a href="${ctx}/employer/applications?status=INTERVIEW_SCHEDULED">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="3" y="4.5" width="18" height="16.5" rx="2.4" fill="currentColor"/><path d="M3 9.5h18" stroke="#fff" stroke-width="1.4"/><path d="M8 3v3.5M16 3v3.5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><g fill="#fff"><rect x="6.5" y="12" width="3" height="2.4" rx=".4"/><rect x="10.5" y="12" width="3" height="2.4" rx=".4"/><rect x="14.5" y="12" width="3" height="2.4" rx=".4"/><rect x="6.5" y="16" width="3" height="2.4" rx=".4"/><rect x="10.5" y="16" width="3" height="2.4" rx=".4"/></g></svg></span>
                <span class="wd-stat__value">${d.interviews().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.interviews"/></span>
            </a>
            <c:set var="stat" value="${d.interviews()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
    </ul>

    <div class="wd-row wd-row--employer">
        <section class="wd-card wd-recent" aria-labelledby="recent-heading">
            <div class="wd-card__head">
                <h2 id="recent-heading"><fmt:message key="work.recent"/></h2>
                <a class="wd-link" href="${ctx}/employer/applications"><fmt:message key="work.viewAll"/><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></svg></a>
            </div>
            <c:choose>
                <c:when test="${empty d.recent()}"><p class="wd-empty"><fmt:message key="work.recent.none"/></p></c:when>
                <c:otherwise>
                    <ul class="wd-list">
                        <c:forEach var="r" items="${d.recent()}">
                            <li>
                                <c:choose>
                                    <c:when test="${r.photo()}"><img class="wd-avatar" src="${ctx}/member/photo?id=${r.seekerId()}" alt="" width="30" height="30" loading="lazy"></c:when>
                                    <c:otherwise><span class="wd-avatar wd-avatar--initials" aria-hidden="true"><c:out value="${r.initials()}"/></span></c:otherwise>
                                </c:choose>
                                <a class="wd-list__name" href="${ctx}/employer/application?id=${r.applicationId()}"><c:out value="${r.name()}"/></a>
                                <span class="wd-list__job"><c:out value="${r.jobTitle()}"/></span>
                                <span class="wd-pill wd-pill--${r.status()}"><fmt:message key="work.status.${r.status()}"/></span>
                                <span class="wd-list__time"><s:ago minutes="${r.minutes()}"/></span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="wd-card wd-chart" aria-labelledby="perf-heading">
            <c:set var="chart" value="${d.performance()}"/>
            <div class="wd-card__head">
                <h2 id="perf-heading"><fmt:message key="work.performance"/></h2>
                <form method="get" action="${ctx}/employer" class="wd-select">
                    <label class="visually-hidden" for="range"><fmt:message key="work.period"/></label>
                    <select id="range" name="range" data-autosubmit>
                        <c:forEach var="days" items="7,30,90">
                            <option value="${days}" <c:if test="${days eq range}">selected</c:if>><fmt:message key="work.range.${days}"/></option>
                        </c:forEach>
                    </select>
                    <noscript><button type="submit" class="wd-btn wd-btn--line"><fmt:message key="hr.filter.apply"/></button></noscript>
                </form>
            </div>
            <p class="wd-chart__total"><fmt:message key="work.performance.total"><fmt:param value="${chart.total()}"/><fmt:param value="${chart.days()}"/></fmt:message></p>
            <div class="wd-line${chart.days() gt 31 ? ' wd-line--long' : ''}" data-chart>
                <svg viewBox="0 0 600 210" preserveAspectRatio="none" role="img" aria-labelledby="perf-heading perf-desc">
                    <desc id="perf-desc"><fmt:message key="work.performance.desc"><fmt:param value="${chart.days()}"/><fmt:param value="${chart.total()}"/></fmt:message></desc>
                    <defs><linearGradient id="perf-fill" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2f9e62" stop-opacity=".22"/><stop offset="1" stop-color="#2f9e62" stop-opacity="0"/></linearGradient></defs>
                    <c:forEach var="t" items="${chart.ticks()}">
                        <line class="wd-line__grid" x1="${chart.left}" x2="${chart.right()}" y1="${t.y()}" y2="${t.y()}"/>
                    </c:forEach>
                    <path d="${chart.area()}" fill="url(#perf-fill)"/>
                    <path class="wd-line__path" d="${chart.line()}" vector-effect="non-scaling-stroke"/>
                </svg>
                <ul class="wd-line__ticks" aria-hidden="true">
                    <c:forEach var="t" items="${chart.ticks()}"><li style="top: calc(${t.y()} / 210 * 100%)">${t.value()}</li></c:forEach>
                </ul>
                <ul class="wd-line__days" aria-hidden="true">
                    <c:forEach var="l" items="${chart.labels()}"><li style="left: calc(${l.x()} / 600 * 100%)">${l.day().dayOfMonth} <fmt:message key="month.${l.day().monthValue}"/></li></c:forEach>
                </ul>
                <%-- Hover or focus a day: work.js shows its number in the bubble. --%>
                <div class="wd-line__hits">
                    <c:forEach var="p" items="${chart.points()}">
                        <fmt:message key="work.tip" var="tip"><fmt:param value="${p.value()}"/><fmt:param value="${p.day().dayOfMonth} "/><fmt:param><fmt:message key="month.${p.day().monthValue}"/></fmt:param></fmt:message>
                        <span tabindex="0" style="left: calc(${p.x} / 600 * 100%); top: calc(${p.y} / 210 * 100%)" data-value="${p.value()}" data-tip="<c:out value='${tip}'/>"><span class="visually-hidden"><c:out value="${tip}"/></span></span>
                    </c:forEach>
                </div>
                <p class="wd-line__tip" aria-hidden="true" hidden></p>
            </div>
        </section>

        <aside class="wd-card wd-promo" aria-labelledby="promo-heading">
            <span class="wd-promo__art" aria-hidden="true">
                <svg viewBox="0 0 96 80"><path d="M34 18v-5c0-3 2-5 5-5h18c3 0 5 2 5 5v5" fill="none" stroke="#0e5b3d" stroke-width="6"/><rect x="8" y="18" width="80" height="54" rx="9" fill="#0e5b3d"/><path d="M8 40c12 6 26 9 40 9s28-3 40-9" fill="none" stroke="#1f8a56" stroke-width="4"/><rect x="41" y="42" width="14" height="11" rx="2.5" fill="#e3f3ea"/><circle cx="80" cy="66" r="12" fill="#34a865" stroke="#e3f3ea" stroke-width="3"/><path d="m74.5 66.3 3.8 3.8 7-7.4" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg>
            </span>
            <h2 id="promo-heading"><fmt:message key="work.promo.title"/></h2>
            <p><fmt:message key="work.promo.text"/></p>
            <c:choose>
                <c:when test="${company.suspended}"><p class="wd-promo__note"><fmt:message key="work.promo.suspended"/></p></c:when>
                <c:otherwise><a class="wd-btn wd-btn--primary" href="${ctx}/employer/vacancy/new"><fmt:message key="work.promo.action"/><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></svg></a></c:otherwise>
            </c:choose>
        </aside>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
