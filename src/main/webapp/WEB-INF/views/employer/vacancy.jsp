<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One vacancy with its state, and the actions that this state allows (FR-24, FR-25). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="pageTitle" value="${vacancy.title}"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="activeNav" value="employer"/>
<c:set var="languagePath" value="/employer/vacancy?id=${vacancy.jobId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/employer"><fmt:message key="employer.back"/></a></p>
    <div class="area__head">
        <h1><c:out value="${vacancy.title}"/></h1>
        <c:if test="${vacancy.editable and not company.suspended}">
            <div class="area__actions"><a class="btn btn--primary" href="${ctx}/employer/vacancy/edit?id=${vacancy.jobId}"><fmt:message key="vacancy.edit"/></a></div>
        </c:if>
    </div>

    <%@ include file="/WEB-INF/views/employer/suspended.jspf" %>
    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'created' or param.notice eq 'unchanged' or param.notice eq 'closed'}"><div class="alert alert--success" role="status"><fmt:message key="vacancy.notice.${param.notice}"/></div></c:when>
        <%-- The state comes from the database, so the message always says what is true now. --%>
        <c:when test="${param.notice eq 'saved' and (vacancy.state eq 'OPEN' or vacancy.state eq 'PENDING_APPROVAL')}"><div class="alert alert--success" role="status"><fmt:message key="vacancy.notice.saved.${vacancy.state}"/></div></c:when>
        <c:when test="${param.notice eq 'locked'}"><div class="alert alert--error" role="alert"><fmt:message key="vacancy.notice.locked"/></div></c:when>
    </c:choose>

    <section class="area__panel area__state" aria-labelledby="state-heading">
        <h2 id="state-heading" class="visually-hidden"><fmt:message key="vacancy.state"/></h2>
        <p class="state state--${vacancy.state}"><fmt:message key="state.${vacancy.state}"/></p>
        <p><fmt:message key="state.${vacancy.state}.text"/></p>
    </section>

    <section class="area__panel" aria-labelledby="details-heading">
        <h2 id="details-heading"><fmt:message key="vacancy.details"/></h2>
        <fmt:message key="company.empty" var="nothing"/>
        <fmt:formatNumber value="${vacancy.salaryMin}" pattern="#,##0.##" var="salaryMin"/>
        <fmt:formatNumber value="${vacancy.salaryMax}" pattern="#,##0.##" var="salaryMax"/>
        <dl class="facts">
            <div><dt><fmt:message key="jobs.type.label"/></dt><dd><fmt:message key="type.${vacancy.employmentType}"/></dd></div>
            <div><dt><fmt:message key="vacancy.category"/></dt><dd><c:choose>
                <c:when test="${empty vacancy.categoryName}">${nothing}</c:when>
                <c:otherwise><fmt:message key="category.${vacancy.categoryName}" var="categoryLabel"/><c:out value="${fn:startsWith(categoryLabel, '???') ? vacancy.categoryName : categoryLabel}"/></c:otherwise>
            </c:choose></dd></div>
            <div><dt><fmt:message key="job.location"/></dt><dd><c:out value="${vacancy.location}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="job.salary"/></dt><dd><c:choose>
                <c:when test="${empty vacancy.salaryMin and empty vacancy.salaryMax}">${nothing}</c:when>
                <c:when test="${empty vacancy.salaryMax}"><fmt:message key="job.salary.from"><fmt:param value="${salaryMin}"/></fmt:message></c:when>
                <c:when test="${empty vacancy.salaryMin}"><fmt:message key="job.salary.upTo"><fmt:param value="${salaryMax}"/></fmt:message></c:when>
                <c:when test="${salaryMin eq salaryMax}"><fmt:message key="job.salary.exact"><fmt:param value="${salaryMin}"/></fmt:message></c:when>
                <c:otherwise><fmt:message key="job.salary.range"><fmt:param value="${salaryMin}"/><fmt:param value="${salaryMax}"/></fmt:message></c:otherwise>
            </c:choose></dd></div>
            <div><dt><fmt:message key="vacancy.deadline"/></dt><dd>${vacancy.deadline.dayOfMonth} <fmt:message key="month.${vacancy.deadline.monthValue}"/> ${vacancy.deadline.year}</dd></div>
            <div><dt><fmt:message key="vacancy.openings"/></dt><dd>${vacancy.openings}</dd></div>
            <div><dt><fmt:message key="vacancy.experience"/></dt><dd><c:out value="${vacancy.experienceRequired}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="vacancy.education"/></dt><dd><c:out value="${vacancy.educationRequired}" default="${nothing}"/></dd></div>
            <div><dt><fmt:message key="vacancy.posted"/></dt><dd>${vacancy.postedOn.dayOfMonth} <fmt:message key="month.${vacancy.postedOn.monthValue}"/> ${vacancy.postedOn.year}</dd></div>
        </dl>
        <h3><fmt:message key="job.description"/></h3>
        <p class="area__text"><c:out value="${vacancy.description}"/></p>
        <c:if test="${not empty vacancy.responsibilities}">
            <h3><fmt:message key="job.responsibilities"/></h3>
            <p class="area__text"><c:out value="${vacancy.responsibilities}"/></p>
        </c:if>
        <c:if test="${not empty vacancy.requirements}">
            <h3><fmt:message key="job.requirements"/></h3>
            <p class="area__text"><c:out value="${vacancy.requirements}"/></p>
        </c:if>
    </section>

    <c:if test="${vacancy.closable}">
        <%-- Closing is final, so it takes two steps. This works without JavaScript. --%>
        <details class="area__panel area__close">
            <summary><fmt:message key="vacancy.close"/></summary>
            <p class="area__intro"><fmt:message key="vacancy.close.text"/></p>
            <form method="post" action="${ctx}/employer/vacancy/close">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="${vacancy.jobId}">
                <button type="submit" class="btn btn--danger"><fmt:message key="vacancy.close.confirm"/></button>
            </form>
        </details>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
