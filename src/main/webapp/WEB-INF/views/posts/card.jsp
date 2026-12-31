<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One post alone, after a like, repost or comment sent by dashboard.js: the script puts it in place of the old one.
     Set: p, postReturn (the page it is on), postFull. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="icons" value="${ctx}/assets/img/icons.svg"/>
<c:set var="hasPhoto" value="${not empty member and member.userId eq currentUser.userId and not empty member.profile.photoFile}"/>
<c:set var="userInitial" value="${fn:toUpperCase(fn:substring(fn:trim(currentUser.fullName), 0, 1))}"/>
<%@ include file="/WEB-INF/views/posts/post.jspf" %>
<%-- After a new repost: the repost too, for the top of the feed (dashboard.js). --%>
<c:if test="${not empty newRepost}">
<template data-new-repost>
<c:set var="p" value="${newRepost}"/>
<%@ include file="/WEB-INF/views/posts/post.jspf" %>
</template>
</c:if>
