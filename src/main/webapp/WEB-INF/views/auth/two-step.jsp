<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The second step of a login with two-step login on (AuthServlet): a code from the authenticator app
     or a recovery code. Nobody is signed in until it is right. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="twostep.login.title" var="pageTitle"/>
<c:set var="languagePath" value="/login/two-step"/>
<c:set var="pageCss" value="auth.css"/>
<c:set var="mainClass" value="auth auth--green"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container auth__inner">
    <div class="auth__intro">
        <h1 id="twostep-heading"><fmt:message key="twostep.login.heading"/></h1>
        <p><fmt:message key="twostep.login.intro"/></p>
    </div>

    <section class="auth__card" aria-labelledby="twostep-heading">
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}/login/two-step" class="form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <div class="form__field">
                <label for="code"><fmt:message key="twostep.code.label"/></label>
                <p class="form__hint" id="code-hint"><fmt:message key="twostep.login.hint"/></p>
                <input type="text" id="code" name="code" inputmode="text" autocomplete="one-time-code" maxlength="12" required autofocus
                       aria-describedby="code-hint${not empty errors.code ? ' code-error' : ''}" <c:if test="${not empty errors.code}">aria-invalid="true"</c:if>>
                <c:if test="${not empty errors.code}"><p class="form__error" id="code-error"><fmt:message key="${errors.code}"/></p></c:if>
            </div>
            <button type="submit" class="btn btn--primary btn--block"><fmt:message key="twostep.login.submit"/></button>
        </form>
        <p class="auth__other"><a href="${ctx}/login"><fmt:message key="twostep.login.back"/></a></p>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
