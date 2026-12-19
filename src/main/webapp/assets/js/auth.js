/* Account pages: shows a password, asks for the agreement, sends a form only once.
   Without JavaScript every form still works. */
(function () {
    "use strict";

    document.querySelectorAll(".field__show").forEach(function (button) {
        var input = button.parentNode.querySelector("input");
        var icon = button.querySelector("use");
        function show(visible) {
            input.type = visible ? "text" : "password";
            button.setAttribute("aria-pressed", String(visible));
            icon.setAttribute("href", icon.getAttribute("href").replace(/#.*/, visible ? "#eye" : "#eye-off"));
        }
        button.hidden = false;
        button.addEventListener("click", function () { show(input.type === "password"); });
        // Sent as a password, so the browser does not keep it as ordinary text.
        input.form.addEventListener("submit", function () { show(false); });
    });

    // The password can be checked by making it visible, so it is asked for once.
    var confirmation = document.getElementById("confirm-field");
    if (confirmation) {
        var repeated = confirmation.querySelector("input");
        confirmation.hidden = true;
        repeated.form.addEventListener("submit", function () {
            repeated.value = repeated.form.elements.password.value;
        });
    }

    var terms = document.getElementById("terms");
    if (terms) {
        var error = document.getElementById("terms-error");
        var update = function () {
            error.hidden = terms.checked;
            terms.setAttribute("aria-invalid", String(!terms.checked));
        };
        terms.form.addEventListener("submit", function (event) {
            if (!terms.checked) {
                event.preventDefault();
                update();
                terms.focus();
            }
        });
        terms.addEventListener("change", update);
    }

    // A second click while the server works must not send the form again.
    document.querySelectorAll(".auth form").forEach(function (form) {
        var submit = form.querySelector("[type=submit]");
        form.addEventListener("submit", function (event) {
            submit.disabled = !event.defaultPrevented;
        });
        // The Back button can bring the page back as it was left.
        window.addEventListener("pageshow", function () { submit.disabled = false; });
    });
}());
