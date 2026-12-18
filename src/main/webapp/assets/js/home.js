/* Opens a job's details in the side panel. Without JavaScript, or in a browser
   without <dialog>, the details open inside the card. */
(function () {
    "use strict";
    var panel = document.querySelector(".panel");
    if (!panel || !panel.showModal) {
        return;
    }
    var body = panel.querySelector(".panel__body");

    function open(card) {
        var title = document.createElement("h3");
        title.id = "panel-title";
        title.textContent = card.querySelector("h3").textContent;
        body.replaceChildren(
            card.querySelector(".job-card__top").cloneNode(true),
            title,
            card.querySelector(".job-card__company").cloneNode(true),
            card.querySelector(".job-card__facts").cloneNode(true),
            card.querySelector(".job-card__text").cloneNode(true)
        );
        panel.showModal();
        panel.scrollTop = 0;
    }

    document.addEventListener("click", function (event) {
        var summary = event.target.closest(".job-card summary");
        if (summary) {
            event.preventDefault();
            open(summary.closest(".job-card"));
        }
    });
    // A click on the panel itself, not on something inside it, is a click on the backdrop.
    panel.addEventListener("click", function (event) {
        if (event.target === panel || event.target.closest(".panel__close")) {
            panel.close();
        }
    });
}());
