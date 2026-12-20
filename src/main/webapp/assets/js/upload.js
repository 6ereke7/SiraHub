/* Forms with a CV: checks the file before it is sent, and sends a form only once.
   Without JavaScript the server does the same checks. */
(function () {
    "use strict";
    var MAX_BYTES = 5 * 1024 * 1024; // the same as in CvStorage.java

    var input = document.getElementById("cv");
    if (input) {
        var error = document.getElementById("cv-error");
        var check = function () {
            var file = input.files[0];
            var message = !file ? "" : !/\.(pdf|docx?)$/i.test(file.name) ? input.dataset.typeError
                : file.size > MAX_BYTES ? input.dataset.sizeError : "";
            error.textContent = message;
            error.hidden = !message;
            input.setAttribute("aria-invalid", String(Boolean(message)));
            return !message;
        };
        input.addEventListener("change", check);
        input.form.addEventListener("submit", function (event) {
            if (input.files.length && !check()) {
                event.preventDefault();
                input.focus();
            }
        });
    }

    document.querySelectorAll(".area form").forEach(function (form) {
        var submit = form.querySelector("[type=submit]");
        form.addEventListener("submit", function (event) {
            submit.disabled = !event.defaultPrevented;
        });
        // The Back button can bring the page back as it was left.
        window.addEventListener("pageshow", function () { submit.disabled = false; });
    });
}());
