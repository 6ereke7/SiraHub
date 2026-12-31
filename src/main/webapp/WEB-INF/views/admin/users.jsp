<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- All accounts with search and filters (FR-38). The Admin activates, deactivates or blocks them (FR-39).
     Admin accounts have no buttons and the server refuses to change them. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.users.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/users${empty filterQuery ? '' : '?'.concat(filterQuery)}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <h1><fmt:message key="admin.users.title"/></h1>
    <p class="area__intro"><fmt:message key="admin.users.intro"/></p>
    <c:choose>
        <c:when test="${param.notice eq 'changed'}"><div class="alert alert--success" role="status"><fmt:message key="admin.users.changed"/></div></c:when>
        <c:when test="${param.notice eq 'unchanged'}"><div class="alert alert--error" role="alert"><fmt:message key="admin.users.unchanged"/></div></c:when>
    </c:choose>

    <section class="area__panel" aria-labelledby="filter-heading">
        <h2 id="filter-heading" class="visually-hidden"><fmt:message key="admin.filter"/></h2>
        <form method="get" action="${ctx}/admin/users" class="area__form" role="search">
            <div class="form__pair">
                <div class="form__field">
                    <label for="q"><fmt:message key="admin.users.search"/></label>
                    <input type="search" id="q" name="q" value="<c:out value='${q}'/>" maxlength="100">
                </div>
                <div class="form__field">
                    <label for="role"><fmt:message key="admin.users.role"/></label>
                    <select id="role" name="role">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="r" items="${roles}"><option value="${r}" <c:if test="${r eq roleFilter}">selected</c:if>><fmt:message key="role.${r}"/></option></c:forEach>
                    </select>
                </div>
                <div class="form__field">
                    <label for="status"><fmt:message key="admin.users.status"/></label>
                    <select id="status" name="status">
                        <option value=""><fmt:message key="admin.all"/></option>
                        <c:forEach var="s" items="${statuses}"><option value="${s}" <c:if test="${s eq statusFilter}">selected</c:if>><fmt:message key="admin.status.${s}"/></option></c:forEach>
                    </select>
                </div>
            </div>
            <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
        </form>
    </section>

    <section class="area__panel" aria-labelledby="users-heading">
        <h2 id="users-heading"><fmt:message key="admin.users.count"><fmt:param value="${users.total}"/></fmt:message></h2>
        <c:if test="${users.total eq 0}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:if>
        <c:if test="${users.total gt 0}">
            <ul class="vacancies">
                <c:forEach var="u" items="${users.items}">
                    <li>
                        <h3><a href="${ctx}/admin/user?id=${u.userId}"><c:out value="${u.fullName}"/></a></h3>
                        <p class="state state--${u.status eq 'ACTIVE' ? (u.invited ? 'PENDING_APPROVAL' : 'OPEN') : u.status eq 'BLOCKED' ? 'REJECTED' : 'CLOSED'}"><fmt:message key="${u.invited and u.status eq 'ACTIVE' ? 'admin.status.INVITED' : 'admin.status.'.concat(u.status)}"/></p>
                        <p class="vacancies__dates">
                            <span><c:out value="${u.email}"/></span>
                            <span><fmt:message key="admin.role.${u.role}"/><c:if test="${not empty u.companyName}">: <c:out value="${u.companyName}"/></c:if></span>
                            <span><fmt:message key="admin.joined"/> ${u.joinedOn.dayOfMonth} <fmt:message key="month.${u.joinedOn.monthValue}"/> ${u.joinedOn.year}</span>
                        </p>
                        <c:if test="${not u.admin}">
                            <div class="area__actions">
                                <c:forEach var="to" items="${['ACTIVE', 'INACTIVE', 'BLOCKED']}">
                                    <c:if test="${to ne u.status}">
                                        <form method="post" action="${ctx}/admin/users/status">
                                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="id" value="${u.userId}">
                                            <input type="hidden" name="from" value="${u.status}">
                                            <input type="hidden" name="to" value="${to}">
                                            <input type="hidden" name="q" value="<c:out value='${q}'/>">
                                            <input type="hidden" name="role" value="${roleFilter}">
                                            <input type="hidden" name="status" value="${statusFilter}">
                                            <input type="hidden" name="page" value="${users.page}">
                                            <button type="submit" class="btn ${to eq 'BLOCKED' ? 'btn--danger' : 'btn--line'}"><fmt:message key="admin.users.to.${to}"/><span class="visually-hidden">: <c:out value="${u.fullName}"/></span></button>
                                        </form>
                                    </c:if>
                                </c:forEach>
                            </div>
                        </c:if>
                    </li>
                </c:forEach>
            </ul>
            <c:if test="${users.pageCount gt 1}">
                <fmt:message key="jobs.pages" var="pagesLabel"/>
                <c:url var="prev" value="/admin/users"><c:param name="q" value="${q}"/><c:param name="role" value="${roleFilter}"/><c:param name="status" value="${statusFilter}"/><c:param name="page" value="${users.page - 1}"/></c:url>
                <c:url var="next" value="/admin/users"><c:param name="q" value="${q}"/><c:param name="role" value="${roleFilter}"/><c:param name="status" value="${statusFilter}"/><c:param name="page" value="${users.page + 1}"/></c:url>
                <nav class="pages" aria-label="${pagesLabel}">
                    <c:if test="${users.page gt 1}"><a class="btn btn--line" href="${prev}" rel="prev"><fmt:message key="jobs.previous"/></a></c:if>
                    <span><fmt:message key="jobs.page"><fmt:param value="${users.page}"/><fmt:param value="${users.pageCount}"/></fmt:message></span>
                    <c:if test="${users.page lt users.pageCount}"><a class="btn btn--line" href="${next}" rel="next"><fmt:message key="jobs.next"/></a></c:if>
                </nav>
            </c:if>
        </c:if>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
