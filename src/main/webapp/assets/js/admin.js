/* Admin tools: a form with data-confirm asks before it is sent (deleting a category, moving its vacancies).
   Without JavaScript the form is sent directly, and the server still checks everything. */
(function () {
    "use strict";
    document.addEventListener("submit", function (event) {
        var form = event.target.closest("form[data-confirm]");
        if (form && !window.confirm(form.getAttribute("data-confirm"))) {
            event.preventDefault();
        }
    });
}());
