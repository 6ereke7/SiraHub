<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Confirmation before the Admin deletes a vacancy. Deleting is possible only while nobody has applied
     (applications are kept, so a vacancy with applications is closed instead). The approval history and the
     action log keep their records, and the Employer is told. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.delete.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/vacancy/delete?id=${vacancy.jobId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/admin/vacancy?id=${vacancy.jobId}"><fmt:message key="admin.delete.back"/></a></p>
    <h1><fmt:message key="admin.delete.title"/></h1>
    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${not empty errors}"><div class="alert alert--error" role="alert"><fmt:message key="admin.form.error"/></div></c:when>
    </c:choose>

    <section class="area__panel" aria-labelledby="delete-heading">
        <h2 id="delete-heading"><c:out value="${vacancy.title}"/></h2>
        <dl class="facts">
            <div><dt><fmt:message key="admin.open.company"/></dt><dd><c:out value="${company.name}"/></dd></div>
            <div><dt><fmt:message key="admin.users.status"/></dt><dd><fmt:message key="state.${vacancy.state}"/></dd></div>
            <div><dt><fmt:message key="job.deadline"/></dt><dd><s:date value="${vacancy.deadline}"/></dd></div>
            <div><dt><fmt:message key="admin.delete.applications"/></dt><dd>${applicationCount}</dd></div>
        </dl>
        <c:choose>
            <c:when test="${applicationCount gt 0}">
                <p class="area__intro"><fmt:message key="admin.delete.blocked"><fmt:param value="${applicationCount}"/></fmt:message></p>
                <p class="area__actions"><a class="btn btn--line" href="${ctx}/admin/vacancy?id=${vacancy.jobId}"><fmt:message key="admin.delete.back"/></a></p>
            </c:when>
            <c:otherwise>
                <p class="area__intro"><fmt:message key="admin.delete.warning"/></p>
                <form method="post" action="${ctx}/admin/vacancy/delete" class="area__form" novalidate>
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="id" value="${vacancy.jobId}">
                    <s:field name="reason" label="admin.delete.reason" type="textarea" maxlength="1000" hint="admin.delete.reason.hint"/>
                    <div class="area__actions">
                        <button type="submit" class="btn btn--danger"><fmt:message key="admin.delete.confirm"/></button>
                        <a class="btn btn--line" href="${ctx}/admin/vacancy?id=${vacancy.jobId}"><fmt:message key="admin.delete.cancel"/></a>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
