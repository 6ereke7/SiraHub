<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%-- Reports: the company's applications by status, by month and by vacancy, and its interviews.
     The vacancy table can be downloaded as a CSV file (/hr/reports/csv). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<fmt:message key="work.nav.reports" var="pageTitle"/>
<c:set var="pageCss" value="employer.css"/>
<c:set var="workNav" value="reports"/>
<c:set var="languagePath" value="/hr/reports"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>

<div class="container area wd-report">
    <div class="area__head">
        <div>
            <h1><fmt:message key="work.nav.reports"/></h1>
            <p class="area__intro"><fmt:message key="work.reports.intro"/></p>
        </div>
        <div class="area__actions"><a class="btn btn--line" href="${ctx}/hr/reports/csv" download><fmt:message key="work.reports.csv"/></a></div>
    </div>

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
            <c:when test="${empty report}"><p class="area__intro"><fmt:message key="employer.empty"/></p></c:when>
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
                            <c:forEach var="r" items="${report}">
                                <tr>
                                    <th scope="row"><a href="${ctx}/hr/job?id=${r.jobId()}"><c:out value="${r.title()}"/></a></th>
                                    <td><fmt:message key="state.${r.state()}"/></td>
                                    <td><c:choose><c:when test="${r.total() gt 0}"><a href="${ctx}/hr/applications?job=${r.jobId()}">${r.total()}</a></c:when><c:otherwise>0</c:otherwise></c:choose></td>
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
