<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="register.title" var="pageTitle"/>
<fmt:message key="password.show" var="showPassword"/>
<fmt:message key="register.fullName" var="fullNameLabel"/>
<fmt:message key="register.email" var="emailLabel"/>
<fmt:message key="register.password.rule" var="passwordLabel"/>
<fmt:message key="register.confirm" var="confirmLabel"/>
<c:set var="languagePath" value="/register"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <div class="auth__intro">
        <h1><fmt:message key="register.heading"/></h1>
        <p><fmt:message key="register.intro"/></p>
    </div>

    <section class="auth__card" aria-labelledby="role-heading">
        <h2 id="role-heading"><fmt:message key="register.role"/></h2>
        <%-- auth.css shows the part of the chosen role. The choice is outside the form and is not sent:
             the server opens Job Seeker accounts only (FR-01). --%>
        <div class="roles" role="radiogroup" aria-labelledby="role-heading">
            <label class="roles__one"><input type="radio" name="shownForm" id="role-seeker" autocomplete="off" checked>
                <svg class="icon" aria-hidden="true"><use href="${icons}#briefcase"/></svg> <fmt:message key="register.role.seeker"/></label>
            <label class="roles__one"><input type="radio" name="shownForm" id="role-employer" autocomplete="off">
                <svg class="icon" aria-hidden="true"><use href="${icons}#building"/></svg> <fmt:message key="register.role.employer"/></label>
        </div>

        <div class="auth__seeker">
        <c:if test="${not empty formError}">
            <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
        </c:if>
        <c:if test="${not empty errors}">
            <div class="alert alert--error" role="alert"><fmt:message key="register.fix"/></div>
        </c:if>

        <form method="post" action="${ctx}/register" class="form" id="register-form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

            <div class="form__field">
                <label class="visually-hidden" for="fullName"><fmt:message key="register.fullName"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#person"/></svg>
                    <input type="text" id="fullName" placeholder="${fullNameLabel}" name="fullName" value="<c:out value='${fullName}'/>" maxlength="100" autocomplete="name" required
                           <c:if test="${not empty errors.fullName}">aria-invalid="true" aria-describedby="fullName-error"</c:if>>
                </div>
                <c:if test="${not empty errors.fullName}">
                    <p class="form__error" id="fullName-error"><fmt:message key="${errors.fullName}"/></p>
                </c:if>
            </div>

            <div class="form__field">
                <label class="visually-hidden" for="email"><fmt:message key="register.email"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#mail"/></svg>
                    <input type="email" id="email" placeholder="${emailLabel}" name="email" value="<c:out value='${email}'/>" maxlength="100" autocomplete="email" required
                           <c:if test="${not empty errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
                </div>
                <c:if test="${not empty errors.email}">
                    <p class="form__error" id="email-error"><fmt:message key="${errors.email}"/></p>
                </c:if>
            </div>

            <div class="form__field">
                <label class="visually-hidden" for="password"><fmt:message key="register.password.rule"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg>
                    <input type="password" id="password" placeholder="${passwordLabel}" name="password" autocomplete="new-password" required
                           <c:if test="${not empty errors.password}">aria-invalid="true" aria-describedby="password-error"</c:if>>
                    <button class="field__show" type="button" aria-pressed="false" aria-label="${showPassword}" title="${showPassword}" hidden>
                        <svg class="icon" aria-hidden="true"><use href="${icons}#eye-off"/></svg></button>
                </div>
                <c:if test="${not empty errors.password}">
                    <p class="form__error" id="password-error"><fmt:message key="${errors.password}"/></p>
                </c:if>
            </div>

            <%-- The password can be made visible, so auth.js repeats it here and hides this field.
                 Without JavaScript the visitor fills it in. --%>
            <div class="form__field" id="confirm-field">
                <label class="visually-hidden" for="confirmPassword"><fmt:message key="register.confirm"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg>
                    <input type="password" id="confirmPassword" placeholder="${confirmLabel}" name="confirmPassword" autocomplete="new-password" required
                           <c:if test="${not empty errors.confirmPassword}">aria-invalid="true" aria-describedby="confirmPassword-error"</c:if>>
                    <button class="field__show" type="button" aria-pressed="false" aria-label="${showPassword}" title="${showPassword}" hidden>
                        <svg class="icon" aria-hidden="true"><use href="${icons}#eye-off"/></svg></button>
                </div>
                <c:if test="${not empty errors.confirmPassword}">
                    <p class="form__error" id="confirmPassword-error"><fmt:message key="${errors.confirmPassword}"/></p>
                </c:if>
            </div>

            <%-- auth.js asks for the tick before the form is sent. It is not stored: there is no column for it.
                 The two documents do not exist yet, so their links show a text that says so. --%>
            <div class="form__field">
                <div class="check"><input type="checkbox" id="terms" required aria-labelledby="terms-label" aria-describedby="terms-error">
                    <span id="terms-label"><label for="terms"><fmt:message key="register.terms.1"/></label>
                        <a href="#documents"><fmt:message key="register.terms.service"/></a> <fmt:message key="register.terms.2"/>
                        <a href="#documents"><fmt:message key="register.terms.privacy"/></a><fmt:message key="register.terms.3"/></span></div>
                <p class="form__error" id="terms-error" hidden><fmt:message key="register.terms.error"/></p>
                <p class="auth__note" id="documents" tabindex="-1"><fmt:message key="register.terms.hint"/></p>
            </div>

            <button type="submit" class="btn btn--primary btn--block"><svg class="icon" aria-hidden="true"><use href="${icons}#person-add"/></svg> <fmt:message key="register.submit"/></button>
        </form>
        </div>

        <%-- A preview: employer accounts cannot be opened yet, so nothing here can be filled in or sent. --%>
        <div class="auth__employer">
            <p class="auth__soon"><fmt:message key="register.employer.soon"/></p>
            <fieldset disabled>
                <legend class="visually-hidden"><fmt:message key="register.role.employer"/></legend>
                <div class="form__field">
                    <fmt:message key="register.company" var="offLabel"/>
                    <div class="field">
                            <svg class="icon" aria-hidden="true"><use href="${icons}#building"/></svg>
                            <input type="text" aria-label="${offLabel}" placeholder="${offLabel}">
                    </div>
                </div>
                <div class="form__field">
                    <fmt:message key="register.employer.name" var="offLabel"/>
                    <div class="field">
                            <svg class="icon" aria-hidden="true"><use href="${icons}#person"/></svg>
                            <input type="text" aria-label="${offLabel}" placeholder="${offLabel}">
                    </div>
                </div>
                <div class="form__field">
                    <fmt:message key="register.employer.email" var="offLabel"/>
                    <div class="field">
                            <svg class="icon" aria-hidden="true"><use href="${icons}#mail"/></svg>
                            <input type="email" aria-label="${offLabel}" placeholder="${offLabel}">
                    </div>
                </div>
                <div class="form__field">
                    <fmt:message key="register.password" var="offLabel"/>
                    <div class="field">
                            <svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg>
                            <input type="password" aria-label="${offLabel}" placeholder="${offLabel}">
                    </div>
                </div>
                <button type="button" class="btn btn--primary btn--block"><fmt:message key="register.employer.submit"/></button>
            </fieldset>
        </div>

        <p class="auth__other">
            <fmt:message key="register.login"/> <a href="${ctx}/login"><fmt:message key="login.submit"/> <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
        </p>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
