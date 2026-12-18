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
        return { link: link, target: document.getElementById(link.hash.slice(1)) };
    }).filter(function (item) { return item.target; });
    var currentStep;

    function followReader() {
        var middle = innerHeight * 0.45;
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

    /* Opening: the city through the giant word ------------------------------ */

    /*
     * opening.jspf has a photo behind a white field, and an SVG mask that cuts the word out of
     * the field. ScrollTrigger only shrinks the letters inside the mask, so the field never shows
     * an edge. "scrub: true" ties every frame to the scroll position: nothing runs by itself.
     */
    var opening = document.querySelector(".opening");
    var WORD = { width: 1619, height: 714 };
    var CITY = { width: 2560, height: 1251 };

    function startOpening() {
        var pin = opening.querySelector(".opening__pin");
        var inner = opening.querySelector(".hero__inner");
        var slot = opening.querySelector(".hero__sira svg");
        var letters = opening.querySelector(".opening__letters");
        var city = opening.querySelector(".opening__city");
        var view = { zoom: 0 };
        var word, photo;

        /** Finds the word and the photo at both ends of the scroll. Runs again when the window changes. */
        function measure() {
            var height = document.documentElement.clientHeight - header.offsetHeight;
            opening.classList.remove("opening--compact");
            opening.style.setProperty("--u", height / 100 + "px");
            if (innerWidth > 700 && inner.offsetHeight > height) {
                opening.classList.add("opening--compact");
            }
            var area = pin.getBoundingClientRect();
            var box = slot.getBoundingClientRect();
            // Giant: larger than the screen, but never so large that the word cannot be recognised
            var big = Math.max(area.width * 1.3 / WORD.width,
                Math.min(height * 1.3 / WORD.height, area.width * 1.9 / WORD.width));
            word = {
                from: { scale: big, x: (area.width - WORD.width * big) / 2, y: (height - WORD.height * big) / 2 },
                to: { scale: box.width / WORD.width, x: box.left - area.left, y: box.top - area.top }
            };

            var cover = 1.3 * Math.max(area.width / CITY.width, area.height / CITY.height);
            photo = {
                from: {
                    scale: cover,
                    x: (area.width - CITY.width * cover) / 2,
                    y: (area.height - CITY.height * cover) * 0.55
                }
            };
            // At the end the city is as small as it can be while it still fills the letters all the way.
            var edge = function (start, wordStart, wordEnd) {
                var close = wordEnd - box.width * 0.02;
                return wordStart < start ? Math.min(close, start * wordEnd / wordStart) : close;
            };
            var right = function (at, size, total) { return total - at.x - size.width * at.scale; };
            var bottom = function (at, size, total) { return total - at.y - size.height * at.scale; };
            var left = edge(photo.from.x, word.from.x, word.to.x);
            var top = edge(photo.from.y, word.from.y, word.to.y);
            var end = area.width - edge(right(photo.from, CITY, area.width), right(word.from, WORD, area.width),
                right(word.to, WORD, area.width));
            var floor = area.height - edge(bottom(photo.from, CITY, area.height),
                bottom(word.from, WORD, area.height), bottom(word.to, WORD, area.height));
            var small = Math.max((end - left) / CITY.width, (floor - top) / CITY.height);
            photo.to = { scale: small, x: left - (CITY.width * small - (end - left)) / 2, y: floor - CITY.height * small };
        }

        function matrix(item) {
            var at = function (name) { return item.from[name] + (item.to[name] - item.from[name]) * view.zoom; };
            return "matrix(" + [at("scale"), 0, 0, at("scale"), at("x"), at("y")].join(",") + ")";
        }

        function draw() {
            letters.setAttribute("transform", matrix(word));
            city.style.transform = matrix(photo);
        }

        opening.classList.add("opening--live");
        measure();

        var scroll = gsap.timeline({
            defaults: { ease: "none" },
            scrollTrigger: {
                trigger: opening,
                start: function () { return "top " + header.offsetHeight; },
                end: function () { return "+=" + (opening.offsetHeight - pin.offsetHeight); },
                scrub: true,
                onRefreshInit: measure,
                onRefresh: draw,
                onUpdate: function (trigger) {
                    opening.classList.toggle("is-settled", trigger.progress > 0.84);
                }
            }
        });
        scroll.to(view, { zoom: 1, duration: 0.72, ease: "power2.out", onUpdate: draw }, 0)
            .to(".opening__prompt", { opacity: 0, duration: 0.1 }, 0)
            .fromTo(".hero h1", { clipPath: "inset(100% -10% 0% -10%)", scale: 1.06 },
                { clipPath: "inset(0% -10% -10% -10%)", scale: 1, duration: 0.34 }, 0.3)
            .fromTo(".hero__intro, .hero__search, .hero__sira figcaption", { opacity: 0, y: 48 },
                { opacity: 1, y: 0, duration: 0.3 }, 0.48)
            .to({}, { duration: 0.14 }, 0.78);
        draw();

        // Someone who tabs to the search must see it.
        function showHero() {
            if (!opening.classList.contains("is-settled")) {
                scrollTo({ top: scroll.scrollTrigger.end });
            }
        }
        inner.addEventListener("focusin", showHero);
        // Fonts change the size of the hero, so the place of the word is measured again.
        var refresh = function () { ScrollTrigger.refresh(); };
        document.fonts.addEventListener("loadingdone", refresh);

        return function () {
            document.fonts.removeEventListener("loadingdone", refresh);
            inner.removeEventListener("focusin", showHero);
            opening.classList.remove("opening--live", "opening--compact", "is-settled");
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

    // home.css hides the hero until here, so it does not flash before the giant word.
    if (opening) {
        opening.classList.add("is-ready");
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
