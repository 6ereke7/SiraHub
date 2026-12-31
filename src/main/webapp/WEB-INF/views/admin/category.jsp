<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Changes the name or description of one job category (FR-43). Vacancies that use it keep it. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.categories.edit.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/category?id=${category.categoryId}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/admin/categories"><fmt:message key="admin.categories.back"/></a></p>
    <h1><fmt:message key="admin.categories.edit.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.categories.jobs"><fmt:param value="${category.jobs}"/></fmt:message></p>
    <c:if test="${not empty errors}"><div class="alert alert--error" role="alert"><fmt:message key="admin.form.error"/></div></c:if>
    <section class="area__panel">
        <form method="post" action="${ctx}/admin/category" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="id" value="${category.categoryId}">
            <s:field name="name" label="admin.categories.name" maxlength="100" required="true"/>
            <s:field name="description" label="admin.categories.description" type="textarea" maxlength="1000"/>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.categories.save"/></button>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
