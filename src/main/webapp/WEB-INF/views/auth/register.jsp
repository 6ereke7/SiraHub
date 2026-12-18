<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="register.title" var="pageTitle"/>
<c:set var="languagePath" value="/register"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth-card" aria-labelledby="register-heading">
    <h1 id="register-heading"><fmt:message key="register.title"/></h1>
    <p class="auth-card__intro"><fmt:message key="register.intro"/></p>

    <c:if test="${not empty formError}">
        <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
    </c:if>
    <c:if test="${not empty errors}">
        <div class="alert alert--error" role="alert"><fmt:message key="register.fix"/></div>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/register" class="form" novalidate>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

        <div class="form__field">
            <label for="fullName"><fmt:message key="register.fullName"/> <span class="required" aria-hidden="true">*</span></label>
            <input type="text" id="fullName" name="fullName" value="<c:out value='${fullName}'/>"
                   maxlength="100" autocomplete="name" required
                   <c:if test="${not empty errors.fullName}">aria-invalid="true" aria-describedby="fullName-error"</c:if>>
            <c:if test="${not empty errors.fullName}">
                <p class="form__error" id="fullName-error"><fmt:message key="${errors.fullName}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="email"><fmt:message key="register.email"/> <span class="required" aria-hidden="true">*</span></label>
            <input type="email" id="email" name="email" value="<c:out value='${email}'/>"
                   maxlength="100" autocomplete="email" required
                   <c:if test="${not empty errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
            <c:if test="${not empty errors.email}">
                <p class="form__error" id="email-error"><fmt:message key="${errors.email}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="password"><fmt:message key="register.password"/> <span class="required" aria-hidden="true">*</span></label>
            <input type="password" id="password" name="password" autocomplete="new-password" required
                   aria-describedby="password-hint<c:if test='${not empty errors.password}'> password-error</c:if>"
                   <c:if test="${not empty errors.password}">aria-invalid="true"</c:if>>
            <p class="form__hint" id="password-hint"><fmt:message key="register.password.hint"/></p>
            <c:if test="${not empty errors.password}">
                <p class="form__error" id="password-error"><fmt:message key="${errors.password}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="confirmPassword"><fmt:message key="register.confirm"/> <span class="required" aria-hidden="true">*</span></label>
            <input type="password" id="confirmPassword" name="confirmPassword" autocomplete="new-password" required
                   <c:if test="${not empty errors.confirmPassword}">aria-invalid="true" aria-describedby="confirmPassword-error"</c:if>>
            <c:if test="${not empty errors.confirmPassword}">
                <p class="form__error" id="confirmPassword-error"><fmt:message key="${errors.confirmPassword}"/></p>
            </c:if>
        </div>

        <p class="form__note"><span class="required" aria-hidden="true">*</span> <fmt:message key="register.required"/></p>

        <button type="submit" class="btn btn--primary btn--block"><fmt:message key="register.submit"/></button>
    </form>

    <p class="auth-card__footer">
        <%-- Add the link to the login page here when FR-02 is built. --%>
        <fmt:message key="register.login"/>
    </p>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
