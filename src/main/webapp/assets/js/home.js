/* Turns the three "How it works" lists into tabs. Without JavaScript they
   stay visible one after another. */
(function () {
    "use strict";
    var box = document.querySelector(".roles");
    if (!box) {
        return;
    }
    var panels = Array.prototype.slice.call(box.querySelectorAll(".role"));
    var list = document.createElement("div");
    list.className = "role-tabs";
    list.setAttribute("role", "tablist");
    list.setAttribute("aria-labelledby", "how-heading");

    var tabs = panels.map(function (panel) {
        var heading = panel.querySelector("h3");
        var tab = document.createElement("button");
        tab.type = "button";
        tab.id = panel.id + "-tab";
        tab.textContent = heading.textContent.replace(/^For (.)/, function (match, first) {
            return first.toUpperCase();
        });
        tab.setAttribute("role", "tab");
        tab.setAttribute("aria-controls", panel.id);
        heading.classList.add("visually-hidden");
        panel.setAttribute("role", "tabpanel");
        panel.setAttribute("aria-labelledby", tab.id);
        list.appendChild(tab);
        return tab;
    });

    function select(index) {
        tabs.forEach(function (tab, i) {
            tab.setAttribute("aria-selected", String(i === index));
            tab.tabIndex = i === index ? 0 : -1;
            panels[i].hidden = i !== index;
        });
    }

    tabs.forEach(function (tab, i) {
        tab.addEventListener("click", function () {
            select(i);
        });
    });
    list.addEventListener("keydown", function (event) {
        var current = tabs.indexOf(document.activeElement);
        var next = { ArrowRight: current + 1, ArrowLeft: current - 1, Home: 0, End: tabs.length - 1 }[event.key];
        if (next === undefined) {
            return;
        }
        event.preventDefault();
        next = (next + tabs.length) % tabs.length;
        select(next);
        tabs[next].focus();
    });

    box.classList.add("has-tabs");
    box.insertBefore(list, box.firstChild);
    select(0);
}());
