<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Changes the password of the signed-in user, who must know the current one (FR-07). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="password.change" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/account/password"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area area--form">
    <h1><fmt:message key="password.change"/></h1>
    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'saved'}"><div class="alert alert--success" role="status"><fmt:message key="password.saved"/></div></c:when>
    </c:choose>
    <section class="area__panel" aria-labelledby="password-heading">
        <h2 id="password-heading"><fmt:message key="reset.password"/></h2>
        <form method="post" action="${ctx}/account/password" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="currentPassword" label="password.current" type="password" autocomplete="current-password" required="true"/>
            <s:field name="password" label="reset.password" type="password" autocomplete="new-password" hint="register.password.rule" required="true"/>
            <s:field name="confirmPassword" label="register.confirm" type="password" autocomplete="new-password" required="true"/>
            <button type="submit" class="btn btn--primary"><fmt:message key="password.save"/></button>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
