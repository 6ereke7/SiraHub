<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One login page for all four roles (FR-02). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="login.title" var="pageTitle"/>
<fmt:message key="password.show" var="showPassword"/>
<fmt:message key="register.email" var="emailLabel"/>
<fmt:message key="register.password" var="passwordLabel"/>
<c:set var="languagePath" value="/login"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <div class="auth__intro">
        <h1 id="login-heading"><fmt:message key="login.heading"/></h1>
        <p><fmt:message key="login.intro"/></p>
    </div>

    <section class="auth__card" aria-labelledby="login-heading">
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

        <form method="post" action="${ctx}/login" class="form" id="login-form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

            <div class="form__field">
                <label class="visually-hidden" for="email"><fmt:message key="register.email"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#mail"/></svg>
                    <input type="email" id="email" placeholder="${emailLabel}" name="email" value="<c:out value='${email}'/>" maxlength="100" autocomplete="username" required
                           <c:if test="${not empty errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
                </div>
                <c:if test="${not empty errors.email}">
                    <p class="form__error" id="email-error"><fmt:message key="${errors.email}"/></p>
                </c:if>
            </div>

            <div class="form__field">
                <label class="visually-hidden" for="password"><fmt:message key="register.password"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg>
                    <input type="password" id="password" placeholder="${passwordLabel}" name="password" autocomplete="current-password" required
                           <c:if test="${not empty errors.password}">aria-invalid="true" aria-describedby="password-error"</c:if>>
                    <button class="field__show" type="button" aria-pressed="false" aria-label="${showPassword}" title="${showPassword}" hidden>
                        <svg class="icon" aria-hidden="true"><use href="${icons}#eye-off"/></svg></button>
                </div>
                <c:if test="${not empty errors.password}">
                    <p class="form__error" id="password-error"><fmt:message key="${errors.password}"/></p>
                </c:if>
            </div>

            <div class="auth__row">
                <%-- auth.js keeps the email address in this browser. The server does not keep anyone logged in longer. --%>
                <label class="check" hidden><input type="checkbox" id="remember" aria-describedby="remember-hint"> <fmt:message key="login.remember"/></label>
                <a class="auth__forgot" href="#forgot"><fmt:message key="login.forgot"/></a>
            </div>
            <p class="form__hint auth__remember" id="remember-hint" hidden><fmt:message key="login.remember.hint"/></p>
            <%-- Password reset (FR-04) is not built yet. The link shows this text. --%>
            <p class="auth__note" id="forgot" tabindex="-1"><fmt:message key="login.forgot.text"/></p>

            <button type="submit" class="btn btn--primary btn--block"><svg class="icon" aria-hidden="true"><use href="${icons}#enter"/></svg> <fmt:message key="login.submit"/></button>
        </form>

        <p class="auth__or"><span><fmt:message key="login.or"/></span></p>
        <%-- Google sign-in is not built. The link shows the text below it. --%>
        <a class="auth__google" href="#google"><svg class="icon" aria-hidden="true"><use href="${icons}#google"/></svg> <fmt:message key="login.google"/></a>
        <p class="auth__note" id="google" tabindex="-1"><fmt:message key="login.google.text"/></p>

        <p class="auth__other">
            <fmt:message key="login.register"/> <a href="${ctx}/register"><fmt:message key="login.register.action"/> <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
        </p>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
