<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- My Posts: the member's own posts and reposts, with tabs All / My posts / Reposts (MyPostsServlet).
     The owner opens, edits and deletes their posts here, and removes their reposts; the original of a
     repost is never changed from here. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="mypost.title" var="pageTitle"/>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="posts"/>
<c:set var="languagePath" value="/posts/mine?tab=${tab}&page=${collection.page}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <div class="net__title">
            <h1><fmt:message key="mypost.title"/></h1>
            <p class="dash__muted"><fmt:message key="mypost.intro"/></p>
        </div>
        <c:if test="${not empty notice}"><div class="alert alert--success" role="status"><fmt:message key="mypost.notice.${notice}"/></div></c:if>

        <section class="dash__card" aria-labelledby="mine-heading">
            <div class="dash__head">
                <h2 id="mine-heading"><fmt:message key="mypost.tab.${tab}"/></h2>
                <a class="dash__more" href="${ctx}/posts"><fmt:message key="mypost.share"/></a>
            </div>
            <nav class="note__tabs" aria-label="<fmt:message key='mypost.tabs'/>">
                <a href="${ctx}/posts/mine" <c:if test="${tab eq 'all'}">aria-current="page"</c:if>><fmt:message key="mypost.tab.all"/> <span class="note__tab-count mypost__count">${collection.all}</span></a>
                <a href="${ctx}/posts/mine?tab=posts" <c:if test="${tab eq 'posts'}">aria-current="page"</c:if>><fmt:message key="mypost.tab.posts"/> <span class="note__tab-count mypost__count">${collection.own}</span></a>
                <a href="${ctx}/posts/mine?tab=reposts" <c:if test="${tab eq 'reposts'}">aria-current="page"</c:if>><fmt:message key="mypost.tab.reposts"/> <span class="note__tab-count mypost__count">${collection.reposted}</span></a>
            </nav>

            <c:choose>
                <c:when test="${empty collection.posts}">
                    <div class="mypost__empty">
                        <p><strong><fmt:message key="mypost.empty.${tab}"/></strong></p>
                        <p class="dash__muted"><fmt:message key="mypost.empty.${tab}.text"/></p>
                        <a class="btn btn--primary" href="${ctx}/posts"><fmt:message key="mypost.share"/></a>
                    </div>
                </c:when>
                <c:otherwise>
                    <ul class="mypost__list">
                        <c:forEach var="m" items="${collection.posts}">
                            <li class="mypost" id="mine-${m.postId}">
                                <c:choose>
                                    <c:when test="${m.repost}">
                                        <p class="mypost__meta">
                                            <span class="mypost__badge mypost__badge--repost"><fmt:message key="mypost.badge.repost"/></span>
                                            <fmt:message key="mypost.reposted"/> <s:ago minutes="${m.minutesAgo}"/>
                                        </p>
                                        <c:choose>
                                            <c:when test="${m.originalAvailable}">
                                                <c:set var="oa" value="${m.originalAuthor}"/>
                                                <div class="mypost__author">
                                                    <c:choose>
                                                        <c:when test="${oa.photo}"><img class="mypost__photo" src="${ctx}/member/photo?id=${oa.userId}" alt="" width="40" height="40" loading="lazy"></c:when>
                                                        <c:otherwise><span class="mypost__photo mypost__photo--initial" aria-hidden="true"><c:out value="${oa.initial}"/></span></c:otherwise>
                                                    </c:choose>
                                                    <div>
                                                        <p class="mypost__name"><c:choose>
                                                            <c:when test="${oa.userId eq currentUser.userId}"><fmt:message key="mypost.author.you"/></c:when>
                                                            <c:otherwise><a href="${ctx}/member?id=${oa.userId}"><c:out value="${oa.fullName}"/></a></c:otherwise>
                                                        </c:choose></p>
                                                        <p class="dash__muted mypost__line"><c:out value="${not empty oa.headline ? oa.headline : oa.companyName}"/><c:if test="${empty oa.headline and empty oa.companyName}"><fmt:message key="dash.role.${oa.role}"/></c:if>
                                                            &middot; <fmt:message key="mypost.posted"/> <s:ago minutes="${m.originalMinutesAgo}"/></p>
                                                    </div>
                                                </div>
                                                <c:if test="${m.originalKind eq 'Article'}"><h3 class="mypost__title"><c:out value="${m.originalTitle}"/></h3></c:if>
                                                <c:if test="${not empty m.originalBody}"><p class="post__body mypost__text"><c:out value="${m.originalBody}"/></p></c:if>
                                                <c:if test="${not empty m.originalMediaType}"><p class="dash__muted"><fmt:message key="mypost.media.${m.originalMediaType}"/></p></c:if>
                                            </c:when>
                                            <c:otherwise><p class="dash__muted"><fmt:message key="mypost.unavailable"/></p></c:otherwise>
                                        </c:choose>
                                    </c:when>
                                    <c:otherwise>
                                        <p class="mypost__meta">
                                            <span class="mypost__badge"><fmt:message key="post.kind.${m.kind}"/></span>
                                            <fmt:message key="mypost.posted"/> <s:ago minutes="${m.minutesAgo}"/>
                                            <c:if test="${m.edited}"> &middot; <fmt:message key="mypost.edited"/></c:if>
                                            <c:if test="${m.inGroup}"> &middot; <fmt:message key="mypost.inGroup"><fmt:param><c:out value="${m.groupName}"/></fmt:param></fmt:message></c:if>
                                        </p>
                                        <c:if test="${m.kind eq 'Article'}"><h3 class="mypost__title"><c:out value="${m.title}"/></h3></c:if>
                                        <c:if test="${not empty m.body}"><p class="post__body mypost__text"><c:out value="${m.body}"/></p></c:if>
                                        <c:if test="${not empty m.mediaType}"><p class="dash__muted"><fmt:message key="mypost.media.${m.mediaType}"/></p></c:if>
                                    </c:otherwise>
                                </c:choose>

                                <c:if test="${not m.repost or m.originalAvailable}">
                                    <p class="mypost__stats dash__muted">
                                        <fmt:message key="mypost.stats"><fmt:param value="${m.likes}"/><fmt:param value="${m.comments}"/><fmt:param value="${m.reposts}"/></fmt:message>
                                    </p>
                                </c:if>
                                <div class="mypost__actions">
                                    <c:if test="${not m.repost or m.originalAvailable}">
                                        <a class="btn btn--line" href="${ctx}/posts/view?id=${m.openId}"><fmt:message key="${m.repost ? 'mypost.open.original' : 'mypost.open'}"/></a>
                                    </c:if>
                                    <c:choose>
                                        <c:when test="${m.repost}">
                                            <form method="post" action="${ctx}/posts/delete" data-confirm="<fmt:message key='post.repost.undo.confirm'/>">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="id" value="${m.postId}">
                                                <input type="hidden" name="back" value="mine-reposts">
                                                <button type="submit" class="btn btn--line"><fmt:message key="mypost.remove"/></button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <a class="btn btn--line" href="${ctx}/posts/edit?id=${m.postId}"><fmt:message key="mypost.edit"/></a>
                                            <form class="post__delete" method="post" action="${ctx}/posts/delete" data-confirm="<fmt:message key='mypost.delete.confirm'/>">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="id" value="${m.postId}">
                                                <input type="hidden" name="back" value="mine">
                                                <button type="submit"><fmt:message key="post.delete"/></button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </li>
                        </c:forEach>
                    </ul>
                    <c:if test="${collection.pageCount gt 1}">
                        <nav class="note__pages" aria-label="<fmt:message key='post.pages'/>">
                            <c:if test="${collection.page gt 1}"><a class="btn btn--line" href="${ctx}/posts/mine?tab=${tab}&amp;page=${collection.page - 1}"><fmt:message key="note.newer"/></a></c:if>
                            <span><fmt:message key="note.page"><fmt:param value="${collection.page}"/><fmt:param value="${collection.pageCount}"/></fmt:message></span>
                            <c:if test="${collection.page lt collection.pageCount}"><a class="btn btn--line" href="${ctx}/posts/mine?tab=${tab}&amp;page=${collection.page + 1}"><fmt:message key="note.older"/></a></c:if>
                        </nav>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
