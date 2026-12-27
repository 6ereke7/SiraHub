<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- New messages of an open conversation, for messages.js: the messages, the newest message of the
     reader that the other member has read, and whether they are online. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="other" value="${updates.member()}"/>
<div data-updates data-read-up-to="${updates.readUpTo()}" data-online="${updates.online()}">
    <c:if test="${not empty updates.messages()}">
        <c:forEach var="m" items="${updates.messages()}">
            <%@ include file="/WEB-INF/views/messages/bubble.jspf" %>
        </c:forEach>
    </c:if>
</div>
