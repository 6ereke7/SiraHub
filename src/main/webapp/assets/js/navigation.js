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
    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && nav.classList.contains("is-open")) {
            setOpen(false);
            button.focus();
        }
    });
}());
