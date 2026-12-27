<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- The HR Manager accounts of the company, and the form for a new one (FR-22). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="hrm.title" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="languagePath" value="/employer/hr-managers"/>
<c:set var="workNav" value="hrmanagers"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area area--form">
    <p class="area__back"><a href="${ctx}/employer"><fmt:message key="hrm.back"/></a></p>
    <h1><fmt:message key="hrm.title"/></h1>
    <p class="area__intro"><fmt:message key="hrm.intro"/></p>
    <c:choose>
        <c:when test="${not empty formError}"><div class="alert alert--error" role="alert"><fmt:message key="${formError}"/></div></c:when>
        <c:when test="${param.notice eq 'invited' or param.notice eq 'activated' or param.notice eq 'deactivated'}"><div class="alert alert--success" role="status"><fmt:message key="hrm.notice.${param.notice}"/></div></c:when>
        <c:when test="${param.notice eq 'link' and not empty inviteLink}">
            <div class="alert alert--success" role="status">
                <p><fmt:message key="hrm.notice.link"><fmt:param value="${inviteHours}"/></fmt:message></p>
                <p><label for="invite-link"><fmt:message key="hrm.link.label"/></label><br>
                    <input id="invite-link" type="text" readonly value="<c:out value='${inviteLink}'/>" style="width:100%;font:inherit;padding:.4rem;margin-top:.3rem" onfocus="this.select()"></p>
            </div>
        </c:when>
        <c:when test="${param.notice eq 'link'}"><div class="alert alert--success" role="status"><fmt:message key="hrm.notice.link.gone"/></div></c:when>
        <c:when test="${param.notice eq 'unchanged'}"><div class="alert alert--error" role="alert"><fmt:message key="hrm.notice.unchanged"/></div></c:when>
    </c:choose>
    <c:if test="${company.suspended}"><div class="alert alert--error" role="status"><fmt:message key="hrm.suspended"/></div></c:if>

    <section class="area__panel" aria-labelledby="managers-heading">
        <h2 id="managers-heading"><fmt:message key="${empty managers ? 'hrm.none' : 'hrm.accounts'}"/></h2>
        <c:if test="${not empty managers}">
            <ul class="vacancies">
                <c:forEach var="manager" items="${managers}">
                    <li>
                        <h3><c:out value="${manager.fullName}"/></h3>
                        <c:choose>
                            <c:when test="${manager.invited and manager.accountStatus eq 'ACTIVE'}">
                                <p class="state state--PENDING_APPROVAL"><fmt:message key="${manager.inviteOpen ? 'hrm.status.INVITED' : 'hrm.status.EXPIRED'}"/></p>
                            </c:when>
                            <c:otherwise>
                                <p class="state state--${manager.accountStatus eq 'ACTIVE' ? 'OPEN' : manager.accountStatus eq 'BLOCKED' ? 'REJECTED' : 'CLOSED'}"><fmt:message key="hrm.status.${manager.accountStatus}"/></p>
                            </c:otherwise>
                        </c:choose>
                        <p class="vacancies__dates"><span><c:out value="${manager.email}"/></span></p>
                        <c:if test="${manager.invited and manager.accountStatus eq 'ACTIVE' and not company.suspended}">
                            <form method="post" action="${ctx}/employer/hr-managers/invite">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="id" value="${manager.userId}">
                                <button type="submit" class="btn btn--line"><fmt:message key="hrm.resend"/><span class="visually-hidden">: <c:out value="${manager.fullName}"/></span></button>
                            </form>
                        </c:if>
                        <c:if test="${manager.accountStatus eq 'ACTIVE' or (manager.accountStatus eq 'INACTIVE' and not company.suspended)}">
                            <form method="post" action="${ctx}/employer/hr-managers/status">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="id" value="${manager.userId}">
                                <input type="hidden" name="status" value="${manager.accountStatus eq 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}">
                                <button type="submit" class="btn btn--line"><fmt:message key="${manager.accountStatus eq 'ACTIVE' ? 'hrm.deactivate' : 'hrm.activate'}"/><span class="visually-hidden">: <c:out value="${manager.fullName}"/></span></button>
                            </form>
                        </c:if>
                    </li>
                </c:forEach>
            </ul>
        </c:if>
    </section>

    <c:if test="${not company.suspended}">
        <section class="area__panel" aria-labelledby="new-heading">
            <h2 id="new-heading"><fmt:message key="hrm.new"/></h2>
            <p class="area__intro"><fmt:message key="hrm.new.text"><fmt:param value="${inviteHours}"/></fmt:message></p>
            <form method="post" action="${ctx}/employer/hr-managers" class="area__form" novalidate>
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <s:field name="fullName" label="register.fullName" maxlength="100" autocomplete="off" required="true"/>
                <s:field name="email" label="register.email" type="email" maxlength="100" hint="hrm.email.hint" autocomplete="off" required="true"/>
                <button type="submit" class="btn btn--primary"><fmt:message key="hrm.create"/></button>
            </form>
        </section>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
