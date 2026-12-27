<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Updates and articles of the member and their connections, with the form to share one (PostServlet). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="post.page.title" var="pageTitle"/>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="posts"/>
<c:set var="languagePath" value="/posts?page=${feed.page}${form.kind eq 'article' ? '&kind=article' : ''}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <div class="net__title">
            <h1><fmt:message key="post.page.title"/></h1>
            <p class="dash__muted"><fmt:message key="post.page.intro"/></p>
        </div>

        <%@ include file="/WEB-INF/views/posts/composer.jspf" %>

        <section class="dash__card" aria-labelledby="feed-heading">
            <div class="dash__head">
                <h2 id="feed-heading"><fmt:message key="post.latest"/></h2>
                <span class="dash__muted"><fmt:message key="post.count"><fmt:param value="${feed.total}"/></fmt:message></span>
                <a class="dash__more" href="${ctx}/posts/mine"><fmt:message key="mypost.title"/></a>
            </div>
            <c:choose>
                <c:when test="${feed.total eq 0}"><p class="dash__muted"><fmt:message key="post.none"/></p></c:when>
                <c:otherwise>
                    <div class="post-list" data-feed>
                        <c:forEach var="p" items="${feed.posts}">
                            <%@ include file="/WEB-INF/views/posts/post.jspf" %>
                        </c:forEach>
                    </div>
                    <c:if test="${feed.pages gt 1}">
                        <nav class="note__pages" aria-label="<fmt:message key='post.pages'/>">
                            <c:if test="${feed.page gt 1}"><a class="btn btn--line" href="${ctx}/posts?page=${feed.page - 1}"><fmt:message key="note.newer"/></a></c:if>
                            <span><fmt:message key="note.page"><fmt:param value="${feed.page}"/><fmt:param value="${feed.pages}"/></fmt:message></span>
                            <c:if test="${feed.page lt feed.pages}"><a class="btn btn--line" href="${ctx}/posts?page=${feed.page + 1}"><fmt:message key="note.older"/></a></c:if>
                        </nav>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
