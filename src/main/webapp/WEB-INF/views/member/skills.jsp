<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The own skills: add some, or remove one. Only the owner reaches this page. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="pf.skills.edit" var="pageTitle"/>
<c:set var="pageCss" value="profile.css"/>
<c:set var="sideActive" value="profile"/>
<c:set var="formPath" value="/seeker/me/skills"/>
<c:set var="languagePath" value="${formPath}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="pf-form area area--form">
    <p class="area__back"><a href="${ctx}/seeker/me"><fmt:message key="member.back"/></a></p>
    <h1><c:out value="${pageTitle}"/></h1>

    <section class="area__panel" aria-labelledby="form-heading">
        <h2 id="form-heading"><fmt:message key="pf.add.skills"/></h2>
        <p class="area__intro"><fmt:message key="pf.skills.intro"/></p>
        <c:if test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:if>
        <form method="post" action="${ctx}${formPath}" class="area__form" novalidate>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <s:field name="skill" label="pf.skills.new" maxlength="2000" hint="pf.skills.hint" required="true"/>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="pf.skills.addButton"/></button>
                <a class="btn btn--line" href="${ctx}/seeker/me#skills"><fmt:message key="pf.done"/></a>
            </div>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="skills-heading">
        <h2 id="skills-heading"><fmt:message key="member.skills"/> (${skills.size()})</h2>
        <c:choose>
            <c:when test="${empty skills}"><p class="area__intro"><fmt:message key="pf.skills.empty"/></p></c:when>
            <c:otherwise>
                <ul class="pf-skill-list">
                    <c:forEach var="skill" items="${skills}">
                        <li>
                            <span><c:out value="${skill}"/></span>
                            <form method="post" action="${ctx}/seeker/me/skills/delete">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="name" value="<c:out value='${skill}'/>">
                                <button type="submit" class="pf-icon-btn" title="<fmt:message key='pf.skills.remove'/>"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="m6 6 12 12M18 6 6 18"/></svg><span class="visually-hidden"><fmt:message key="pf.skills.remove"/>: <c:out value="${skill}"/></span></button>
                            </form>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
