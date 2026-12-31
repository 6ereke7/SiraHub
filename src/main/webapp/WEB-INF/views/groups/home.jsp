<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Groups (GroupServlet): tabs Your groups, Requested and Discover, with search. "groups" is the list of the
     open tab; "tab", "query", "requestedCount", "notice". Every group here was created by a SiraHub member. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="groups.title" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="groups"/>
<c:set var="languagePath" value="/groups?tab=${tab}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card cm" aria-labelledby="groups-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}${homePath}"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="dash.home"/></span></a>
                <h1 id="groups-heading"><fmt:message key="groups.title"/></h1>
                <a class="cm__create" href="${ctx}/groups/new"><fmt:message key="groups.create"/></a>
            </div>
            <nav class="cm__tabs" aria-label="<fmt:message key='groups.tabs'/>">
                <c:forEach var="t" items="yours,requested,discover">
                    <a href="${ctx}/groups?tab=${t}" <c:if test="${tab eq t}">aria-current="page"</c:if>><fmt:message key="groups.tab.${t}"/><c:if test="${t eq 'requested' and requestedCount gt 0}"> <span class="cm__tab-count">${requestedCount}</span></c:if></a>
                </c:forEach>
            </nav>
            <c:if test="${not empty notice}"><div class="alert alert--success cm__notice" role="status"><fmt:message key="groups.notice.${notice}"/></div></c:if>

            <c:if test="${tab eq 'discover'}">
                <form class="cm__search" method="get" action="${ctx}/groups" role="search">
                    <input type="hidden" name="tab" value="discover">
                    <label class="visually-hidden" for="group-q"><fmt:message key="groups.search"/></label>
                    <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="6"/><path d="m15 15 5 5"/></svg>
                    <input type="search" id="group-q" name="q" value="<c:out value='${query}'/>" maxlength="100" placeholder="<fmt:message key='groups.search'/>">
                    <button type="submit" class="btn btn--primary"><fmt:message key="net.search.button"/></button>
                </form>
            </c:if>

            <c:choose>
                <c:when test="${empty groups}">
                    <div class="cm__empty">
                        <svg class="cm__art" aria-hidden="true" viewBox="0 0 200 140">
                            <rect x="96" y="30" width="78" height="52" rx="6" fill="#e8f3ec" stroke="#0e5b3d" stroke-width="3"/>
                            <rect x="104" y="38" width="62" height="36" rx="3" fill="#ffffff"/>
                            <path d="M112 66l12-12 10 9 14-16 10 12" fill="none" stroke="#34a865" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
                            <path d="M126 82v12h18V82" fill="none" stroke="#0e5b3d" stroke-width="3"/>
                            <rect x="20" y="94" width="168" height="6" rx="3" fill="#0e5b3d"/>
                            <circle cx="58" cy="40" r="11" fill="#7a4a2a"/>
                            <path d="M40 94c0-22 8-38 18-38s20 14 20 30" fill="#d9822b"/>
                            <path d="M60 70l26 6" stroke="#7a4a2a" stroke-width="5" stroke-linecap="round"/>
                            <rect x="34" y="94" width="10" height="30" fill="#14211b"/>
                            <path d="M62 94l-6 30M78 94l6 30" stroke="#14211b" stroke-width="5" stroke-linecap="round"/>
                            <ellipse cx="150" cy="122" rx="18" ry="6" fill="#5b6b63"/>
                        </svg>
                        <h2><fmt:message key="groups.empty.${tab}.title"/></h2>
                        <p><fmt:message key="groups.empty.${tab}"/></p>
                        <c:choose>
                            <c:when test="${tab eq 'discover'}"><a class="cm__pill" href="${ctx}/groups/new"><fmt:message key="groups.create.first"/></a></c:when>
                            <c:otherwise><a class="cm__pill" href="${ctx}/groups?tab=discover"><fmt:message key="groups.discover"/></a></c:otherwise>
                        </c:choose>
                    </div>
                </c:when>
                <c:otherwise>
                    <ul class="cm__list">
                        <c:forEach var="g" items="${groups}">
                            <li class="cm__group">
                                <span class="cm__logo" aria-hidden="true"><c:out value="${g.initial}"/></span>
                                <div class="cm__group-text">
                                    <h2><a href="${ctx}/groups/view?id=${g.groupId}"><c:out value="${g.name}"/></a></h2>
                                    <p class="cm__meta">
                                        <fmt:message key="groups.privacy.${g.privacy}"/> &middot;
                                        <fmt:message key="groups.members"><fmt:param value="${g.members}"/></fmt:message>
                                        <c:if test="${g.manager and g.requests gt 0}"> &middot; <span class="cm__flag"><fmt:message key="groups.requests.count"><fmt:param value="${g.requests}"/></fmt:message></span></c:if>
                                    </p>
                                    <p class="cm__about"><c:out value="${g.description}"/></p>
                                </div>
                                <div class="cm__group-act">
                                    <c:choose>
                                        <c:when test="${g.member}"><a class="cm__pill" href="${ctx}/groups/view?id=${g.groupId}"><fmt:message key="groups.open"/><span class="visually-hidden">: <c:out value="${g.name}"/></span></a></c:when>
                                        <c:when test="${g.requested}">
                                            <form method="post" action="${ctx}/groups/withdraw">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${g.groupId}"><input type="hidden" name="back" value="list"><input type="hidden" name="tab" value="${tab}">
                                                <button type="submit" class="cm__pill cm__pill--quiet"><fmt:message key="groups.withdraw"/><span class="visually-hidden">: <c:out value="${g.name}"/></span></button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <form method="post" action="${ctx}/groups/join">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${g.groupId}"><input type="hidden" name="back" value="list"><input type="hidden" name="tab" value="${tab}">
                                                <button type="submit" class="cm__pill"><fmt:message key="${g.privacy eq 'Private' ? 'groups.request' : 'groups.join'}"/><span class="visually-hidden">: <c:out value="${g.name}"/></span></button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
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
