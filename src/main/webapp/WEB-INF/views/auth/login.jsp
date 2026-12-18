<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One login page for all four roles (FR-02). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="login.title" var="pageTitle"/>
<c:set var="languagePath" value="/login"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth-card" aria-labelledby="login-heading">
    <h1 id="login-heading"><fmt:message key="login.title"/></h1>
    <p class="auth-card__intro"><fmt:message key="login.intro"/></p>

    <c:choose>
        <c:when test="${not empty formError}">
            <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
        </c:when>
        <c:when test="${not empty errors}">
            <div class="alert alert--error" role="alert"><fmt:message key="register.fix"/></div>
        </c:when>
        <c:when test="${param.notice eq 'out'}">
            <div class="alert alert--success" role="status"><fmt:message key="login.notice.out"/></div>
        </c:when>
        <c:when test="${param.notice eq 'required'}">
            <div class="alert alert--error" role="alert"><fmt:message key="login.notice.required"/></div>
        </c:when>
    </c:choose>

    <form method="post" action="${ctx}/login" class="form" novalidate>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

        <div class="form__field">
            <label for="email"><fmt:message key="register.email"/></label>
            <input type="email" id="email" name="email" value="<c:out value='${email}'/>"
                   maxlength="100" autocomplete="username" required
                   <c:if test="${not empty errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
            <c:if test="${not empty errors.email}">
                <p class="form__error" id="email-error"><fmt:message key="${errors.email}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="password"><fmt:message key="register.password"/></label>
            <input type="password" id="password" name="password" autocomplete="current-password" required
                   <c:if test="${not empty errors.password}">aria-invalid="true" aria-describedby="password-error"</c:if>>
            <c:if test="${not empty errors.password}">
                <p class="form__error" id="password-error"><fmt:message key="${errors.password}"/></p>
            </c:if>
        </div>

        <button type="submit" class="btn btn--primary btn--block"><fmt:message key="login.submit"/></button>
    </form>

    <p class="auth-card__footer">
        <fmt:message key="login.register"/> <a href="${ctx}/register"><fmt:message key="register.title"/></a>
    </p>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
