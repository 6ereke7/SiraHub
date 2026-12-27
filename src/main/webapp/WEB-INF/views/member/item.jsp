<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Adds or changes a project, certification, language, honor or influence ("kind").
     Only the owner reaches this page. Each kind shows only the fields it uses. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="${entryId eq 0 ? 'pf.add.' : 'pf.edit.'}${kind}" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/item${entryId eq 0 ? '?kind='.concat(kind) : '?id='.concat(entryId)}"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="pf.section.${kind}"/></h2>
        <p class="area__intro"><fmt:message key="pf.form.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="title" label="pf.field.${kind}.title" maxlength="150" required="true"/>
            <c:choose>
                <c:when test="${kind eq 'language' or kind eq 'influence'}">
                    <div class="form__field">
                        <label for="detail"><fmt:message key="pf.field.${kind}.detail"/><c:if test="${kind eq 'influence'}"> <span class="required" aria-hidden="true">*</span></c:if></label>
                        <select id="detail" name="detail" <c:if test="${kind eq 'influence'}">required</c:if> <c:if test="${not empty errors.detail}">aria-invalid="true" aria-describedby="detail-error"</c:if>>
                            <option value=""><fmt:message key="pf.choose"/></option>
                            <c:forEach var="value" items="${kind eq 'language' ? 'Elementary,Limited,Professional,Full,Native' : 'Person,Book,Podcast'}">
                                <option value="${value}" <c:if test="${value eq form.detail}">selected</c:if>><fmt:message key="${kind eq 'language' ? 'pf.level.' : 'pf.influence.'}${value}"/></option>
                            </c:forEach>
                        </select>
                        <c:if test="${not empty errors.detail}"><p class="form__error" id="detail-error"><fmt:message key="${errors.detail}"/></p></c:if>
                    </div>
                </c:when>
                <c:when test="${kind eq 'certification' or kind eq 'honor'}">
                    <s:field name="detail" label="pf.field.${kind}.detail" maxlength="150"/>
                </c:when>
            </c:choose>
            <c:if test="${kind eq 'project' or kind eq 'certification'}">
                <div class="form__pair">
                    <s:field name="startMonth" label="pf.field.${kind}.start" type="month" maxlength="7" hint="member.month.hint"/>
                    <s:field name="endMonth" label="pf.field.${kind}.end" type="month" maxlength="7" hint="pf.field.${kind}.end.hint"/>
                </div>
            </c:if>
            <c:if test="${kind eq 'honor'}">
                <s:field name="startMonth" label="pf.field.honor.start" type="month" maxlength="7" hint="member.month.hint"/>
            </c:if>
            <c:if test="${kind ne 'language' and kind ne 'honor'}">
                <s:field name="url" label="pf.field.${kind}.url" type="url" maxlength="255" hint="member.link.url.hint"/>
            </c:if>
            <c:if test="${kind ne 'language' and kind ne 'influence'}">
                <s:field name="description" label="member.description" type="textarea" maxlength="2000" hint="member.description.hint"/>
            </c:if>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="member.save"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me"><fmt:message key="member.cancel"/></a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
