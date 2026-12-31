<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Opened from the link in the password reset email (FR-04). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="forgot.title" var="pageTitle"/>
<c:set var="languagePath" value="/reset-password"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth auth--green"/>
<fmt:message key="password.show" var="showPassword"/>
<fmt:message key="reset.password.hint" var="passwordHint"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <div class="auth__intro">
        <h1 id="reset-heading"><fmt:message key="reset.heading.1"/> <span><fmt:message key="reset.heading.2"/></span></h1>
        <c:if test="${linkUsable}"><p><fmt:message key="reset.intro"/></p></c:if>
    </div>

    <section class="auth__card" aria-labelledby="reset-heading">
        <c:choose>
            <c:when test="${not linkUsable}">
                <div class="alert alert--error" role="alert"><fmt:message key="reset.off"/></div>
                <a class="btn btn--primary btn--block" href="${ctx}/forgot-password"><fmt:message key="reset.again"/></a>
            </c:when>
            <c:otherwise>
                <c:if test="${not empty formError}">
                    <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
                </c:if>
                <form method="post" action="${ctx}/reset-password" class="form" id="reset-form" novalidate>
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <div class="form__field">
                        <label for="password"><fmt:message key="reset.password"/></label>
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
                    <button type="submit" class="btn btn--primary btn--block"><svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg> <fmt:message key="reset.submit"/></button>
                </form>
            </c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="/WEB-INF/views/auth/strip.jspf" %>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
