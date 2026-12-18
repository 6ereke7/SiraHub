<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Create a Job Seeker account"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth-card" aria-labelledby="register-heading">
    <h1 id="register-heading">Create a Job Seeker account</h1>
    <p class="auth-card__intro">Register to search vacancies, apply for jobs and track your applications.</p>

    <c:if test="${not empty formError}">
        <div class="alert alert--error" role="alert"><c:out value="${formError}"/></div>
    </c:if>
    <c:if test="${not empty errors}">
        <div class="alert alert--error" role="alert">Please correct the highlighted fields.</div>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/register" class="form" novalidate>
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

        <div class="form__field">
            <label for="fullName">Full name <span class="required" aria-hidden="true">*</span></label>
            <input type="text" id="fullName" name="fullName" value="<c:out value='${fullName}'/>"
                   maxlength="100" autocomplete="name" required
                   <c:if test="${not empty errors.fullName}">aria-invalid="true" aria-describedby="fullName-error"</c:if>>
            <c:if test="${not empty errors.fullName}">
                <p class="form__error" id="fullName-error"><c:out value="${errors.fullName}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="email">Email address <span class="required" aria-hidden="true">*</span></label>
            <input type="email" id="email" name="email" value="<c:out value='${email}'/>"
                   maxlength="100" autocomplete="email" required
                   <c:if test="${not empty errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
            <c:if test="${not empty errors.email}">
                <p class="form__error" id="email-error"><c:out value="${errors.email}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="password">Password <span class="required" aria-hidden="true">*</span></label>
            <input type="password" id="password" name="password" autocomplete="new-password" required
                   aria-describedby="password-hint<c:if test='${not empty errors.password}'> password-error</c:if>"
                   <c:if test="${not empty errors.password}">aria-invalid="true"</c:if>>
            <p class="form__hint" id="password-hint">At least 8 characters.</p>
            <c:if test="${not empty errors.password}">
                <p class="form__error" id="password-error"><c:out value="${errors.password}"/></p>
            </c:if>
        </div>

        <div class="form__field">
            <label for="confirmPassword">Confirm password <span class="required" aria-hidden="true">*</span></label>
            <input type="password" id="confirmPassword" name="confirmPassword" autocomplete="new-password" required
                   <c:if test="${not empty errors.confirmPassword}">aria-invalid="true" aria-describedby="confirmPassword-error"</c:if>>
            <c:if test="${not empty errors.confirmPassword}">
                <p class="form__error" id="confirmPassword-error"><c:out value="${errors.confirmPassword}"/></p>
            </c:if>
        </div>

        <p class="form__note"><span class="required" aria-hidden="true">*</span> Required field</p>

        <button type="submit" class="btn btn--primary btn--block">Register</button>
    </form>

    <p class="auth-card__footer">
        Already have an account? <a href="${pageContext.request.contextPath}/login">Log in</a>
    </p>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
