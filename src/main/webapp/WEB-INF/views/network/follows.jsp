<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Who follows the signed-in member and whom they follow (NetworkServlet): "followTab", "people",
     "followCounts" ([followers, following]). Following is separate from connections. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="follow.title" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="network"/>
<c:set var="languagePath" value="/network/follows?tab=${followTab}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card cm" aria-labelledby="follow-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}/network"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="net.title"/></span></a>
                <h1 id="follow-heading"><fmt:message key="follow.title"/></h1>
            </div>
            <nav class="cm__tabs" aria-label="<fmt:message key='follow.title'/>">
                <a href="${ctx}/network/follows?tab=following" <c:if test="${followTab eq 'following'}">aria-current="page"</c:if>><fmt:message key="follow.following.count"/> <span class="cm__tab-num">${followCounts[1]}</span></a>
                <a href="${ctx}/network/follows?tab=followers" <c:if test="${followTab eq 'followers'}">aria-current="page"</c:if>><fmt:message key="follow.followers.count"/> <span class="cm__tab-num">${followCounts[0]}</span></a>
            </nav>
            <p class="cm__hint cm__explain"><fmt:message key="follow.explain"/></p>
            <c:choose>
                <c:when test="${empty people}"><p class="dash__muted cm__info-line"><fmt:message key="follow.none.${followTab}"/></p></c:when>
                <c:otherwise>
                    <h2 class="visually-hidden"><fmt:message key="follow.${followTab eq 'followers' ? 'followers' : 'following'}.count"/></h2>
                    <ul class="cm__people">
                        <c:forEach var="person" items="${people}">
                            <li class="cm__person">
                                <c:choose>
                                    <c:when test="${person.photo}"><img class="cm__avatar" src="${ctx}/member/photo?id=${person.userId}" alt="" width="44" height="44" loading="lazy"></c:when>
                                    <c:otherwise><span class="cm__avatar cm__avatar--initial" aria-hidden="true"><c:out value="${person.initial}"/></span></c:otherwise>
                                </c:choose>
                                <div class="cm__person-text">
                                    <h3><c:choose><c:when test="${person.hasProfile}"><a href="${ctx}/member?id=${person.userId}"><c:out value="${person.fullName}"/></a></c:when><c:otherwise><c:out value="${person.fullName}"/></c:otherwise></c:choose></h3>
                                    <p><c:choose><c:when test="${not empty person.headline}"><c:out value="${person.headline}"/></c:when><c:otherwise><fmt:message key="dash.role.${person.roleName}"/></c:otherwise></c:choose>
                                        <c:if test="${person.stateName eq 'CONNECTED'}"> &middot; <fmt:message key="net.connected"/></c:if></p>
                                </div>
                                <div class="cm__person-act">
                                    <c:if test="${person.followed or person.canFollow}">
                                        <form method="post" action="${ctx}/network/${person.followed ? 'unfollow' : 'follow'}" data-follow
                                              data-on="<fmt:message key='follow.following'/>" data-off="<fmt:message key='${followTab eq "followers" ? "follow.back" : "follow.follow"}'/>"
                                              data-said-on="<fmt:message key='follow.done'><fmt:param><c:out value='${person.fullName}'/></fmt:param></fmt:message>"
                                              data-said-off="<fmt:message key='follow.undone'><fmt:param><c:out value='${person.fullName}'/></fmt:param></fmt:message>">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${person.userId}"><input type="hidden" name="back" value="/network/follows?tab=${followTab}">
                                            <button type="submit" class="follow-chip${person.followed ? ' is-on' : ''}" aria-pressed="${person.followed}" data-follow-id="${person.userId}"><span class="follow-chip__plus" aria-hidden="true">+</span><span class="follow-chip__label"><fmt:message key="${person.followed ? 'follow.following' : (followTab eq 'followers' ? 'follow.back' : 'follow.follow')}"/></span><span class="visually-hidden">: <c:out value="${person.fullName}"/></span></button>
                                        </form>
                                    </c:if>
                                </div>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
