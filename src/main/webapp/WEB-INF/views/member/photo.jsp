<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Uploads or removes the own profile photo. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="member.edit.photo" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/photo"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="member.form.photo"/></h2>
        <p class="area__intro"><fmt:message key="member.form.photo.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate enctype="multipart/form-data">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <div class="form__field">
                <label for="photo"><fmt:message key="member.photo.choose"/> <span class="required" aria-hidden="true">*</span></label>
                <input type="file" id="photo" name="photo" accept="image/jpeg,image/png" required data-photo-edit="square" data-photo-submit aria-describedby="photo-hint<c:if test="${not empty errors.photo}"> photo-error</c:if>" <c:if test="${not empty errors.photo}">aria-invalid="true"</c:if>>
                <p class="form__hint" id="photo-hint"><fmt:message key="member.photo.hint"/></p>
                <c:if test="${not empty errors.photo}"><p class="form__error" id="photo-error"><fmt:message key="${errors.photo}"/></p></c:if>
                <p class="form__error" data-photo-error role="alert" hidden></p>
                <%-- The edited photo, shown while it is sent (photo-editor.js). --%>
                <img class="pf-form__chosen pf-form__chosen--round" data-photo-chosen alt="" width="160" height="160" hidden>
            </div>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
        <c:if test="${hasPhoto}">
            <%-- Two steps, so one wrong click does not remove the photo. This works without JavaScript. --%>
            <details class="area__close member-remove">
                <summary><fmt:message key="member.photo.delete"/></summary>
                <form method="post" action="${ctx}/seeker/me/photo/delete">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <button type="submit" class="btn btn--danger"><fmt:message key="member.photo.delete.confirm"/></button>
                </form>
            </details>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/photo-editor.jspf" %>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
