/* Closes the language list after a click elsewhere, when the focus leaves it,
   or with Escape. The browser opens it, so it also works without JavaScript. */
(function () {
    "use strict";

    function openList() {
        return document.querySelector(".language[open]");
    }

    ["click", "focusin"].forEach(function (type) {
        document.addEventListener(type, function (event) {
            var list = openList();
            if (list && !list.contains(event.target)) {
                list.open = false;
            }
        });
    });
    document.addEventListener("keydown", function (event) {
        var list = openList();
        if (event.key === "Escape" && list) {
            list.open = false;
            list.querySelector("summary").focus();
        }
    });
}());

/* Opens and closes the main menu on small screens. Without JavaScript the
   button stays hidden and the menu is always visible. */
(function () {
    "use strict";
    var button = document.querySelector(".nav-toggle");
    var nav = document.getElementById("site-nav");
    if (!button || !nav) {
        return;
    }

    function setOpen(open) {
        nav.classList.toggle("is-open", open);
        nav.classList.add("was-opened");
        button.setAttribute("aria-expanded", String(open));
    }

    button.hidden = false;
    nav.classList.add("is-collapsible");
    button.addEventListener("click", function () {
        setOpen(button.getAttribute("aria-expanded") !== "true");
    });
    nav.addEventListener("click", function (event) {
        if (event.target.closest("a")) {
            setOpen(false);
        }
    });
    // A touch or click beside the menu closes it.
    document.addEventListener("pointerdown", function (event) {
        if (nav.classList.contains("is-open") && !nav.contains(event.target) && !button.contains(event.target)) {
            setOpen(false);
        }
    });
    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && nav.classList.contains("is-open")) {
            setOpen(false);
            button.focus();
        }
    });
}());
