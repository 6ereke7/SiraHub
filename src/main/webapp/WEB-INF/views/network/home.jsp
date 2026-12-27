<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- My Network (Phase 2): member search, invitations, sent requests and connections.
     Only public details of other members: name, headline or role, company. Never email, phone or CV. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="net.title" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="network"/>
<c:set var="languagePath" value="/network"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card" aria-labelledby="net-heading">
            <h1 id="net-heading" class="net__title"><fmt:message key="net.title"/></h1>
            <c:if test="${not empty notice}">
                <div class="alert alert--success net__notice" role="status"><fmt:message key="net.notice.${notice}"/></div>
            </c:if>
            <form class="net__search" method="get" action="${ctx}/network" role="search">
                <label for="q"><fmt:message key="net.search.label"/></label>
                <p id="q-hint" class="net__hint"><fmt:message key="net.search.hint"/></p>
                <div class="net__search-row">
                    <input type="search" id="q" name="q" value="<c:out value='${query}'/>" maxlength="100" aria-describedby="q-hint" autocomplete="off">
                    <button type="submit" class="btn btn--primary"><svg class="icon" aria-hidden="true"><use href="${icons}#search"/></svg><fmt:message key="net.search.button"/></button>
                </div>
            </form>
        </section>

        <c:if test="${queryTooShort}">
            <p class="dash__card net__info" role="status"><fmt:message key="net.search.short"/></p>
        </c:if>

        <c:if test="${not empty network.results}">
            <section class="dash__card" aria-labelledby="results-heading">
                <div class="dash__head"><h2 id="results-heading"><fmt:message key="net.results"><fmt:param value="${fn:length(network.results)}"/></fmt:message></h2></div>
                <ul class="net__list">
                    <c:remove var="since"/>
                    <c:forEach var="person" items="${network.results}"><%@ include file="/WEB-INF/views/network/person.jspf" %></c:forEach>
                </ul>
            </section>
        </c:if>
        <c:if test="${network.results ne null and empty network.results}">
            <p class="dash__card net__info" role="status"><fmt:message key="net.results.none"><fmt:param><c:out value="${query}"/></fmt:param></fmt:message></p>
        </c:if>

        <%-- Follow is not Connect: following shows a member's posts, needs no answer and gives no other right. --%>
        <nav class="dash__card net-follow" aria-label="<fmt:message key='follow.title'/>">
            <a href="${ctx}/network/follows?tab=following"><strong>${followCounts[1]}</strong> <fmt:message key="follow.following.count"/></a>
            <a href="${ctx}/network/follows?tab=followers"><strong>${followCounts[0]}</strong> <fmt:message key="follow.followers.count"/></a>
            <a href="${ctx}/groups"><fmt:message key="groups.title"/></a>
            <a href="${ctx}/events"><fmt:message key="events.title"/></a>
        </nav>

        <c:if test="${not empty suggestions and empty query}">
            <section class="dash__card" id="suggestions" aria-labelledby="suggest-heading">
                <div class="dash__head"><h2 id="suggest-heading"><fmt:message key="follow.suggestions"/></h2></div>
                <p class="dash__muted net-suggest__why"><fmt:message key="follow.suggestions.why"/></p>
                <ul class="net-suggest">
                    <c:forEach var="person" items="${suggestions}"><%@ include file="/WEB-INF/views/network/suggestion.jspf" %></c:forEach>
                </ul>
            </section>
        </c:if>

        <section class="dash__card" id="received" aria-labelledby="received-heading">
            <div class="dash__head"><h2 id="received-heading"><fmt:message key="net.received"/><c:if test="${not empty network.received}"> <span class="dash__badge">${fn:length(network.received)}</span></c:if></h2></div>
            <c:choose>
                <c:when test="${empty network.received}"><p class="dash__muted"><fmt:message key="net.received.none"/></p></c:when>
                <c:otherwise>
                    <ul class="net__list">
                        <c:set var="since" value="received"/>
                        <c:forEach var="person" items="${network.received}"><%@ include file="/WEB-INF/views/network/person.jspf" %></c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="dash__card" id="connections" aria-labelledby="connections-heading">
            <div class="dash__head"><h2 id="connections-heading"><fmt:message key="net.connections"/></h2></div>
            <c:choose>
                <c:when test="${empty network.connected}"><p class="dash__muted"><fmt:message key="net.connections.none"/></p></c:when>
                <c:otherwise>
                    <ul class="net__list">
                        <c:set var="since" value="connected"/>
                        <c:forEach var="person" items="${network.connected}"><%@ include file="/WEB-INF/views/network/person.jspf" %></c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="dash__card" id="sent" aria-labelledby="sent-heading">
            <div class="dash__head"><h2 id="sent-heading"><fmt:message key="net.sent"/></h2></div>
            <c:choose>
                <c:when test="${empty network.sent}"><p class="dash__muted"><fmt:message key="net.sent.none"/></p></c:when>
                <c:otherwise>
                    <ul class="net__list">
                        <c:set var="since" value="sent"/>
                        <c:forEach var="person" items="${network.sent}"><%@ include file="/WEB-INF/views/network/person.jspf" %></c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </div>

    <aside class="dash__extra" aria-labelledby="summary-heading">
        <section class="dash__card">
            <h2 id="summary-heading"><fmt:message key="net.summary"/></h2>
            <dl class="net__summary">
                <div><dt><fmt:message key="net.summary.connections"/></dt><dd>${network.connectedCount}</dd></div>
                <div><dt><a href="#received"><fmt:message key="net.summary.received"/></a></dt><dd>${fn:length(network.received)}</dd></div>
                <div><dt><a href="#sent"><fmt:message key="net.summary.sent"/></a></dt><dd>${fn:length(network.sent)}</dd></div>
            </dl>
            <p class="dash__muted net__private"><fmt:message key="net.private"/></p>
        </section>
    </aside>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
