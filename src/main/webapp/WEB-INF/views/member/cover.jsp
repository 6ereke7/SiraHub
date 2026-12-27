<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Uploads or removes the own cover picture. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="pf.cover.edit" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/cover"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="pf.cover"/></h2>
        <c:if test="${hasCover}"><img class="pf-form__cover" src="${ctx}/member/cover?id=${currentUser.userId}" alt="<fmt:message key='pf.cover.now'/>" width="1584" height="396"></c:if>
        <p class="area__intro"><fmt:message key="pf.cover.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate enctype="multipart/form-data">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <div class="form__field">
                <label for="cover"><fmt:message key="pf.cover.choose"/> <span class="required" aria-hidden="true">*</span></label>
                <input type="file" id="cover" name="cover" accept="image/jpeg,image/png" required data-photo-edit="cover" data-photo-submit aria-describedby="cover-hint<c:if test="${not empty errors.cover}"> cover-error</c:if>" <c:if test="${not empty errors.cover}">aria-invalid="true"</c:if>>
                <p class="form__hint" id="cover-hint"><fmt:message key="pf.cover.hint"/></p>
                <c:if test="${not empty errors.cover}"><p class="form__error" id="cover-error"><fmt:message key="${errors.cover}"/></p></c:if>
                <p class="form__error" data-photo-error role="alert" hidden></p>
                <img class="pf-form__chosen" data-photo-chosen alt="" width="1584" height="396" hidden>
            </div>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
        <c:if test="${hasCover}">
            <details class="area__close member-remove">
                <summary><fmt:message key="pf.cover.delete"/></summary>
                <form method="post" action="${ctx}/seeker/me/cover/delete">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <button type="submit" class="btn btn--danger"><fmt:message key="pf.cover.delete.confirm"/></button>
                </form>
            </details>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/photo-editor.jspf" %>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
