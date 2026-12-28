<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- The Admin's reports on all companies (FR-48): vacancies by state, applications by status (with the hiring
     decisions), interviews and a table of companies, filterable by a date range. ReportServlet sets the figures,
     from, to, ranged, rangeError and csvQuery. The company table can be downloaded as a CSV file. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="admin.reports.title" var="pageTitle"/>
<c:set var="pageCss" value="admin-tools.css"/>
<c:set var="languagePath" value="/admin/reports${csvQuery}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container area">
    <p class="area__back"><a href="${ctx}/admin"><fmt:message key="approval.back.admin"/></a></p>
    <div class="area__head">
        <div>
            <h1><fmt:message key="admin.reports.title"/></h1>
            <p class="area__intro"><fmt:message key="admin.reports.intro"/></p>
        </div>
        <div class="area__actions"><a class="btn btn--line" href="${ctx}/admin/reports/csv${csvQuery}" download><fmt:message key="admin.reports.csv"/></a></div>
    </div>

    <section class="area__panel" aria-labelledby="range-heading">
        <h2 id="range-heading"><fmt:message key="report.range"/></h2>
        <c:if test="${not empty rangeError}"><div class="alert alert--error" role="alert"><fmt:message key="${rangeError}"/></div></c:if>
        <form method="get" action="${ctx}/admin/reports" class="area__form">
            <div class="form__pair">
                <div class="form__field">
                    <label for="from"><fmt:message key="report.from"/></label>
                    <input type="date" id="from" name="from" value="<c:out value='${from}'/>" min="2000-01-01" max="2100-12-31">
                </div>
                <div class="form__field">
                    <label for="to"><fmt:message key="report.to"/></label>
                    <input type="date" id="to" name="to" value="<c:out value='${to}'/>" min="2000-01-01" max="2100-12-31">
                </div>
            </div>
            <div class="area__actions">
                <button type="submit" class="btn btn--primary"><fmt:message key="admin.show"/></button>
                <c:if test="${ranged or not empty rangeError}"><a class="btn btn--line" href="${ctx}/admin/reports"><fmt:message key="report.allTime"/></a></c:if>
            </div>
        </form>
        <p class="area__intro"><fmt:message key="${ranged ? 'report.range.on' : 'report.range.off'}"/></p>
    </section>

    <section class="area__panel" aria-labelledby="states-heading">
        <h2 id="states-heading"><fmt:message key="report.vacancyStates"/></h2>
        <dl class="counts">
            <c:forEach var="entry" items="${vacancyStates}">
                <div><dt><fmt:message key="state.${entry.key}"/></dt><dd>${entry.value}</dd></div>
            </c:forEach>
        </dl>
    </section>

    <section class="area__panel" aria-labelledby="status-heading">
        <h2 id="status-heading"><fmt:message key="work.reports.status"/></h2>
        <dl class="counts">
            <c:forEach var="entry" items="${byStatus}">
                <div><dt><fmt:message key="application.status.${entry.key}"/></dt><dd>${entry.value}</dd></div>
            </c:forEach>
        </dl>
    </section>

    <section class="area__panel" aria-labelledby="interviews-heading">
        <h2 id="interviews-heading"><fmt:message key="work.nav.interviews"/></h2>
        <dl class="counts">
            <div><dt><fmt:message key="interview.status.SCHEDULED"/></dt><dd>${interviews.scheduled()}</dd></div>
            <div><dt><fmt:message key="interview.status.COMPLETED"/></dt><dd>${interviews.completed()}</dd></div>
            <div><dt><fmt:message key="interview.status.CANCELLED"/></dt><dd>${interviews.cancelled()}</dd></div>
            <div><dt><fmt:message key="work.reports.score"/></dt><dd>${empty interviews.averageScore() ? '–' : interviews.averageScore()}</dd></div>
        </dl>
    </section>

    <section class="area__panel">
        <h2 id="company-heading"><fmt:message key="admin.reports.companies"/></h2>
        <c:choose>
            <c:when test="${empty companies}"><p class="area__intro"><fmt:message key="admin.none"/></p></c:when>
            <c:otherwise>
                <div class="report-table" role="region" aria-labelledby="company-heading" tabindex="0">
                    <table>
                        <thead><tr>
                            <th scope="col"><fmt:message key="report.company"/></th>
                            <th scope="col"><fmt:message key="report.companyState"/></th>
                            <th scope="col"><fmt:message key="report.vacancies"/></th>
                            <th scope="col"><fmt:message key="report.applications"/></th>
                            <th scope="col"><fmt:message key="work.nav.interviews"/></th>
                            <th scope="col"><fmt:message key="application.status.SELECTED"/></th>
                        </tr></thead>
                        <tbody>
                            <c:forEach var="r" items="${companies}">
                                <tr>
                                    <th scope="row"><a href="${ctx}/admin/company?id=${r.companyId()}"><c:out value="${r.name()}"/></a></th>
                                    <td><fmt:message key="admin.company.${r.suspended() ? 'SUSPENDED' : 'ACTIVE'}"/></td>
                                    <td>${r.vacancies()}</td><td>${r.applications()}</td><td>${r.interviews()}</td><td>${r.selected()}</td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
