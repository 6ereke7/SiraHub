<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- All posts of one member that the reader may see ("Show all" of the Activity section):
     the author's own, or those of a connection. Others see an empty list. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="owner" value="${member.userId eq currentUser.userId}"/>
<fmt:message key="pf.activity.of" var="pageTitle"><fmt:param value="${member.profile.fullName}"/></fmt:message>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="${owner ? 'profile' : ''}"/>
<c:set var="languagePath" value="/member/activity?id=${member.userId}&page=${posts.page}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form pf-form--wide">
    <p class="area__back"><a href="${ctx}/member?id=${member.userId}#activity"><fmt:message key="${owner ? 'member.back' : 'pf.backToProfile'}"/></a></p>
    <div class="pf-card">
        <div class="pf-card__head">
            <div>
                <h1 class="pf-h1"><c:out value="${pageTitle}"/></h1>
                <p class="pf-muted"><fmt:message key="post.count"><fmt:param value="${posts.total}"/></fmt:message></p>
            </div>
            <c:if test="${owner}"><div class="pf-card__tools"><a class="btn btn--line pf-pill" href="${ctx}/posts#compose"><fmt:message key="pf.createPost"/></a></div></c:if>
        </div>
        <c:choose>
            <c:when test="${posts.total eq 0}">
                <p class="pf-strong"><fmt:message key="${owner ? 'pf.activity.none.own' : 'pf.activity.none'}"/></p>
                <p class="pf-muted"><fmt:message key="${owner ? 'pf.activity.none.own.text' : 'pf.activity.hidden'}"/></p>
            </c:when>
            <c:otherwise>
                <h2 class="visually-hidden"><fmt:message key="pf.activity"/></h2>
                <div class="post-list"<c:if test="${owner}"> data-feed</c:if>>
                    <c:forEach var="p" items="${posts.posts}">
                        <%@ include file="/WEB-INF/views/posts/post.jspf" %>
                    </c:forEach>
                </div>
                <c:if test="${posts.pages gt 1}">
                    <nav class="note__pages" aria-label="<fmt:message key='post.pages'/>">
                        <c:if test="${posts.page gt 1}"><a class="btn btn--line" href="${ctx}/member/activity?id=${member.userId}&amp;page=${posts.page - 1}"><fmt:message key="note.newer"/></a></c:if>
                        <span><fmt:message key="note.page"><fmt:param value="${posts.page}"/><fmt:param value="${posts.pages}"/></fmt:message></span>
                        <c:if test="${posts.page lt posts.pages}"><a class="btn btn--line" href="${ctx}/member/activity?id=${member.userId}&amp;page=${posts.page + 1}"><fmt:message key="note.older"/></a></c:if>
                    </nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
