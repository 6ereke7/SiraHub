<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="s" tagdir="/WEB-INF/tags" %>
<%-- Messaging (Phase 3): the reader's conversations on the left, the open conversation on the right.
     On phones one of the two is shown: the list at /messages, the conversation at /messages/with.
     Set: conversations, thread (or null), contacts (for a new message), q, starting, sharePost. --%>
<fmt:setLocale value="${lang}"/>
<fmt:setBundle basename="i18n.messages"/>
<c:set var="other" value="${thread.member}"/>
<c:choose>
    <c:when test="${not empty thread}"><fmt:message key="msg.with" var="pageTitle"><fmt:param value="${other.fullName}"/></fmt:message></c:when>
    <c:otherwise><fmt:message key="msg.title" var="pageTitle"/></c:otherwise>
</c:choose>
<c:set var="pageCss" value="messages.css"/>
<c:set var="pageJs" value="messages.js"/>
<c:set var="sideActive" value="messages"/>
<c:set var="languagePath" value="${not empty thread ? '/messages/with?id='.concat(other.userId) : '/messages'}"/>
<%@ include file="/WEB-INF/views/common/app-header.jspf" %>
<c:set var="shareSuffix" value="${not empty sharePost ? '&share='.concat(sharePost) : ''}"/>

<div class="chat${not empty thread ? ' chat--open' : ''}">
    <section class="chat__list" aria-labelledby="chat-list-heading">
        <div class="chat__list-top">
            <%-- With a conversation open the page's main heading is in the conversation, because phones show only that. --%>
            <c:choose>
                <c:when test="${empty thread}"><h1 id="chat-list-heading" class="chat__heading"><fmt:message key="msg.title"/></h1></c:when>
                <c:otherwise><h2 id="chat-list-heading" class="chat__heading"><fmt:message key="msg.title"/></h2></c:otherwise>
            </c:choose>
            <a class="btn btn--primary chat__new" href="${ctx}/messages?new=1${shareSuffix}">
                <svg aria-hidden="true" viewBox="0 0 24 24"><path d="M12.5 4.5h-7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7"/><path d="M18.4 3.6a2 2 0 0 1 2.9 2.9l-8.6 8.6-3.8 1 1-3.8z"/></svg>
                <fmt:message key="msg.new"/>
            </a>
            <form class="chat__search" role="search" method="get" action="${ctx}/messages">
                <label class="visually-hidden" for="chat-search"><fmt:message key="msg.search"/></label>
                <svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 5 5"/></svg>
                <input type="search" id="chat-search" name="q" value="<c:out value='${q}'/>" maxlength="100" placeholder="<fmt:message key='msg.search.placeholder'/>" autocomplete="off">
                <c:if test="${not empty sharePost}"><input type="hidden" name="share" value="${sharePost}"></c:if>
            </form>
        </div>
        <c:if test="${notice eq 'unread'}"><p class="alert alert--success chat__notice" role="status"><fmt:message key="msg.notice.unread"/></p></c:if>
        <c:if test="${tooLarge}"><p class="alert alert--error chat__notice" role="alert"><fmt:message key="error.message.file.size"/></p></c:if>
        <c:if test="${not empty sharePost}"><p class="chat__share-note" role="status"><fmt:message key="msg.share.choose"/></p></c:if>

        <c:choose>
            <c:when test="${starting or (empty conversations and empty q)}">
                <div class="chat__start">
                    <h2 class="chat__subheading"><fmt:message key="msg.start"/></h2>
                    <c:choose>
                        <c:when test="${empty contacts}">
                            <p class="chat__empty"><fmt:message key="msg.new.none"/></p>
                            <a class="btn btn--line" href="${ctx}/network"><fmt:message key="dash.network"/></a>
                        </c:when>
                        <c:otherwise>
                            <label class="visually-hidden" for="contact-filter"><fmt:message key="msg.start.filter"/></label>
                            <input class="chat__filter" type="search" id="contact-filter" data-filter=".msg__contacts li" placeholder="<fmt:message key='msg.start.filter'/>" hidden>
                            <ul class="msg__contacts">
                                <c:forEach var="person" items="${contacts}">
                                    <li data-name="<c:out value='${fn:toLowerCase(person.fullName)}'/>">
                                        <a class="chat__talk" href="${ctx}/messages/with?id=${person.userId}${shareSuffix}#latest">
                                            <c:set var="who" value="${person}"/>
                                            <%@ include file="/WEB-INF/views/messages/avatar.jspf" %>
                                            <div class="chat__talk-text">
                                                <span class="chat__talk-name"><c:out value="${person.fullName}"/></span>
                                                <span class="chat__talk-preview"><c:choose>
                                                    <c:when test="${not empty person.headline}"><c:out value="${person.headline}"/></c:when>
                                                    <c:otherwise><fmt:message key="dash.role.${person.roleName}"/><c:if test="${not empty person.companyName}"> · <c:out value="${person.companyName}"/></c:if></c:otherwise>
                                                </c:choose></span>
                                            </div>
                                        </a>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                    <c:if test="${not empty conversations}"><a class="chat__all" href="${ctx}/messages"><fmt:message key="msg.back"/></a></c:if>
                </div>
            </c:when>
            <c:when test="${empty conversations}">
                <p class="chat__empty" role="status"><fmt:message key="msg.search.none"><fmt:param><c:out value="${q}"/></fmt:param></fmt:message></p>
                <a class="chat__all" href="${ctx}/messages"><fmt:message key="msg.back"/></a>
            </c:when>
            <c:otherwise>
                <h2 class="visually-hidden"><fmt:message key="msg.conversations"/></h2>
                <c:if test="${not empty q}"><p class="chat__found" role="status"><fmt:message key="msg.search.found"><fmt:param value="${fn:length(conversations)}"/><fmt:param><c:out value="${q}"/></fmt:param></fmt:message> <a href="${ctx}/messages"><fmt:message key="msg.search.clear"/></a></p></c:if>
                <ul class="net__list msg__list">
                    <c:forEach var="talk" items="${conversations}">
                        <c:set var="open" value="${not empty thread and talk.member.userId eq other.userId}"/>
                        <li class="msg__talk${talk.unread gt 0 ? ' is-unread' : ''}${open ? ' is-open' : ''}">
                            <a class="chat__talk" href="${ctx}/messages/with?id=${talk.member.userId}${shareSuffix}#latest" <c:if test="${open}">aria-current="page"</c:if>>
                                <c:set var="who" value="${talk.member}"/>
                                <%@ include file="/WEB-INF/views/messages/avatar.jspf" %>
                                <div class="chat__talk-text">
                                    <span class="chat__talk-name"><c:out value="${talk.member.fullName}"/></span>
                                    <span class="chat__talk-preview msg__preview"><c:if test="${talk.latest.mine}"><fmt:message key="msg.you"/> </c:if><c:choose>
                                        <c:when test="${not empty talk.latest.body}"><c:out value="${fn:length(talk.latest.body) gt 90 ? fn:substring(talk.latest.body, 0, 90).concat('…') : talk.latest.body}"/></c:when>
                                        <c:when test="${talk.latest.image}"><fmt:message key="msg.preview.picture"/></c:when>
                                        <c:otherwise><fmt:message key="msg.preview.file"><fmt:param><c:out value="${talk.latest.attachmentName}"/></fmt:param></fmt:message></c:otherwise>
                                    </c:choose></span>
                                </div>
                                <div class="chat__talk-side">
                                    <span class="chat__talk-when"><s:ago minutes="${talk.latest.minutesAgo}"/></span>
                                    <c:if test="${talk.unread gt 0}"><span class="chat__badge">${talk.unread gt 99 ? '99+' : talk.unread}<span class="visually-hidden"> <fmt:message key="dash.waiting.messages"/></span></span></c:if>
                                    <c:if test="${talk.member.online}"><span class="visually-hidden"><fmt:message key="msg.online"/></span></c:if>
                                </div>
                            </a>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="chat__pane" aria-labelledby="${not empty thread ? 'chat-heading' : 'chat-none-heading'}">
        <c:if test="${not empty thread}"><h1 class="visually-hidden"><fmt:message key="msg.with"><fmt:param><c:out value="${other.fullName}"/></fmt:param></fmt:message></h1></c:if>
        <c:choose>
            <c:when test="${not empty thread}">
                <header class="chat__head">
                    <a class="chat__back" href="${ctx}/messages"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7"/></svg><span class="visually-hidden"><fmt:message key="msg.back"/></span></a>
                    <c:set var="who" value="${other}"/>
                    <%@ include file="/WEB-INF/views/messages/avatar.jspf" %>
                    <div class="chat__who">
                        <h2 id="chat-heading" class="msg__name">
                            <span class="visually-hidden"><fmt:message key="msg.with.short"/> </span>
                            <c:choose>
                                <c:when test="${other.hasProfile}"><a href="${ctx}/member?id=${other.userId}"><c:out value="${other.fullName}"/></a></c:when>
                                <c:otherwise><c:out value="${other.fullName}"/></c:otherwise>
                            </c:choose>
                        </h2>
                        <p class="chat__status" data-status data-online-text="<fmt:message key='msg.online'/>" data-offline-text="<c:out value='${not empty other.headline ? other.headline : ""}'/>">
                            <c:choose>
                                <c:when test="${other.online}"><span class="chat__status-dot" aria-hidden="true"></span><fmt:message key="msg.online"/></c:when>
                                <c:when test="${not empty other.headline}"><c:out value="${other.headline}"/></c:when>
                                <c:otherwise><fmt:message key="dash.role.${other.roleName}"/><c:if test="${not empty other.companyName}"> · <c:out value="${other.companyName}"/></c:if></c:otherwise>
                            </c:choose>
                        </p>
                    </div>
                    <details class="chat__options">
                        <summary title="<fmt:message key='msg.options'/>"><svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="5.5" cy="12" r="1.7"/><circle cx="12" cy="12" r="1.7"/><circle cx="18.5" cy="12" r="1.7"/></svg><span class="visually-hidden"><fmt:message key="msg.options"/></span></summary>
                        <div class="chat__options-box">
                            <c:if test="${other.hasProfile}"><a href="${ctx}/member?id=${other.userId}"><fmt:message key="msg.option.profile"/></a></c:if>
                            <c:if test="${not empty thread.messages}">
                                <form method="post" action="${ctx}/messages/unread">
                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="id" value="${other.userId}">
                                    <button type="submit"><fmt:message key="msg.option.unread"/></button>
                                </form>
                            </c:if>
                            <a href="${ctx}/network"><fmt:message key="msg.option.network"/></a>
                        </div>
                    </details>
                </header>

                <div class="chat__scroll" data-scroll>
                    <c:choose>
                        <c:when test="${empty thread.messages}"><p class="chat__empty msg__empty" data-none><fmt:message key="msg.thread.none"/></p></c:when>
                    </c:choose>
                    <ol class="msg__thread" aria-label="<fmt:message key='msg.history'/>" aria-live="polite" aria-relevant="additions"
                        data-thread="${other.userId}" data-updates-url="${ctx}/messages/updates?id=${other.userId}">
                        <c:forEach var="m" items="${thread.messages}">
                            <%@ include file="/WEB-INF/views/messages/bubble.jspf" %>
                        </c:forEach>
                    </ol>
                    <span id="latest" tabindex="-1"></span>
                </div>

                <c:choose>
                    <c:when test="${thread.canSend}">
                        <c:if test="${notConnected}"><p class="msg__closed" role="alert"><fmt:message key="msg.closed"/></p></c:if>
                        <form class="msg__form chat__form" method="post" action="${ctx}/messages/send" enctype="multipart/form-data" novalidate data-chat-form
                              data-size-error="<fmt:message key='error.message.file.size'/>" data-type-error="<fmt:message key='error.message.file.type'/>"
                              data-empty-error="<fmt:message key='error.message.empty'/>">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="id" value="${other.userId}">
                            <c:if test="${not empty errors}"><p class="form__error chat__error" id="body-error" role="alert"><fmt:message key="${not empty errors.body ? errors.body : errors.file}"/></p></c:if>
                            <p class="form__error chat__error" data-chat-error role="alert" hidden></p>
                            <p class="chat__chosen" data-chosen hidden>
                                <svg aria-hidden="true" viewBox="0 0 24 24"><path d="M20 11.5 12.2 19.3a5 5 0 0 1-7-7L13 4.5a3.3 3.3 0 0 1 4.7 4.7l-7.8 7.8a1.7 1.7 0 0 1-2.4-2.4l7.1-7.1"/></svg>
                                <span data-chosen-name></span>
                                <button type="button" class="chat__unchoose" data-unchoose><fmt:message key="msg.file.remove"/></button>
                            </p>
                            <div class="chat__compose">
                                <input class="chat__file" type="file" id="chat-file" name="file" accept="image/jpeg,image/png,.pdf,.docx,.xlsx,.pptx,.txt" data-limit="10485760" aria-describedby="chat-file-hint">
                                <label class="chat__tool" for="chat-file" title="<fmt:message key='msg.attach'/>"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M20 11.5 12.2 19.3a5 5 0 0 1-7-7L13 4.5a3.3 3.3 0 0 1 4.7 4.7l-7.8 7.8a1.7 1.7 0 0 1-2.4-2.4l7.1-7.1"/></svg><span class="visually-hidden"><fmt:message key="msg.attach"/></span></label>
                                <span class="visually-hidden" id="chat-file-hint"><fmt:message key="msg.attach.hint"/></span>
                                <div class="chat__box">
                                    <label class="visually-hidden" for="body"><fmt:message key="msg.write"/></label>
                                    <textarea id="body" name="body" rows="1" maxlength="2000" placeholder="<fmt:message key='msg.placeholder'/>" aria-describedby="body-hint<c:if test='${not empty errors}'> body-error</c:if>" <c:if test="${not empty errors.body}">aria-invalid="true"</c:if>><c:out value="${form.body}"/></textarea>
                                    <span id="body-hint" class="visually-hidden"><fmt:message key="msg.write.hint"/></span>
                                    <button type="button" class="chat__emoji-btn" data-emoji-toggle aria-expanded="false" aria-controls="chat-emoji" hidden><svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><path d="M8.5 14.2c.8 1.3 2 2 3.5 2s2.7-.7 3.5-2"/><circle cx="9.3" cy="10" r=".9"/><circle cx="14.7" cy="10" r=".9"/></svg><span class="visually-hidden"><fmt:message key="msg.emoji"/></span></button>
                                </div>
                                <button type="submit" class="chat__send"><svg aria-hidden="true" viewBox="0 0 24 24"><path d="M4 12 20 4.5 14.5 20l-2.7-6.3z"/><path d="m11.8 13.7 3.7-3.7"/></svg><span class="visually-hidden"><fmt:message key="msg.send"/></span></button>
                            </div>
                            <div class="chat__emoji" id="chat-emoji" role="group" aria-label="<fmt:message key='msg.emoji'/>" hidden>
                                <c:forTokens var="e" items="😀 😂 😊 😍 🙂 😉 😎 🤔 😅 😢 😮 🙏 👍 👎 👏 🙌 💪 🤝 👋 ✅ ❌ 🎉 🔥 ⭐ 💡 📌 📎 📄 💼 🎓 ☕ ❤️" delims=" ">
                                    <button type="button" data-emoji="${e}">${e}</button>
                                </c:forTokens>
                            </div>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <p class="msg__closed chat__closed" role="status"><fmt:message key="msg.closed"/></p>
                    </c:otherwise>
                </c:choose>
            </c:when>
            <c:otherwise>
                <div class="chat__none">
                    <svg aria-hidden="true" viewBox="0 0 96 96"><circle cx="48" cy="48" r="44" fill="#eaf5ee"/><path d="M27 33a7 7 0 0 1 7-7h28a7 7 0 0 1 7 7v18a7 7 0 0 1-7 7H43l-11 9v-9h-1a4 4 0 0 1-4-4z" fill="#ffffff" stroke="#0e5b3d" stroke-width="3" stroke-linejoin="round"/><circle cx="38" cy="42" r="3" fill="#34a865"/><circle cx="48" cy="42" r="3" fill="#34a865"/><circle cx="58" cy="42" r="3" fill="#34a865"/></svg>
                    <h2 id="chat-none-heading"><fmt:message key="msg.none.heading"/></h2>
                    <p><fmt:message key="msg.intro"/></p>
                    <a class="btn btn--primary" href="${ctx}/messages?new=1${shareSuffix}"><fmt:message key="msg.new"/></a>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
