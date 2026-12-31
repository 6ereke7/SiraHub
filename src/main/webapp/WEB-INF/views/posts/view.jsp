<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- One post with all its comments (PostServlet), where notifications and shared links lead. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="t" value="${post.target}"/>
<fmt:message key="post.view.title" var="pageTitle"><fmt:param value="${t.author.fullName}"/></fmt:message>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="posts"/>
<c:set var="languagePath" value="/posts/view?id=${post.postId}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <div class="net__title">
            <h1><fmt:message key="post.view.heading"/></h1>
            <a class="dash__more" href="${ctx}/posts"><svg class="icon icon--back" aria-hidden="true"><use href="${icons}#arrow"/></svg><fmt:message key="post.view.back"/></a>
        </div>
        <c:if test="${not empty commentError}"><div class="alert alert--error" role="alert"><fmt:message key="${commentError}"/></div></c:if>
        <section class="dash__card" aria-labelledby="post-heading">
            <h2 class="visually-hidden" id="post-heading"><fmt:message key="post.view.title"/></h2>
            <div class="post-list">
                <c:set var="p" value="${post}"/>
                <c:set var="postFull" value="${true}"/>
                <%@ include file="/WEB-INF/views/posts/post.jspf" %>
            </div>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
