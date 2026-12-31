/* Member pages (dashboard, network, messages, notifications, updates, help).
   1. The account menu closes after a click elsewhere, when the focus leaves it, or with Escape.
   2. The welcome message of the dashboard can be closed for the rest of the visit.
   3. Sharing an update: the text box grows while typing, the chosen photo or video is named and
      checked before it is sent, and only one of them can be chosen.
   4. Deleting a post asks first.
   5. Likes, reposts and comments are sent without reloading the page.
   Without JavaScript all of this still works: the menu opens and closes by itself, the welcome
   message stays, files are checked by the server, and posts are deleted without asking. */
(function () {
    "use strict";

    // The photo editor is only loaded on pages that have one (common/photo-editor.jspf).
    var self = document.currentScript;
    if (self && self.src && document.querySelector("[data-photo-editor]")) {
        var editor = document.createElement("script");
        editor.src = self.src.replace("/dashboard.js", "/photo-editor.js");
        document.head.appendChild(editor);
    }

    var menu = document.querySelector(".app-user");
    if (menu) {
        ["click", "focusin"].forEach(function (type) {
            document.addEventListener(type, function (event) {
                if (menu.open && !menu.contains(event.target)) {
                    menu.open = false;
                }
            });
        });
        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape" && menu.open) {
                menu.open = false;
                menu.querySelector("summary").focus();
            }
        });
    }

    var KEY = "sirahub.welcome.closed";
    var card = document.querySelector("[data-welcome]");
    if (card) {
        var closed = false;
        try {
            closed = sessionStorage.getItem(KEY) === "yes";
        } catch (ignored) {
            // Storage may be blocked; the message then simply stays.
        }
        if (closed) {
            card.hidden = true;
        } else {
            var button = card.querySelector("[data-close]");
            button.hidden = false;
            button.addEventListener("click", function () {
                card.hidden = true;
                try {
                    sessionStorage.setItem(KEY, "yes");
                } catch (ignored) {
                    // Closed for this page only.
                }
                var next = document.querySelector("#jobs-heading");
                if (next) {
                    next.setAttribute("tabindex", "-1");
                    next.focus();
                }
            });
        }
    }

    var form = document.querySelector("[data-post-form]");
    if (form) {
        var text = form.querySelector("#post-body");
        var inputs = [form.querySelector("#post-photo"), form.querySelector("#post-video")];
        var chosen = form.querySelector("[data-chosen]");
        var chosenName = form.querySelector("[data-chosen-name]");
        var problem = form.querySelector("[data-media-error]");
        var messages = {
            photo: form.getAttribute("data-photo-size"),
            video: form.getAttribute("data-video-size"),
            photoType: form.getAttribute("data-photo-type"),
            videoType: form.getAttribute("data-video-type")
        };

        if (text && !text.classList.contains("post-box__text--article")) {
            var grow = function () {
                text.style.height = "auto";
                text.style.height = Math.min(text.scrollHeight + 2, 320) + "px";
            };
            text.addEventListener("input", grow);
            if (text.value) {
                grow();
            }
        }

        var showProblem = function (message) {
            problem.textContent = message || "";
            problem.hidden = !message;
        };

        var update = function (input) {
            var file = input.files && input.files[0];
            if (!file) {
                // Nothing chosen (or a refused file was just taken away): a message about it stays.
                if (!inputs.some(function (i) { return i.files && i.files.length; })) {
                    chosen.hidden = true;
                }
                return;
            }
            showProblem("");
            // Only one file: choosing a photo removes a chosen video, and the other way round.
            inputs.forEach(function (other) {
                if (other !== input) {
                    other.value = "";
                }
            });
            var isPhoto = input.id === "post-photo";
            var allowed = isPhoto ? /^image\/(jpeg|png)$/ : /^video\/(mp4|webm)$/;
            if (file.type && !allowed.test(file.type)) {
                input.value = "";
                chosen.hidden = true;
                showProblem(isPhoto ? messages.photoType : messages.videoType);
                return;
            }
            if (file.size > Number(input.getAttribute("data-limit"))) {
                input.value = "";
                chosen.hidden = true;
                showProblem(isPhoto ? messages.photo : messages.video);
                return;
            }
            chosenName.textContent = (isPhoto ? form.getAttribute("data-photo-label") : form.getAttribute("data-video-label"))
                + ": " + file.name;
            showThumb(isPhoto ? file : null);
            chosen.hidden = false;
        };

        // A small picture of the chosen (and edited) photo.
        var thumb = form.querySelector("[data-chosen-thumb]");
        var thumbUrl = null;
        var showThumb = function (file) {
            if (!thumb) {
                return;
            }
            if (thumbUrl) {
                URL.revokeObjectURL(thumbUrl);
                thumbUrl = null;
            }
            if (file) {
                thumbUrl = URL.createObjectURL(file);
                thumb.src = thumbUrl;
            }
            thumb.hidden = !file;
        };

        inputs.forEach(function (input) {
            input.addEventListener("change", function () {
                update(input);
            });
        });
        form.querySelector("[data-unchoose]").addEventListener("click", function () {
            inputs.forEach(function (input) {
                input.value = "";
            });
            chosen.hidden = true;
            showThumb(null);
            showProblem("");
            text.focus();
        });
    }

    // Asks before deleting. Listens on the whole page, so posts put in place later ask too.
    document.addEventListener("submit", function (event) {
        var deleting = event.target.closest("form[data-confirm]");
        if (deleting && !window.confirm(deleting.getAttribute("data-confirm"))) {
            event.preventDefault();
            event.stopImmediatePropagation();
        }
    }, true);

    /* 5. Likes, reposts and comments of posts are sent in the background; the server answers
       with the updated post, which replaces the old one. If anything goes wrong the form is
       sent the usual way, so the page then shows the result. */
    var busy = false;
    document.addEventListener("submit", function (event) {
        var action = event.target.closest("form[data-post-action]");
        if (!action || event.defaultPrevented || busy || !window.fetch) {
            return;
        }
        var card = action.closest("[data-post]");
        if (!card) {
            return;
        }
        event.preventDefault();
        var text = action.querySelector("textarea");
        if (text && !text.value.trim()) {
            text.focus();
            return;
        }
        busy = true;
        // A repost: what to do with the feed and what to say once the server agreed.
        var repost = action.hasAttribute("data-repost") ? {
            on: (action.querySelector("input[name=on]") || {}).value === "1",
            target: (action.querySelector("input[name=id]") || {}).value,
            toast: action.getAttribute("data-toast")
        } : null;
        var button = action.querySelector("[type=submit]");
        // Which control had the focus, so the same one has it again in the new post.
        var focusKey = text ? text.id : (button ? action.getAttribute("action") : "");
        if (button) {
            button.disabled = true;
        }
        fetch(action.getAttribute("action"), {
            method: "POST",
            body: new URLSearchParams(new FormData(action)),
            headers: { "X-SiraHub-Fetch": "1" },
            credentials: "same-origin"
        }).then(function (response) {
            if (response.status === 204) {
                // A deleted group post: the next post (or the page heading) takes the focus.
                var next = card.nextElementSibling || card.previousElementSibling;
                card.remove();
                if (repost) {
                    afterRepost(repost, null, null);
                } else if (action.hasAttribute("data-toast")) {
                    say(action.getAttribute("data-toast"));
                    var target = next && next.matches("[data-post]") ? next : document.querySelector("main h1");
                    if (target) {
                        target.setAttribute("tabindex", "-1");
                        target.focus();
                    }
                }
                return null;
            }
            return response.text().then(function (body) {
                if (response.status === 400) {
                    showError(action, body);
                    return null;
                }
                if (!response.ok || body.indexOf("data-post=") < 0) {
                    throw new Error("not a post");
                }
                var holder = document.createElement("div");
                holder.innerHTML = body.trim();
                var fresh = holder.querySelector("[data-post]");
                card.replaceWith(fresh);
                if (repost) {
                    afterRepost(repost, fresh, holder.querySelector("template[data-new-repost]"));
                }
                var again = focusKey && (fresh.querySelector("textarea#" + CSS.escape(focusKey))
                    || fresh.querySelector("form[action='" + focusKey + "'] [type=submit]"));
                if (again && again.tagName !== "TEXTAREA") {
                    again.focus();
                } else if (text) {
                    // After a comment, its list has the new comment; the box is empty for the next one.
                    var main = ".post__comment-form:not(.post__comment-form--reply) textarea";
                    var box = action.classList.contains("post__comment-form--reply") ? fresh.querySelector(main)
                        : fresh.querySelector("textarea#" + CSS.escape(text.id)) || fresh.querySelector(main);
                    if (box) {
                        box.focus();
                    }
                }
                return null;
            });
        }).catch(function () {
            action.submit();
        }).then(function () {
            busy = false;
            if (button && document.contains(button)) {
                button.disabled = false;
            }
        });
    });

    /* After a repost the member's new repost goes to the top of the feed on this page; after
       taking it back, the member's repost cards of that post go. The counts are in the new card. */
    function afterRepost(repost, fresh, made) {
        if (repost.on && made) {
            var feed = document.querySelector("[data-feed]");
            var added = made.content.querySelector("[data-post]");
            if (feed && added && !document.getElementById(added.id)) {
                feed.prepend(document.importNode(added, true));
            }
        } else if (!repost.on && repost.target) {
            document.querySelectorAll("[data-mine-repost][data-repost-of='" + CSS.escape(repost.target) + "']")
                .forEach(function (old) {
                    if (old !== fresh) {
                        old.remove();
                    }
                });
        }
        say(repost.toast);
    }

    /** A short message at the bottom of the screen, also read out by screen readers. */
    var toastTimer = 0;
    function say(text) {
        if (!text) {
            return;
        }
        var toast = document.querySelector(".post-toast");
        if (!toast) {
            toast = document.createElement("div");
            toast.className = "post-toast";
            toast.setAttribute("role", "status");
            toast.setAttribute("aria-live", "polite");
            document.body.appendChild(toast);
        }
        toast.textContent = text;
        toast.classList.add("is-shown");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(function () {
            toast.classList.remove("is-shown");
        }, 4000);
    }

    function showError(form, message) {
        var error = form.querySelector(".form__error");
        if (!error) {
            error = document.createElement("p");
            error.className = "form__error";
            error.setAttribute("role", "alert");
            form.appendChild(error);
        }
        error.textContent = message;
    }

    // "Comment" moves to the comment box of the post when it is on this page.
    document.addEventListener("click", function (event) {
        var open = event.target.closest("[data-comment-open]");
        if (!open) {
            return;
        }
        var box = document.getElementById(open.getAttribute("data-comment-open"));
        if (box) {
            event.preventDefault();
            box.focus();
        }
    });

    // Comment boxes grow with the text; Enter alone sends, Shift+Enter starts a new line.
    document.addEventListener("input", function (event) {
        var box = event.target;
        if (box.matches && box.matches(".post__comment-form textarea")) {
            box.style.height = "auto";
            box.style.height = Math.min(box.scrollHeight + 2, 200) + "px";
        }
    });
    document.addEventListener("keydown", function (event) {
        var box = event.target;
        if (event.key === "Enter" && !event.shiftKey && !event.isComposing && box.matches
                && box.matches(".post__comment-form textarea")) {
            event.preventDefault();
            box.form.requestSubmit();
        }
    });

    // Share: copy the address of the post. The button is hidden without JavaScript.
    var revealCopy = function (root) {
        root.querySelectorAll("[data-copy-link]").forEach(function (copy) {
            copy.hidden = !navigator.clipboard;
        });
    };
    revealCopy(document);
    new MutationObserver(function (changes) {
        changes.forEach(function (change) {
            change.addedNodes.forEach(function (node) {
                if (node.querySelectorAll) {
                    revealCopy(node);
                }
            });
        });
    }).observe(document.body, { childList: true, subtree: true });
    document.addEventListener("click", function (event) {
        var copy = event.target.closest("[data-copy-link]");
        if (!copy) {
            return;
        }
        var address = new URL(copy.getAttribute("data-copy-link"), window.location.href).href;
        navigator.clipboard.writeText(address).then(function () {
            copy.textContent = copy.getAttribute("data-done");
        });
    });

    // Open share and notification menus close after a click elsewhere or with Escape.
    var MENUS = "details.post__share[open], details.note__menu[open], details.ntf__menu[open]";
    document.addEventListener("click", function (event) {
        document.querySelectorAll(MENUS).forEach(function (share) {
            if (!share.contains(event.target)) {
                share.open = false;
            }
        });
    });
    document.addEventListener("keydown", function (event) {
        if (event.key !== "Escape") {
            return;
        }
        var share = event.target.closest && event.target.closest(MENUS);
        if (share) {
            share.open = false;
            share.querySelector("summary").focus();
        }
    });

    /* 6. Follow and Following (member_follows) change in the background: every button for the
       same member changes with it. Without JavaScript the form is sent the usual way. */
    document.addEventListener("submit", function (event) {
        var form = event.target.closest("form[data-follow]");
        if (!form || event.defaultPrevented || !window.fetch) {
            return;
        }
        event.preventDefault();
        var button = form.querySelector("[type=submit]");
        var id = button.getAttribute("data-follow-id");
        var following = button.getAttribute("aria-pressed") === "true";
        button.disabled = true;
        fetch(form.getAttribute("action"), {
            method: "POST",
            body: new URLSearchParams(new FormData(form)),
            headers: { "X-SiraHub-Fetch": "1" },
            credentials: "same-origin"
        }).then(function (response) {
            if (response.status !== 204) {
                throw new Error("follow " + response.status);
            }
            var now = !following;
            document.querySelectorAll("[data-follow-id='" + id + "']").forEach(function (other) {
                var otherForm = other.closest("form[data-follow]");
                other.setAttribute("aria-pressed", String(now));
                other.classList.toggle("is-on", now);
                var label = other.querySelector(".follow-chip__label");
                if (label) {
                    label.textContent = otherForm.getAttribute(now ? "data-on" : "data-off");
                }
                otherForm.setAttribute("action", otherForm.getAttribute("action")
                    .replace(now ? /\/follow$/ : /\/unfollow$/, now ? "/unfollow" : "/follow"));
            });
            say(form.getAttribute(now ? "data-said-on" : "data-said-off"));
        }).catch(function () {
            form.submit();
        }).then(function () {
            button.disabled = false;
        });
    });

    /* 7. The waiting counts in the top bar refresh every half minute while the page is visible.
       On the notifications page a bar offers to show notifications that came in meanwhile. */
    var app = document.body.getAttribute("data-ctx");
    if (app !== null && window.fetch) {
        var setBadge = function (link, count) {
            if (!link) {
                return;
            }
            var badge = link.querySelector(".app-nav__badge");
            if (count <= 0) {
                if (badge) {
                    badge.remove();
                }
                return;
            }
            if (!badge) {
                badge = document.createElement("span");
                badge.className = "app-nav__badge";
                link.appendChild(badge);
            }
            badge.textContent = count > 99 ? "99+" : String(count);
        };
        var fresh = document.querySelector("[data-note-fresh]");
        var seen = fresh ? Number(fresh.getAttribute("data-note-fresh")) : -1;
        var refresh = function () {
            if (document.hidden) {
                return;
            }
            fetch(app + "/notifications/count", { credentials: "same-origin", headers: { "X-SiraHub-Fetch": "1" } })
                .then(function (response) { return response.ok ? response.json() : null; })
                .then(function (counts) {
                    if (!counts) {
                        return;
                    }
                    setBadge(document.querySelector(".app-nav a[href$='/notifications']"), counts.notifications);
                    setBadge(document.querySelector(".app-nav a[href$='/messages']"), counts.messages);
                    setBadge(document.querySelector(".app-nav a[href$='/network']"), counts.invitations);
                    if (fresh && counts.notifications > seen) {
                        fresh.hidden = false;
                    }
                })
                .catch(function () { /* The next round tries again. */ });
        };
        setInterval(refresh, 30000);
        document.addEventListener("visibilitychange", function () {
            if (!document.hidden) {
                refresh();
            }
        });
    }
}());
