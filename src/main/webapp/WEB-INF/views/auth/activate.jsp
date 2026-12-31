<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Opened from an HR Manager invitation: the invited person chooses their own password (FR-22). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="activate.title" var="pageTitle"/>
<c:set var="languagePath" value="/activate"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth auth--green"/>
<fmt:message key="password.show" var="showPassword"/>
<fmt:message key="reset.password.hint" var="passwordHint"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <%@ include file="/WEB-INF/views/common/preview-banner.jspf" %>
    <div class="auth__intro">
        <h1 id="activate-heading"><fmt:message key="activate.heading.1"/> <span><fmt:message key="activate.heading.2"/></span></h1>
        <c:if test="${not empty invite}">
            <p><fmt:message key="activate.intro"><fmt:param><c:out value="${invite[0]}"/></fmt:param><fmt:param><c:out value="${invite[2]}"/></fmt:param></fmt:message></p>
        </c:if>
    </div>

    <section class="auth__card" aria-labelledby="activate-heading">
        <c:choose>
            <c:when test="${empty invite}">
                <div class="alert alert--error" role="alert"><fmt:message key="activate.off"/></div>
                <a class="btn btn--primary btn--block" href="${ctx}/login"><fmt:message key="activate.login"/></a>
            </c:when>
            <c:otherwise>
                <c:if test="${not empty formError}">
                    <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
                </c:if>
                <form method="post" action="${ctx}/activate" class="form" id="reset-form" novalidate>
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <div class="form__field">
                        <label for="invite-email"><fmt:message key="register.email"/></label>
                        <div class="field">
                            <svg class="icon" aria-hidden="true"><use href="${icons}#mail"/></svg>
                            <input type="email" id="invite-email" value="<c:out value='${invite[1]}'/>" readonly autocomplete="username">
                        </div>
                        <p class="form__hint"><fmt:message key="activate.email.hint"/></p>
                    </div>
                    <div class="form__field">
                        <label for="password"><fmt:message key="activate.password"/></label>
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
                    <button type="submit" class="btn btn--primary btn--block"><svg class="icon" aria-hidden="true"><use href="${icons}#lock"/></svg> <fmt:message key="activate.submit"/></button>
                </form>
            </c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="/WEB-INF/views/auth/strip.jspf" %>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
