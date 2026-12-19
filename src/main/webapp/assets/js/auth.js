/* Login and registration: shows a password, remembers the email address, asks for the agreement.
   Without JavaScript both forms still work. */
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

    /* Remember me: only the email address, only in this browser, only if ticked. Never the password. */
    var login = document.getElementById("login-form");
    if (login) {
        var KEY = "sirahub.email";
        var email = login.elements.email;
        var remember = document.getElementById("remember");
        try {
            var kept = localStorage.getItem(KEY);
            remember.closest("label").hidden = false;
            document.getElementById("remember-hint").hidden = false;
            if (kept) {
                remember.checked = true;
                email.value = email.value || kept;
            }
            login.addEventListener("submit", function () {
                if (remember.checked && email.value.trim()) {
                    localStorage.setItem(KEY, email.value.trim());
                } else {
                    localStorage.removeItem(KEY);
                }
            });
        } catch (blocked) {
            // The browser does not allow storage, so the choice stays hidden.
        }
    }

    var register = document.getElementById("register-form");
    if (register) {
        var terms = document.getElementById("terms");
        var error = document.getElementById("terms-error");
        // The password can be checked by making it visible, so it is asked for once.
        document.getElementById("confirm-field").hidden = true;
        var update = function () {
            error.hidden = terms.checked;
            terms.setAttribute("aria-invalid", String(!terms.checked));
        };
        register.addEventListener("submit", function (event) {
            if (!terms.checked) {
                event.preventDefault();
                update();
                terms.focus();
                return;
            }
            register.elements.confirmPassword.value = register.elements.password.value;
        });
        terms.addEventListener("change", update);
    }
}());
