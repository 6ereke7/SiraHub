<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Search of the hr pages (common/work-search.jspf). --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="searchPath" value="/hr/search"/>
<c:set var="jobLink" value="/hr/job"/>
<c:set var="appLink" value="/hr/application"/>
<%@ include file="/WEB-INF/views/common/work-search.jspf" %>
