/* Loading screen (loading.jspf): shown for 5 seconds while the page loads, then fades into it. */
(function () {
    "use strict";

    var VISIBLE = 5000;   // From the moment the screen appears. If the page is slower, it loads on behind.
    var FILLED = 4700;    // The ring is full a moment before the screen goes.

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
    var last = performance.now();
    var mark = performance.getEntriesByName("sirahub-loading")[0];
    var began = mark ? mark.startTime : last;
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
    setTimeout(leave, Math.max(0, began + VISIBLE - last));

    requestAnimationFrame(function draw(now) {
        if (finished) {
            return;
        }
        var time = calm ? 1 : Math.min(1, Math.max(0, now - began) / FILLED);
        // Never further than what is loaded, and smooth on the way there.
        var goal = Math.min(ready > 0.99 ? 1 : ready, 1 - Math.pow(1 - time, 2));
        // By time, not by frame: a slow device does not wait longer.
        shown = calm ? goal : shown + (goal - shown) * (1 - Math.exp(-Math.max(0, now - last) / 70));
        last = now;
        screen.style.setProperty("--progress", shown.toFixed(3));
        screen.setAttribute("aria-valuenow", String(Math.round(shown * 100)));
        requestAnimationFrame(draw);
    });
}());
