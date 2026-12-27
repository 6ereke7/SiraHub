<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The Job Seeker dashboard: profile, sharing updates, recommended vacancies, applications,
     profile completion and recent activity (FR-17). Everything comes from the database. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="dash.title" var="pageTitle"/>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="dashboard"/>
<c:set var="languagePath" value="/seeker?page=${applications.page}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="firstName" value="${fn:split(fn:trim(profile.fullName), ' ')[0]}"/>

<div class="dash dash--home">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__banner">
        <img src="${ctx}/assets/img/addis-dusk.webp" alt="" width="2000" height="1125">
        <svg class="dash__swoosh" aria-hidden="true" viewBox="0 0 640 200" preserveAspectRatio="none">
            <path class="dash__swoosh-light" d="M150 0C112 70 82 150 0 200h640V0z"/>
            <path class="dash__swoosh-dark" d="M176 0C140 72 112 150 36 200h604V0z"/>
        </svg>
        <p><fmt:message key="dash.banner"/> <span>SiraHub</span></p>
    </div>

    <div class="dash__main">
        <h1 class="visually-hidden"><fmt:message key="dash.title"/>: <c:out value="${profile.fullName}"/></h1>

        <c:set var="composerBack" value="dashboard"/>
        <c:set var="form" value="${{'kind': 'update'}}"/>
        <%@ include file="/WEB-INF/views/posts/composer.jspf" %>

        <section class="dash__card dash__welcome" aria-labelledby="welcome-heading" data-welcome>
            <svg class="dash__party" aria-hidden="true" viewBox="0 0 64 64">
                <path d="M8 58 22 18l24 24z" fill="#1f7a4d"/>
                <path d="M8 58 22 18l6 6L14 56z" fill="#2f8f63"/>
                <path d="M16 36l12 12M12 47l7 7" stroke="#e6f2ea" stroke-width="3" stroke-linecap="round"/>
                <path d="M28 14c2-5 7-6 9-3M44 20c4-4 10-2 10 3M38 8l2-5M50 34c5-1 9 2 8 6" fill="none" stroke="#0e5b3d" stroke-width="2.5" stroke-linecap="round"/>
                <circle cx="46" cy="10" r="2.5" fill="#e0715a"/><circle cx="56" cy="16" r="2" fill="#2f8f63"/>
                <circle cx="32" cy="4" r="2" fill="#e0a13a"/><circle cx="58" cy="28" r="2.5" fill="#e0a13a"/>
                <rect x="50" y="44" width="4" height="4" rx="1" fill="#e0715a" transform="rotate(20 52 46)"/>
            </svg>
            <div>
                <h2 id="welcome-heading"><fmt:message key="dash.welcome"><fmt:param><c:out value="${firstName}"/></fmt:param></fmt:message></h2>
                <p><fmt:message key="dash.welcome.text"/></p>
            </div>
            <button type="button" class="dash__close" data-close hidden><span class="visually-hidden"><fmt:message key="dash.welcome.close"/></span><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18"/></svg></button>
        </section>

        <section class="dash__card" aria-labelledby="jobs-heading">
            <div class="dash__head">
                <h2 id="jobs-heading"><svg class="dash__head-icon" aria-hidden="true" viewBox="0 0 24 24"><path d="M3 9.2C3 8 4 7 5.2 7h13.6C20 7 21 8 21 9.2V12H3z" fill="currentColor"/><path d="M3 13.5h7.5v1.2h3v-1.2H21v4.3c0 1.2-1 2.2-2.2 2.2H5.2C4 20 3 19 3 17.8z" fill="currentColor"/><path d="M8.5 7V5.3c0-.7.6-1.3 1.3-1.3h4.4c.7 0 1.3.6 1.3 1.3V7" fill="none" stroke="currentColor" stroke-width="1.8"/></svg><fmt:message key="dash.recommended"/></h2>
                <a class="dash__more" href="${ctx}/?q="><fmt:message key="dash.jobs.all"/><svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
            </div>
            <c:if test="${empty profile.cvFile}">
                <p class="dash__notice"><fmt:message key="seeker.cv.missing"/> <a href="${ctx}/seeker/profile#cv-section"><fmt:message key="seeker.cv.add"/></a></p>
            </c:if>
            <c:choose>
                <c:when test="${empty recommendations}"><p class="dash__muted"><fmt:message key="dash.recommended.none"/></p></c:when>
                <c:otherwise>
                    <ul class="dash__jobs">
                        <c:forEach var="rec" items="${recommendations}">
                            <c:set var="job" value="${rec.job}"/>
                            <li>
                                <span class="dash__logo" aria-hidden="true"><c:choose>
                                    <c:when test="${job.categoryName eq 'Information Technology'}"><svg viewBox="0 0 48 48"><rect x="9" y="11" width="30" height="20" rx="2" fill="#3a4b5c"/><rect x="11.5" y="13.5" width="25" height="15" fill="#5aa9e6"/><path d="M5 33h38l-3 4H8z" fill="#9aa7b4"/></svg></c:when>
                                    <c:otherwise><svg viewBox="0 0 48 48"><rect x="12" y="9" width="24" height="31" rx="1.5" fill="#2f8f63"/><rect x="8" y="38" width="32" height="3" rx="1" fill="#0e5b3d"/><g fill="#d7efe0"><rect x="16" y="14" width="4" height="4"/><rect x="22" y="14" width="4" height="4"/><rect x="28" y="14" width="4" height="4"/><rect x="16" y="21" width="4" height="4"/><rect x="22" y="21" width="4" height="4"/><rect x="28" y="21" width="4" height="4"/><rect x="16" y="28" width="4" height="4"/><rect x="28" y="28" width="4" height="4"/></g><rect x="21.5" y="31" width="5" height="9" fill="#0e5b3d"/></svg></c:otherwise>
                                </c:choose></span>
                                <div class="dash__job">
                                    <h3><a href="${ctx}/seeker/apply?job=${job.jobId}"><c:out value="${job.title}"/></a></h3>
                                    <p class="dash__company"><c:out value="${job.companyName}"/></p>
                                    <p class="dash__facts">
                                        <c:if test="${not empty job.location}"><span><svg class="icon" aria-hidden="true"><use href="${icons}#pin"/></svg><c:out value="${job.location}"/></span></c:if>
                                        <span class="dash__chip"><fmt:message key="type.${job.employmentType}"/></span>
                                        <span class="visually-hidden"><fmt:message key="dash.posted"/> <s:ago minutes="${job.minutesAgo}"/><c:if test="${not empty rec.matches}">. <fmt:message key="dash.matches"/> <c:forEach var="m" items="${rec.matches}" varStatus="st"><c:out value="${m}"/><c:if test="${not st.last}">, </c:if></c:forEach></c:if></span>
                                    </p>
                                </div>
                                <a class="btn btn--primary dash__apply" href="${ctx}/seeker/apply?job=${job.jobId}"><fmt:message key="dash.apply"/><span class="visually-hidden">: <c:out value="${job.title}"/></span></a>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="dash__card" id="applications" aria-labelledby="applications-heading">
            <div class="dash__head">
                <h2 id="applications-heading"><fmt:message key="seeker.applications"/></h2>
                <a class="dash__more" href="${ctx}/seeker/interviews"><fmt:message key="seeker.interviews"/><svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
            </div>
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

        <section class="dash__card" id="updates" aria-labelledby="updates-heading">
            <div class="dash__head">
                <h2 id="updates-heading"><fmt:message key="post.latest"/></h2>
                <a class="dash__more" href="${ctx}/posts/mine"><fmt:message key="mypost.title"/></a>
                <a class="dash__more" href="${ctx}/posts"><fmt:message key="post.all"/><svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
            </div>
            <c:choose>
                <c:when test="${empty updates}"><p class="dash__muted"><fmt:message key="post.none.dashboard"/></p></c:when>
                <c:otherwise>
                    <div class="post-list" data-feed>
                        <c:set var="postBack" value="dashboard"/>
                        <c:set var="postShort" value="${true}"/>
                        <c:forEach var="p" items="${updates}">
                            <%@ include file="/WEB-INF/views/posts/post.jspf" %>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>

    <div class="dash__extra">
        <c:set var="completion" value="${member.completion}"/>
        <section class="dash__card dash__complete" aria-labelledby="complete-heading">
            <h2 id="complete-heading"><fmt:message key="dash.complete.title"/></h2>
            <div class="dash__complete-body">
                <div class="dash__ring" role="img" aria-label="<fmt:message key='dash.complete'/>: ${completion.percent}%" style="--done: ${completion.percent}"><span aria-hidden="true">${completion.percent}%</span></div>
                <ul class="dash__checks">
                    <c:forEach var="part" items="${completion.highlights}">
                        <li class="${part.done ? 'is-done' : ''}">
                            <c:choose>
                                <c:when test="${part.done}"><svg class="icon" aria-hidden="true"><use href="${icons}#check"/></svg><span><fmt:message key="dash.part.${part.key}"/><span class="visually-hidden"> (<fmt:message key="dash.done"/>)</span></span></c:when>
                                <c:otherwise><span class="dash__todo" aria-hidden="true"></span><a href="${ctx}${part.path}"><fmt:message key="dash.part.${part.key}"/></a></c:otherwise>
                            </c:choose>
                        </li>
                    </c:forEach>
                </ul>
            </div>
            <c:choose>
                <c:when test="${empty completion.missing}"><a class="btn btn--line btn--block" href="${ctx}/seeker/me"><fmt:message key="dash.profile.view"/></a></c:when>
                <c:otherwise><a class="btn btn--primary btn--block" href="${ctx}${completion.missing[0].path}"><fmt:message key="dash.complete.button"/></a></c:otherwise>
            </c:choose>
        </section>

        <section class="dash__card" aria-labelledby="activity-heading">
            <div class="dash__head">
                <h2 id="activity-heading"><svg class="dash__head-icon" aria-hidden="true" viewBox="0 0 24 24"><path d="M2.5 12.5h4l2.5-6 4.5 12 3-8.5 1.5 2.5h3.5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg><fmt:message key="dash.activity"/></h2>
                <a class="dash__more" href="${ctx}/notifications"><fmt:message key="dash.activity.all"/><svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
            </div>
            <c:choose>
                <c:when test="${empty activity}"><p class="dash__muted"><fmt:message key="dash.activity.none"/></p></c:when>
                <c:otherwise>
                    <ul class="dash__activity">
                        <c:forEach var="item" items="${activity}">
                            <li>
                                <c:set var="who" value="${item.person}"/>
                                <c:choose>
                                    <c:when test="${not empty who and who.photo}"><img class="dash__dot" src="${ctx}/member/photo?id=${who.userId}" alt="" width="46" height="46" loading="lazy"></c:when>
                                    <c:when test="${not empty who}"><span class="dash__dot dash__dot--initial" aria-hidden="true"><c:out value="${who.initial}"/></span></c:when>
                                    <c:when test="${item.kind eq 'job'}"><span class="dash__dot" aria-hidden="true"><svg viewBox="0 0 48 48"><rect x="14" y="10" width="20" height="28" rx="1.5" fill="#2f8f63"/><rect x="10" y="36" width="28" height="3" rx="1" fill="#0e5b3d"/><g fill="#d7efe0"><rect x="18" y="15" width="4" height="4"/><rect x="26" y="15" width="4" height="4"/><rect x="18" y="22" width="4" height="4"/><rect x="26" y="22" width="4" height="4"/></g><rect x="21.5" y="29" width="5" height="9" fill="#0e5b3d"/></svg></span></c:when>
                                    <c:otherwise><span class="dash__dot dash__dot--bell" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20.5a2.2 2.2 0 0 0 4 0"/></svg></span></c:otherwise>
                                </c:choose>
                                <p>
                                    <c:choose>
                                        <c:when test="${item.kind eq 'note'}">
                                            <c:set var="n" value="${item.notification}"/>
                                            <c:if test="${not n.read}"><span class="dash__new" aria-hidden="true"></span></c:if>
                                            <c:choose>
                                                <c:when test="${not empty n.titleKey}"><fmt:message key="${n.titleKey}" var="noteText"><fmt:param><c:out value="${n.message}"/></fmt:param></fmt:message></c:when>
                                                <c:otherwise><c:set var="noteText"><strong><c:out value="${n.title}"/></strong> <c:out value="${n.message}"/></c:set></c:otherwise>
                                            </c:choose>
                                            <c:choose>
                                                <c:when test="${not empty item.href}"><a href="${ctx}${item.href}">${noteText}</a></c:when>
                                                <c:otherwise>${noteText}</c:otherwise>
                                            </c:choose><c:if test="${not n.read}"><span class="visually-hidden"> (<fmt:message key="notify.unread"/>)</span></c:if>
                                        </c:when>
                                        <c:when test="${item.kind eq 'job'}">
                                            <a href="${ctx}${item.href}"><fmt:message key="dash.activity.vacancy.posted"><fmt:param><c:out value="${item.job.companyName}"/></fmt:param><fmt:param><c:out value="${item.job.title}"/></fmt:param></fmt:message></a>
                                        </c:when>
                                        <c:when test="${item.kind eq 'post'}">
                                            <a href="${ctx}${item.href}"><fmt:message key="${item.post.article ? 'dash.activity.article' : 'dash.activity.post'}"><fmt:param><c:out value="${who.fullName}"/></fmt:param></fmt:message></a>
                                        </c:when>
                                        <c:otherwise>
                                            <a href="${ctx}${item.href}"><fmt:message key="dash.activity.profile"><fmt:param><c:out value="${who.fullName}"/></fmt:param></fmt:message></a>
                                        </c:otherwise>
                                    </c:choose>
                                </p>
                                <span class="dash__when"><s:ago minutes="${item.minutesAgo}"/></span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
