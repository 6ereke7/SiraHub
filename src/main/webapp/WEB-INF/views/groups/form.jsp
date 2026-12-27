<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- A new group, or the owner's changes (GroupServlet): "group" (null for a new one), "form", "errors". --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="isNew" value="${empty group}"/>
<fmt:message key="${isNew ? 'groups.new.title' : 'groups.edit.title'}" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="groups"/>
<c:set var="languagePath" value="${isNew ? '/groups/new' : '/groups/edit?id='.concat(group.groupId)}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card cm cm-form" aria-labelledby="form-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}${isNew ? '/groups' : '/groups/view?id='.concat(group.groupId)}"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="groups.title"/></span></a>
                <h1 id="form-heading">${pageTitle}</h1>
            </div>
            <c:if test="${not empty formError}"><div class="alert alert--error cm__notice" role="alert"><fmt:message key="${formError}"/></div></c:if>
            <form method="post" action="${ctx}/groups/${isNew ? 'create' : 'update'}" class="cm-form__fields" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <c:if test="${not isNew}"><input type="hidden" name="id" value="${group.groupId}"></c:if>

                <div class="cm-form__field">
                    <label for="g-name"><fmt:message key="groups.field.name"/></label>
                    <input type="text" id="g-name" name="name" maxlength="100" required value="<c:out value='${form.name}'/>" <c:if test="${not empty errors.name}">aria-invalid="true" aria-describedby="g-name-error"</c:if>>
                    <c:if test="${not empty errors.name}"><p class="field-error" id="g-name-error"><fmt:message key="${errors.name}"/></p></c:if>
                </div>
                <div class="cm-form__field">
                    <label for="g-description"><fmt:message key="groups.field.description"/></label>
                    <textarea id="g-description" name="description" rows="5" maxlength="2000" required <c:if test="${not empty errors.description}">aria-invalid="true" aria-describedby="g-description-error"</c:if>><c:out value="${form.description}"/></textarea>
                    <c:if test="${not empty errors.description}"><p class="field-error" id="g-description-error"><fmt:message key="${errors.description}"/></p></c:if>
                </div>
                <div class="cm-form__field">
                    <label for="g-rules"><fmt:message key="groups.field.rules"/> <span class="cm-form__optional"><fmt:message key="groups.field.optional"/></span></label>
                    <textarea id="g-rules" name="rules" rows="4" maxlength="2000" <c:if test="${not empty errors.rules}">aria-invalid="true" aria-describedby="g-rules-error"</c:if>><c:out value="${form.rules}"/></textarea>
                    <c:if test="${not empty errors.rules}"><p class="field-error" id="g-rules-error"><fmt:message key="${errors.rules}"/></p></c:if>
                </div>
                <fieldset class="cm-form__field cm-form__choices">
                    <legend><fmt:message key="groups.privacy"/></legend>
                    <c:forEach var="option" items="Public,Private">
                        <label class="cm-form__choice">
                            <input type="radio" name="privacy" value="${option}" <c:if test="${form.privacy eq option}">checked</c:if>>
                            <span><strong><fmt:message key="groups.privacy.${option}"/></strong>
                                <span><fmt:message key="groups.privacy.${option}.hint"/></span></span>
                        </label>
                    </c:forEach>
                    <c:if test="${not empty errors.privacy}"><p class="field-error"><fmt:message key="${errors.privacy}"/></p></c:if>
                </fieldset>
                <div class="cm-form__buttons">
                    <a class="btn btn--line" href="${ctx}${isNew ? '/groups' : '/groups/view?id='.concat(group.groupId)}"><fmt:message key="groups.cancel"/></a>
                    <button type="submit" class="btn btn--primary"><fmt:message key="${isNew ? 'groups.create.button' : 'groups.save'}"/></button>
                </div>
            </form>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
