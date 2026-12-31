<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Help and support for signed-in members: how the member pages work, and how to reach the team. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="app.help" var="pageTitle"/>
<c:set var="pageCss" value="dashboard.css"/>
<c:set var="sideActive" value="help"/>
<c:set var="languagePath" value="/help"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <div class="net__title">
            <h1><fmt:message key="app.help"/></h1>
            <p class="dash__muted"><fmt:message key="help.intro"/></p>
        </div>

        <section class="dash__card help" aria-labelledby="help-questions">
            <h2 id="help-questions"><fmt:message key="help.questions"/></h2>
            <c:set var="topics" value="${currentUser.jobSeeker ? 'apply,profile,network,messages,posts,notifications,password' : (currentUser.admin ? 'notifications,password' : 'network,messages,posts,notifications,password')}"/>
            <c:forTokens var="topic" items="${topics}" delims=",">
                <details class="help__item">
                    <summary><fmt:message key="help.${topic}.q"/></summary>
                    <p><fmt:message key="help.${topic}.a"/></p>
                </details>
            </c:forTokens>
        </section>

        <section class="dash__card help" aria-labelledby="help-contact">
            <h2 id="help-contact"><fmt:message key="help.contact"/></h2>
            <p><fmt:message key="help.contact.text"/> <a href="mailto:sirahub2025@gmail.com">sirahub2025@gmail.com</a></p>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
