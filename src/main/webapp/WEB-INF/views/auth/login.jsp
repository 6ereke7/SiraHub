<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One login page for all four roles (FR-02). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${addMode ? 'account.add' : 'login.title'}" var="pageTitle"/>
<%-- The vacancy that a visitor wants to apply for. Login leads back to it. --%>
<c:set var="jobQuery" value="${chosenJob gt 0 ? '?job='.concat(chosenJob) : ''}"/>
<c:set var="languagePath" value="${addMode ? '/login?add=1' : '/login'.concat(jobQuery)}"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth auth--green"/>
<fmt:message key="password.show" var="showPassword"/>
<fmt:message key="register.email" var="emailLabel"/>
<fmt:message key="register.password" var="passwordLabel"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <%@ include file="/WEB-INF/views/common/preview-banner.jspf" %>
    <div class="auth__intro">
        <c:choose>
            <c:when test="${addMode}">
                <%-- A signed-in user adds one more account to this browser session (AuthServlet). --%>
                <h1 id="login-heading"><fmt:message key="account.add.heading.1"/> <span><fmt:message key="account.add.heading.2"/></span></h1>
                <p><fmt:message key="account.add.intro"/></p>
                <p class="auth__text"><fmt:message key="account.add.text"><fmt:param value="${currentUser.fullName}"/></fmt:message></p>
            </c:when>
            <c:otherwise>
                <h1 id="login-heading"><fmt:message key="login.heading.1"/> <span><fmt:message key="login.heading.2"/></span></h1>
                <p><fmt:message key="login.intro"/></p>
                <p class="auth__text"><fmt:message key="login.text"/></p>
            </c:otherwise>
        </c:choose>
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
            <c:when test="${param.notice eq 'hibernated' or param.notice eq 'closed'}">
                <div class="alert alert--success" role="status"><fmt:message key="login.notice.${param.notice}"/></div>
            </c:when>
            <c:when test="${param.notice eq 'activated'}">
                <div class="alert alert--success" role="status"><fmt:message key="login.notice.activated"/></div>
            </c:when>
            <c:when test="${param.notice eq 'reset'}">
                <div class="alert alert--success" role="status"><fmt:message key="login.notice.reset"/></div>
            </c:when>
            <c:when test="${addMode and param.notice eq 'again'}">
                <div class="alert alert--error" role="alert"><fmt:message key="account.notice.again"/></div>
            </c:when>
            <c:when test="${param.notice eq 'device' or param.notice eq 'twostep' or param.notice eq 'twostep-tries'}">
                <div class="alert alert--error" role="alert"><fmt:message key="login.notice.${param.notice}"/></div>
            </c:when>
            <c:when test="${param.notice eq 'required'}">
                <div class="alert alert--error" role="alert"><fmt:message key="${chosenJob gt 0 ? 'login.notice.apply' : 'login.notice.required'}"/></div>
            </c:when>
        </c:choose>

        <form method="post" action="${ctx}/login${addMode ? '' : jobQuery}" class="form" id="login-form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <c:if test="${addMode}"><input type="hidden" name="add" value="1"></c:if>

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
                <%-- Keeps the user logged in on this device for 30 days: see RememberMe.java.
                     Not when adding an account: "Remember me" stays with the account it was given for. --%>
                <c:if test="${not addMode}"><label class="check"><input type="checkbox" id="remember" name="remember" <c:if test="${remember}">checked</c:if>> <fmt:message key="login.remember"/></label></c:if>
                <a class="auth__forgot" href="${ctx}/forgot-password"><fmt:message key="login.forgot"/></a>
            </div>

            <button type="submit" class="btn btn--primary btn--block"><svg class="icon" aria-hidden="true"><use href="${icons}#enter"/></svg> <fmt:message key="login.submit"/></button>
        </form>

        <c:choose>
            <c:when test="${addMode}">
                <p class="auth__other"><a href="${ctx}/account/accounts"><fmt:message key="account.add.cancel"/></a></p>
            </c:when>
            <c:otherwise>
                <p class="auth__other">
                    <fmt:message key="login.register"/> <a href="${ctx}/register${jobQuery}"><fmt:message key="login.register.action"/> <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
                </p>
            </c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="/WEB-INF/views/auth/strip.jspf" %>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
