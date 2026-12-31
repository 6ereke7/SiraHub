<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Events (EventServlet): "events" (EventService.Overview: recommended, upcoming, mine), the search "query",
     the filters "format" and "when", and "notice". Every event was created by a SiraHub member. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="events.title" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="events"/>
<c:set var="languagePath" value="/events"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="searching" value="${not empty query or not empty format or not empty when}"/>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card cm" aria-labelledby="events-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}${homePath}"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="dash.home"/></span></a>
                <h1 id="events-heading"><fmt:message key="events.title"/></h1>
                <a class="cm__create" href="${ctx}/events/new"><fmt:message key="events.create"/></a>
            </div>
            <c:if test="${not empty notice}"><div class="alert alert--success cm__notice" role="status"><fmt:message key="events.notice.${notice}"/></div></c:if>
            <form class="ev-filter" method="get" action="${ctx}/events" role="search">
                <div class="cm__search">
                    <label class="visually-hidden" for="event-q"><fmt:message key="events.search"/></label>
                    <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="6"/><path d="m15 15 5 5"/></svg>
                    <input type="search" id="event-q" name="q" value="<c:out value='${query}'/>" maxlength="100" placeholder="<fmt:message key='events.search'/>">
                </div>
                <label class="visually-hidden" for="event-format"><fmt:message key="events.filter.format"/></label>
                <select id="event-format" name="format">
                    <option value=""><fmt:message key="events.filter.anyFormat"/></option>
                    <c:forEach var="f" items="Online,In person"><option value="${f}" <c:if test="${format eq f}">selected</c:if>><fmt:message key="events.format.${f eq 'Online' ? 'Online' : 'InPerson'}"/></option></c:forEach>
                </select>
                <label class="visually-hidden" for="event-when"><fmt:message key="events.filter.when"/></label>
                <select id="event-when" name="when">
                    <option value=""><fmt:message key="events.filter.anyTime"/></option>
                    <c:forEach var="w" items="week,month"><option value="${w}" <c:if test="${when eq w}">selected</c:if>><fmt:message key="events.filter.${w}"/></option></c:forEach>
                </select>
                <button type="submit" class="btn btn--primary"><fmt:message key="net.search.button"/></button>
                <c:if test="${searching}"><a class="cm__clear" href="${ctx}/events"><fmt:message key="events.filter.clear"/></a></c:if>
            </form>
        </section>

        <c:if test="${not searching and not empty events.recommended()}">
            <section class="dash__card cm" aria-labelledby="ev-recommended">
                <h2 id="ev-recommended" class="cm__h2"><fmt:message key="events.recommended"/></h2>
                <ul class="ev-list ev-list--rows">
                    <c:set var="evStyle" value="row"/>
                    <c:forEach var="ev" items="${events.recommended()}"><%@ include file="/WEB-INF/views/events/card.jspf" %></c:forEach>
                </ul>
            </section>
        </c:if>

        <section class="dash__card cm" aria-labelledby="ev-upcoming">
            <h2 id="ev-upcoming" class="cm__h2"><fmt:message key="${searching ? 'events.results' : 'events.upcoming'}"/></h2>
            <c:choose>
                <c:when test="${empty events.upcoming()}">
                    <div class="cm__empty cm__empty--small">
                        <p><fmt:message key="${searching ? 'events.none.results' : 'events.none.upcoming'}"/></p>
                        <a class="cm__pill" href="${ctx}/events/new"><fmt:message key="events.create"/></a>
                    </div>
                </c:when>
                <c:otherwise>
                    <ul class="ev-list ev-list--cards">
                        <c:set var="evStyle" value="card"/>
                        <c:forEach var="ev" items="${events.upcoming()}"><%@ include file="/WEB-INF/views/events/card.jspf" %></c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <c:if test="${not searching and not empty events.mine()}">
            <section class="dash__card cm" aria-labelledby="ev-mine">
                <h2 id="ev-mine" class="cm__h2"><fmt:message key="events.mine"/></h2>
                <ul class="ev-list ev-list--rows">
                    <c:set var="evStyle" value="row"/>
                    <c:forEach var="ev" items="${events.mine()}"><%@ include file="/WEB-INF/views/events/card.jspf" %></c:forEach>
                </ul>
            </section>
        </c:if>
        <a class="cm__fab" href="${ctx}/events/new" title="<fmt:message key='events.create'/>"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg><span class="visually-hidden"><fmt:message key="events.create"/></span></a>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
