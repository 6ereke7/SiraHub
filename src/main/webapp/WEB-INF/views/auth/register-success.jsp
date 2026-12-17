<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Registration complete"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="auth-card" aria-labelledby="success-heading">
    <div class="alert alert--success" role="status">Your account has been created.</div>
    <h1 id="success-heading">Welcome to SiraHub, <c:out value="${registeredName}"/>!</h1>
    <p class="auth-card__intro">Your Job Seeker account is ready. Log in to complete your profile and start applying for jobs.</p>
    <a class="btn btn--primary btn--block" href="${pageContext.request.contextPath}/login">Log in</a>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
