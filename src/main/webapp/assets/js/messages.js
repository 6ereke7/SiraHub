/* Messaging page.
   1. The open conversation starts at its newest message and asks for new ones every few seconds
      while the page is visible: new messages appear, ticks turn blue when they are read, and the
      green dot shows whether the other member is online.
   2. Sending happens without reloading; Enter sends, Shift+Enter starts a new line. A chosen file
      is named and checked before it is sent.
   3. The emoji button adds emoji where the cursor is.
   4. The list of connections for a new message can be filtered by name.
   5. Web addresses in messages become links.
   Without JavaScript every part still works: forms are sent and the page is loaded again. */
(function () {
    "use strict";

    var EVERY = 4000;
    var URL_TEXT = /\bhttps?:\/\/[^\s<>"']+[^\s<>"'.,;:!?)\]]/g;

    function linkify(root) {
        root.querySelectorAll(".msg__body:not([data-linked])").forEach(function (body) {
            body.setAttribute("data-linked", "");
            var text = body.textContent;
            if (!URL_TEXT.test(text)) {
                return;
            }
            URL_TEXT.lastIndex = 0;
            var parts = document.createDocumentFragment();
            var last = 0;
            text.replace(URL_TEXT, function (address, at) {
                parts.appendChild(document.createTextNode(text.slice(last, at)));
                var link = document.createElement("a");
                link.href = address;
                link.textContent = address;
                if (new URL(address).origin !== window.location.origin) {
                    link.target = "_blank";
                    link.rel = "noopener noreferrer nofollow";
                }
                parts.appendChild(link);
                last = at + address.length;
                return address;
            });
            parts.appendChild(document.createTextNode(text.slice(last)));
            body.textContent = "";
            body.appendChild(parts);
        });
    }
    linkify(document);

    // 4. Filter the connections for a new message.
    var filter = document.querySelector("[data-filter]");
    if (filter) {
        filter.hidden = false;
        filter.addEventListener("input", function () {
            var words = filter.value.trim().toLowerCase();
            document.querySelectorAll(filter.getAttribute("data-filter")).forEach(function (item) {
                item.hidden = words !== "" && item.getAttribute("data-name").indexOf(words) < 0;
            });
        });
    }

    // Options menu closes after a click elsewhere or with Escape.
    var options = document.querySelector(".chat__options");
    if (options) {
        document.addEventListener("click", function (event) {
            if (options.open && !options.contains(event.target)) {
                options.open = false;
            }
        });
        options.addEventListener("keydown", function (event) {
            if (event.key === "Escape") {
                options.open = false;
                options.querySelector("summary").focus();
            }
        });
    }

    var thread = document.querySelector("[data-thread]");
    if (!thread) {
        return;
    }
    var scroller = document.querySelector("[data-scroll]");
    var status = document.querySelector("[data-status]");
    var form = document.querySelector("[data-chat-form]");

    var atBottom = function () {
        return scroller.scrollHeight - scroller.scrollTop - scroller.clientHeight < 80;
    };
    var toBottom = function () {
        scroller.scrollTop = scroller.scrollHeight;
    };
    toBottom();
    // Pictures change the height when they arrive.
    thread.addEventListener("load", function (event) {
        if (event.target.tagName === "IMG") {
            toBottom();
        }
    }, true);

    var lastId = function () {
        var items = thread.querySelectorAll("[data-id]");
        return items.length ? Number(items[items.length - 1].getAttribute("data-id")) : 0;
    };

    var asking = null;
    var ask = function () {
        if (asking) {
            // One question at a time; a second one waits for the first and then asks again.
            return asking.then(ask);
        }
        if (document.hidden) {
            return Promise.resolve();
        }
        var url = thread.getAttribute("data-updates-url") + "&after=" + lastId();
        asking = fetch(url, { credentials: "same-origin", headers: { "X-SiraHub-Fetch": "1" } })
            .then(function (response) {
                return response.ok ? response.text() : null;
            })
            .then(function (html) {
                if (!html) {
                    return;
                }
                var holder = document.createElement("div");
                holder.innerHTML = html;
                var updates = holder.querySelector("[data-updates]");
                if (!updates) {
                    return;
                }
                var stay = atBottom();
                var added = false;
                updates.querySelectorAll("[data-id]").forEach(function (item) {
                    if (!thread.querySelector('[data-id="' + item.getAttribute("data-id") + '"]')) {
                        thread.appendChild(item);
                        added = true;
                    }
                });
                if (added) {
                    var none = document.querySelector("[data-none]");
                    if (none) {
                        none.remove();
                    }
                    linkify(thread);
                    if (stay) {
                        toBottom();
                    }
                }
                var readUpTo = Number(updates.getAttribute("data-read-up-to"));
                thread.querySelectorAll(".msg__item--mine").forEach(function (item) {
                    var tick = item.querySelector("[data-tick]");
                    if (tick && !tick.classList.contains("is-read") && Number(item.getAttribute("data-id")) <= readUpTo) {
                        tick.classList.add("is-read");
                        var label = tick.querySelector("[data-read]");
                        label.textContent = label.getAttribute("data-read");
                    }
                });
                if (status) {
                    var online = updates.getAttribute("data-online") === "true";
                    if (online !== status.hasAttribute("data-is-online")) {
                        status.toggleAttribute("data-is-online", online);
                        status.textContent = "";
                        if (online) {
                            var dot = document.createElement("span");
                            dot.className = "chat__status-dot";
                            dot.setAttribute("aria-hidden", "true");
                            status.appendChild(dot);
                        }
                        status.appendChild(document.createTextNode(online ? status.getAttribute("data-online-text")
                            : status.getAttribute("data-offline-text")));
                    }
                }
            })
            .catch(function () {
                // The next round tries again.
            })
            .then(function () {
                asking = null;
            });
        return asking;
    };
    if (status && status.querySelector(".chat__status-dot")) {
        status.setAttribute("data-is-online", "");
    }
    window.setInterval(function () {
        if (!asking) {
            ask();
        }
    }, EVERY);
    document.addEventListener("visibilitychange", function () {
        if (!document.hidden) {
            ask();
        }
    });

    if (!form) {
        return;
    }
    var text = form.querySelector("textarea");
    var file = form.querySelector("input[type=file]");
    var send = form.querySelector("[type=submit]");
    var problem = form.querySelector("[data-chat-error]");
    var chosen = form.querySelector("[data-chosen]");
    var chosenName = form.querySelector("[data-chosen-name]");

    var showProblem = function (message) {
        problem.textContent = message || "";
        problem.hidden = !message;
        text.setAttribute("aria-invalid", String(Boolean(message)));
    };

    var grow = function () {
        text.style.height = "auto";
        text.style.height = Math.min(text.scrollHeight + 2, 180) + "px";
    };
    text.addEventListener("input", grow);
    if (text.value) {
        grow();
    }

    text.addEventListener("keydown", function (event) {
        if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
            event.preventDefault();
            form.requestSubmit();
        }
    });

    file.addEventListener("change", function () {
        var picked = file.files[0];
        showProblem("");
        if (!picked) {
            chosen.hidden = true;
            return;
        }
        if (!/\.(jpe?g|png|pdf|docx|xlsx|pptx|txt)$/i.test(picked.name)) {
            file.value = "";
            chosen.hidden = true;
            showProblem(form.getAttribute("data-type-error"));
            return;
        }
        if (picked.size > Number(file.getAttribute("data-limit"))) {
            file.value = "";
            chosen.hidden = true;
            showProblem(form.getAttribute("data-size-error"));
            return;
        }
        chosenName.textContent = picked.name;
        chosen.hidden = false;
    });
    form.querySelector("[data-unchoose]").addEventListener("click", function () {
        file.value = "";
        chosen.hidden = true;
        text.focus();
    });

    // 3. Emoji
    var toggle = form.querySelector("[data-emoji-toggle]");
    var panel = form.querySelector("#chat-emoji");
    toggle.hidden = false;
    toggle.addEventListener("click", function () {
        panel.hidden = !panel.hidden;
        toggle.setAttribute("aria-expanded", String(!panel.hidden));
        if (!panel.hidden) {
            panel.querySelector("button").focus();
        }
    });
    panel.addEventListener("click", function (event) {
        var pick = event.target.closest("[data-emoji]");
        if (!pick) {
            return;
        }
        var start = text.selectionStart;
        var end = text.selectionEnd;
        var emoji = pick.getAttribute("data-emoji");
        text.value = text.value.slice(0, start) + emoji + text.value.slice(end);
        text.focus();
        text.setSelectionRange(start + emoji.length, start + emoji.length);
        grow();
    });
    var closePanel = function () {
        panel.hidden = true;
        toggle.setAttribute("aria-expanded", "false");
    };
    // Escape anywhere in the message box closes the panel; so does a click elsewhere on the page.
    form.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && !panel.hidden) {
            var inPanel = panel.contains(event.target);
            closePanel();
            (inPanel ? toggle : text).focus();
        }
    });
    document.addEventListener("click", function (event) {
        if (!panel.hidden && !panel.contains(event.target) && !toggle.contains(event.target)) {
            closePanel();
        }
    });

    // 2. Sending
    form.addEventListener("submit", function (event) {
        if (!window.fetch || !window.FormData) {
            return;
        }
        event.preventDefault();
        if (!text.value.trim() && !file.files.length) {
            showProblem(form.getAttribute("data-empty-error"));
            text.focus();
            return;
        }
        send.disabled = true;
        fetch(form.getAttribute("action"), {
            method: "POST",
            body: new FormData(form),
            headers: { "X-SiraHub-Fetch": "1" },
            credentials: "same-origin"
        }).then(function (response) {
            if (response.status === 204) {
                text.value = "";
                file.value = "";
                chosen.hidden = true;
                panel.hidden = true;
                toggle.setAttribute("aria-expanded", "false");
                showProblem("");
                grow();
                return ask().then(function () {
                    toBottom();
                    text.focus();
                });
            }
            if (response.status === 400 || response.status === 409 || response.status === 413) {
                return response.text().then(showProblem);
            }
            throw new Error("not sent");
        }).catch(function () {
            form.submit();
        }).then(function () {
            send.disabled = false;
        });
    });
}());
