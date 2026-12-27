<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- A date as "3 March 2026", with the time ("3 March 2026, 14:05") when "time" is true.
     "value" is a java.time.LocalDate or LocalDateTime; nothing is written when it is empty. --%>
<%@ attribute name="value" required="true" type="java.lang.Object" %>
<%@ attribute name="time" type="java.lang.Boolean" %>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:if test="${not empty value}">${value.dayOfMonth}${' '}<fmt:message key="month.${value.monthValue}"/>${' '}${value.year}<c:if test="${time}">,${' '}<fmt:formatNumber value="${value.hour}" minIntegerDigits="2"/>:<fmt:formatNumber value="${value.minute}" minIntegerDigits="2"/></c:if></c:if>
