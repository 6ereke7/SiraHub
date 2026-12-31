<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One event (EventServlet): "event"; for its organiser also "attendees" and "interestedPeople".
     The online link is shown to the organiser and to members who attend. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${event.title}"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="events"/>
<c:set var="languagePath" value="/events/view?id=${event.eventId}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="organizer" value="${event.organizer}"/>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <article class="dash__card cm ev-page" aria-labelledby="event-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}/events"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="events.title"/></span></a>
                <p class="cm__bar-title"><fmt:message key="events.title"/></p>
            </div>
            <c:if test="${not empty notice}"><div class="alert alert--success cm__notice" role="status"><fmt:message key="events.notice.${notice}"/></div></c:if>
            <div class="ev-page__banner">
                <c:choose>
                    <c:when test="${event.banner}"><img src="${ctx}/events/banner?id=${event.eventId}" alt="<fmt:message key='events.banner.alt'><fmt:param><c:out value='${event.title}'/></fmt:param></fmt:message>"></c:when>
                    <c:otherwise><span class="ev__plain" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="3.5" y="5" width="17" height="15.5" rx="2.2"/><path d="M3.5 10h17M8 3v4M16 3v4"/></svg></span></c:otherwise>
                </c:choose>
            </div>
            <div class="ev-page__body">
                <c:if test="${event.cancelled}"><p class="ev-page__flag" role="status"><fmt:message key="events.cancelled.long"/></p></c:if>
                <c:if test="${event.past and not event.cancelled}"><p class="ev-page__flag ev-page__flag--past"><fmt:message key="events.past"/></p></c:if>
                <p class="ev__when">
                    <fmt:formatDate value="${event.startsDate}" pattern="EEE, MMM d, yyyy, h:mm a"/>
                    <c:if test="${not empty event.endsAt}"> &ndash; <fmt:formatDate value="${event.endsDate}" pattern="${event.sameDay ? 'h:mm a' : 'EEE, MMM d, yyyy, h:mm a'}"/></c:if>
                </p>
                <h1 id="event-heading"><c:out value="${event.title}"/></h1>
                <p class="ev__format">
                    <c:choose>
                        <c:when test="${event.online}"><svg aria-hidden="true" viewBox="0 0 24 24"><rect x="3" y="6" width="13" height="12" rx="2"/><path d="m16 10.5 5-3v9l-5-3"/></svg><fmt:message key="events.format.Online"/></c:when>
                        <c:otherwise><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12 21s-6.5-5.6-6.5-11a6.5 6.5 0 0 1 13 0c0 5.4-6.5 11-6.5 11z"/><circle cx="12" cy="10" r="2.4"/></svg><c:out value="${event.location}"/></c:otherwise>
                    </c:choose>
                </p>
                <c:if test="${event.linkVisible}">
                    <p class="ev-page__link"><fmt:message key="events.link"/>: <a href="<c:out value='${event.onlineLink}'/>" rel="noopener noreferrer nofollow" target="_blank"><c:out value="${event.onlineLink}"/></a></p>
                </c:if>
                <c:if test="${event.online and not event.linkVisible and not event.cancelled and not event.mine}"><p class="cm__hint"><fmt:message key="events.link.attend"/></p></c:if>
                <p class="ev__count">
                    <fmt:message key="events.count.interested"><fmt:param value="${event.interested}"/></fmt:message> &middot;
                    <fmt:message key="events.count.attending"><fmt:param value="${event.attending}"/></fmt:message>
                    <c:if test="${event.connectionsGoing gt 0}"> &middot; <fmt:message key="events.count.connections"><fmt:param value="${event.connectionsGoing}"/></fmt:message></c:if>
                </p>

                <div class="ev-page__act">
                    <c:choose>
                        <c:when test="${event.mine}">
                            <c:if test="${not event.cancelled}">
                                <a class="btn btn--primary" href="${ctx}/events/edit?id=${event.eventId}"><fmt:message key="events.edit"/></a>
                                <form method="post" action="${ctx}/events/cancel" data-confirm="<fmt:message key='events.cancel.confirm'/>">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${event.eventId}">
                                    <button type="submit" class="cm__pill cm__pill--quiet"><fmt:message key="events.cancel"/></button>
                                </form>
                            </c:if>
                            <form method="post" action="${ctx}/events/delete" data-confirm="<fmt:message key='events.delete.confirm'/>">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${event.eventId}">
                                <button type="submit" class="cm__pill cm__pill--quiet"><fmt:message key="events.delete"/></button>
                            </form>
                        </c:when>
                        <c:when test="${not event.cancelled and not event.past}">
                            <c:forEach var="answer" items="Interested,Attending">
                                <c:set var="isOn" value="${event.myResponse eq answer}"/>
                                <form method="post" action="${ctx}/events/respond">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${event.eventId}">
                                    <input type="hidden" name="response" value="${isOn ? 'none' : answer}">
                                    <button type="submit" class="${answer eq 'Attending' and not isOn ? 'btn btn--primary' : 'cm__pill'}${isOn ? ' is-on' : ''}" aria-pressed="${isOn}"><fmt:message key="${isOn and answer eq 'Attending' ? 'events.attending' : 'events.answer.'.concat(answer)}"/></button>
                                </form>
                            </c:forEach>
                        </c:when>
                    </c:choose>
                </div>

                <section class="ev-page__part" aria-labelledby="ev-about">
                    <h2 id="ev-about"><fmt:message key="events.about"/></h2>
                    <p class="cm__text"><c:out value="${event.description}"/></p>
                </section>

                <section class="ev-page__part" aria-labelledby="ev-organizer">
                    <h2 id="ev-organizer"><fmt:message key="events.organizer"/></h2>
                    <div class="cm__person">
                        <c:choose>
                            <c:when test="${organizer.photo}"><img class="cm__avatar" src="${ctx}/member/photo?id=${organizer.userId}" alt="" width="44" height="44"></c:when>
                            <c:otherwise><span class="cm__avatar cm__avatar--initial" aria-hidden="true"><c:out value="${organizer.initial}"/></span></c:otherwise>
                        </c:choose>
                        <div class="cm__person-text">
                            <h3><c:choose><c:when test="${organizer.hasProfile}"><a href="${ctx}/member?id=${organizer.userId}"><c:out value="${organizer.fullName}"/></a></c:when><c:otherwise><c:out value="${organizer.fullName}"/></c:otherwise></c:choose></h3>
                            <p><c:choose>
                                <c:when test="${not empty organizer.headline}"><c:out value="${organizer.headline}"/></c:when>
                                <c:when test="${not empty organizer.companyName}"><fmt:message key="dash.role.${organizer.roleName}"/>, <c:out value="${organizer.companyName}"/></c:when>
                                <c:otherwise><fmt:message key="dash.role.${organizer.roleName}"/></c:otherwise>
                            </c:choose></p>
                        </div>
                    </div>
                </section>

                <c:if test="${event.mine}">
                    <c:forEach var="listName" items="attendees,interestedPeople">
                        <c:set var="answerPeople" value="${requestScope[listName]}"/>
                        <section class="ev-page__part" aria-labelledby="ev-${listName}">
                            <h2 id="ev-${listName}"><fmt:message key="events.list.${listName}"/> (${fn:length(answerPeople)})</h2>
                            <c:choose>
                                <c:when test="${empty answerPeople}"><p class="dash__muted"><fmt:message key="events.list.none"/></p></c:when>
                                <c:otherwise>
                                    <ul class="cm__people">
                                        <c:forEach var="person" items="${answerPeople}">
                                            <li class="cm__person">
                                                <c:choose>
                                                    <c:when test="${person.photo}"><img class="cm__avatar" src="${ctx}/member/photo?id=${person.userId}" alt="" width="44" height="44" loading="lazy"></c:when>
                                                    <c:otherwise><span class="cm__avatar cm__avatar--initial" aria-hidden="true"><c:out value="${person.initial}"/></span></c:otherwise>
                                                </c:choose>
                                                <div class="cm__person-text">
                                                    <h3><c:choose><c:when test="${person.hasProfile}"><a href="${ctx}/member?id=${person.userId}"><c:out value="${person.fullName}"/></a></c:when><c:otherwise><c:out value="${person.fullName}"/></c:otherwise></c:choose></h3>
                                                    <p><c:choose><c:when test="${not empty person.headline}"><c:out value="${person.headline}"/></c:when><c:otherwise><fmt:message key="dash.role.${person.roleName}"/></c:otherwise></c:choose></p>
                                                </div>
                                            </li>
                                        </c:forEach>
                                    </ul>
                                </c:otherwise>
                            </c:choose>
                        </section>
                    </c:forEach>
                </c:if>
            </div>
        </article>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
