<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The professional profile of a Job Seeker. Every signed-in member may read it. Email, phone and CV
     are only in "member" for the owner and for companies the person applied to; analytics, suggestions
     and the edit buttons only for the owner (member.owner is false in "view as others"). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="p" value="${member.profile}"/>
<c:set var="pageTitle" value="${p.fullName}"/>
<c:set var="sideActive" value="${member.owner ? 'profile' : ''}"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="pageJs" value="profile.js"/>
<c:set var="languagePath" value="/member?id=${member.userId}${member.preview ? '&view=public' : ''}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="pencil"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M4 20h4L19 9a2.8 2.8 0 0 0-4-4L4 16v4z"/><path d="m13.5 6.5 4 4"/></svg></c:set>
<c:set var="plus"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg></c:set>
<c:set var="eye"><svg class="pf-eye" aria-hidden="true" viewBox="0 0 24 24"><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="3"/></svg></c:set>
<c:set var="arrow"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></svg></c:set>
<c:set var="close"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="m6 6 12 12M18 6 6 18"/></svg></c:set>

<div class="pf">
    <c:if test="${member.preview}">
        <div class="pf-preview" role="status">
            <p>${eye}<fmt:message key="pf.preview.text"/></p>
            <a class="btn btn--primary" href="${ctx}/member?id=${member.userId}"><fmt:message key="pf.preview.back"/></a>
        </div>
    </c:if>
    <c:if test="${member.owner and (fn:endsWith(param.notice, '-saved') or fn:endsWith(param.notice, '-deleted'))}">
        <div class="alert alert--success pf-notice" role="status"><fmt:message key="${param.notice eq 'follow-saved' ? 'pf.notice.followed' : param.notice eq 'follow-deleted' ? 'pf.notice.unfollowed' : fn:endsWith(param.notice, '-saved') ? 'member.notice.saved' : 'member.notice.deleted'}"/></div>
    </c:if>
    <c:if test="${not empty netNotice}">
        <div class="alert alert--success pf-notice" role="status"><fmt:message key="net.notice.${netNotice}"/></div>
    </c:if>

    <div class="pf-main">
        <%-- ===== Header ===== --%>
        <section class="pf-card pf-top" id="top" aria-labelledby="member-name">
            <div class="pf-cover${empty p.coverFile ? ' pf-cover--plain' : ''}">
                <c:if test="${not empty p.coverFile}"><img src="${ctx}/member/cover?id=${member.userId}" alt="" width="1584" height="396"></c:if>
                <c:if test="${member.owner}"><a class="pf-cover__edit" href="${ctx}/seeker/me/cover" title="<fmt:message key='pf.cover.edit'/>">${pencil}<span class="visually-hidden"><fmt:message key="pf.cover.edit"/></span></a></c:if>
            </div>
            <div class="pf-top__row">
                <div class="pf-photo${member.openVisible and p.openAudience eq 'Everyone' ? ' pf-photo--open' : ''}">
                    <c:choose>
                        <c:when test="${not empty p.photoFile}"><img src="${ctx}/member/photo?id=${member.userId}" alt="<c:out value='${p.fullName}'/>" width="160" height="160"></c:when>
                        <c:otherwise><span class="pf-photo__initials" aria-hidden="true"><c:out value="${member.initials}"/></span></c:otherwise>
                    </c:choose>
                    <c:if test="${member.openVisible and p.openAudience eq 'Everyone'}"><span class="pf-photo__badge" aria-hidden="true">#OPENTOWORK</span></c:if>
                    <c:if test="${member.owner}"><a class="pf-photo__edit" href="${ctx}/seeker/me/photo"><span class="visually-hidden"><fmt:message key="member.edit.photo"/></span><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/></svg></a></c:if>
                </div>
                <c:if test="${member.owner}"><a class="pf-icon-btn pf-top__edit" href="${ctx}/seeker/me/about" title="<fmt:message key='member.edit.about'/>">${pencil}<span class="visually-hidden"><fmt:message key="member.edit.about"/></span></a></c:if>
            </div>
            <div class="pf-top__text">
                <h1 id="member-name"><c:out value="${p.fullName}"/></h1>
                <c:choose>
                    <c:when test="${not empty p.headline}"><p class="pf-headline"><c:out value="${p.headline}"/></p></c:when>
                    <c:when test="${member.owner}"><p class="pf-headline"><a href="${ctx}/seeker/me/about"><fmt:message key="member.headline.add"/></a></p></c:when>
                </c:choose>
                <c:if test="${not empty member.currentPlace}"><p class="pf-place"><c:out value="${member.currentPlace}"/></p></c:if>
                <c:if test="${not empty p.location}"><p class="pf-muted"><c:out value="${p.location}"/></p></c:if>
                <p class="pf-connections"><c:choose>
                    <c:when test="${member.owner}"><a href="${ctx}/network">${member.connections} <fmt:message key="${member.connections eq 1 ? 'pf.connection' : 'pf.connections'}"/></a></c:when>
                    <c:otherwise>${member.connections} <fmt:message key="${member.connections eq 1 ? 'pf.connection' : 'pf.connections'}"/></c:otherwise>
                </c:choose><c:if test="${followerCount gt 0}"> &middot; <c:choose>
                    <c:when test="${member.owner}"><a href="${ctx}/network/follows?tab=followers"><fmt:message key="follow.followers.n"><fmt:param value="${followerCount}"/></fmt:message></a></c:when>
                    <c:otherwise><fmt:message key="follow.followers.n"><fmt:param value="${followerCount}"/></fmt:message></c:otherwise>
                </c:choose></c:if></p>
            </div>

            <div class="pf-actions">
                <c:choose>
                    <c:when test="${member.owner}">
                        <a class="btn btn--primary pf-pill" href="${ctx}/seeker/me/open"><fmt:message key="pf.openTo"/></a>
                        <details class="pf-menu">
                            <summary class="btn btn--line pf-pill"><fmt:message key="pf.addSection"/></summary>
                            <div class="pf-menu__box pf-menu__box--wide">
                                <p class="pf-menu__group"><fmt:message key="pf.addSection.core"/></p>
                                <ul>
                                    <li><a href="${ctx}/seeker/me/about"><fmt:message key="member.about"/></a></li>
                                    <li><a href="${ctx}/seeker/me/education"><fmt:message key="member.education.add"/></a></li>
                                    <li><a href="${ctx}/seeker/me/experience"><fmt:message key="member.experience.add"/></a></li>
                                    <li><a href="${ctx}/seeker/me/skills"><fmt:message key="pf.add.skills"/></a></li>
                                </ul>
                                <p class="pf-menu__group"><fmt:message key="pf.addSection.more"/></p>
                                <ul>
                                    <li><a href="${ctx}/seeker/me/item?kind=project"><fmt:message key="pf.add.project"/></a></li>
                                    <li><a href="${ctx}/seeker/me/item?kind=certification"><fmt:message key="pf.add.certification"/></a></li>
                                    <li><a href="${ctx}/seeker/me/item?kind=language"><fmt:message key="pf.add.language"/></a></li>
                                    <li><a href="${ctx}/seeker/me/item?kind=honor"><fmt:message key="pf.add.honor"/></a></li>
                                    <li><a href="${ctx}/seeker/me/item?kind=influence"><fmt:message key="pf.add.influence"/></a></li>
                                    <c:if test="${fn:length(member.links) lt 5}"><li><a href="${ctx}/seeker/me/link"><fmt:message key="member.link.add"/></a></li></c:if>
                                    <li><a href="${ctx}/seeker/me/cover"><fmt:message key="pf.cover.edit"/></a></li>
                                </ul>
                            </div>
                        </details>
                    </c:when>
                    <c:when test="${not empty relation}">
                        <span id="connect" class="pf-net">
                            <c:choose>
                                <c:when test="${relation.stateName eq 'CONNECTED'}">
                                    <a class="btn btn--primary pf-pill" href="${ctx}/messages/with?id=${member.userId}"><fmt:message key="net.message"/></a>
                                    <span class="pf-net__state"><svg class="icon" aria-hidden="true"><use href="${icons}#check"/></svg><fmt:message key="net.connected"/></span>
                                </c:when>
                                <c:when test="${relation.stateName eq 'SENT'}">
                                    <span class="pf-net__state"><fmt:message key="net.pending"/></span>
                                    <form method="post" action="${ctx}/network/withdraw">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${member.userId}"><input type="hidden" name="back" value="profile">
                                        <button type="submit" class="btn btn--line pf-pill"><fmt:message key="net.withdraw"/></button>
                                    </form>
                                </c:when>
                                <c:when test="${relation.stateName eq 'RECEIVED'}">
                                    <form method="post" action="${ctx}/network/accept">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${member.userId}"><input type="hidden" name="back" value="profile">
                                        <button type="submit" class="btn btn--primary pf-pill"><fmt:message key="net.accept"/></button>
                                    </form>
                                    <form method="post" action="${ctx}/network/decline">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${member.userId}"><input type="hidden" name="back" value="profile">
                                        <button type="submit" class="btn btn--line pf-pill"><fmt:message key="net.decline"/></button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="${ctx}/network/connect">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${member.userId}"><input type="hidden" name="back" value="profile">
                                        <button type="submit" class="btn btn--primary pf-pill"><fmt:message key="net.connect"/></button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                            <%-- Follow: see this member's posts without connecting. --%>
                            <c:if test="${following or canFollow}">
                                <form method="post" action="${ctx}/network/${following ? 'unfollow' : 'follow'}" data-follow
                                      data-on="<fmt:message key='follow.following'/>" data-off="<fmt:message key='follow.follow'/>"
                                      data-said-on="<fmt:message key='follow.done'><fmt:param><c:out value='${p.fullName}'/></fmt:param></fmt:message>"
                                      data-said-off="<fmt:message key='follow.undone'><fmt:param><c:out value='${p.fullName}'/></fmt:param></fmt:message>">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${member.userId}"><input type="hidden" name="back" value="/member?id=${member.userId}">
                                    <button type="submit" class="btn btn--line pf-pill follow-chip follow-chip--wide${following ? ' is-on' : ''}" aria-pressed="${following}" data-follow-id="${member.userId}"><span class="follow-chip__plus" aria-hidden="true">+</span><span class="follow-chip__label"><fmt:message key="${following ? 'follow.following' : 'follow.follow'}"/></span></button>
                                </form>
                            </c:if>
                        </span>
                    </c:when>
                </c:choose>
                <details class="pf-menu">
                    <summary class="pf-more" title="<fmt:message key='pf.more'/>"><svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="12" cy="5.5" r="1.6"/><circle cx="12" cy="12" r="1.6"/><circle cx="12" cy="18.5" r="1.6"/></svg><span class="visually-hidden"><fmt:message key="pf.more"/></span></summary>
                    <div class="pf-menu__box pf-menu__box--end">
                        <div class="pf-share">
                            <label for="profile-address"><fmt:message key="member.share.text"/></label>
                            <input type="text" id="profile-address" value="<c:out value='${profileAddress}'/>" readonly>
                            <fmt:message key="member.share.copied" var="copiedText"/>
                            <button type="button" class="btn btn--line" data-copy="profile-address" data-done="<c:out value='${copiedText}'/>" hidden><fmt:message key="member.share.copy"/></button>
                        </div>
                        <c:if test="${member.owner}">
                            <ul>
                                <li><a href="${ctx}/member?id=${member.userId}&amp;view=public"><fmt:message key="pf.viewAs"/></a></li>
                                <li><a href="${ctx}/seeker/me/analytics"><fmt:message key="pf.analytics.all"/></a></li>
                                <li><a href="${ctx}/seeker/profile"><fmt:message key="pf.settings"/></a></li>
                            </ul>
                        </c:if>
                    </div>
                </details>
                <c:if test="${member.owner}"><a class="btn btn--line pf-pill pf-pill--block" href="${ctx}/seeker/me/about"><fmt:message key="pf.enhance"/></a></c:if>
            </div>

            <c:if test="${member.openVisible}">
                <div class="pf-open">
                    <div class="pf-open__text">
                        <p class="pf-open__title"><fmt:message key="pf.open.title"/><c:if test="${member.owner}"> · <fmt:message key="pf.open.audience.${p.openAudience}"/></c:if></p>
                        <p><c:out value="${p.openRoles}"/></p>
                        <details class="pf-open__more">
                            <summary><fmt:message key="pf.open.details"/></summary>
                            <dl>
                                <c:if test="${not empty p.openLocations}"><div><dt><fmt:message key="pf.open.locations"/></dt><dd><c:out value="${p.openLocations}"/></dd></div></c:if>
                                <c:if test="${not empty p.openWorkplaces}"><div><dt><fmt:message key="pf.open.workplaces"/></dt><dd><c:forEach var="place" items="${p.openWorkplaces}" varStatus="st"><fmt:message key="pf.place.${place}"/><c:if test="${not st.last}"> · </c:if></c:forEach></dd></div></c:if>
                            </dl>
                        </details>
                    </div>
                    <c:if test="${member.owner}"><a class="pf-icon-btn" href="${ctx}/seeker/me/open" title="<fmt:message key='pf.open.edit'/>">${pencil}<span class="visually-hidden"><fmt:message key="pf.open.edit"/></span></a></c:if>
                </div>
            </c:if>
        </section>
        <c:if test="${member.limited}">
            <section class="pf-card pf-limited" aria-labelledby="limited-heading">
                <h2 id="limited-heading" class="pf-limited__title"><fmt:message key="member.limited.title"/></h2>
                <p><fmt:message key="member.limited.text"/></p>
            </section>
        </c:if>

        <%-- ===== Suggested for you (owner) ===== --%>
        <c:if test="${member.owner and not empty member.suggestions}">
            <section class="pf-card" aria-labelledby="suggest-heading" data-suggestions>
                <div class="pf-card__head pf-card__head--stack">
                    <h2 id="suggest-heading"><fmt:message key="pf.suggest"/></h2>
                    <p class="pf-private">${eye}<fmt:message key="pf.private"/></p>
                </div>
                <ul class="pf-suggest">
                    <c:forEach var="tip" items="${member.suggestions}">
                        <li class="pf-suggest__card" data-dismiss-key="suggest-${tip.key}">
                            <span class="pf-suggest__art" aria-hidden="true"><svg viewBox="0 0 48 48"><path d="M5 14h15l4 4h19v20a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3z" fill="#f4d58d"/><path d="M5 18h38v20a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3z" fill="#f8e3a8"/><path d="M17 33h14M20 28h8" stroke="#2f8f63" stroke-width="2.4" stroke-linecap="round"/></svg></span>
                            <div class="pf-suggest__text">
                                <h3><fmt:message key="pf.suggest.${tip.key}"/></h3>
                                <p><fmt:message key="pf.suggest.${tip.key}.why"/></p>
                                <a class="btn btn--line pf-pill" href="${ctx}${tip.path}"><fmt:message key="pf.suggest.${tip.key}.do"/></a>
                            </div>
                            <button type="button" class="pf-icon-btn pf-dismiss" data-dismiss hidden title="<fmt:message key='pf.dismiss'/>">${close}<span class="visually-hidden"><fmt:message key="pf.dismiss"/></span></button>
                        </li>
                    </c:forEach>
                </ul>
            </section>
        </c:if>

        <%-- ===== Analytics (owner) ===== --%>
        <c:if test="${member.owner}">
            <c:set var="stats" value="${member.stats}"/>
            <section class="pf-card" id="analytics" aria-labelledby="analytics-heading">
                <div class="pf-card__head pf-card__head--stack">
                    <h2 id="analytics-heading"><fmt:message key="pf.analytics"/></h2>
                    <p class="pf-private">${eye}<fmt:message key="pf.private"/></p>
                </div>
                <ul class="pf-stats">
                    <li>
                        <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.5-4 3-6 6.5-6s6 2 6.5 6"/><circle cx="17" cy="9" r="2.8"/><path d="M16.5 14.2c2.8.2 4.6 2 5 5.8"/></svg>
                        <div><p class="pf-stats__value">${stats.profileViews} <fmt:message key="${stats.profileViews eq 1 ? 'pf.stat.view' : 'pf.stat.views'}"/></p>
                            <p><fmt:message key="${stats.profileViews eq 0 ? 'pf.stat.views.empty' : 'pf.stat.views.text'}"/></p>
                            <p class="pf-muted"><fmt:message key="pf.stat.days"><fmt:param value="${stats.viewDays}"/></fmt:message></p></div>
                    </li>
                    <li>
                        <svg aria-hidden="true" viewBox="0 0 24 24"><rect x="3.5" y="3.5" width="17" height="17" rx="2.5"/><path d="M8 16v-4M12 16V8M16 16v-6"/></svg>
                        <div><p class="pf-stats__value">${stats.postImpressions} <fmt:message key="${stats.postImpressions eq 1 ? 'pf.stat.impression' : 'pf.stat.impressions'}"/></p>
                            <p><fmt:message key="${stats.postImpressions eq 0 ? 'pf.stat.impressions.empty' : 'pf.stat.impressions.text'}"/></p>
                            <p class="pf-muted"><fmt:message key="pf.stat.days"><fmt:param value="${stats.impressionDays}"/></fmt:message></p></div>
                    </li>
                    <li>
                        <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 5 5"/></svg>
                        <div><p class="pf-stats__value">${stats.searchAppearances} <fmt:message key="${stats.searchAppearances eq 1 ? 'pf.stat.search' : 'pf.stat.searches'}"/></p>
                            <p><fmt:message key="${stats.searchAppearances eq 0 ? 'pf.stat.searches.empty' : 'pf.stat.searches.text'}"/></p>
                            <p class="pf-muted"><fmt:message key="pf.stat.days"><fmt:param value="${stats.searchDays}"/></fmt:message></p></div>
                    </li>
                </ul>
                <a class="pf-showall" href="${ctx}/seeker/me/analytics"><fmt:message key="pf.showAll"/>${arrow}<span class="visually-hidden">: <fmt:message key="pf.analytics"/></span></a>
            </section>
        </c:if>

        <%-- ===== About ===== --%>
        <c:if test="${not empty p.about or member.owner}">
            <section class="pf-card" id="about" aria-labelledby="about-heading">
                <div class="pf-card__head">
                    <h2 id="about-heading"><fmt:message key="member.about"/></h2>
                    <c:if test="${member.owner}"><div class="pf-card__tools"><a class="pf-icon-btn" href="${ctx}/seeker/me/about" title="<fmt:message key='member.edit.about'/>">${pencil}<span class="visually-hidden"><fmt:message key="member.edit.about"/></span></a></div></c:if>
                </div>
                <c:choose>
                    <c:when test="${not empty p.about}"><p class="pf-text pf-clamp" data-clamp data-more="<fmt:message key='pf.more.text'/>" data-less="<fmt:message key='pf.less.text'/>"><c:out value="${p.about}"/></p></c:when>
                    <c:otherwise><p class="pf-muted"><fmt:message key="member.about.empty"/></p></c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <%-- ===== Activity ===== --%>
        <section class="pf-card" id="activity" aria-labelledby="activity-heading">
            <div class="pf-card__head">
                <div>
                    <h2 id="activity-heading"><fmt:message key="pf.activity"/></h2>
                    <p class="pf-green">${member.connections} <fmt:message key="${member.connections eq 1 ? 'pf.connection' : 'pf.connections'}"/></p>
                </div>
                <c:if test="${member.owner}">
                    <div class="pf-card__tools">
                        <a class="btn btn--line pf-pill" href="${ctx}/posts#compose"><fmt:message key="pf.createPost"/></a>
                        <a class="pf-icon-btn" href="${ctx}/member/activity?id=${member.userId}" title="<fmt:message key='pf.activity.manage'/>">${pencil}<span class="visually-hidden"><fmt:message key="pf.activity.manage"/></span></a>
                    </div>
                </c:if>
            </div>
            <c:choose>
                <c:when test="${empty member.posts.posts}">
                    <p class="pf-strong"><fmt:message key="${member.owner ? 'pf.activity.none.own' : 'pf.activity.none'}"/></p>
                    <p class="pf-muted"><fmt:message key="${member.owner ? 'pf.activity.none.own.text' : 'pf.activity.none.text'}"/></p>
                </c:when>
                <c:otherwise>
                    <div class="pf-posts">
                        <c:set var="postShort" value="${true}"/>
                        <c:forEach var="p" items="${member.posts.posts}">
                            <%@ include file="/WEB-INF/views/posts/post.jspf" %>
                        </c:forEach>
                        <c:set var="p" value="${member.profile}"/>
                    </div>
                </c:otherwise>
            </c:choose>
            <a class="pf-showall" href="${ctx}/member/activity?id=${member.userId}"><fmt:message key="pf.showAll"/>${arrow}<span class="visually-hidden">: <fmt:message key="pf.activity"/></span></a>
        </section>

        <%-- ===== Experience ===== --%>
        <c:choose>
            <c:when test="${empty member.experience and member.owner}">
                <section class="pf-card pf-card--dashed" id="experience" aria-labelledby="experience-heading" data-dismiss-key="empty-experience">
                    <div class="pf-card__head">
                        <h2 id="experience-heading"><fmt:message key="member.experience"/></h2>
                        <button type="button" class="pf-icon-btn" data-dismiss hidden title="<fmt:message key='pf.dismiss'/>">${close}<span class="visually-hidden"><fmt:message key="pf.dismiss"/></span></button>
                    </div>
                    <p><fmt:message key="pf.experience.why"/></p>
                    <div class="pf-ghost" aria-hidden="true">
                        <span class="pf-entry__mark"><svg viewBox="0 0 24 24"><rect x="3.5" y="7" width="17" height="13" rx="2"/><path d="M8.5 7V5.2c0-.7.5-1.2 1.2-1.2h4.6c.7 0 1.2.5 1.2 1.2V7"/></svg></span>
                        <div><p class="pf-ghost__title"><fmt:message key="member.jobTitle"/></p><p><fmt:message key="pf.ghost.organization"/></p><p><fmt:message key="pf.ghost.period"/></p></div>
                    </div>
                    <a class="btn btn--line pf-pill pf-pill--block" href="${ctx}/seeker/me/experience"><fmt:message key="member.experience.add"/></a>
                </section>
            </c:when>
            <c:when test="${not empty member.experience}">
                <section class="pf-card" id="experience" aria-labelledby="experience-heading">
                    <div class="pf-card__head">
                        <h2 id="experience-heading"><fmt:message key="member.experience"/></h2>
                        <c:if test="${member.owner}"><div class="pf-card__tools"><a class="pf-icon-btn" href="${ctx}/seeker/me/experience" title="<fmt:message key='member.experience.add'/>">${plus}<span class="visually-hidden"><fmt:message key="member.experience.add"/></span></a></div></c:if>
                    </div>
                    <ul class="pf-entries">
                        <c:forEach var="job" items="${member.experience}">
                            <li class="pf-entry">
                                <span class="pf-entry__mark" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="3.5" y="7" width="17" height="13" rx="2"/><path d="M8.5 7V5.2c0-.7.5-1.2 1.2-1.2h4.6c.7 0 1.2.5 1.2 1.2V7"/></svg></span>
                                <div class="pf-entry__body">
                                    <h3><c:out value="${job.jobTitle}"/></h3>
                                    <p><c:out value="${job.organization}"/><c:if test="${not empty job.employmentType}"> · <fmt:message key="pf.type.${job.employmentType}"/></c:if></p>
                                    <p class="pf-muted"><fmt:message key="month.${job.startDate.monthValue}"/> ${job.startDate.year} – <c:choose><c:when test="${job.current}"><fmt:message key="member.present"/></c:when><c:otherwise><fmt:message key="month.${job.endDate.monthValue}"/> ${job.endDate.year}</c:otherwise></c:choose></p>
                                    <c:if test="${not empty job.location}"><p class="pf-muted"><c:out value="${job.location}"/></p></c:if>
                                    <c:if test="${not empty job.description}"><p class="pf-text"><c:out value="${job.description}"/></p></c:if>
                                </div>
                                <c:if test="${member.owner}">
                                    <c:set var="editHref" value="/seeker/me/experience?id=${job.experienceId}"/>
                                    <c:set var="deleteAction" value="/seeker/me/experience/delete"/>
                                    <c:set var="entryId" value="${job.experienceId}"/>
                                    <c:set var="entryName" value="${job.jobTitle}"/>
                                    <%@ include file="/WEB-INF/views/member/entry-actions.jspf" %>
                                </c:if>
                            </li>
                        </c:forEach>
                    </ul>
                </section>
            </c:when>
        </c:choose>

        <%-- ===== Education ===== --%>
        <c:if test="${not empty member.education or member.owner}">
            <section class="pf-card" id="education" aria-labelledby="education-heading">
                <div class="pf-card__head">
                    <h2 id="education-heading"><fmt:message key="member.education"/></h2>
                    <c:if test="${member.owner}"><div class="pf-card__tools"><a class="pf-icon-btn" href="${ctx}/seeker/me/education" title="<fmt:message key='member.education.add'/>">${plus}<span class="visually-hidden"><fmt:message key="member.education.add"/></span></a></div></c:if>
                </div>
                <c:if test="${empty member.education}"><p class="pf-muted"><fmt:message key="member.education.empty"/></p></c:if>
                <ul class="pf-entries">
                    <c:forEach var="school" items="${member.education}">
                        <li class="pf-entry">
                            <span class="pf-entry__mark pf-entry__mark--school" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m2.5 9 9.5-5 9.5 5-9.5 5z"/><path d="M6.5 11.2V16c1.5 1.6 3.4 2.4 5.5 2.4s4-.8 5.5-2.4v-4.8M21.5 9v5.5"/></svg></span>
                            <div class="pf-entry__body">
                                <h3><c:out value="${school.institution}"/></h3>
                                <c:if test="${not empty school.degree or not empty school.fieldOfStudy}"><p><c:out value="${school.degree}"/><c:if test="${not empty school.degree and not empty school.fieldOfStudy}">, </c:if><c:out value="${school.fieldOfStudy}"/></p></c:if>
                                <c:if test="${not empty school.startYear or not empty school.endYear}"><p class="pf-muted">${school.startYear}<c:if test="${not empty school.startYear}"> – </c:if><c:choose><c:when test="${empty school.endYear}"><fmt:message key="member.present"/></c:when><c:otherwise>${school.endYear}</c:otherwise></c:choose></p></c:if>
                                <c:if test="${not empty school.description}"><p class="pf-text"><c:out value="${school.description}"/></p></c:if>
                            </div>
                            <c:if test="${member.owner}">
                                <c:set var="editHref" value="/seeker/me/education?id=${school.educationId}"/>
                                <c:set var="deleteAction" value="/seeker/me/education/delete"/>
                                <c:set var="entryId" value="${school.educationId}"/>
                                <c:set var="entryName" value="${school.institution}"/>
                                <%@ include file="/WEB-INF/views/member/entry-actions.jspf" %>
                            </c:if>
                        </li>
                    </c:forEach>
                </ul>
            </section>
        </c:if>

        <%-- ===== Skills ===== --%>
        <c:if test="${not empty member.skills or member.owner}">
            <section class="pf-card" id="skills" aria-labelledby="skills-heading">
                <div class="pf-card__head">
                    <h2 id="skills-heading"><fmt:message key="member.skills"/></h2>
                    <c:if test="${member.owner}">
                        <div class="pf-card__tools">
                            <a class="pf-icon-btn" href="${ctx}/seeker/me/skills" title="<fmt:message key='pf.add.skills'/>">${plus}<span class="visually-hidden"><fmt:message key="pf.add.skills"/></span></a>
                            <a class="pf-icon-btn" href="${ctx}/seeker/me/skills" title="<fmt:message key='pf.skills.edit'/>">${pencil}<span class="visually-hidden"><fmt:message key="pf.skills.edit"/></span></a>
                        </div>
                    </c:if>
                </div>
                <c:choose>
                    <c:when test="${empty member.skills}"><p class="pf-muted"><fmt:message key="pf.skills.empty"/></p></c:when>
                    <c:otherwise><ul class="pf-chips"><c:forEach var="skill" items="${member.skills}"><li><c:out value="${skill}"/></li></c:forEach></ul></c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <%-- ===== Projects, certifications, languages, honors ===== --%>
        <c:set var="secKind" value="project"/><c:set var="secItems" value="${member.projects}"/>
        <%@ include file="/WEB-INF/views/member/items.jspf" %>
        <c:set var="secKind" value="certification"/><c:set var="secItems" value="${member.certifications}"/>
        <%@ include file="/WEB-INF/views/member/items.jspf" %>
        <c:set var="secKind" value="language"/><c:set var="secItems" value="${member.languages}"/>
        <%@ include file="/WEB-INF/views/member/items.jspf" %>
        <c:set var="secKind" value="honor"/><c:set var="secItems" value="${member.honors}"/>
        <%@ include file="/WEB-INF/views/member/items.jspf" %>

        <%-- ===== Links ===== --%>
        <c:if test="${not empty member.links}">
            <section class="pf-card" id="link" aria-labelledby="links-heading">
                <div class="pf-card__head">
                    <h2 id="links-heading"><fmt:message key="member.links"/></h2>
                    <c:if test="${member.owner and fn:length(member.links) lt 5}"><div class="pf-card__tools"><a class="pf-icon-btn" href="${ctx}/seeker/me/link" title="<fmt:message key='member.link.add'/>">${plus}<span class="visually-hidden"><fmt:message key="member.link.add"/></span></a></div></c:if>
                </div>
                <ul class="pf-entries">
                    <c:forEach var="link" items="${member.links}">
                        <li class="pf-entry">
                            <span class="pf-entry__mark" aria-hidden="true"><svg class="icon"><use href="${icons}#globe"/></svg></span>
                            <div class="pf-entry__body">
                                <h3><fmt:message key="member.link.${link.type}"/></h3>
                                <p><a href="<c:out value='${link.url}'/>" rel="noopener noreferrer nofollow" target="_blank"><c:out value="${link.shortUrl}"/></a></p>
                            </div>
                            <c:if test="${member.owner}">
                                <c:set var="editHref" value="/seeker/me/link?id=${link.linkId}"/>
                                <c:set var="deleteAction" value="/seeker/me/link/delete"/>
                                <c:set var="entryId" value="${link.linkId}"/>
                                <c:set var="entryName" value="${link.shortUrl}"/>
                                <%@ include file="/WEB-INF/views/member/entry-actions.jspf" %>
                            </c:if>
                        </li>
                    </c:forEach>
                </ul>
            </section>
        </c:if>

        <%-- ===== Influences ===== --%>
        <c:choose>
            <c:when test="${empty member.influences and member.owner}">
                <section class="pf-card pf-card--dashed" id="influence" aria-labelledby="influence-heading" data-dismiss-key="empty-influence">
                    <div class="pf-card__head">
                        <h2 id="influence-heading"><fmt:message key="pf.section.influence"/></h2>
                        <button type="button" class="pf-icon-btn" data-dismiss hidden title="<fmt:message key='pf.dismiss'/>">${close}<span class="visually-hidden"><fmt:message key="pf.dismiss"/></span></button>
                    </div>
                    <p><fmt:message key="pf.influence.why"/></p>
                    <ul class="pf-tiles" aria-hidden="true">
                        <li><svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.5-4 3-6 6.5-6s6 2 6.5 6"/><circle cx="17" cy="9" r="2.8"/><path d="M16.5 14.2c2.8.2 4.6 2 5 5.8"/></svg><fmt:message key="pf.influence.Person.many"/></li>
                        <li><svg viewBox="0 0 24 24"><path d="M12 6.5C10 5 7 4.5 3.5 5v13c3.5-.5 6.5 0 8.5 1.5 2-1.5 5-2 8.5-1.5V5C17 4.5 14 5 12 6.5zM12 6.5v13"/></svg><fmt:message key="pf.influence.Book.many"/></li>
                        <li><svg viewBox="0 0 24 24"><rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21"/></svg><fmt:message key="pf.influence.Podcast.many"/></li>
                    </ul>
                    <a class="btn btn--line pf-pill pf-pill--block" href="${ctx}/seeker/me/item?kind=influence"><fmt:message key="pf.add.influence"/></a>
                </section>
            </c:when>
            <c:when test="${not empty member.influences}">
                <section class="pf-card" id="influence" aria-labelledby="influence-heading">
                    <div class="pf-card__head">
                        <h2 id="influence-heading"><fmt:message key="pf.section.influence"/></h2>
                        <c:if test="${member.owner}"><div class="pf-card__tools"><a class="pf-icon-btn" href="${ctx}/seeker/me/item?kind=influence" title="<fmt:message key='pf.add.influence'/>">${plus}<span class="visually-hidden"><fmt:message key="pf.add.influence"/></span></a></div></c:if>
                    </div>
                    <ul class="pf-entries">
                        <c:forEach var="item" items="${member.influences}">
                            <li class="pf-entry">
                                <span class="pf-entry__mark" aria-hidden="true"><c:choose>
                                    <c:when test="${item.detail eq 'Book'}"><svg viewBox="0 0 24 24"><path d="M12 6.5C10 5 7 4.5 3.5 5v13c3.5-.5 6.5 0 8.5 1.5 2-1.5 5-2 8.5-1.5V5C17 4.5 14 5 12 6.5zM12 6.5v13"/></svg></c:when>
                                    <c:when test="${item.detail eq 'Podcast'}"><svg viewBox="0 0 24 24"><rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21"/></svg></c:when>
                                    <c:otherwise><svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="3.8"/><path d="M4.5 20.5c.7-4.2 3.6-6.4 7.5-6.4s6.8 2.2 7.5 6.4"/></svg></c:otherwise>
                                </c:choose></span>
                                <div class="pf-entry__body">
                                    <h3><c:choose><c:when test="${not empty item.url}"><a href="<c:out value='${item.url}'/>" rel="noopener noreferrer nofollow" target="_blank"><c:out value="${item.title}"/></a></c:when><c:otherwise><c:out value="${item.title}"/></c:otherwise></c:choose></h3>
                                    <p class="pf-muted"><fmt:message key="pf.influence.${item.detail}"/></p>
                                </div>
                                <c:if test="${member.owner}">
                                    <c:set var="editHref" value="/seeker/me/item?id=${item.itemId}"/>
                                    <c:set var="deleteAction" value="/seeker/me/item/delete"/>
                                    <c:set var="entryId" value="${item.itemId}"/>
                                    <c:set var="entryName" value="${item.title}"/>
                                    <%@ include file="/WEB-INF/views/member/entry-actions.jspf" %>
                                </c:if>
                            </li>
                        </c:forEach>
                    </ul>
                </section>
            </c:when>
        </c:choose>

        <%-- ===== Following ===== --%>
        <c:if test="${member.owner or not empty member.following or not empty member.schools}">
            <section class="pf-card" id="following" aria-labelledby="following-heading">
                <div class="pf-card__head"><h2 id="following-heading"><fmt:message key="pf.following"/></h2></div>
                <div class="pf-tabs" data-tabs>
                    <div class="pf-tabs__list" role="tablist" aria-label="<fmt:message key='pf.following'/>">
                        <button type="button" role="tab" id="tab-companies" aria-controls="panel-companies" aria-selected="true"><fmt:message key="pf.following.companies"/></button>
                        <button type="button" role="tab" id="tab-schools" aria-controls="panel-schools" aria-selected="false" tabindex="-1"><fmt:message key="pf.following.schools"/></button>
                    </div>
                    <div class="pf-tabs__panel" role="tabpanel" id="panel-companies" aria-labelledby="tab-companies">
                        <h3 class="pf-tabs__fallback"><fmt:message key="pf.following.companies"/></h3>
                        <c:if test="${empty member.following}"><p class="pf-muted"><fmt:message key="${member.owner ? 'pf.following.none.own' : 'pf.following.none'}"/></p></c:if>
                        <ul class="pf-follow">
                            <c:forEach var="company" items="${member.following}">
                                <li>
                                    <span class="pf-follow__mark" aria-hidden="true"><c:out value="${company.initials}"/></span>
                                    <div class="pf-follow__text">
                                        <h4><c:out value="${company.name}"/></h4>
                                        <p class="pf-muted">${company.followers} <fmt:message key="${company.followers eq 1 ? 'pf.follower' : 'pf.followers'}"/><c:if test="${company.openJobs gt 0}"> · <c:url var="companyJobs" value="/"><c:param name="q" value="${company.name}"/></c:url><a href="<c:out value='${companyJobs}'/>#jobs">${company.openJobs} <fmt:message key="${company.openJobs eq 1 ? 'pf.openJob' : 'pf.openJobs'}"/></a></c:if></p>
                                        <c:if test="${currentUser.jobSeeker and not member.preview}">
                                            <form method="post" action="${ctx}/seeker/me/${company.followed ? 'unfollow' : 'follow'}">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="company" value="${company.companyId}">
                                                <button type="submit" class="btn btn--line pf-pill pf-follow__btn${company.followed ? ' is-following' : ''}"><c:choose><c:when test="${company.followed}"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="m5 12.5 4.5 4.5L19 7.5"/></svg><fmt:message key="pf.following.on"/></c:when><c:otherwise>${plus}<fmt:message key="pf.follow"/></c:otherwise></c:choose><span class="visually-hidden">: <c:out value="${company.name}"/></span></button>
                                            </form>
                                        </c:if>
                                    </div>
                                </li>
                            </c:forEach>
                        </ul>
                        <c:if test="${member.owner and not empty member.companiesToFollow}">
                            <h4 class="pf-follow__more"><fmt:message key="pf.following.suggest"/></h4>
                            <ul class="pf-follow">
                                <c:forEach var="company" items="${member.companiesToFollow}">
                                    <li>
                                        <span class="pf-follow__mark" aria-hidden="true"><c:out value="${company.initials}"/></span>
                                        <div class="pf-follow__text">
                                            <h4><c:out value="${company.name}"/></h4>
                                            <p class="pf-muted"><c:if test="${not empty company.industry}"><c:out value="${company.industry}"/> · </c:if>${company.openJobs} <fmt:message key="${company.openJobs eq 1 ? 'pf.openJob' : 'pf.openJobs'}"/></p>
                                            <form method="post" action="${ctx}/seeker/me/follow">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="company" value="${company.companyId}">
                                                <button type="submit" class="btn btn--line pf-pill pf-follow__btn">${plus}<fmt:message key="pf.follow"/><span class="visually-hidden">: <c:out value="${company.name}"/></span></button>
                                            </form>
                                        </div>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:if>
                    </div>
                    <div class="pf-tabs__panel" role="tabpanel" id="panel-schools" aria-labelledby="tab-schools">
                        <h3 class="pf-tabs__fallback"><fmt:message key="pf.following.schools"/></h3>
                        <c:choose>
                            <c:when test="${empty member.schools}"><p class="pf-muted"><fmt:message key="pf.following.schools.none"/></p></c:when>
                            <c:otherwise>
                                <p class="pf-muted"><fmt:message key="pf.following.schools.text"/></p>
                                <ul class="pf-follow">
                                    <c:forEach var="school" items="${member.schools}">
                                        <li><span class="pf-follow__mark pf-follow__mark--school" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m2.5 9 9.5-5 9.5 5-9.5 5z"/><path d="M6.5 11.2V16c1.5 1.6 3.4 2.4 5.5 2.4s4-.8 5.5-2.4v-4.8"/></svg></span>
                                            <div class="pf-follow__text"><h4><c:out value="${school}"/></h4></div></li>
                                    </c:forEach>
                                </ul>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </section>
        </c:if>
    </div>

    <aside class="pf-side">
        <c:if test="${member.contactVisible}">
            <section class="pf-card" aria-labelledby="contact-heading">
                <div class="pf-card__head"><h2 id="contact-heading"><fmt:message key="member.contact"/></h2>
                    <c:if test="${member.owner}"><div class="pf-card__tools"><a class="pf-icon-btn" href="${ctx}/seeker/profile" title="<fmt:message key='member.contact.change'/>">${pencil}<span class="visually-hidden"><fmt:message key="member.contact.change"/></span></a></div></c:if></div>
                <p class="pf-muted"><fmt:message key="${member.owner ? 'member.contact.owner' : 'member.contact.company'}"/></p>
                <dl class="pf-facts">
                    <div><dt><fmt:message key="register.email"/></dt><dd><a href="mailto:<c:out value='${p.email}'/>"><c:out value="${p.email}"/></a></dd></div>
                    <div><dt><fmt:message key="company.phone"/></dt><dd><c:choose><c:when test="${not empty p.phone}"><c:out value="${p.phone}"/></c:when><c:otherwise><fmt:message key="company.empty"/></c:otherwise></c:choose></dd></div>
                </dl>
            </section>
            <section class="pf-card" aria-labelledby="cv-heading">
                <div class="pf-card__head"><h2 id="cv-heading"><fmt:message key="cv.title"/></h2></div>
                <c:choose>
                    <c:when test="${not member.owner}"><p class="pf-muted"><fmt:message key="member.cv.company"/></p></c:when>
                    <c:when test="${empty p.cvFile}"><p class="pf-muted"><fmt:message key="cv.none"/></p><a class="btn btn--primary pf-pill" href="${ctx}/seeker/profile#cv-section"><fmt:message key="cv.upload"/></a></c:when>
                    <c:otherwise><p class="pf-muted"><fmt:message key="member.cv.private"/></p><p><a href="${ctx}/seeker/cv"><fmt:message key="cv.download"/> (${fn:toUpperCase(fn:substringAfter(p.cvFile, '.'))})</a> · <a href="${ctx}/seeker/profile#cv-section"><fmt:message key="member.change"/></a></p></c:otherwise>
                </c:choose>
            </section>
        </c:if>

        <section class="pf-card" aria-labelledby="jobs-heading">
            <div class="pf-card__head">
                <h2 id="jobs-heading"><fmt:message key="member.jobs"/></h2>
                <a class="pf-link" href="${ctx}/?q=#jobs"><fmt:message key="member.jobs.all"/></a>
            </div>
            <c:choose>
                <c:when test="${empty latestJobs}"><p class="pf-muted"><fmt:message key="member.jobs.none"/></p></c:when>
                <c:otherwise>
                    <ul class="pf-jobs">
                        <c:forEach var="job" items="${latestJobs}">
                            <li>
                                <h3><c:out value="${job.title}"/></h3>
                                <p><c:out value="${job.companyName}"/></p>
                                <c:if test="${not empty job.location}"><p class="pf-muted"><svg class="icon" aria-hidden="true"><use href="${icons}#pin"/></svg><c:out value="${job.location}"/></p></c:if>
                                <c:if test="${currentUser.jobSeeker}"><a class="btn btn--primary pf-pill" href="${ctx}/seeker/apply?job=${job.jobId}"><fmt:message key="member.jobs.apply"/><span class="visually-hidden">: <c:out value="${job.title}"/></span></a></c:if>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </aside>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
