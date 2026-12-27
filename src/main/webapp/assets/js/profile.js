/* Professional member profile: the "Copy address" button in the share box.
   Without JavaScript the button stays hidden and the address can be copied from the field. */
(function () {
    "use strict";

    document.querySelectorAll("[data-copy]").forEach(function (button) {
        var field = document.getElementById(button.getAttribute("data-copy"));
        if (!field) {
            return;
        }
        var label = button.textContent;
        var timer;

        function done() {
            button.textContent = button.getAttribute("data-done");
            clearTimeout(timer);
            timer = setTimeout(function () {
                button.textContent = label;
            }, 2500);
        }

        function select() {
            field.focus();
            field.select();
            try {
                if (document.execCommand("copy")) {
                    done();
                }
            } catch (ignored) {
                // The address stays selected, so it can be copied by hand.
            }
        }

        button.hidden = false;
        button.setAttribute("aria-live", "polite");
        button.addEventListener("click", function () {
            if (navigator.clipboard && window.isSecureContext) {
                navigator.clipboard.writeText(field.value).then(done, select);
            } else {
                select();
            }
        });
    });
}());

/* Profile page: hide a suggestion or an empty section (remembered in this browser only),
   shorten a long About text with "more", the Companies and Schools tabs, and closing the menus.
   Without JavaScript all of it stays visible and usable. */
(function () {
    "use strict";

    var STORE = "sirahub.profile.hidden";

    function hidden() {
        try {
            return JSON.parse(localStorage.getItem(STORE) || "[]");
        } catch (ignored) {
            return [];
        }
    }

    function remember(key) {
        var list = hidden();
        if (list.indexOf(key) < 0) {
            list.push(key);
        }
        try {
            localStorage.setItem(STORE, JSON.stringify(list));
        } catch (ignored) {
            // Private mode: hidden for now only.
        }
    }

    var gone = hidden();
    document.querySelectorAll("[data-dismiss-key]").forEach(function (box) {
        var key = box.getAttribute("data-dismiss-key");
        if (gone.indexOf(key) >= 0) {
            box.setAttribute("data-dismissed", "");
        }
        var button = box.querySelector("[data-dismiss]");
        if (!button) {
            return;
        }
        button.hidden = false;
        button.addEventListener("click", function () {
            box.setAttribute("data-dismissed", "");
            remember(key);
            var list = document.querySelector("[data-suggestions]");
            if (list && !list.querySelector(".pf-suggest__card:not([data-dismissed])")) {
                list.setAttribute("data-dismissed", "");
            }
            var heading = document.querySelector("h1");
            if (heading) {
                heading.setAttribute("tabindex", "-1");
                heading.focus();
            }
        });
    });
    var suggestions = document.querySelector("[data-suggestions]");
    if (suggestions && !suggestions.querySelector(".pf-suggest__card:not([data-dismissed])")) {
        suggestions.setAttribute("data-dismissed", "");
    }

    document.querySelectorAll("[data-clamp]").forEach(function (text) {
        text.classList.add("is-clamped");
        if (text.scrollHeight <= text.clientHeight + 2) {
            text.classList.remove("is-clamped");
            return;
        }
        var toggle = document.createElement("button");
        toggle.type = "button";
        toggle.className = "pf-clamp__toggle";
        toggle.textContent = "… " + text.getAttribute("data-more");
        toggle.setAttribute("aria-expanded", "false");
        toggle.addEventListener("click", function () {
            var open = text.classList.toggle("is-clamped") === false;
            toggle.textContent = open ? text.getAttribute("data-less") : "… " + text.getAttribute("data-more");
            toggle.setAttribute("aria-expanded", open ? "true" : "false");
        });
        text.insertAdjacentElement("afterend", toggle);
    });

    document.querySelectorAll("[data-tabs]").forEach(function (tabs) {
        var buttons = Array.prototype.slice.call(tabs.querySelectorAll("[role=tab]"));

        function choose(button, focus) {
            buttons.forEach(function (other) {
                var on = other === button;
                other.setAttribute("aria-selected", on ? "true" : "false");
                other.tabIndex = on ? 0 : -1;
                document.getElementById(other.getAttribute("aria-controls")).hidden = !on;
            });
            if (focus) {
                button.focus();
            }
        }

        buttons.forEach(function (button, index) {
            button.addEventListener("click", function () {
                choose(button, false);
            });
            button.addEventListener("keydown", function (event) {
                var next = event.key === "ArrowRight" ? index + 1 : event.key === "ArrowLeft" ? index - 1 : null;
                if (next !== null) {
                    event.preventDefault();
                    choose(buttons[(next + buttons.length) % buttons.length], true);
                }
            });
        });
        tabs.classList.add("is-ready");
        choose(buttons[0], false);
    });

    var menus = document.querySelectorAll(".pf-menu, .pf-delete");
    document.addEventListener("click", function (event) {
        menus.forEach(function (menu) {
            if (menu.open && !menu.contains(event.target)) {
                menu.open = false;
            }
        });
    });
    document.addEventListener("keydown", function (event) {
        if (event.key !== "Escape") {
            return;
        }
        menus.forEach(function (menu) {
            if (menu.open) {
                menu.open = false;
                menu.querySelector("summary").focus();
            }
        });
    });
}());
