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

    /* Opening: the giant word shrinks into the hero ------------------------ */

    var opening = document.querySelector(".opening");
    var pin, word, photo, letters, shape, zoom;

    /** Reads the letter outline as [command, x, y, x, y...]. H and V become L. */
    function readPath(text) {
        var x = 0, y = 0;
        return text.match(/[MLQHVZ][^MLQHVZ]*/g).map(function (part) {
            var command = part[0];
            var n = (part.slice(1).match(/-?[\d.]+/g) || []).map(Number);
            if (command === "H") {
                n = [n[0], y];
                command = "L";
            } else if (command === "V") {
                n = [x, n[0]];
                command = "L";
            }
            if (n.length) {
                x = n[n.length - 2];
                y = n[n.length - 1];
            }
            return [command].concat(n);
        });
    }

    /** Turns the zoom on where the whole hero fits on the screen. */
    function prepareZoom() {
        opening.classList.remove("opening--zoom", "opening--compact", "is-settled");
        word.style.clipPath = photo.style.transform = "";
        zoom = null;
        if (innerWidth < 700 || calm.matches) {
            return;
        }
        opening.style.setProperty("--p", 0);
        opening.classList.add("opening--zoom");
        var width = pin.clientWidth, height = pin.clientHeight;
        var inner = opening.querySelector(".hero__inner");
        opening.style.setProperty("--u", height / 100 + "px");
        if (inner.offsetHeight > height) {
            opening.classList.add("opening--compact");
        }
        if (inner.offsetHeight > height + 1) {
            opening.classList.remove("opening--zoom", "opening--compact");
            return;
        }
        var area = pin.getBoundingClientRect();
        var box = letters.getBoundingClientRect();
        var big = Math.min(width * 0.96 / 1619, height * 0.94 / 714);
        zoom = {
            width: width, height: height, big: big,
            small: box.width / 1619,
            // The middle of the word in its place in the hero
            x: box.left - area.left + box.width / 2,
            y: box.top - area.top + box.height / 2
        };
        photo.style.width = 1619 * big + "px";
        photo.style.height = 714 * big + "px";
        drawZoom();
    }

    /** Draws the word for the current scroll position: giant at the top, in its place at the end. */
    function drawZoom() {
        if (!zoom) {
            return;
        }
        var start = opening.getBoundingClientRect().top - header.offsetHeight;
        var p = clamp(-start / (opening.offsetHeight - zoom.height));
        var t = clamp(p / 0.8);
        var ease = t * t * (3 - 2 * t);
        opening.style.setProperty("--p", p.toFixed(4));
        opening.classList.toggle("is-settled", t === 1);
        var scale = zoom.big * Math.pow(zoom.small / zoom.big, ease);
        var left = zoom.width / 2 + (zoom.x - zoom.width / 2) * ease - 1619 * scale / 2;
        var top = zoom.height / 2 + (zoom.y - zoom.height / 2) * ease - 714 * scale / 2;
        // 3% larger than the letters, exactly like the photo in the hero
        photo.style.transform = "translate(" + (left - 1619 * scale * 0.015) + "px," + (top - 714 * scale * 0.015)
            + "px) scale(" + scale / zoom.big * 1.03 + ")";
        word.style.clipPath = "path('" + shape.map(function (part) {
            return part[0] + part.slice(1).map(function (n, index) {
                return (index % 2 ? top + (n - 86) * scale : left + n * scale).toFixed(1);
            }).join(" ");
        }).join("") + "')";
    }

    if (opening && window.CSS && CSS.supports("clip-path", "path('M0 0')")) {
        pin = opening.querySelector(".opening__pin");
        word = opening.querySelector(".opening__word");
        photo = word.querySelector("img");
        letters = opening.querySelector(".hero__sira svg");
        shape = readPath(document.getElementById("sira-letters").getAttribute("d"));
        prepareZoom();
        document.fonts.ready.then(prepareZoom);
        addEventListener("resize", prepareZoom);
        calm.addEventListener("change", prepareZoom);
        // Someone who tabs back to the search must see it.
        opening.querySelector(".hero").addEventListener("focusin", function () {
            if (zoom && !opening.classList.contains("is-settled")) {
                scrollTo({ top: opening.offsetHeight - zoom.height });
            }
        });
        // The city moves a little with the pointer.
        opening.addEventListener("pointermove", function (event) {
            if (zoom && event.pointerType === "mouse" && opening.classList.contains("is-settled")) {
                letters.style.setProperty("--x", ((0.5 - event.clientX / innerWidth) * 36).toFixed(1) + "px");
                letters.style.setProperty("--y", ((0.5 - event.clientY / innerHeight) * 18).toFixed(1) + "px");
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
                drawZoom();
                followReader();
            });
        }
    }
    addEventListener("scroll", onScroll, { passive: true });
    addEventListener("resize", onScroll);
    followReader();
}());
