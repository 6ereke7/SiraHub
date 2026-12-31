<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Job categories: add, edit and delete (FR-43). A category that vacancies use is deleted only after its
     vacancies are moved to another category, chosen here; both happen in one transaction. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.categories.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="pageJs" value="admin.js"/>
<c:set var="languagePath" value="/admin/categories"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.categories.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.categories.intro"/></p>
    <c:choose>
        <c:when test="${not empty errors}"><div class="alert alert--error" role="alert"><fmt:message key="admin.form.error"/></div></c:when>
        <c:when test="${notice eq 'added' or notice eq 'saved' or notice eq 'deleted'}"><div class="alert alert--success" role="status"><fmt:message key="admin.categories.${notice}"/></div></c:when>
        <c:when test="${notice eq 'inuse' or notice eq 'missing' or notice eq 'badtarget'}"><div class="alert alert--error" role="alert"><fmt:message key="admin.categories.${notice}"/></div></c:when>
    </c:choose>

    <section class="area__panel" aria-labelledby="new-heading">
        <h2 id="new-heading"><fmt:message key="admin.categories.new"/></h2>
        <form method="post" action="${ctx}/admin/categories" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="name" label="admin.categories.name" maxlength="100" required="true"/>
            <s:field name="description" label="admin.categories.description" type="textarea" maxlength="1000"/>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.categories.add"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="list-heading">
        <h2 id="list-heading"><fmt:message key="admin.categories.count"><fmt:param value="${categories.size()}"/></fmt:message></h2>
        <c:if test="${empty categories}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:if>
        <ul class="vacancies">
            <c:forEach var="cat" items="${categories}">
                <li>
                    <h3><c:out value="${cat.name}"/></h3>
                    <p class="vacancies__dates"><span><fmt:message key="admin.categories.jobs"><fmt:param value="${cat.jobs}"/></fmt:message></span></p>
                    <c:if test="${not empty cat.description}"><p class="area__intro"><c:out value="${cat.description}"/></p></c:if>
                    <div class="area__actions">
                        <a class="btn btn--line" href="${ctx}/admin/category?id=${cat.categoryId}"><fmt:message key="admin.categories.edit"/><span class="visually-hidden">: <c:out value="${cat.name}"/></span></a>
                        <c:if test="${cat.deletable}">
                            <form method="post" action="${ctx}/admin/category/delete" data-confirm="<fmt:message key='admin.categories.delete.confirm'/>">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="id" value="${cat.categoryId}">
                                <button type="submit" class="btn btn--danger"><fmt:message key="admin.categories.delete"/><span class="visually-hidden">: <c:out value="${cat.name}"/></span></button>
                            </form>
                        </c:if>
                    </div>
                    <c:if test="${not cat.deletable and categories.size() gt 1}">
                        <form method="post" action="${ctx}/admin/category/delete" class="admin-move" data-confirm="<fmt:message key='admin.categories.move.confirm'/>">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="id" value="${cat.categoryId}">
                            <div class="form__field">
                                <label for="move-${cat.categoryId}"><fmt:message key="admin.categories.moveTo"/></label>
                                <select id="move-${cat.categoryId}" name="moveTo" required>
                                    <option value=""><fmt:message key="admin.categories.choose"/></option>
                                    <c:forEach var="other" items="${categories}"><c:if test="${other.categoryId ne cat.categoryId}"><option value="${other.categoryId}"><c:out value="${other.name}"/></option></c:if></c:forEach>
                                </select>
                            </div>
                            <button type="submit" class="btn btn--danger"><fmt:message key="admin.categories.moveDelete"/><span class="visually-hidden">: <c:out value="${cat.name}"/></span></button>
                        </form>
                    </c:if>
                </li>
            </c:forEach>
        </ul>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
