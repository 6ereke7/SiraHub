<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Notifications of the signed-in user, every role. Every notification comes from something that happened in
     SiraHub. Member notifications are stored as a text key with the other member's name (and a detail: the
     group, event, company or position), so they show in the reader's language; older ones as English text.
     Each card opens its page; its button does the obvious next step (accept, follow back, message, view);
     its menu marks it read or unread, or deletes it. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="note.title" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="notifications"/>
<c:set var="showSuffix" value="${show eq 'all' ? '' : '&show='.concat(show)}"/>
<c:set var="languagePath" value="/notifications?page=${notifications.page}${showSuffix}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="noteBack" value="/notifications${show eq 'all' ? '' : '?show='.concat(show)}"/>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card ntf" aria-labelledby="note-heading">
            <%-- The top row of the reference: you, search, settings, new post and messaging. --%>
            <div class="ntf__top">
                <a class="ntf__me" href="${ctx}${currentUser.jobSeeker ? '/seeker/me' : homePath}">
                    <c:choose>
                        <c:when test="${hasPhoto}"><img src="${ctx}/member/photo?id=${currentUser.userId}" alt="" width="36" height="36"></c:when>
                        <c:otherwise><span aria-hidden="true"><c:out value="${userInitial}"/></span></c:otherwise>
                    </c:choose>
                    <span class="visually-hidden"><fmt:message key="${currentUser.jobSeeker ? 'app.profile.view' : 'dash.home'}"/></span>
                </a>
                <c:choose>
                    <c:when test="${not currentUser.admin}">
                        <form class="ntf__search" method="get" action="${ctx}/network" role="search">
                            <label class="visually-hidden" for="ntf-search"><fmt:message key="net.search.label"/></label>
                            <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="6"/><path d="m15 15 5 5"/></svg>
                            <input type="search" id="ntf-search" name="q" maxlength="100" placeholder="<fmt:message key='ntf.search'/>" autocomplete="off">
                        </form>
                    </c:when>
                    <c:otherwise><span class="ntf__search-gap"></span></c:otherwise>
                </c:choose>
                <a class="ntf__tool" href="${ctx}/settings${currentUser.admin ? '' : '/notifications'}" title="<fmt:message key='ntf.settings'/>">
                    <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>
                    <span class="visually-hidden"><fmt:message key="ntf.settings"/></span>
                </a>
                <c:if test="${not currentUser.admin}">
                    <a class="ntf__tool" href="${ctx}/posts#compose" title="<fmt:message key='ntf.create'/>">
                        <svg aria-hidden="true" viewBox="0 0 24 24"><rect x="3.5" y="3.5" width="17" height="17" rx="3"/><path d="M12 8v8M8 12h8"/></svg>
                        <span class="visually-hidden"><fmt:message key="ntf.create"/></span>
                    </a>
                    <a class="ntf__tool" href="${ctx}/messages" title="<fmt:message key='app.messaging'/>">
                        <svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12 3.8c-4.8 0-8.5 3.3-8.5 7.6 0 2.2 1 4.1 2.6 5.5L5.3 20.5l4.2-1.7c.8.2 1.6.3 2.5.3 4.8 0 8.5-3.4 8.5-7.7S16.8 3.8 12 3.8z"/><path d="M8.5 10.5h7M8.5 13.5h4.5"/></svg>
                        <span class="visually-hidden"><fmt:message key="app.messaging"/></span>
                        <c:if test="${counts.messages gt 0}"><span class="ntf__tool-badge">${counts.messages gt 99 ? '99+' : counts.messages}<span class="visually-hidden"> <fmt:message key="dash.waiting.messages"/></span></span></c:if>
                    </a>
                </c:if>
            </div>

            <div class="ntf__head">
                <div>
                    <h1 id="note-heading"><fmt:message key="note.title"/></h1>
                    <p class="ntf__count"><fmt:message key="note.count"><fmt:param value="${counts.notifications}"/></fmt:message>
                        · <a href="${ctx}${currentUser.admin ? '/admin/announcements' : '/announcements'}"><fmt:message key="announcements.title"/></a></p>
                </div>
                <c:if test="${counts.notifications gt 0}">
                    <form method="post" action="${ctx}/notifications/read-all">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <button type="submit" class="btn btn--line ntf__all-read">
                            <svg aria-hidden="true" viewBox="0 0 24 24"><path d="m3 12.5 4 4 8-9M11 16.5l1 0 8-9"/></svg>
                            <fmt:message key="note.read.all"/>
                        </button>
                    </form>
                </c:if>
            </div>

            <nav class="ntf__chips" aria-label="<fmt:message key='note.filter'/>">
                <c:forEach var="chip" items="all,jobs,posts,mentions,unread">
                    <a href="${ctx}/notifications${chip eq 'all' ? '' : '?show='.concat(chip)}" <c:if test="${show eq chip}">aria-current="page"</c:if>><fmt:message key="note.filter.${chip}"/><c:if test="${chip eq 'unread' and counts.notifications gt 0}"> <span class="ntf__chip-count">${counts.notifications}</span></c:if></a>
                </c:forEach>
            </nav>

            <c:if test="${notice eq 'all-read'}"><div class="alert alert--success ntf__notice" role="status"><fmt:message key="note.notice.all-read"/></div></c:if>
            <c:if test="${notice eq 'deleted'}"><div class="alert alert--success ntf__notice" role="status"><fmt:message key="note.notice.deleted"/></div></c:if>
            <%-- dashboard.js shows this when the count of unread notifications grows while the page is open. --%>
            <p class="ntf__fresh" data-note-fresh="${counts.notifications}" role="status" hidden>
                <fmt:message key="ntf.fresh"/> <a href="${ctx}${noteBack}"><fmt:message key="ntf.fresh.show"/></a>
            </p>

            <c:choose>
                <c:when test="${empty notifications.items}">
                    <div class="ntf__none">
                        <span class="ntf__none-icon" aria-hidden="true"><c:set var="kind" value="${show eq 'mentions' ? 'mention' : (show eq 'jobs' ? 'application' : 'news')}"/><%@ include file="/WEB-INF/views/notifications/icon.jspf" %></span>
                        <p><fmt:message key="note.none.${show}"/></p>
                    </div>
                </c:when>
                <c:otherwise>
                    <ul class="ntf__list">
                        <c:forEach var="n" items="${notifications.items}">
                            <c:set var="kind" value="${n.kind}"/>
                            <c:choose>
                                <c:when test="${not empty n.titleKey}"><fmt:message key="${n.titleKey}" var="noteText"><fmt:param><strong><c:out value="${n.message}"/></strong></fmt:param><fmt:param><strong><c:out value="${n.detail}"/></strong></fmt:param></fmt:message></c:when>
                                <c:otherwise><c:set var="noteText"><strong><c:out value="${n.title}"/></strong> <c:out value="${n.message}"/></c:set></c:otherwise>
                            </c:choose>
                            <li class="ntf__item ntf__item--${kind}${n.read ? '' : ' is-unread'}" id="note-${n.notificationId}">
                                <span class="ntf__dot" aria-hidden="true"></span>
                                <span class="ntf__picture">
                                    <c:choose>
                                        <c:when test="${n.actorPhoto}"><img class="ntf__photo" src="${ctx}/member/photo?id=${n.actorId}" alt="" width="48" height="48" loading="lazy"></c:when>
                                        <c:when test="${not empty n.actorInitial}"><span class="ntf__photo ntf__photo--initial" aria-hidden="true"><c:out value="${n.actorInitial}"/></span></c:when>
                                        <c:otherwise><span class="ntf__photo ntf__photo--icon" aria-hidden="true"><%@ include file="/WEB-INF/views/notifications/icon.jspf" %></span></c:otherwise>
                                    </c:choose>
                                    <c:if test="${n.actorId gt 0}"><span class="ntf__kind" aria-hidden="true"><%@ include file="/WEB-INF/views/notifications/icon.jspf" %></span></c:if>
                                </span>
                                <div class="ntf__body">
                                    <form class="ntf__open" id="open-${n.notificationId}" method="post" action="${ctx}/notifications/${empty n.link ? 'read' : 'open'}">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="id" value="${n.notificationId}">
                                        <input type="hidden" name="page" value="${notifications.page}">
                                        <c:if test="${show ne 'all'}"><input type="hidden" name="show" value="${show}"></c:if>
                                        <button type="submit" class="ntf__text">
                                            <span class="ntf__what">${noteText}</span>
                                            <c:if test="${not n.read}"><span class="visually-hidden"> (<fmt:message key="notify.unread"/>)</span></c:if>
                                        </button>
                                    </form>
                                    <c:choose>
                                        <c:when test="${n.action eq 'accept'}">
                                            <form method="post" action="${ctx}/network/accept" class="ntf__action">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${n.actorId}"><input type="hidden" name="back" value="<c:out value='${noteBack}'/>">
                                                <button type="submit" class="ntf__pill"><fmt:message key="net.accept"/><span class="visually-hidden">: <c:out value="${n.message}"/></span></button>
                                            </form>
                                        </c:when>
                                        <c:when test="${n.action eq 'follow'}">
                                            <form method="post" action="${ctx}/network/follow" class="ntf__action" data-follow
                                                  data-on="<fmt:message key='follow.following'/>" data-off="<fmt:message key='follow.back'/>"
                                                  data-said-on="<fmt:message key='follow.done'><fmt:param><c:out value='${n.message}'/></fmt:param></fmt:message>"
                                                  data-said-off="<fmt:message key='follow.undone'><fmt:param><c:out value='${n.message}'/></fmt:param></fmt:message>">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${n.actorId}"><input type="hidden" name="back" value="<c:out value='${noteBack}'/>">
                                                <button type="submit" class="ntf__pill follow-chip" aria-pressed="false" data-follow-id="${n.actorId}"><span class="follow-chip__label"><fmt:message key="follow.back"/></span><span class="visually-hidden">: <c:out value="${n.message}"/></span></button>
                                            </form>
                                        </c:when>
                                        <c:when test="${n.action eq 'message'}">
                                            <a class="ntf__pill ntf__action" href="${ctx}/messages/with?id=${n.actorId}"><fmt:message key="net.message"/><span class="visually-hidden">: <c:out value="${n.message}"/></span></a>
                                        </c:when>
                                        <c:when test="${n.action eq 'profile'}">
                                            <a class="ntf__pill ntf__action" href="${ctx}/member?id=${n.actorId}"><fmt:message key="ntf.action.profile"/><span class="visually-hidden">: <c:out value="${n.message}"/></span></a>
                                        </c:when>
                                        <c:when test="${n.action eq 'view'}">
                                            <button type="submit" form="open-${n.notificationId}" class="ntf__pill ntf__action"><fmt:message key="ntf.action.${kind}"/></button>
                                        </c:when>
                                    </c:choose>
                                </div>
                                <div class="ntf__side">
                                    <span class="ntf__time"><span aria-hidden="true"><s:ago minutes="${n.minutesAgo}" compact="true"/></span><span class="visually-hidden"><s:ago minutes="${n.minutesAgo}"/></span></span>
                                    <details class="ntf__menu">
                                        <summary title="<fmt:message key='note.options'/>"><svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="12" cy="5.5" r="1.7"/><circle cx="12" cy="12" r="1.7"/><circle cx="12" cy="18.5" r="1.7"/></svg><span class="visually-hidden"><fmt:message key="note.options"/></span></summary>
                                        <div class="ntf__menu-box">
                                            <form method="post" action="${ctx}/notifications/${n.read ? 'unread' : 'read'}">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="id" value="${n.notificationId}">
                                                <input type="hidden" name="page" value="${notifications.page}">
                                                <c:if test="${show ne 'all'}"><input type="hidden" name="show" value="${show}"></c:if>
                                                <button type="submit"><fmt:message key="${n.read ? 'note.unread' : 'note.read'}"/></button>
                                            </form>
                                            <form method="post" action="${ctx}/notifications/delete">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="id" value="${n.notificationId}">
                                                <input type="hidden" name="page" value="${notifications.page}">
                                                <c:if test="${show ne 'all'}"><input type="hidden" name="show" value="${show}"></c:if>
                                                <button type="submit"><fmt:message key="note.delete"/></button>
                                            </form>
                                            <c:if test="${not currentUser.admin}"><a href="${ctx}/settings/notifications"><fmt:message key="ntf.manage"/></a></c:if>
                                        </div>
                                    </details>
                                </div>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>

            <c:if test="${notifications.pages gt 1}">
                <nav class="note__pages" aria-label="<fmt:message key='note.pages'/>">
                    <c:if test="${notifications.page gt 1}"><a class="btn btn--line" href="${ctx}/notifications?page=${notifications.page - 1}${showSuffix}"><fmt:message key="note.newer"/></a></c:if>
                    <span><fmt:message key="note.page"><fmt:param value="${notifications.page}"/><fmt:param value="${notifications.pages}"/></fmt:message></span>
                    <c:if test="${notifications.page lt notifications.pages}"><a class="btn btn--line" href="${ctx}/notifications?page=${notifications.page + 1}${showSuffix}"><fmt:message key="note.older"/></a></c:if>
                </nav>
            </c:if>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
