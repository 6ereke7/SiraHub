/*
 * Home page: search while typing, job details in a side panel, and motion.
 * Everything on the page also works without this file.
 */
(function () {
    "use strict";
    var calm = matchMedia("(prefers-reduced-motion: reduce)");
    var all = function (selector, root) {
        return Array.prototype.slice.call((root || document).querySelectorAll(selector));
    };
    var clamp = function (value) {
        return Math.min(1, Math.max(0, value));
    };

    /* Side panel ---------------------------------------------------------- */

    var panel = document.querySelector(".panel");
    var hasPanel = Boolean(panel && panel.showModal);

    function openPanel(card) {
        var title = document.createElement("h3");
        title.id = "panel-title";
        title.textContent = card.querySelector("h3").textContent;
        panel.querySelector(".panel__body").replaceChildren(
            card.querySelector(".job-card__initial").cloneNode(true),
            title,
            card.querySelector(".job-card__company").cloneNode(true),
            card.querySelector(".job-card__facts").cloneNode(true),
            card.querySelector(".job-card__text").cloneNode(true)
        );
        panel.showModal();
        panel.scrollTop = 0;
    }

    if (hasPanel) {
        document.addEventListener("click", function (event) {
            var summary = event.target.closest(".job-card summary");
            if (summary) {
                event.preventDefault();
                openPanel(summary.closest(".job-card"));
            }
        });
        // A click on the panel itself, not on something inside it, is a click on the backdrop.
        panel.addEventListener("click", function (event) {
            if (event.target === panel || event.target.closest(".panel__close")) {
                panel.close();
            }
        });
    }

    /* Search -------------------------------------------------------------- */

    var form = document.querySelector(".search");
    var onResultsPage = Boolean(document.querySelector(".finder"));
    var request;

    /** Asks the server for a results page. Any earlier request is dropped. */
    function load(url) {
        if (request) {
            request.abort();
        }
        request = new AbortController();
        var address = new URL(url, location.href);
        address.searchParams.set("lang", document.documentElement.lang);
        return fetch(address, { signal: request.signal }).then(function (response) {
            if (!response.ok) {
                throw new Error("Search failed: " + response.status);
            }
            return response.text();
        }).then(function (html) {
            return new DOMParser().parseFromString(html, "text/html");
        });
    }

    function formUrl() {
        return form.action + "?" + new URLSearchParams(new FormData(form));
    }

    function whenTypingStops(action) {
        var timer;
        form.addEventListener("input", function () {
            clearTimeout(timer);
            timer = setTimeout(action, 300);
        });
        form.addEventListener("submit", function () {
            clearTimeout(timer);
        });
    }

    /** Results page: shows another search without loading the whole page again. */
    function showResults(url, options) {
        var board = document.getElementById("jobs");
        board.setAttribute("aria-busy", "true");
        load(url).then(function (page) {
            var focused = board.contains(document.activeElement)
                ? document.activeElement.getAttribute("href") : null;
            ["#jobs", ".fields__list", ".language"].forEach(function (selector) {
                var now = document.querySelector(selector);
                var next = page.querySelector(selector);
                if (now && next) {
                    now.replaceWith(next);
                }
            });
            all("input[type=hidden]", form).forEach(function (input) { input.remove(); });
            all(".search input", page).forEach(function (input) {
                if (input.type === "hidden") {
                    form.append(input);
                } else if (!options.typing) {
                    form.elements[input.name].value = input.value;
                }
            });
            if (options.remember) {
                history.pushState(null, "", url);
            } else if (options.typing) {
                history.replaceState(null, "", url);
            }
            if (focused !== null) {
                var same = all("#jobs a").filter(function (link) {
                    return link.getAttribute("href") === focused;
                })[0];
                (same || form.elements.q).focus({ preventScroll: true });
            }
            if (options.toTop) {
                scrollTo({ top: 0 });
            }
        }).catch(function (error) {
            if (error.name !== "AbortError") {
                location.href = url;
            }
        });
    }

    /** Front page: lists the first matches under the search field. */
    function showMatches() {
        var box = form.querySelector(".matches");
        if (!form.elements.q.value.trim() && !form.elements.location.value.trim()) {
            hideMatches();
            return;
        }
        if (!box) {
            box = document.createElement("div");
            box.className = "matches";
            var first = document.createElement("p");
            first.setAttribute("role", "status");
            first.textContent = form.dataset.loading + "…";
            box.append(first);
            form.append(box);
        }
        var status = box.querySelector("p");
        var url = formUrl();
        load(url).then(function (page) {
            var count = page.querySelector(".results-summary strong");
            if (!count) {
                // The server could not read the vacancies. Its own page explains that.
                box.remove();
                return;
            }
            var total = Number(count.textContent);
            status.textContent = total === 0 ? form.dataset.none
                : (total === 1 ? form.dataset.one : form.dataset.many).replace("{0}", total);
            var rows = all(".job-card", page).slice(0, 4).map(function (card) {
                var row = document.createElement("button");
                var company = document.createElement("small");
                row.type = "button";
                row.textContent = card.querySelector("h3").textContent;
                company.textContent = card.querySelector(".job-card__company").textContent;
                row.append(company);
                row.addEventListener("click", function () { openPanel(card); });
                return row;
            });
            if (total > 0) {
                var link = document.createElement("a");
                link.href = url;
                link.textContent = form.dataset.all;
                rows.push(link);
            }
            box.replaceChildren.apply(box, [status].concat(rows));
        }).catch(function (error) {
            if (error.name !== "AbortError") {
                box.remove();
            }
        });
    }

    function hideMatches() {
        var box = form.querySelector(".matches");
        if (request) {
            request.abort();
        }
        if (box) {
            box.remove();
        }
    }

    if (form && onResultsPage) {
        whenTypingStops(function () { showResults(formUrl(), { typing: true }); });
        form.addEventListener("submit", function (event) {
            event.preventDefault();
            showResults(formUrl(), { remember: true });
        });
        document.addEventListener("click", function (event) {
            var link = event.target.closest("#jobs a, .fields__list a");
            if (!link || event.ctrlKey || event.metaKey || event.shiftKey || event.button
                    || link.pathname !== new URL(form.action).pathname || !link.search) {
                return;
            }
            event.preventDefault();
            showResults(link.href, { remember: true, toTop: Boolean(link.closest(".pager, .fields__list")) });
        });
        addEventListener("popstate", function () { showResults(location.href, {}); });
    } else if (form && hasPanel) {
        whenTypingStops(showMatches);
        document.addEventListener("click", function (event) {
            if (!form.contains(event.target) && !event.target.closest(".panel")) {
                hideMatches();
            }
        });
        form.addEventListener("keydown", function (event) {
            if (event.key === "Escape") {
                hideMatches();
            }
        });
    }

    /* Header and process: follow the reader -------------------------------- */

    var header = document.querySelector(".site-header");
    var steps = all(".process__steps li");
    var record = document.querySelector(".record");
    var sections = all(".site-nav__pages a[href*='#']").map(function (link) {
        var target = document.getElementById(link.hash.slice(1));
        return { link: link, target: target && (target.closest("section") || target) };
    }).filter(function (item) { return item.target; });
    var currentStep;

    function followReader() {
        // At the end of the page the footer is being read, also when it is too short to reach the middle.
        var atEnd = scrollY + innerHeight > document.documentElement.scrollHeight - 2;
        var middle = innerHeight * (atEnd ? 0.95 : 0.45);
        header.classList.toggle("is-scrolled", scrollY > 8);
        sections.forEach(function (item) {
            var box = item.target.getBoundingClientRect();
            item.link.classList.toggle("is-active", box.top < middle && box.bottom > middle);
        });
        if (!record) {
            return;
        }
        var step = 1;
        steps.forEach(function (item, index) {
            if (item.getBoundingClientRect().top < innerHeight * 0.6) {
                step = index + 1;
            }
        });
        if (step === currentStep) {
            return;
        }
        currentStep = step;
        record.dataset.step = step;
        all("[data-from]", record).forEach(function (row) {
            row.classList.toggle("is-empty", Number(row.dataset.from) > step);
        });
        steps.forEach(function (item, index) {
            item.classList.toggle("is-ahead", index + 1 >= step);
            item.classList.toggle("is-current", index + 1 === step);
        });
    }

    /* Opening: the flight through the giant word into the city ------------- */

    /*
     * opening.jspf has a video of the city behind a white field, and an SVG mask that cuts the word out of
     * the field. ScrollTrigger makes the letters in the mask grow around one spot inside a letter until
     * that letter is larger than the screen. "scrub: true" ties every frame to the scroll position:
     * the camera never moves by itself, and scrolling up plays the flight backwards.
     */
    var opening = document.querySelector(".opening");
    var WORD = { width: 1619, height: 714 };
    var CITY = { width: 1600, height: 900 };
    // The widest spot in the letters, and the distance from there to the nearest edge
    var DOOR = { x: 528, y: 216, radius: 93 };

    function startOpening() {
        var pin = opening.querySelector(".opening__pin");
        var inner = opening.querySelector(".hero__inner");
        var slot = opening.querySelector(".hero__sira svg");
        var letters = opening.querySelector(".opening__letters");
        var field = opening.querySelector(".opening__field");
        var city = opening.querySelector(".opening__city");
        var statement = opening.querySelector(".statement");
        var flight = { done: 0 };
        var pan = gsap.parseEase("sine.inOut");
        var smooth = gsap.parseEase("power2.out");
        var screen, start, end, cityStart, cityEnd, cityArrives;

        /** The word after this part (0 to 1) of the flight: its scale and its top left corner. */
        function wordAt(done) {
            var scale = start.scale * Math.pow(end.scale / start.scale, done);
            var move = pan(Math.min(1, done / 0.7));
            return {
                scale: scale,
                x: start.x + (end.x - start.x) * move - DOOR.x * scale,
                y: start.y + (end.y - start.y) * move - DOOR.y * scale
            };
        }

        function cityAt(done) {
            var part = smooth(Math.min(1, done / cityArrives));
            var at = function (name) { return cityStart[name] + (cityEnd[name] - cityStart[name]) * part; };
            return { scale: at("scale"), x: at("x"), y: at("y") };
        }

        /** True if the video is behind every part of the word that is on the screen. */
        function isCovered(done) {
            var word = wordAt(done), photo = cityAt(done);
            return photo.x <= Math.max(0, word.x) + 0.5 && photo.y <= Math.max(0, word.y) + 0.5
                && photo.x + CITY.width * photo.scale >= Math.min(screen.width, word.x + WORD.width * word.scale) - 0.5
                && photo.y + CITY.height * photo.scale >= Math.min(screen.height, word.y + WORD.height * word.scale) - 0.5;
        }

        function fill(x, y, width, height) {
            var scale = Math.max(width / CITY.width, height / CITY.height);
            return { scale: scale, x: x + (width - CITY.width * scale) / 2, y: y + (height - CITY.height * scale) / 2 };
        }

        /** Finds the first and the last picture of the flight. Runs again when the window changes. */
        function measure() {
            var height = document.documentElement.clientHeight - header.offsetHeight;
            inner.style.transform = "";
            opening.classList.remove("opening--compact");
            opening.style.setProperty("--u", height / 100 + "px");
            opening.style.setProperty("--over", "0px");
            if (innerWidth > 760 && inner.offsetHeight > height) {
                opening.classList.add("opening--compact");
            }
            var over = Math.max(0, pin.offsetHeight - height);
            opening.style.setProperty("--over", over + "px");

            var area = pin.getBoundingClientRect();
            var box = slot.getBoundingClientRect();
            var scale = box.width / WORD.width;
            screen = { width: area.width, height: area.height };
            start = { scale: scale, x: box.left - area.left + DOOR.x * scale, y: box.top - area.top + DOOR.y * scale };
            end = {
                scale: Math.hypot(area.width, height) / 2 / DOOR.radius * 1.05,
                x: area.width / 2,
                y: over + height / 2
            };
            // At the start the video is exactly as large as the word, like in the figure.
            cityStart = fill(box.left - area.left, box.top - area.top, box.width, box.height);
            cityEnd = fill(0, 0, area.width, area.height);
            // The video must grow faster than the hole in front of it.
            for (cityArrives = 0.9; cityArrives > 0.05; cityArrives -= 0.05) {
                var covered = true;
                for (var i = 0; i <= 100 && covered; i++) {
                    covered = isCovered(i / 100);
                }
                if (covered) {
                    break;
                }
            }
        }

        function draw() {
            var done = flight.done;
            var word = wordAt(done), photo = cityAt(done);
            letters.setAttribute("transform", "matrix(" + [word.scale, 0, 0, word.scale, word.x, word.y].join(",") + ")");
            city.style.transform = "translate(" + photo.x + "px," + photo.y + "px) scale(" + photo.scale + ")";
            // The text is part of the same scene: it comes closer with the word and fades.
            var first = wordAt(0);
            var closer = word.scale / first.scale;
            inner.style.transform = done ? "translate(" + (word.x - first.x * closer) + "px,"
                + (word.y - first.y * closer) + "px) scale(" + closer + ")" : "";
            inner.style.opacity = 1 - clamp(done / 0.26);
            field.style.visibility = done === 1 ? "hidden" : "";
            opening.classList.toggle("is-flying", done > 0.04);
        }

        /** Loads the video when the page itself is ready, and plays it only while it is on the screen. */
        var watcher = new IntersectionObserver(function (entries) {
            if (!entries[entries.length - 1].isIntersecting) {
                city.pause();
                return;
            }
            if (!city.src) {
                city.src = innerWidth > 760 ? city.dataset.large : city.dataset.small;
            }
            // Some phones do not allow it, for example to save power. The picture stays then.
            city.play().catch(function () {});
        });
        function startVideo() {
            if (!(navigator.connection && navigator.connection.saveData)) {
                watcher.observe(pin);
            }
        }
        if (document.readyState === "complete") {
            startVideo();
        } else {
            addEventListener("load", startVideo);
        }

        opening.classList.add("opening--live");
        measure();

        var scroll = gsap.timeline({
            scrollTrigger: {
                trigger: pin,
                start: "bottom bottom",
                endTrigger: statement,
                end: "top bottom",
                scrub: true,
                onRefreshInit: measure,
                onRefresh: draw
            }
        });
        // The last part is a short rest: only the city, before the statement comes up.
        scroll.to(flight, { done: 1, duration: 0.88, ease: "sine.in", onUpdate: draw }, 0)
            .to({}, { duration: 0.12 }, 0.88);
        draw();

        // Someone who tabs back to the search must see it.
        function showHero() {
            if (flight.done > 0) {
                scrollTo({ top: scroll.scrollTrigger.start });
            }
        }
        inner.addEventListener("focusin", showHero);
        // Fonts change the size of the hero, so the place of the word is measured again.
        var refresh = function () { ScrollTrigger.refresh(); };
        document.fonts.addEventListener("loadingdone", refresh);

        return function () {
            removeEventListener("load", startVideo);
            watcher.disconnect();
            city.pause();
            document.fonts.removeEventListener("loadingdone", refresh);
            inner.removeEventListener("focusin", showHero);
            inner.style.transform = inner.style.opacity = "";
            opening.classList.remove("opening--live", "opening--compact", "is-flying");
        };
    }

    if (opening && window.gsap && window.ScrollTrigger) {
        gsap.registerPlugin(ScrollTrigger);
        // With reduced motion, the hero is simply there. GSAP undoes its own changes when this switches.
        gsap.matchMedia().add("(prefers-reduced-motion: no-preference)", startOpening);
        // The opening makes the page longer, so a link like #jobs is followed again once everything is loaded.
        addEventListener("load", function () {
            var target = location.hash && document.getElementById(location.hash.slice(1));
            var visit = performance.getEntriesByType("navigation")[0];
            if (target && visit && visit.type === "navigate") {
                document.fonts.ready.then(function () {
                    ScrollTrigger.refresh();
                    target.scrollIntoView({ behavior: "instant" });
                });
            }
        });
    }

    /* Parts that appear while scrolling ------------------------------------ */

    /** Counts up to the real number the server wrote on the page. */
    function countUp(element) {
        var end = Number(element.textContent);
        var began = performance.now();
        if (!(end > 4)) {
            return;
        }
        requestAnimationFrame(function tick(now) {
            var t = clamp((now - began) / 1100);
            element.textContent = Math.round(end * (1 - Math.pow(1 - t, 3)));
            if (t < 1) {
                requestAnimationFrame(tick);
            }
        });
    }

    if (!calm.matches && "IntersectionObserver" in window && !onResultsPage) {
        var watcher = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add("is-in");
                    all("[data-count]", entry.target).forEach(countUp);
                    watcher.unobserve(entry.target);
                }
            });
        }, { rootMargin: "0px 0px -8% 0px" });
        all(".board__head > *, .job-card, .empty, .fields__head, .fields__list li, .seekers__top > *, .journey li,"
            + " .process__head, .employers__top > *, .employers__roles > div, .standards > div,"
            + " .questions > *, .closing .container > *").forEach(function (element) {
            // Parts that are already on the screen stay as they are.
            if (element.getBoundingClientRect().top > innerHeight) {
                var place = Array.prototype.indexOf.call(element.parentNode.children, element);
                element.style.setProperty("--delay", (place % 6) * 0.07 + "s");
                element.classList.add("will-reveal");
                watcher.observe(element);
            }
        });
    }

    /* Scrolling: at most one update per frame ------------------------------ */

    var waiting = false;
    function onScroll() {
        if (!waiting) {
            waiting = true;
            requestAnimationFrame(function () {
                waiting = false;
                followReader();
            });
        }
    }
    addEventListener("scroll", onScroll, { passive: true });
    addEventListener("resize", onScroll);
    followReader();
}());
