<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- The accounts signed into in this browser session (AccountServlet): switch, add, or sign out of one. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="account.page.title" var="pageTitle"/>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="accounts"/>
<c:set var="languagePath" value="/account/accounts"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <div class="net__title acct-title">
            <h1><fmt:message key="account.page.title"/></h1>
            <p class="dash__muted"><fmt:message key="account.page.intro"/></p>
        </div>

        <c:if test="${not empty param.notice}">
            <c:choose>
                <c:when test="${param.notice eq 'removed' or param.notice eq 'switched' or param.notice eq 'hibernated' or param.notice eq 'closed'}">
                    <div class="alert alert--success" role="status"><fmt:message key="account.notice.${param.notice}"/></div>
                </c:when>
                <c:when test="${param.notice eq 'full' or param.notice eq 'gone' or param.notice eq 'expired'}">
                    <div class="alert alert--error" role="alert"><fmt:message key="account.notice.${param.notice}"/></div>
                </c:when>
            </c:choose>
        </c:if>

        <section class="dash__card acct-page" aria-labelledby="accounts-heading">
            <h2 id="accounts-heading"><fmt:message key="account.yours"/></h2>
            <ul class="acct-page__list">
                <li class="acct-page__item is-active">
                    <c:choose>
                        <c:when test="${hasPhoto}"><img class="acct__photo acct__photo--large" src="${ctx}/member/photo?id=${currentUser.userId}" alt="" width="52" height="52"></c:when>
                        <c:otherwise><span class="acct__photo acct__photo--large acct__photo--initial" aria-hidden="true"><c:out value="${userInitial}"/></span></c:otherwise>
                    </c:choose>
                    <span class="acct__who"><strong><c:out value="${currentUser.fullName}"/></strong>
                        <span><fmt:message key="dash.role.${currentUser.role}"/></span></span>
                    <span class="acct-page__badge"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="m5 12.5 4.5 4.5L19 7.5"/></svg><fmt:message key="account.active"/></span>
                    <form method="post" action="${ctx}/account/signout" class="acct-page__actions">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="id" value="${currentUser.userId}">
                        <button type="submit" class="btn btn--line"><fmt:message key="account.signout"/><span class="visually-hidden">: <c:out value="${currentUser.fullName}"/></span></button>
                    </form>
                </li>
                <c:forEach var="savedAccount" items="${sessionAccounts}">
                    <c:if test="${savedAccount.userId ne currentUser.userId}">
                        <li class="acct-page__item">
                            <span class="acct__photo acct__photo--large acct__photo--initial" aria-hidden="true"><c:out value="${savedAccount.initial}"/></span>
                            <span class="acct__who"><strong><c:out value="${savedAccount.fullName}"/></strong>
                                <span><fmt:message key="dash.role.${savedAccount.role}"/></span></span>
                            <span class="acct-page__actions">
                                <form method="post" action="${ctx}/account/switch">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="id" value="${savedAccount.userId}">
                                    <button type="submit" class="btn btn--primary"><fmt:message key="account.switch"/><span class="visually-hidden">: <c:out value="${savedAccount.fullName}"/></span></button>
                                </form>
                                <form method="post" action="${ctx}/account/signout">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="id" value="${savedAccount.userId}">
                                    <button type="submit" class="btn btn--line"><fmt:message key="account.signout"/><span class="visually-hidden">: <c:out value="${savedAccount.fullName}"/></span></button>
                                </form>
                            </span>
                        </li>
                    </c:if>
                </c:forEach>
            </ul>
            <c:choose>
                <c:when test="${fn:length(sessionAccounts) lt maxAccounts}">
                    <a class="btn btn--line acct-page__add" href="${ctx}/login?add=1"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg><fmt:message key="account.add"/></a>
                </c:when>
                <c:otherwise><p class="dash__muted"><fmt:message key="account.notice.full"/></p></c:otherwise>
            </c:choose>
            <p class="dash__muted acct-page__note"><fmt:message key="account.page.note"/></p>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
