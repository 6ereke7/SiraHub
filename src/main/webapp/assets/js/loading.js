/* Loading screen (loading.jspf): follows what the page really loads, then shows the page. */
(function () {
    "use strict";

    var ENTRANCE = 900;   // The logo needs this long to appear. Nothing else is waited for.
    var LONGEST = 4000;   // On a slow connection the page is shown anyway, and loads on.

    var page = document.documentElement;
    var screen = document.querySelector(".loading");
    if (!screen) {
        return;
    }
    if (!page.classList.contains("is-loading")) {
        screen.remove();
        return;
    }

    var calm = matchMedia("(prefers-reduced-motion: reduce)").matches;
    var began = performance.now();
    var last = began;
    var shown = 0;
    var ready = 0;
    var finished = false;

    function picture(address) {
        if (!address) {
            return Promise.resolve();
        }
        var image = new Image();
        image.src = address;
        return image.decode();
    }

    // This script runs after the scripts of the page, so the first step is already done.
    var steps = [
        Promise.resolve(),
        document.fonts ? document.fonts.ready : Promise.resolve(),
        picture(screen.dataset.image),
        new Promise(function (done) {
            if (document.readyState === "complete") {
                done();
            } else {
                addEventListener("load", done, { once: true });
            }
        })
    ];
    function count() { ready += 1 / steps.length; }
    steps.forEach(function (step) { step.then(count, count); });

    function leave() {
        if (finished) {
            return;
        }
        finished = true;
        screen.style.setProperty("--progress", 1);
        screen.setAttribute("aria-valuenow", "100");
        screen.classList.add("is-leaving");
        ["wheel", "touchmove"].forEach(function (type) { screen.removeEventListener(type, hold); });
        setTimeout(function () {
            page.classList.remove("is-loading", "is-hurried");
            screen.remove();
        }, calm ? 0 : 700);
    }

    /** The page below does not scroll while it cannot be seen. */
    function hold(event) {
        event.preventDefault();
    }
    ["wheel", "touchmove"].forEach(function (type) { screen.addEventListener(type, hold, { passive: false }); });
    // Someone who already uses the keyboard does not have to wait.
    addEventListener("keydown", leave, { once: true });
    if (page.classList.contains("is-hurried")) {
        leave();
    }
    setTimeout(leave, LONGEST);

    requestAnimationFrame(function draw(now) {
        if (finished) {
            return;
        }
        var time = calm ? 1 : Math.min(1, Math.max(0, now - began) / ENTRANCE);
        // Never further than what is loaded, and smooth on the way there.
        var goal = Math.min(ready > 0.99 ? 1 : ready, 1 - Math.pow(1 - time, 2));
        // By time, not by frame: a slow device does not wait longer.
        shown = calm ? goal : shown + (goal - shown) * (1 - Math.exp(-Math.max(0, now - last) / 70));
        last = now;
        screen.style.setProperty("--progress", shown.toFixed(3));
        screen.setAttribute("aria-valuenow", String(Math.round(shown * 100)));
        if (shown > 0.985) {
            leave();
        } else {
            requestAnimationFrame(draw);
        }
    });
}());
