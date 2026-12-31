<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- How long ago something happened, for example "3 hours ago". "minutes" is a whole number of minutes. --%>
<%@ attribute name="minutes" required="true" type="java.lang.Long" %>
<%-- compact="true": "5m", "12h", "1d", as in a compact list. --%>
<%@ attribute name="compact" required="false" type="java.lang.Boolean" %>
<c:set var="agoPrefix" value="${compact ? 'ago.short.' : 'ago.'}"/>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:choose>
    <c:when test="${minutes lt 1}"><fmt:message key="${agoPrefix}now"/></c:when>
    <c:when test="${minutes lt 60}"><fmt:message key="${compact ? 'ago.short.minutes' : (minutes eq 1 ? 'ago.minute' : 'ago.minutes')}"><fmt:param value="${minutes}"/></fmt:message></c:when>
    <c:when test="${minutes lt 1440}"><fmt:formatNumber var="hours" value="${(minutes - minutes % 60) / 60}" maxFractionDigits="0" groupingUsed="false"/><fmt:message key="${compact ? 'ago.short.hours' : (hours eq '1' ? 'ago.hour' : 'ago.hours')}"><fmt:param value="${hours}"/></fmt:message></c:when>
    <c:otherwise><fmt:formatNumber var="days" value="${(minutes - minutes % 1440) / 1440}" maxFractionDigits="0" groupingUsed="false"/><fmt:message key="${compact ? 'ago.short.days' : (days eq '1' ? 'ago.day' : 'ago.days')}"><fmt:param value="${days}"/></fmt:message></c:otherwise>
</c:choose>
