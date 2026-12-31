<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- A new event, or the organiser's changes (EventServlet): "event" (null for a new one), "form", "errors".
     Online events need a link (https://...), events in person a place. The banner is a JPEG or PNG photo. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="isNew" value="${empty event}"/>
<fmt:message key="${isNew ? 'events.new.title' : 'events.edit.title'}" var="pageTitle"/>
<c:set var="pageCss" value="community.css"/>
<c:set var="pageJs" value="dashboard.js"/>
<c:set var="sideActive" value="events"/>
<c:set var="languagePath" value="${isNew ? '/events/new' : '/events/edit?id='.concat(event.eventId)}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="dash dash--two">
    <%@ include file="/WEB-INF/views/common/member-nav.jspf" %>

    <div class="dash__main">
        <section class="dash__card cm cm-form" aria-labelledby="form-heading">
            <div class="cm__bar">
                <a class="cm__back" href="${ctx}${isNew ? '/events' : '/events/view?id='.concat(event.eventId)}"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M19.5 12h-15M10.5 6l-6 6 6 6"/></svg><span class="visually-hidden"><fmt:message key="events.title"/></span></a>
                <h1 id="form-heading">${pageTitle}</h1>
            </div>
            <c:if test="${not empty formError}"><div class="alert alert--error cm__notice" role="alert"><fmt:message key="${formError}"/></div></c:if>
            <form method="post" action="${ctx}/events/${isNew ? 'create' : 'update'}" enctype="multipart/form-data" class="cm-form__fields" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <c:if test="${not isNew}"><input type="hidden" name="id" value="${event.eventId}"></c:if>

                <div class="cm-form__field">
                    <label for="e-banner"><fmt:message key="events.field.banner"/> <span class="cm-form__optional"><fmt:message key="groups.field.optional"/></span></label>
                    <p class="cm__hint" id="e-banner-hint"><fmt:message key="events.field.banner.hint"/></p>
                    <input type="file" id="e-banner" name="banner" accept="image/jpeg,image/png" aria-describedby="e-banner-hint<c:if test='${not empty errors.banner}'> e-banner-error</c:if>">
                    <c:if test="${not empty errors.banner}"><p class="field-error" id="e-banner-error"><fmt:message key="${errors.banner}"/></p></c:if>
                    <c:if test="${not isNew and event.banner}">
                        <label class="cm-form__check"><input type="checkbox" name="removeBanner" value="1"> <fmt:message key="events.field.banner.remove"/></label>
                    </c:if>
                </div>
                <div class="cm-form__field">
                    <label for="e-title"><fmt:message key="events.field.title"/></label>
                    <input type="text" id="e-title" name="title" maxlength="150" required value="<c:out value='${form.title}'/>" <c:if test="${not empty errors.title}">aria-invalid="true" aria-describedby="e-title-error"</c:if>>
                    <c:if test="${not empty errors.title}"><p class="field-error" id="e-title-error"><fmt:message key="${errors.title}"/></p></c:if>
                </div>
                <fieldset class="cm-form__field cm-form__choices cm-form__choices--row">
                    <legend><fmt:message key="events.field.format"/></legend>
                    <c:forEach var="option" items="Online,In person">
                        <label class="cm-form__choice">
                            <input type="radio" name="format" value="${option}" <c:if test="${form.format eq option}">checked</c:if>>
                            <span><strong><fmt:message key="events.format.${option eq 'Online' ? 'Online' : 'InPerson'}"/></strong></span>
                        </label>
                    </c:forEach>
                    <c:if test="${not empty errors.format}"><p class="field-error"><fmt:message key="${errors.format}"/></p></c:if>
                </fieldset>
                <div class="cm-form__field">
                    <label for="e-link"><fmt:message key="events.field.link"/></label>
                    <p class="cm__hint" id="e-link-hint"><fmt:message key="events.field.link.hint"/></p>
                    <input type="url" id="e-link" name="onlineLink" maxlength="255" value="<c:out value='${form.onlineLink}'/>" placeholder="https://" aria-describedby="e-link-hint<c:if test='${not empty errors.onlineLink}'> e-link-error</c:if>" <c:if test="${not empty errors.onlineLink}">aria-invalid="true"</c:if>>
                    <c:if test="${not empty errors.onlineLink}"><p class="field-error" id="e-link-error"><fmt:message key="${errors.onlineLink}"/></p></c:if>
                </div>
                <div class="cm-form__field">
                    <label for="e-location"><fmt:message key="events.field.location"/></label>
                    <p class="cm__hint" id="e-location-hint"><fmt:message key="events.field.location.hint"/></p>
                    <input type="text" id="e-location" name="location" maxlength="200" value="<c:out value='${form.location}'/>" aria-describedby="e-location-hint<c:if test='${not empty errors.location}'> e-location-error</c:if>" <c:if test="${not empty errors.location}">aria-invalid="true"</c:if>>
                    <c:if test="${not empty errors.location}"><p class="field-error" id="e-location-error"><fmt:message key="${errors.location}"/></p></c:if>
                </div>
                <div class="cm-form__pair">
                    <div class="cm-form__field">
                        <label for="e-start"><fmt:message key="events.field.start"/></label>
                        <input type="datetime-local" id="e-start" name="startsAt" required value="<c:out value='${form.startsAt}'/>" <c:if test="${not empty errors.startsAt}">aria-invalid="true" aria-describedby="e-start-error"</c:if>>
                        <c:if test="${not empty errors.startsAt}"><p class="field-error" id="e-start-error"><fmt:message key="${errors.startsAt}"/></p></c:if>
                    </div>
                    <div class="cm-form__field">
                        <label for="e-end"><fmt:message key="events.field.end"/> <span class="cm-form__optional"><fmt:message key="groups.field.optional"/></span></label>
                        <input type="datetime-local" id="e-end" name="endsAt" value="<c:out value='${form.endsAt}'/>" <c:if test="${not empty errors.endsAt}">aria-invalid="true" aria-describedby="e-end-error"</c:if>>
                        <c:if test="${not empty errors.endsAt}"><p class="field-error" id="e-end-error"><fmt:message key="${errors.endsAt}"/></p></c:if>
                    </div>
                </div>
                <div class="cm-form__field">
                    <label for="e-description"><fmt:message key="events.field.description"/></label>
                    <textarea id="e-description" name="description" rows="6" maxlength="5000" required <c:if test="${not empty errors.description}">aria-invalid="true" aria-describedby="e-description-error"</c:if>><c:out value="${form.description}"/></textarea>
                    <c:if test="${not empty errors.description}"><p class="field-error" id="e-description-error"><fmt:message key="${errors.description}"/></p></c:if>
                </div>
                <div class="cm-form__buttons">
                    <a class="btn btn--line" href="${ctx}${isNew ? '/events' : '/events/view?id='.concat(event.eventId)}"><fmt:message key="groups.cancel"/></a>
                    <button type="submit" class="btn btn--primary"><fmt:message key="${isNew ? 'events.create.button' : 'groups.save'}"/></button>
                </div>
            </form>
        </section>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
