/* Employer and HR Manager pages (common/work-shell.jspf): the menu that slides in on small screens,
   the bubble of the line chart, and lists that change as soon as another period is chosen.
   Without JavaScript the menu is reached from the top bar's account menu and the forms have a button. */
(function () {
    "use strict";

    var body = document.body;
    var toggle = document.querySelector("[data-work-toggle]");
    var scrim = document.querySelector("[data-work-close]");
    var side = document.getElementById("work-side");

    function setOpen(open) {
        body.classList.toggle("work-open", open);
        if (toggle) {
            toggle.setAttribute("aria-expanded", open ? "true" : "false");
        }
        if (scrim) {
            scrim.hidden = !open;
        }
        if (open && side) {
            var first = side.querySelector("a");
            if (first) {
                first.focus();
            }
        }
    }

    if (toggle) {
        toggle.addEventListener("click", function () {
            setOpen(!body.classList.contains("work-open"));
        });
    }
    if (scrim) {
        scrim.addEventListener("click", function () {
            setOpen(false);
        });
    }
    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && body.classList.contains("work-open")) {
            setOpen(false);
            if (toggle) {
                toggle.focus();
            }
        }
    });
    window.addEventListener("resize", function () {
        if (window.innerWidth >= 1024 && body.classList.contains("work-open")) {
            setOpen(false);
        }
    });

    /* A new period is shown at once. */
    Array.prototype.forEach.call(document.querySelectorAll("select[data-autosubmit]"), function (select) {
        select.addEventListener("change", function () {
            if (select.form) {
                select.form.submit();
            }
        });
    });

    /* The bubble of the line chart, for the day under the pointer or with the keyboard focus. */
    Array.prototype.forEach.call(document.querySelectorAll("[data-chart]"), function (chart) {
        var tip = chart.querySelector(".wd-line__tip");
        if (!tip) {
            return;
        }
        function show(point) {
            tip.textContent = point.getAttribute("data-tip");
            tip.style.left = point.style.left;
            tip.style.top = point.style.top;
            tip.hidden = false;
        }
        function hide() {
            tip.hidden = true;
        }
        Array.prototype.forEach.call(chart.querySelectorAll("[data-tip]"), function (point) {
            point.addEventListener("mouseenter", function () { show(point); });
            point.addEventListener("focus", function () { show(point); });
            point.addEventListener("mouseleave", hide);
            point.addEventListener("blur", hide);
        });
        /* The busiest day shows its number until the pointer moves, as a reading aid. */
        var busiest = null;
        var most = 0;
        Array.prototype.forEach.call(chart.querySelectorAll("[data-tip]"), function (point) {
            var value = parseInt(point.getAttribute("data-value"), 10) || 0;
            if (value > most) {
                most = value;
                busiest = point;
            }
        });
        if (busiest) {
            show(busiest);
            busiest.classList.add("is-peak");
        }
    });
}());
