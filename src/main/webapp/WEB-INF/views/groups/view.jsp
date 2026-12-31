<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One group (GroupServlet): "group", "tab" (discussion, about, members, requests), and for the tab "posts"
     (PostPage) or "people" (GroupDAO.GroupPerson). A private group shows only About to non-members.
     Owners and admins see the requests and manage members; posts of the group stay in the group. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${group.name}"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="groups"/>
<c:set var="languagePath" value="/groups/view?id=${group.groupId}&tab=${tab}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="groupManager" value="${group.manager}"/>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card cm" aria-labelledby="group-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}/groups"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="groups.title"/></span></a>
                <p class="cm__bar-title"><fmt:message key="groups.title"/></p>
            </div>
            <div class="cm__hero">
                <span class="cm__logo cm__logo--big" aria-hidden="true"><c:out value="${group.initial}"/></span>
                <div class="cm__hero-text">
                    <h1 id="group-heading"><c:out value="${group.name}"/></h1>
                    <p class="cm__meta">
                        <svg class="cm__meta-icon" aria-hidden="true" viewBox="0 0 24 24"><c:choose><c:when test="${group.privacy eq 'Private'}"><rect x="5" y="10.5" width="14" height="10" rx="2"/><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5"/></c:when><c:otherwise><circle cx="12" cy="12" r="8.5"/><path d="M3.5 12h17M12 3.5c2.5 2.5 3.5 5.5 3.5 8.5s-1 6-3.5 8.5c-2.5-2.5-3.5-5.5-3.5-8.5s1-6 3.5-8.5z"/></c:otherwise></c:choose></svg>
                        <fmt:message key="groups.privacy.${group.privacy}"/> &middot;
                        <fmt:message key="groups.members"><fmt:param value="${group.members}"/></fmt:message>
                    </p>
                    <c:if test="${group.member}"><p class="cm__role"><fmt:message key="groups.role.${group.myRole}"/></p></c:if>
                </div>
                <div class="cm__hero-act">
                    <c:choose>
                        <c:when test="${group.owner}">
                            <a class="cm__pill" href="${ctx}/groups/edit?id=${group.groupId}"><fmt:message key="groups.edit"/></a>
                        </c:when>
                        <c:when test="${group.member}">
                            <form method="post" action="${ctx}/groups/leave" data-confirm="<fmt:message key='groups.leave.confirm'/>">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}">
                                <button type="submit" class="cm__pill cm__pill--quiet"><fmt:message key="groups.leave"/></button>
                            </form>
                        </c:when>
                        <c:when test="${group.requested}">
                            <span class="cm__state"><fmt:message key="groups.requested"/></span>
                            <form method="post" action="${ctx}/groups/withdraw">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}">
                                <button type="submit" class="cm__pill cm__pill--quiet"><fmt:message key="groups.withdraw"/></button>
                            </form>
                        </c:when>
                        <c:otherwise>
                            <form method="post" action="${ctx}/groups/join">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}">
                                <button type="submit" class="btn btn--primary"><fmt:message key="${group.privacy eq 'Private' ? 'groups.request' : 'groups.join'}"/></button>
                            </form>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
            <c:if test="${not empty notice}"><div class="alert alert--success cm__notice" role="status"><fmt:message key="groups.notice.${notice}"/></div></c:if>

            <nav class="cm__tabs" aria-label="<fmt:message key='groups.sections'/>">
                <c:set var="groupTabs" value="${group.readable ? 'discussion,about,members' : 'about'}"/>
                <c:if test="${group.manager}"><c:set var="groupTabs" value="${groupTabs},requests"/></c:if>
                <c:forEach var="t" items="${groupTabs}">
                    <a href="${ctx}/groups/view?id=${group.groupId}&amp;tab=${t}" <c:if test="${tab eq t}">aria-current="page"</c:if>><fmt:message key="groups.section.${t}"/><c:if test="${t eq 'requests' and group.requests gt 0}"> <span class="cm__tab-count">${group.requests}</span></c:if></a>
                </c:forEach>
            </nav>
        </section>

        <c:choose>
            <c:when test="${tab eq 'about'}">
                <section class="dash__card cm cm__about-card" aria-labelledby="about-heading">
                    <h2 id="about-heading"><fmt:message key="groups.section.about"/></h2>
                    <p class="cm__text"><c:out value="${group.description}"/></p>
                    <c:if test="${not empty group.rules}">
                        <h3><fmt:message key="groups.rules"/></h3>
                        <p class="cm__text"><c:out value="${group.rules}"/></p>
                    </c:if>
                    <dl class="cm__facts">
                        <div><dt><fmt:message key="groups.owner"/></dt><dd><c:out value="${group.ownerName}"/></dd></div>
                        <div><dt><fmt:message key="groups.created"/></dt><dd><s:ago minutes="${group.minutesAgo}"/></dd></div>
                        <div><dt><fmt:message key="groups.privacy"/></dt><dd><fmt:message key="groups.privacy.${group.privacy}.hint"/></dd></div>
                    </dl>
                    <c:if test="${group.owner}">
                        <form method="post" action="${ctx}/groups/delete" class="cm__danger" data-confirm="<fmt:message key='groups.delete.confirm'/>">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}">
                            <button type="submit" class="btn btn--line"><fmt:message key="groups.delete"/></button>
                        </form>
                    </c:if>
                </section>
            </c:when>

            <c:when test="${tab eq 'members' or tab eq 'requests'}">
                <section class="dash__card cm" aria-labelledby="people-heading">
                    <h2 id="people-heading" class="cm__h2"><fmt:message key="groups.section.${tab}"/> (${fn:length(people)})</h2>
                    <c:choose>
                        <c:when test="${empty people}"><p class="dash__muted"><fmt:message key="groups.none.${tab}"/></p></c:when>
                        <c:otherwise>
                            <ul class="cm__people">
                                <c:forEach var="gp" items="${people}">
                                    <c:set var="person" value="${gp.member()}"/>
                                    <li class="cm__person">
                                        <c:choose>
                                            <c:when test="${person.photo}"><img class="cm__avatar" src="${ctx}/member/photo?id=${person.userId}" alt="" width="44" height="44" loading="lazy"></c:when>
                                            <c:otherwise><span class="cm__avatar cm__avatar--initial" aria-hidden="true"><c:out value="${person.initial}"/></span></c:otherwise>
                                        </c:choose>
                                        <div class="cm__person-text">
                                            <h3><c:choose><c:when test="${person.hasProfile}"><a href="${ctx}/member?id=${person.userId}"><c:out value="${person.fullName}"/></a></c:when><c:otherwise><c:out value="${person.fullName}"/></c:otherwise></c:choose>
                                                <c:if test="${tab eq 'members' and gp.role() ne 'Member'}"><span class="cm__badge"><fmt:message key="groups.role.${gp.role()}"/></span></c:if></h3>
                                            <p><c:choose><c:when test="${not empty person.headline}"><c:out value="${person.headline}"/></c:when><c:otherwise><fmt:message key="dash.role.${person.roleName}"/></c:otherwise></c:choose></p>
                                        </div>
                                        <c:if test="${group.manager and person.userId ne currentUser.userId}">
                                            <div class="cm__person-act">
                                                <c:choose>
                                                    <c:when test="${tab eq 'requests'}">
                                                        <c:forEach var="act" items="accept,decline">
                                                            <form method="post" action="${ctx}/groups/manage">
                                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}"><input type="hidden" name="user" value="${person.userId}"><input type="hidden" name="action" value="${act}">
                                                                <button type="submit" class="${act eq 'accept' ? 'btn btn--primary' : 'cm__pill cm__pill--quiet'}"><fmt:message key="groups.manage.${act}"/><span class="visually-hidden">: <c:out value="${person.fullName}"/></span></button>
                                                            </form>
                                                        </c:forEach>
                                                    </c:when>
                                                    <c:when test="${gp.role() ne 'Owner' and (group.owner or gp.role() eq 'Member')}">
                                                        <details class="cm__manage">
                                                            <summary class="cm__pill cm__pill--quiet"><fmt:message key="groups.manage"/><span class="visually-hidden">: <c:out value="${person.fullName}"/></span></summary>
                                                            <div class="cm__manage-box">
                                                                <c:set var="memberActions" value="${group.owner ? (gp.role() eq 'Admin' ? 'demote,owner,remove' : 'promote,owner,remove') : 'remove'}"/>
                                                                <c:forEach var="act" items="${memberActions}">
                                                                    <form method="post" action="${ctx}/groups/manage" <c:if test="${act eq 'owner' or act eq 'remove'}">data-confirm="<fmt:message key='groups.manage.${act}.confirm'><fmt:param><c:out value='${person.fullName}'/></fmt:param></fmt:message>"</c:if>>
                                                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}"><input type="hidden" name="user" value="${person.userId}"><input type="hidden" name="action" value="${act}">
                                                                        <button type="submit"><fmt:message key="groups.manage.${act}"/></button>
                                                                    </form>
                                                                </c:forEach>
                                                            </div>
                                                        </details>
                                                    </c:when>
                                                </c:choose>
                                            </div>
                                        </c:if>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                </section>
            </c:when>

            <c:otherwise>
                <c:if test="${group.member}">
                    <section class="dash__card cm cm__compose" aria-labelledby="group-compose">
                        <h2 id="group-compose" class="visually-hidden"><fmt:message key="groups.post.heading"/></h2>
                        <c:if test="${not empty errors.body}"><p class="alert alert--error" role="alert"><fmt:message key="${errors.body}"/></p></c:if>
                        <form method="post" action="${ctx}/groups/post">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${group.groupId}">
                            <label class="visually-hidden" for="group-post"><fmt:message key="groups.post.heading"/></label>
                            <textarea id="group-post" name="body" rows="3" maxlength="3000" required placeholder="<fmt:message key='groups.post.placeholder'/>"><c:out value="${postText}"/></textarea>
                            <div class="cm__compose-row">
                                <p class="cm__hint"><fmt:message key="post.mention.hint"/></p>
                                <button type="submit" class="btn btn--primary"><fmt:message key="groups.post.send"/></button>
                            </div>
                        </form>
                    </section>
                </c:if>
                <c:if test="${not group.member}"><p class="dash__card cm__info"><fmt:message key="groups.join.toPost"/></p></c:if>
                <c:choose>
                    <c:when test="${empty posts.posts}"><p class="dash__card cm__info"><fmt:message key="groups.none.posts"/></p></c:when>
                    <c:otherwise>
                        <section class="dash__card" aria-labelledby="group-posts-heading">
                            <h2 id="group-posts-heading" class="visually-hidden"><fmt:message key="groups.section.discussion"/></h2>
                            <div class="post-list">
                                <c:forEach var="p" items="${posts.posts}">
                                    <%@ include file="/WEB-INF/views/posts/post.jspf" %>
                                </c:forEach>
                            </div>
                        </section>
                        <c:if test="${posts.pages gt 1}">
                            <nav class="note__pages" aria-label="<fmt:message key='post.pages'/>">
                                <c:if test="${posts.page gt 1}"><a class="btn btn--line" href="${ctx}/groups/view?id=${group.groupId}&amp;page=${posts.page - 1}"><fmt:message key="note.newer"/></a></c:if>
                                <span><fmt:message key="note.page"><fmt:param value="${posts.page}"/><fmt:param value="${posts.pages}"/></fmt:message></span>
                                <c:if test="${posts.page lt posts.pages}"><a class="btn btn--line" href="${ctx}/groups/view?id=${group.groupId}&amp;page=${posts.page + 1}"><fmt:message key="note.older"/></a></c:if>
                            </nav>
                        </c:if>
                    </c:otherwise>
                </c:choose>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
