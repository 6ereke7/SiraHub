<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Reports of the HR Manager (/hr/reports) and the Employer (/employer/reports) on their own company (FR-48):
     vacancies by state, applications by status, by month and by vacancy, and interviews, filterable by a date range.
     ReportServlet sets reportBase, jobBase, applicationsPath and csvQuery. The vacancy table can be downloaded
     as a CSV file with the same range. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.reports" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="workNav" value="reports"/>
<c:set var="languagePath" value="${reportBase}${csvQuery}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area wd-report">
    <div class="area__head">
        <div>
            <h1><fmt:message key="work.nav.reports"/></h1>
            <p class="area__intro"><fmt:message key="work.reports.intro"/></p>
        </div>
        <div class="area__actions"><a class="btn btn--line" href="${ctx}${reportBase}/csv${csvQuery}" download><fmt:message key="work.reports.csv"/></a></div>
    </div>

    <section class="area__panel" aria-labelledby="range-heading">
        <h2 id="range-heading"><fmt:message key="report.range"/></h2>
        <c:if test="${not empty rangeError}"><div class="alert alert--error" role="alert"><fmt:message key="${rangeError}"/></div></c:if>
        <form method="get" action="${ctx}${reportBase}" class="area__form report-range">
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
                <c:if test="${ranged or not empty rangeError}"><a class="btn btn--line" href="${ctx}${reportBase}"><fmt:message key="report.allTime"/></a></c:if>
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

    <div class="wd-report__pair">
        <section class="area__panel" aria-labelledby="months-heading">
            <h2 id="months-heading"><fmt:message key="work.reports.months"/></h2>
            <ul class="wd-bars">
                <c:forEach var="m" items="${months}">
                    <li><span class="wd-bars__value">${m.count()}</span>
                        <span class="wd-bars__bar" style="height: ${m.height()}%"></span>
                        <span class="wd-bars__label"><fmt:message key="month.${m.month()}"/></span></li>
                </c:forEach>
            </ul>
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
    </div>

    <section class="area__panel">
        <h2 id="vacancy-heading"><fmt:message key="work.reports.vacancies"/></h2>
        <c:choose>
            <c:when test="${empty vacancies}"><p class="area__intro"><fmt:message key="employer.empty"/></p></c:when>
            <c:otherwise>
                <div class="wd-table" role="region" aria-labelledby="vacancy-heading" tabindex="0">
                    <table>
                        <thead><tr>
                            <th scope="col"><fmt:message key="report.vacancy"/></th>
                            <th scope="col"><fmt:message key="report.state"/></th>
                            <th scope="col"><fmt:message key="report.total"/></th>
                            <th scope="col"><fmt:message key="application.status.SUBMITTED"/></th>
                            <th scope="col"><fmt:message key="application.status.SHORTLISTED"/></th>
                            <th scope="col"><fmt:message key="application.status.INTERVIEW_SCHEDULED"/></th>
                            <th scope="col"><fmt:message key="application.status.SELECTED"/></th>
                            <th scope="col"><fmt:message key="application.status.REJECTED"/></th>
                            <th scope="col"><fmt:message key="application.status.ON_HOLD"/></th>
                            <th scope="col"><fmt:message key="application.status.WITHDRAWN"/></th>
                        </tr></thead>
                        <tbody>
                            <c:forEach var="r" items="${vacancies}">
                                <tr>
                                    <th scope="row"><a href="${ctx}${jobBase}?id=${r.jobId()}"><c:out value="${r.title()}"/></a></th>
                                    <td><fmt:message key="state.${r.state()}"/></td>
                                    <td><c:choose><c:when test="${r.total() gt 0}"><a href="${ctx}${applicationsPath}?job=${r.jobId()}">${r.total()}</a></c:when><c:otherwise>0</c:otherwise></c:choose></td>
                                    <td>${r.submitted()}</td><td>${r.shortlisted()}</td><td>${r.interview()}</td>
                                    <td>${r.selected()}</td><td>${r.rejected()}</td><td>${r.onHold()}</td><td>${r.withdrawn()}</td>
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
