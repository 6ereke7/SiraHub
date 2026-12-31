<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The text is in src/main/resources/i18n, one file per language. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${searching ? 'title.jobs' : 'title.home'}" var="pageTitle"/>
<c:set var="pageCss" value="home.css"/>
<%-- GSAP is only needed for the opening, which the results page does not have. --%>
<c:if test="${not searching}"><c:set var="pageLibs" value="gsap.min.js,ScrollTrigger.min.js"/></c:if>
<c:set var="pageJs" value="home.js"/>
<%-- The opening shows this picture anyway, until its video plays. --%>
<c:if test="${not searching}"><c:set var="loadingImage" value="${pageContext.request.contextPath}/assets/img/addis-street.webp"/></c:if>
<c:set var="mainClass" value="home"/>
<c:set var="activeNav" value="${searching ? 'jobs' : 'home'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<c:choose>
    <c:when test="${searching}">
        <section class="finder">
            <div class="container">
                <h1><fmt:message key="title.jobs"/></h1>
                <%@ include file="/WEB-INF/views/home/search-form.jspf" %>
            </div>
        </section>
        <%@ include file="/WEB-INF/views/home/jobs.jspf" %>
        <%@ include file="/WEB-INF/views/home/fields.jspf" %>
    </c:when>
    <c:otherwise>
        <%@ include file="/WEB-INF/views/home/opening.jspf" %>
        <%@ include file="/WEB-INF/views/home/jobs.jspf" %>
        <%@ include file="/WEB-INF/views/home/fields.jspf" %>
        <%@ include file="/WEB-INF/views/home/seekers.jspf" %>
        <%@ include file="/WEB-INF/views/home/process.jspf" %>
        <%@ include file="/WEB-INF/views/home/employers.jspf" %>
        <%@ include file="/WEB-INF/views/home/closing.jspf" %>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
