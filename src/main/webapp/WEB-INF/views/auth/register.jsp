<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Registration of Job Seekers and Employers, the only two roles open to visitors (FR-01, FR-06). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="register.title" var="pageTitle"/>
<c:set var="languagePath" value="/register"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth auth--blue"/>
<fmt:message key="password.show" var="showPassword"/>
<fmt:message key="register.fullName.hint" var="fullNameHint"/>
<fmt:message key="register.company.hint" var="companyHint"/>
<fmt:message key="register.email.hint" var="emailHint"/>
<fmt:message key="register.password.hint" var="passwordHint"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <%@ include file="/WEB-INF/views/common/preview-banner.jspf" %>
    <div class="auth__intro">
        <h1><fmt:message key="register.heading.1"/> <span><fmt:message key="register.heading.2"/></span></h1>
        <p><fmt:message key="register.intro"/></p>
        <ul class="auth__benefits">
            <li><svg class="icon" aria-hidden="true"><use href="${icons}#case"/></svg> <fmt:message key="register.benefit.1"/></li>
            <li><svg class="icon" aria-hidden="true"><use href="${icons}#offices"/></svg> <fmt:message key="register.benefit.2"/></li>
            <li><svg class="icon" aria-hidden="true"><use href="${icons}#shield"/></svg> <fmt:message key="register.benefit.3"/></li>
        </ul>
    </div>

    <section class="auth__card" aria-labelledby="card-heading">
        <h2 id="card-heading"><fmt:message key="register.card"/></h2>
        <p class="auth__lead"><fmt:message key="register.card.text"/></p>

        <c:if test="${not empty formError}">
            <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
        </c:if>
        <c:if test="${not empty errors}">
            <div class="alert alert--error" role="alert"><fmt:message key="register.fix"/></div>
        </c:if>

        <form method="post" action="${ctx}/register" class="form" id="register-form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

            <fieldset class="roles" <c:if test="${not empty errors.accountType}">aria-describedby="accountType-error"</c:if>>
                <legend><fmt:message key="register.role"/></legend>
                <label class="roles__one"><input type="radio" name="accountType" value="seeker" id="role-seeker" <c:if test="${accountType ne 'employer'}">checked</c:if>>
                    <svg class="icon" aria-hidden="true"><use href="${icons}#briefcase"/></svg> <fmt:message key="register.role.seeker"/>
                    <svg class="roles__check" aria-hidden="true"><use href="${icons}#check"/></svg></label>
                <label class="roles__one"><input type="radio" name="accountType" value="employer" id="role-employer" <c:if test="${accountType eq 'employer'}">checked</c:if>>
                    <svg class="icon" aria-hidden="true"><use href="${icons}#offices"/></svg> <fmt:message key="register.role.employer"/>
                    <svg class="roles__check" aria-hidden="true"><use href="${icons}#check"/></svg></label>
                <c:if test="${not empty errors.accountType}">
                    <p class="form__error" id="accountType-error"><fmt:message key="${errors.accountType}"/></p>
                </c:if>
            </fieldset>

            <div class="form__field">
                <label for="fullName"><fmt:message key="register.fullName"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#person"/></svg>
                    <input type="text" id="fullName" placeholder="${fullNameHint}" name="fullName" value="<c:out value='${fullName}'/>" maxlength="100" autocomplete="name" required
                           <c:if test="${not empty errors.fullName}">aria-invalid="true" aria-describedby="fullName-error"</c:if>>
                </div>
                <c:if test="${not empty errors.fullName}">
                    <p class="form__error" id="fullName-error"><fmt:message key="${errors.fullName}"/></p>
                </c:if>
            </div>

            <%-- Only for an Employer: auth.css hides it for a Job Seeker, and the server then ignores it. --%>
            <div class="form__field" id="company-field">
                <label for="companyName"><fmt:message key="register.company"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#offices"/></svg>
                    <input type="text" id="companyName" placeholder="${companyHint}" name="companyName" value="<c:out value='${companyName}'/>" maxlength="150" autocomplete="organization" required
                           <c:if test="${not empty errors.companyName}">aria-invalid="true" aria-describedby="companyName-error"</c:if>>
                </div>
                <c:if test="${not empty errors.companyName}">
                    <p class="form__error" id="companyName-error"><fmt:message key="${errors.companyName}"/></p>
                </c:if>
            </div>

            <div class="form__field">
                <label for="email"><fmt:message key="register.email"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#mail"/></svg>
                    <input type="email" id="email" placeholder="${emailHint}" name="email" value="<c:out value='${email}'/>" maxlength="100" autocomplete="email" required
                           <c:if test="${not empty errors.email}">aria-invalid="true" aria-describedby="email-error"</c:if>>
                </div>
                <c:if test="${not empty errors.email}">
                    <p class="form__error" id="email-error"><fmt:message key="${errors.email}"/></p>
                </c:if>
            </div>

            <div class="form__field">
                <label for="password"><fmt:message key="register.password"/></label>
                <div class="field">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg>
                    <input type="password" id="password" placeholder="${passwordHint}" name="password" autocomplete="new-password" required
                           aria-describedby="password-${empty errors.password ? 'rule' : 'error'}" <c:if test="${not empty errors.password}">aria-invalid="true"</c:if>>
                    <button class="field__show" type="button" aria-pressed="false" aria-label="${showPassword}" title="${showPassword}" hidden>
                        <svg class="icon" aria-hidden="true"><use href="${icons}#eye-off"/></svg></button>
                </div>
                <c:choose>
                    <c:when test="${not empty errors.password}"><p class="form__error" id="password-error"><fmt:message key="${errors.password}"/></p></c:when>
                    <c:otherwise><p class="form__hint" id="password-rule"><fmt:message key="register.password.rule"/></p></c:otherwise>
                </c:choose>
            </div>
            <%@ include file="/WEB-INF/views/auth/confirm-password.jspf" %>

            <%-- The agreement is checked but not stored: there is no column for it.
                 The two documents do not exist yet, so their links show a text that says so. --%>
            <div class="form__field">
                <div class="check"><input type="checkbox" id="terms" name="terms" required aria-labelledby="terms-label" aria-describedby="terms-error" <c:if test="${not empty terms}">checked</c:if> <c:if test="${not empty errors.terms}">aria-invalid="true"</c:if>>
                    <span id="terms-label"><label for="terms"><fmt:message key="register.terms.1"/></label>
                        <a href="#documents"><fmt:message key="register.terms.service"/></a> <fmt:message key="register.terms.2"/>
                        <a href="#documents"><fmt:message key="register.terms.privacy"/></a><fmt:message key="register.terms.3"/></span></div>
                <p class="form__error" id="terms-error" <c:if test="${empty errors.terms}">hidden</c:if>><fmt:message key="register.terms.error"/></p>
                <p class="auth__note" id="documents" tabindex="-1"><fmt:message key="register.terms.hint"/></p>
            </div>

            <button type="submit" class="btn btn--primary btn--block"><fmt:message key="register.submit"/></button>
        </form>

        <p class="auth__other">
            <fmt:message key="register.login"/> <a href="${ctx}/login"><fmt:message key="register.login.action"/></a>
        </p>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
