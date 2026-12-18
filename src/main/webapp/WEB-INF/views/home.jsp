<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${searching ? 'Find jobs' : 'Find work worth getting up for'}"/>
<c:set var="pageCss" value="home.css"/>
<c:set var="pageJs" value="home.js"/>
<c:set var="mainClass" value="home"/>
<c:set var="activeNav" value="${searching ? 'jobs' : 'home'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="hero ${searching ? 'hero--compact' : ''}">
    <div class="container hero__inner">
        <div class="hero__text">
            <c:choose>
                <c:when test="${searching}"><h1>Find jobs</h1></c:when>
                <c:otherwise>
                    <h1>Find work worth getting up for.</h1>
                    <p>SiraHub brings job seekers, employers and HR teams together in one place. Search every open vacancy now. You don't need an account to look.</p>
                </c:otherwise>
            </c:choose>
        </div>
        <c:if test="${not searching}">
            <%-- The letters of "sira", with a photo of Addis Ababa behind them. --%>
            <figure class="hero__sira">
                <svg viewBox="0 0 1619 714" role="img" aria-label="The Amharic word sira, filled with a photo of Addis Ababa at dusk">
                    <clipPath id="sira-letters"><path transform="translate(0 -86)" d="M0 800 205 368 357 442 195 800ZM350 569Q271 569 224 539Q176 509 155 456Q134 404 134 339V86H314V331Q314 366 328 389Q342 412 373 412Q394 412 408 402Q421 391 428 372Q435 354 435 330V86H615V242Q615 281 628 306Q640 331 678 331Q701 331 714 319Q726 307 731 286Q736 266 736 243V86H916V250Q916 298 904 340Q891 383 866 415Q840 447 800 465Q759 483 702 483Q653 483 613 466Q573 449 555 425Q543 462 517 495Q491 528 450 548Q409 569 350 569Z M1216 800V680H1223Q1227 622 1248 580Q1270 537 1305 510Q1340 482 1386 468Q1432 455 1485 455H1570L1619 651H1587Q1553 651 1524 635Q1495 619 1478 575Q1435 582 1411 610Q1387 638 1378 686Q1369 733 1369 800ZM1216 800Q1086 800 1021 747Q956 694 956 592Q956 550 967 516Q978 483 998 456Q1017 429 1042 406Q1067 383 1095 361Q1134 331 1158 304Q1183 276 1196 246Q1208 215 1213 176Q1218 138 1218 86H1402Q1402 163 1388 226Q1375 290 1342 343Q1308 396 1247 443Q1205 475 1180 498Q1155 522 1144 545Q1133 568 1133 601Q1133 627 1143 645Q1153 663 1172 672Q1191 680 1216 680Z"/></clipPath>
                    <g clip-path="url(#sira-letters)"><image href="${ctx}/assets/img/addis-dusk.webp" width="1619" height="714" preserveAspectRatio="xMidYMid slice"/></g>
                </svg>
                <figcaption><span lang="am">ሥራ</span>, <i>sira</i>: the Amharic word for work</figcaption>
            </figure>
        </c:if>
        <div class="hero__search">
            <form class="search" action="${ctx}/#jobs" method="get" role="search">
                <label class="search__field">
                    <span>What</span>
                    <input type="search" name="q" maxlength="100" placeholder="Job title or company" value="<c:out value='${q}'/>">
                </label>
                <label class="search__field">
                    <span>Where</span>
                    <input type="search" name="location" maxlength="100" placeholder="City or region" value="<c:out value='${location}'/>">
                </label>
                <c:if test="${not empty selectedCategory}"><input type="hidden" name="category" value="${selectedCategory.categoryId}"></c:if>
                <button class="btn btn--accent" type="submit"><svg class="icon" aria-hidden="true"><use href="${icons}#search"/></svg>Search jobs</button>
            </form>
            <c:if test="${not searching and openJobs gt 0}">
                <p class="hero__open"><strong>${openJobs}</strong> ${openJobs eq 1 ? 'job is' : 'jobs are'} open right now. <a href="${ctx}/?q=#jobs">See ${openJobs eq 1 ? 'it' : 'them all'}</a></p>
            </c:if>
        </div>
    </div>
</section>

<section class="band band--jobs" id="jobs" aria-labelledby="jobs-heading">
    <div class="container">
        <div class="section-head">
            <h2 id="jobs-heading">${searching ? 'Open jobs' : 'Featured jobs'}</h2>
            <c:choose>
                <c:when test="${searching}"><a class="more" href="${ctx}/#jobs">Clear search</a></c:when>
                <c:when test="${not empty featuredJobs}"><a class="more" href="${ctx}/?q=#jobs">View all jobs <svg class="icon" aria-hidden="true"><use href="${icons}#arrow"/></svg></a></c:when>
            </c:choose>
        </div>
        <c:choose>
            <c:when test="${jobsUnavailable}">
                <p class="notice" role="status">Jobs can't be shown right now. Please try again later.</p>
            </c:when>
            <c:when test="${searching}">
                <p class="results-summary" role="status">
                    <strong>${results.total}</strong> open ${results.total eq 1 ? 'job' : 'jobs'}<c:if test="${not empty q}"> matching &ldquo;<c:out value="${q}"/>&rdquo;</c:if><c:if test="${not empty location}"> in &ldquo;<c:out value="${location}"/>&rdquo;</c:if><c:if test="${not empty selectedCategory}"> under <c:out value="${selectedCategory.name}"/></c:if>
                </p>
                <c:choose>
                    <c:when test="${empty results.jobs}">
                        <p class="notice">No open jobs match your search. Try another word, location or category.</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="job-board">
                            <c:forEach var="job" items="${results.jobs}"><%@ include file="/WEB-INF/views/common/job-card.jspf" %></c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
                <c:if test="${results.pageCount gt 1}">
                    <nav class="pager" aria-label="Result pages">
                        <c:if test="${results.page gt 1}">
                            <c:url var="previousUrl" value="/"><c:param name="q" value="${q}"/><c:param name="location" value="${location}"/><c:param name="category" value="${selectedCategory.categoryId}"/><c:param name="page" value="${results.page - 1}"/></c:url>
                            <a href="<c:out value='${previousUrl}'/>#jobs" rel="prev">Previous</a>
                        </c:if>
                        <span>Page ${results.page} of ${results.pageCount}</span>
                        <c:if test="${results.page lt results.pageCount}">
                            <c:url var="nextUrl" value="/"><c:param name="q" value="${q}"/><c:param name="location" value="${location}"/><c:param name="category" value="${selectedCategory.categoryId}"/><c:param name="page" value="${results.page + 1}"/></c:url>
                            <a href="<c:out value='${nextUrl}'/>#jobs" rel="next">Next</a>
                        </c:if>
                    </nav>
                </c:if>
            </c:when>
            <c:when test="${empty featuredJobs}">
                <p class="notice">There are no open jobs yet. New jobs appear here once they are approved.</p>
            </c:when>
            <c:otherwise>
                <ul class="job-board">
                    <c:forEach var="job" items="${featuredJobs}"><%@ include file="/WEB-INF/views/common/job-card.jspf" %></c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<c:if test="${not empty categories}">
    <section class="band band--categories" aria-labelledby="categories-heading">
        <div class="container">
            <div class="section-head"><h2 id="categories-heading">Browse by category</h2></div>
            <ul class="category-index">
            <c:forEach var="category" items="${categories}">
                <c:choose>
                    <c:when test="${category.name eq 'Information Technology'}"><c:set var="icon" value="laptop"/></c:when>
                    <c:when test="${category.name eq 'Engineering'}"><c:set var="icon" value="gear"/></c:when>
                    <c:when test="${category.name eq 'Healthcare'}"><c:set var="icon" value="health"/></c:when>
                    <c:when test="${category.name eq 'Education'}"><c:set var="icon" value="education"/></c:when>
                    <c:when test="${category.name eq 'Finance and Accounting'}"><c:set var="icon" value="chart"/></c:when>
                    <c:when test="${category.name eq 'Sales and Marketing'}"><c:set var="icon" value="megaphone"/></c:when>
                    <c:when test="${category.name eq 'Administration'}"><c:set var="icon" value="clipboard"/></c:when>
                    <c:when test="${category.name eq 'Hospitality and Tourism'}"><c:set var="icon" value="bed"/></c:when>
                    <c:when test="${category.name eq 'Agriculture'}"><c:set var="icon" value="leaf"/></c:when>
                    <c:when test="${category.name eq 'Construction'}"><c:set var="icon" value="building"/></c:when>
                    <%-- Categories the Admin adds later (FR-43) --%>
                    <c:otherwise><c:set var="icon" value="briefcase"/></c:otherwise>
                </c:choose>
                <li><a class="${category.openJobs gt 0 ? 'has-jobs' : ''}" href="${ctx}/?category=${category.categoryId}#jobs" <c:if test="${category.categoryId eq selectedCategory.categoryId}">aria-current="true"</c:if>>
                    <svg class="icon" aria-hidden="true"><use href="${icons}#${icon}"/></svg>
                    <span><c:out value="${category.name}"/></span>
                    <small>${category.openJobs} open</small>
                </a></li>
            </c:forEach>
                <li><a class="category-index__all" href="${ctx}/?q=#jobs">
                    <svg class="icon" aria-hidden="true"><use href="${icons}#search"/></svg>
                    <span>All categories</span>
                    <small>${openJobs} open</small>
                </a></li>
            </ul>
        </div>
    </section>
</c:if>

<c:if test="${not searching}">
<section class="band band--process" id="about" aria-labelledby="how-heading">
    <div class="container">
        <div class="section-head">
            <h2 id="how-heading">How it works</h2>
            <p>One hire, seen from three chairs. Pick yours.</p>
        </div>
        <div class="roles">
            <section class="role" id="role-seeker" aria-labelledby="role-seeker-name">
                <h3 id="role-seeker-name">For job seekers</h3>
                <ol class="track">
                    <li class="is-live"><span class="tag">Works today</span><h4>Create your account</h4><p>A name, an email address and a password. That is all it takes.</p></li>
                    <li class="is-live"><span class="tag">Works today</span><h4>Search for jobs</h4><p>By title, company, place or category, with the deadline on every listing.</p></li>
                    <li><span class="tag">Soon</span><h4>Apply with your CV</h4><p>Send your CV and a cover letter. One application for each vacancy.</p></li>
                    <li><span class="tag">Soon</span><h4>Track every step</h4><p>Submitted, shortlisted, interview, decision. You see where you stand.</p></li>
                </ol>
            </section>
            <section class="role" id="role-employer" aria-labelledby="role-employer-name">
                <h3 id="role-employer-name">For employers</h3>
                <ol class="track">
                    <li><span class="tag">Soon</span><h4>Register your company</h4><p>Tell candidates who you are, what you do and where you work.</p></li>
                    <li><span class="tag">Soon</span><h4>Post a vacancy</h4><p>Add the role, the salary range and the closing date.</p></li>
                    <li><span class="tag">Soon</span><h4>Get it approved</h4><p>An administrator checks each vacancy before the public sees it.</p></li>
                    <li><span class="tag">Soon</span><h4>Bring in your HR team</h4><p>Create accounts for your HR managers and follow the applications.</p></li>
                </ol>
            </section>
            <section class="role" id="role-hr" aria-labelledby="role-hr-name">
                <h3 id="role-hr-name">For HR managers</h3>
                <ol class="track">
                    <li><span class="tag">Soon</span><h4>Review applicants</h4><p>Read each applicant's profile, CV and cover letter.</p></li>
                    <li><span class="tag">Soon</span><h4>Shortlist</h4><p>Move the right people forward and let the others know.</p></li>
                    <li><span class="tag">Soon</span><h4>Schedule interviews</h4><p>Online, in person or by phone. The candidate sees the time and place.</p></li>
                    <li><span class="tag">Soon</span><h4>Record the decision</h4><p>Score the interview, then select, reject or put on hold.</p></li>
                </ol>
            </section>
        </div>
    </div>
</section>

<section class="band band--benefits" aria-labelledby="benefits-heading">
    <div class="container benefits">
        <h2 id="benefits-heading">Less guessing on both sides of the desk.</h2>
        <dl>
            <div><dt>Nothing expired</dt><dd>A job leaves the list when its deadline passes, so what you see is what you can still get.</dd></div>
            <div><dt>The facts come first</dt><dd>Place, contract type and closing date are on every listing. So is the salary, when the employer shares it.</dd></div>
            <div><dt>Approved before it is public</dt><dd>New vacancies wait for an administrator. Only approved ones reach job seekers.</dd></div>
            <div><dt>Private to your company <span class="soon">Soon</span></dt><dd>HR managers will see applications to their own company's vacancies, and nobody else's.</dd></div>
        </dl>
    </div>
</section>

<section class="band band--employers" id="employers" aria-labelledby="employers-heading">
    <div class="container employers">
        <div>
            <h2 id="employers-heading">Hiring? Put your vacancy in front of people who are looking.</h2>
            <p>Company profiles, vacancy posting and HR accounts are being built now.</p>
            <%-- Becomes a link when employer registration and posting (FR-20, FR-23) are built. --%>
            <p class="employers__action">Post a vacancy <span class="soon">Coming soon</span></p>
        </div>
    </div>
    <div class="employers__weave" aria-hidden="true"></div>
</section>

<section class="band band--questions" aria-labelledby="questions-heading">
    <div class="container questions">
        <h2 id="questions-heading">Before you start</h2>
        <div>
            <details><summary>Do I need an account to search for jobs?</summary><p>No. Every open vacancy is public. You will need a Job Seeker account to apply.</p></details>
            <details><summary>Can I apply online yet?</summary><p>Not yet. Login and online applications are still being built. You can already create your account.</p></details>
            <details><summary>Why has a job disappeared?</summary><p>Its deadline has passed or the vacancy was closed. Only jobs that are still open are listed.</p></details>
            <details><summary>I'm an employer. Can I register?</summary><p>Not yet. Today you can register as a Job Seeker only. Employer registration is coming.</p></details>
        </div>
    </div>
</section>

<section class="closing" aria-labelledby="closing-heading">
    <div class="container">
        <h2 id="closing-heading">Your next job is somewhere in this city. Or the next one.</h2>
        <p>Create your account today, so you're ready when applications open.</p>
        <p class="closing__actions"><a class="btn btn--accent" href="${ctx}/register">Create your account</a> <a class="btn btn--ghost" href="${ctx}/?q=#jobs">Browse jobs</a></p>
    </div>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
