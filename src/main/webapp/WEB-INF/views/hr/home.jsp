<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The HR Manager's dashboard (FR-29): summary cards, applications that wait for a first decision,
     the applications of a period by stage, and shortcuts. Figures are of the HR Manager's company;
     "Companies" counts the active companies on SiraHub (WorkDashboardService). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.dashboard" var="pageTitle"/>
<c:set var="workNav" value="dashboard"/>
<c:set var="d" value="${dashboard}"/>
<c:set var="languagePath" value="/hr?period=${d.period()}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="wd">
    <section class="wd-hello" aria-labelledby="hello-heading">
        <span class="wd-hello__art" aria-hidden="true">
            <svg viewBox="0 0 64 64" fill="#1f7a4f"><circle cx="24" cy="22" r="8"/><circle cx="41" cy="24" r="6.5"/><path d="M9 46c1-9.5 7-15 15-15s14 5.5 15 15c.1 1.2-.8 2-2 2H11c-1.2 0-2.1-.8-2-2z"/><path d="M38 32.5c8.6-1.2 15 3.4 16.4 12.6.2 1.2-.7 2.2-1.9 2.2H42c.3-5.6-1-10.6-4-14.8z"/></svg>
        </span>
        <div class="wd-hello__text">
            <h1 id="hello-heading"><fmt:message key="work.welcome.hr"><fmt:param><c:out value="${currentUser.fullName}"/></fmt:param></fmt:message></h1>
            <p><fmt:message key="work.welcome.hr.text"><fmt:param><c:out value="${company.name}"/></fmt:param></fmt:message></p>
        </div>
    </section>

    <c:if test="${company.suspended}"><div class="alert alert--error" role="status"><fmt:message key="hr.suspended"/></div></c:if>

    <h2 class="visually-hidden"><fmt:message key="work.summary"/></h2>
    <ul class="wd-stats">
        <li class="wd-stat wd-stat--green">
            <a href="${ctx}/hr/seekers">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="currentColor"><circle cx="8.5" cy="7.5" r="3.3"/><circle cx="16.5" cy="8.5" r="2.7"/><path d="M2 19.2c.4-3.8 3-6 6.5-6s6.1 2.2 6.5 6c0 .5-.4.8-.9.8H2.9c-.5 0-.9-.3-.9-.8zM15.6 13.2c3.4-.4 5.9 1.4 6.4 5 .1.5-.3.8-.8.8h-4.6c.1-2.2-.3-4.2-1-5.8z"/></svg></span>
                <span class="wd-stat__value">${d.seekers().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.seekers"/></span>
            </a>
            <c:set var="stat" value="${d.seekers()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
        <li class="wd-stat wd-stat--blue">
            <a href="${ctx}/hr/applications">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M5.5 2.5h8.8l4.2 4.2v14.8H5.5z" fill="currentColor"/><path d="M14.2 2.5v4.3h4.3" fill="#cfe0fb"/><path d="M8.5 12h7M8.5 15h7M8.5 18h4.5" stroke="#fff" stroke-width="1.5" stroke-linecap="round"/></svg></span>
                <span class="wd-stat__value">${d.applications().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.applications"/></span>
            </a>
            <c:set var="stat" value="${d.applications()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
        <li class="wd-stat wd-stat--purple">
            <a href="${ctx}/hr/interviews">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="3" y="4.5" width="18" height="16.5" rx="2.4" fill="currentColor"/><path d="M3 9.5h18" stroke="#fff" stroke-width="1.4"/><path d="M8 3v3.5M16 3v3.5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><g fill="#fff"><rect x="6.5" y="12" width="3" height="2.4" rx=".4"/><rect x="10.5" y="12" width="3" height="2.4" rx=".4"/><rect x="14.5" y="12" width="3" height="2.4" rx=".4"/><rect x="6.5" y="16" width="3" height="2.4" rx=".4"/><rect x="10.5" y="16" width="3" height="2.4" rx=".4"/></g></svg></span>
                <span class="wd-stat__value">${d.interviews().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.interviews"/></span>
            </a>
            <c:set var="stat" value="${d.interviews()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
        <li class="wd-stat wd-stat--orange">
            <a href="${ctx}/hr/companies">
                <span class="wd-stat__icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M3.5 21V4.5c0-.6.4-1 1-1h9c.6 0 1 .4 1 1V21z" fill="currentColor"/><path d="M14.5 9h5c.6 0 1 .4 1 1v11h-6z" fill="currentColor" opacity=".75"/><g fill="#fff"><rect x="6" y="6.5" width="2.2" height="2.2"/><rect x="9.8" y="6.5" width="2.2" height="2.2"/><rect x="6" y="10.5" width="2.2" height="2.2"/><rect x="9.8" y="10.5" width="2.2" height="2.2"/><rect x="6" y="14.5" width="2.2" height="2.2"/><rect x="9.8" y="14.5" width="2.2" height="2.2"/><rect x="16.5" y="12" width="2" height="2"/><rect x="16.5" y="15.5" width="2" height="2"/></g></svg></span>
                <span class="wd-stat__value">${d.companies().value()}</span>
                <span class="wd-stat__label"><fmt:message key="work.stat.companies"/></span>
            </a>
            <c:set var="stat" value="${d.companies()}"/><%@ include file="/WEB-INF/views/common/work-stat.jspf" %>
        </li>
    </ul>

    <div class="wd-row wd-row--hr">
        <section class="wd-card wd-recent" aria-labelledby="pending-heading">
            <div class="wd-card__head">
                <h2 id="pending-heading"><fmt:message key="work.pending"/></h2>
                <a class="wd-link" href="${ctx}/hr/applications?status=SUBMITTED"><fmt:message key="work.viewAll"/><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></svg></a>
            </div>
            <c:choose>
                <c:when test="${empty d.pending()}"><p class="wd-empty"><fmt:message key="work.pending.none"/></p></c:when>
                <c:otherwise>
                    <ul class="wd-list">
                        <c:forEach var="r" items="${d.pending()}">
                            <li>
                                <c:choose>
                                    <c:when test="${r.photo()}"><img class="wd-avatar" src="${ctx}/member/photo?id=${r.seekerId()}" alt="" width="30" height="30" loading="lazy"></c:when>
                                    <c:otherwise><span class="wd-avatar wd-avatar--initials" aria-hidden="true"><c:out value="${r.initials()}"/></span></c:otherwise>
                                </c:choose>
                                <a class="wd-list__name" href="${ctx}/hr/application?id=${r.applicationId()}"><fmt:message key="work.applicationNo"><fmt:param value="${r.applicationId()}"/></fmt:message><span class="wd-list__who"><c:out value="${r.name()}"/></span></a>
                                <span class="wd-list__job"><c:out value="${r.jobTitle()}"/></span>
                                <span class="wd-pill wd-pill--PENDING"><fmt:message key="work.status.pending"/></span>
                                <span class="wd-list__time"><s:ago minutes="${r.minutes()}"/></span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="wd-card wd-donut" aria-labelledby="overview-heading">
            <c:set var="ring" value="${d.overview()}"/>
            <div class="wd-card__head">
                <h2 id="overview-heading"><fmt:message key="work.overview"/></h2>
                <form method="get" action="${ctx}/hr" class="wd-select">
                    <label class="visually-hidden" for="period"><fmt:message key="work.period"/></label>
                    <select id="period" name="period" data-autosubmit>
                        <c:forEach var="p" items="${periods}">
                            <option value="${p}" <c:if test="${p eq d.period()}">selected</c:if>><fmt:message key="work.period.${p}"/></option>
                        </c:forEach>
                    </select>
                    <noscript><button type="submit" class="wd-btn wd-btn--line"><fmt:message key="hr.filter.apply"/></button></noscript>
                </form>
            </div>
            <div class="wd-donut__body">
                <svg class="wd-donut__ring" viewBox="0 0 42 42" role="img" aria-labelledby="overview-heading overview-desc">
                    <desc id="overview-desc"><fmt:message key="work.overview.desc"><fmt:param value="${ring.total()}"/></fmt:message></desc>
                    <circle cx="21" cy="21" r="15.9155" fill="none" stroke="#edf1ef" stroke-width="5.2"/>
                    <c:forEach var="slice" items="${ring.slices()}">
                        <c:if test="${slice.count() gt 0}"><circle class="wd-donut__slice wd-donut__slice--${slice.key()}" cx="21" cy="21" r="15.9155" fill="none" stroke-width="5.2" stroke-dasharray="${slice.dash()}" stroke-dashoffset="${slice.offset()}"/></c:if>
                    </c:forEach>
                    <text x="21" y="21.2" text-anchor="middle" class="wd-donut__total">${ring.total()}</text>
                    <text x="21" y="26.4" text-anchor="middle" class="wd-donut__caption"><fmt:message key="work.overview.caption"/></text>
                </svg>
                <ul class="wd-donut__legend">
                    <c:forEach var="slice" items="${ring.slices()}">
                        <li><span class="wd-dot wd-dot--${slice.key()}" aria-hidden="true"></span><span><fmt:message key="work.stage.${slice.key()}"/></span><strong>${slice.count()}</strong></li>
                    </c:forEach>
                </ul>
            </div>
        </section>

        <section class="wd-card wd-quick" aria-labelledby="quick-heading">
            <h2 id="quick-heading"><fmt:message key="work.quick"/></h2>
            <ul>
                <li><a class="wd-quick__action" href="${ctx}/hr/applications?status=SUBMITTED">
                    <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9.5" fill="#137a47"/><path d="m7.8 12.2 2.8 2.8 5.6-5.8" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>
                    <fmt:message key="work.quick.review"/></a></li>
                <li><a class="wd-quick__action" href="${ctx}/hr/applications?status=SHORTLISTED">
                    <svg aria-hidden="true" viewBox="0 0 24 24"><rect x="3" y="4.5" width="18" height="16.5" rx="2.4" fill="#137a47"/><path d="M8 3v3.5M16 3v3.5" stroke="#137a47" stroke-width="2" stroke-linecap="round"/><path d="M3 9.5h18" stroke="#fff" stroke-width="1.4"/><text x="12" y="18" text-anchor="middle" font-size="6.5" font-weight="700" fill="#fff">31</text></svg>
                    <fmt:message key="work.quick.schedule"/></a></li>
                <c:if test="${not company.suspended}">
                <li><a class="wd-quick__action" href="${ctx}/hr/job/new">
                    <svg aria-hidden="true" viewBox="0 0 24 24"><path d="M9 7V5.5c0-.8.7-1.5 1.5-1.5h3c.8 0 1.5.7 1.5 1.5V7" fill="none" stroke="#137a47" stroke-width="1.8"/><rect x="2.5" y="7" width="19" height="13.5" rx="2.4" fill="#137a47"/><path d="M2.5 12.6c2.9 1.4 6 2.1 9.5 2.1s6.6-.7 9.5-2.1" fill="none" stroke="#fff" stroke-width="1.3"/><rect x="10.3" y="13.3" width="3.4" height="2.8" rx=".6" fill="#fff"/></svg>
                    <fmt:message key="work.quick.post"/></a></li>
                </c:if>
            </ul>
            <p class="wd-quick__note"><fmt:message key="work.quick.schedule.note"/></p>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
