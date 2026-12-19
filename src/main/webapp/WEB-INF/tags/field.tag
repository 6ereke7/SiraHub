<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- One form field with its label, hint and error. "label" and "hint" are text keys. A type of "textarea" gives a large field.
     The value and the error come from the request attributes "form" and "errors". --%>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="type" %>
<%@ attribute name="maxlength" %>
<%@ attribute name="min" %>
<%@ attribute name="hint" %>
<%@ attribute name="inputmode" %>
<%@ attribute name="autocomplete" %>
<%@ attribute name="required" type="java.lang.Boolean" %>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="describedBy">${empty hint ? '' : name.concat('-hint ')}${empty errors[name] ? '' : name.concat('-error')}</c:set>
<div class="form__field">
    <label for="${name}"><fmt:message key="${label}"/><c:if test="${required}"> <span class="required" aria-hidden="true">*</span></c:if></label>
    <c:choose>
        <c:when test="${type eq 'textarea'}">
            <%-- The line break after the tag is not part of the value. --%>
            <textarea id="${name}" name="${name}" rows="6" maxlength="${maxlength}" <c:if test="${required}">required</c:if>
                      <c:if test="${not empty errors[name]}">aria-invalid="true"</c:if> <c:if test="${not empty describedBy}">aria-describedby="${describedBy}"</c:if>>
<c:out value="${form[name]}"/></textarea>
        </c:when>
        <c:otherwise>
            <input type="${empty type ? 'text' : type}" id="${name}" name="${name}" value="<c:out value='${form[name]}'/>"
                   <c:if test="${not empty maxlength}">maxlength="${maxlength}"</c:if> <c:if test="${not empty min}">min="${min}"</c:if>
                   <c:if test="${not empty inputmode}">inputmode="${inputmode}"</c:if> <c:if test="${not empty autocomplete}">autocomplete="${autocomplete}"</c:if>
                   <c:if test="${required}">required</c:if>
                   <c:if test="${not empty errors[name]}">aria-invalid="true"</c:if> <c:if test="${not empty describedBy}">aria-describedby="${describedBy}"</c:if>>
        </c:otherwise>
    </c:choose>
    <c:if test="${not empty hint}"><p class="form__hint" id="${name}-hint"><fmt:message key="${hint}"/></p></c:if>
    <c:if test="${not empty errors[name]}"><p class="form__error" id="${name}-error"><fmt:message key="${errors[name]}"/></p></c:if>
</div>
