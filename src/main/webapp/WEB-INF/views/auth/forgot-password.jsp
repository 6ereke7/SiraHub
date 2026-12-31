<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Asks for the email address and sends a reset link to it (FR-04). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="forgot.title" var="pageTitle"/>
<c:set var="languagePath" value="/forgot-password"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="pageJs" value="auth.js"/>
<c:set var="mainClass" value="auth auth--green"/>
<fmt:message key="register.email" var="emailLabel"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <div class="auth__intro">
        <h1 id="forgot-heading"><fmt:message key="forgot.heading.1"/> <span><fmt:message key="forgot.heading.2"/></span></h1>
        <c:if test="${resetAvailable}"><p><fmt:message key="forgot.intro"/></p></c:if>
    </div>

    <section class="auth__card" aria-labelledby="forgot-heading">
        <c:choose>
            <%-- Never say that an email is sent when SiraHub cannot send one. --%>
            <c:when test="${not resetAvailable}">
                <div class="alert alert--error" role="alert"><fmt:message key="forgot.off"/></div>
            </c:when>
            <c:when test="${param.notice eq 'sent' and empty formError and empty errors}">
                <div class="alert alert--success" role="status"><fmt:message key="forgot.sent"><fmt:param value="${linkMinutes}"/></fmt:message></div>
                <p class="auth__lead"><fmt:message key="forgot.sent.hint"/></p>
            </c:when>
            <c:when test="${not empty formError}">
                <div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div>
            </c:when>
        </c:choose>

        <c:if test="${resetAvailable}">
            <form method="post" action="${ctx}/forgot-password" class="form" novalidate>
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
                <button type="submit" class="btn btn--primary btn--block"><svg class="icon" aria-hidden="true"><use href="${icons}#mail"/></svg> <fmt:message key="forgot.submit"/></button>
            </form>
        </c:if>

        <p class="auth__help"><fmt:message key="forgot.help"/> <a href="mailto:sirahub2025@gmail.com">sirahub2025@gmail.com</a></p>
        <p class="auth__other">
            <fmt:message key="forgot.back"/> <a href="${ctx}/login"><fmt:message key="login.submit"/> <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a>
        </p>
    </section>
</div>
<%@ include file="/WEB-INF/views/auth/strip.jspf" %>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
