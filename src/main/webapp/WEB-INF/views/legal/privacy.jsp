<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The privacy page (LegalServlet), open to everyone. The text is in legal.privacy.* of the message files. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="legal.privacy.title" var="pageTitle"/>
<c:set var="pageCss" value="legal.css"/>
<c:set var="languagePath" value="/privacy"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<article class="container legal" aria-labelledby="legal-heading">
    <h1 id="legal-heading"><fmt:message key="legal.privacy.title"/></h1>
    <p class="legal__updated"><fmt:message key="legal.updated"/></p>
    <p class="legal__lead"><fmt:message key="legal.privacy.lead"/></p>
    <c:forEach var="part" begin="1" end="7">
        <section aria-labelledby="legal-${part}">
            <h2 id="legal-${part}"><fmt:message key="legal.privacy.${part}.title"/></h2>
            <p><fmt:message key="legal.privacy.${part}.text"/></p>
        </section>
    </c:forEach>
    <p class="legal__contact"><fmt:message key="legal.contact"/> <a href="mailto:sirahub2025@gmail.com">sirahub2025@gmail.com</a></p>
</article>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
