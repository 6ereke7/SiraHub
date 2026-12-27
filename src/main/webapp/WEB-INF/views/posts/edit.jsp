<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Edit one of my own posts (MyPostsServlet). Only the text changes; a photo or video stays as it is,
     and the post keeps its date, likes, comments and reposts. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="mypost.edit.title" var="pageTitle"/>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="posts"/>
<c:set var="languagePath" value="/posts/edit?id=${post.postId}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <div class="net__title">
            <h1><fmt:message key="mypost.edit.title"/></h1>
            <p class="dash__muted"><fmt:message key="mypost.edit.intro"/></p>
        </div>
        <c:if test="${not empty errors}"><div class="alert alert--error" role="alert"><fmt:message key="mypost.edit.error"/></div></c:if>

        <section class="dash__card">
            <form method="post" action="${ctx}/posts/edit" class="mypost__form" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${post.postId}">
                <c:if test="${post.kind eq 'Article'}">
                    <s:field name="title" label="mypost.edit.headline" maxlength="150" required="true"/>
                </c:if>
                <s:field name="body" label="mypost.edit.text" type="textarea" maxlength="${maxLength}" required="${empty post.mediaType}"/>
                <c:if test="${not empty post.mediaType}"><p class="dash__muted"><fmt:message key="mypost.edit.media.${post.mediaType}"/></p></c:if>
                <div class="mypost__actions">
                    <button type="submit" class="btn btn--primary"><fmt:message key="mypost.edit.save"/></button>
                    <a class="btn btn--line" href="${ctx}/posts/mine?tab=posts#mine-${post.postId}"><fmt:message key="mypost.edit.cancel"/></a>
                </div>
            </form>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
