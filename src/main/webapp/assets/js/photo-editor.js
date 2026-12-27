/* The photo editor (common/photo-editor.jspf). A picture chosen in a file field with
   data-photo-edit is not uploaded at once: it opens here first, where it can be moved (drag or
   arrow keys), zoomed (slider, wheel, pinch, + and -), turned and, for post photos, given another
   shape. "Cancel" leaves the field empty. "Apply" puts the edited picture, a JPEG, in the field;
   with data-photo-submit the form is sent too.
   Kinds: "square" (profile photo, 800 x 800), "cover" (4 by 1, 1584 x 396), "free" (post photo).
   Browsers without <dialog> or without a way to put a file in a field keep the plain upload. */
(function () {
    "use strict";

    var dialog = document.querySelector("[data-photo-editor]");
    if (!dialog || typeof dialog.showModal !== "function" || !canSetFiles()) {
        return;
    }

    var MAX_SOURCE = 25 * 1024 * 1024;
    var MAX_ZOOM = 4;
    var POST_SIDE = 2048;
    var SHAPES = { "1:1": 1, "4:5": 0.8, "16:9": 16 / 9 };

    var stage = dialog.querySelector("[data-pe-stage]");
    var canvas = dialog.querySelector("[data-pe-canvas]");
    var preview = dialog.querySelector("[data-pe-preview]");
    var range = dialog.querySelector("[data-pe-range]");
    var ratios = dialog.querySelector("[data-pe-ratios]");
    var problem = dialog.querySelector("[data-pe-error]");
    var confirmButton = dialog.querySelector("[data-pe-confirm]");
    var context = canvas.getContext("2d");

    var input = null;   // the file field being edited
    var image = null;   // the picture, loaded
    var imageUrl = null;
    var kind = "free";
    var shape = "original";
    var state = { zoom: 1, x: 0, y: 0, turn: 0 };
    var pointers = {};
    var pinch = null;
    var done = false;

    function canSetFiles() {
        try {
            return typeof DataTransfer === "function" && !!new DataTransfer().items;
        } catch (e) {
            return false;
        }
    }

    // The editor sees the choice before anything else on the page, also before the composer.
    document.addEventListener("change", function (event) {
        var field = event.target;
        if (!field.matches || !field.matches("input[type=file][data-photo-edit]")) {
            return;
        }
        if (field.hasAttribute("data-pe-edited")) {
            // The edited picture was just put in: let the page see it.
            field.removeAttribute("data-pe-edited");
            return;
        }
        var file = field.files && field.files[0];
        if (!file) {
            return;
        }
        event.stopImmediatePropagation();
        open(field, file);
    }, true);

    function open(field, file) {
        input = field;
        kind = field.getAttribute("data-photo-edit") || "free";
        shape = kind === "free" ? "original" : kind;
        // Nothing is uploaded until "Apply".
        field.value = "";
        showProblem("");
        if (!/^image\/(jpeg|png)$/.test(file.type)) {
            tell(field, dialog.getAttribute("data-not-image"));
            return;
        }
        if (file.size > MAX_SOURCE) {
            tell(field, dialog.getAttribute("data-too-big"));
            return;
        }
        release();
        imageUrl = URL.createObjectURL(file);
        var picture = new Image();
        picture.onload = function () {
            image = picture;
            ratios.hidden = kind !== "free";
            var original = ratios.querySelector("input[value=original]");
            if (original) {
                original.checked = true;
            }
            confirmButton.querySelector("[data-pe-apply]").hidden = field.hasAttribute("data-photo-submit");
            confirmButton.querySelector("[data-pe-save]").hidden = !field.hasAttribute("data-photo-submit");
            confirmButton.disabled = false;
            done = false;
            reset();
            dialog.showModal();
            layout();
            canvas.focus();
        };
        picture.onerror = function () {
            release();
            tell(field, dialog.getAttribute("data-failed"));
        };
        picture.src = imageUrl;
    }

    /** A message next to the field when the editor cannot open: the page's own error line, or an alert. */
    function tell(field, message) {
        var form = field.form;
        var line = form && form.querySelector("[data-media-error], [data-photo-error]");
        if (line) {
            line.textContent = message;
            line.hidden = false;
        } else {
            window.alert(message);
        }
    }

    function release() {
        if (imageUrl) {
            URL.revokeObjectURL(imageUrl);
        }
        imageUrl = null;
        image = null;
    }

    function showProblem(message) {
        problem.textContent = message || "";
        problem.hidden = !message;
    }

    /** Width divided by height of the frame. */
    function ratio() {
        if (shape === "square") {
            return 1;
        }
        if (shape === "cover") {
            return 4;
        }
        if (SHAPES[shape]) {
            return SHAPES[shape];
        }
        var size = turned();
        return size.w / size.h;
    }

    /** The picture's size after turning. */
    function turned() {
        var sideways = state.turn % 180 !== 0;
        return {
            w: sideways ? image.naturalHeight : image.naturalWidth,
            h: sideways ? image.naturalWidth : image.naturalHeight
        };
    }

    /** Sizes the frame to the space it has, keeping the shape. */
    function layout() {
        if (!image) {
            return;
        }
        stage.setAttribute("data-shape", kind === "square" ? "round" : "rect");
        var room = stage.parentNode.clientWidth || 320;
        var tallest = Math.max(180, Math.min(window.innerHeight * 0.5, 460));
        var r = ratio();
        var width = Math.min(room, 640);
        var height = width / r;
        if (height > tallest) {
            height = tallest;
            width = height * r;
        }
        var scale = window.devicePixelRatio || 1;
        canvas.style.width = Math.round(width) + "px";
        canvas.style.height = Math.round(height) + "px";
        canvas.width = Math.round(width * scale);
        canvas.height = Math.round(height * scale);
        var previewWidth = kind === "cover" ? 240 : (kind === "square" ? 120 : 160);
        preview.style.width = previewWidth + "px";
        preview.style.height = Math.round(previewWidth / r) + "px";
        preview.width = Math.round(previewWidth * scale);
        preview.height = Math.round(previewWidth / r * scale);
        preview.setAttribute("data-shape", kind === "square" ? "round" : "rect");
        clamp();
        draw();
    }

    /** How many canvas pixels one picture pixel takes at this zoom: the picture always fills the frame. */
    function factor(width, height) {
        var size = turned();
        return Math.max(width / size.w, height / size.h) * state.zoom;
    }

    /** The picture may not be moved so far that the frame shows an empty edge. Offsets are 0..1 of the frame. */
    function clamp() {
        var size = turned();
        var k = factor(1, 1 / ratio());
        var spareX = Math.max(0, (size.w * k - 1) / 2);
        var spareY = Math.max(0, (size.h * k - 1 / ratio()) / 2);
        state.x = Math.max(-spareX, Math.min(spareX, state.x));
        state.y = Math.max(-spareY, Math.min(spareY, state.y));
    }

    /** Draws the picture as it will be saved, on any canvas of the frame's shape. */
    function paint(target, width, height) {
        var ctx = target.getContext("2d");
        var k = factor(width, height);
        ctx.save();
        ctx.fillStyle = "#ffffff";
        ctx.fillRect(0, 0, width, height);
        ctx.imageSmoothingEnabled = true;
        ctx.imageSmoothingQuality = "high";
        ctx.translate(width / 2 + state.x * width, height / 2 + state.y * width);
        ctx.rotate(state.turn * Math.PI / 180);
        ctx.scale(k, k);
        ctx.drawImage(image, -image.naturalWidth / 2, -image.naturalHeight / 2);
        ctx.restore();
    }

    function draw() {
        if (!image) {
            return;
        }
        paint(canvas, canvas.width, canvas.height);
        paint(preview, preview.width, preview.height);
        range.value = String(state.zoom);
        range.setAttribute("aria-valuetext", Math.round(state.zoom * 100) + "%");
    }

    function reset() {
        state = { zoom: 1, x: 0, y: 0, turn: 0 };
        range.value = "1";
    }

    function zoomTo(value, aroundX, aroundY) {
        var before = state.zoom;
        var next = Math.max(1, Math.min(MAX_ZOOM, value));
        if (next === before) {
            return;
        }
        // Keeps the point under the finger or the pointer in place.
        var ax = aroundX || 0;
        var ay = aroundY || 0;
        state.x = ax - (ax - state.x) * next / before;
        state.y = ay - (ay - state.y) * next / before;
        state.zoom = next;
        clamp();
        draw();
    }

    /** A point of the canvas as an offset from the middle, in frame widths. */
    function offset(event) {
        var box = canvas.getBoundingClientRect();
        return {
            x: (event.clientX - box.left - box.width / 2) / box.width,
            y: (event.clientY - box.top - box.height / 2) / box.width
        };
    }

    canvas.addEventListener("pointerdown", function (event) {
        canvas.setPointerCapture(event.pointerId);
        pointers[event.pointerId] = { x: event.clientX, y: event.clientY };
        var ids = Object.keys(pointers);
        if (ids.length === 2) {
            var a = pointers[ids[0]];
            var b = pointers[ids[1]];
            pinch = { distance: Math.hypot(a.x - b.x, a.y - b.y), zoom: state.zoom };
        }
        event.preventDefault();
    });

    canvas.addEventListener("pointermove", function (event) {
        var last = pointers[event.pointerId];
        if (!last) {
            return;
        }
        var ids = Object.keys(pointers);
        if (ids.length === 1) {
            var width = canvas.getBoundingClientRect().width;
            state.x += (event.clientX - last.x) / width;
            state.y += (event.clientY - last.y) / width;
            clamp();
            draw();
        }
        pointers[event.pointerId] = { x: event.clientX, y: event.clientY };
        if (ids.length === 2 && pinch) {
            var a = pointers[ids[0]];
            var b = pointers[ids[1]];
            var distance = Math.hypot(a.x - b.x, a.y - b.y);
            if (pinch.distance > 0) {
                zoomTo(pinch.zoom * distance / pinch.distance);
            }
        }
    });

    function lift(event) {
        delete pointers[event.pointerId];
        if (Object.keys(pointers).length < 2) {
            pinch = null;
        }
    }
    canvas.addEventListener("pointerup", lift);
    canvas.addEventListener("pointercancel", lift);

    canvas.addEventListener("wheel", function (event) {
        event.preventDefault();
        var point = offset(event);
        zoomTo(state.zoom * (event.deltaY < 0 ? 1.08 : 1 / 1.08), point.x, point.y);
    }, { passive: false });

    canvas.addEventListener("keydown", function (event) {
        var step = event.shiftKey ? 0.1 : 0.02;
        var moves = { ArrowLeft: [-step, 0], ArrowRight: [step, 0], ArrowUp: [0, -step], ArrowDown: [0, step] };
        if (moves[event.key]) {
            state.x += moves[event.key][0];
            state.y += moves[event.key][1];
            clamp();
            draw();
        } else if (event.key === "+" || event.key === "=") {
            zoomTo(state.zoom * 1.1);
        } else if (event.key === "-" || event.key === "_") {
            zoomTo(state.zoom / 1.1);
        } else {
            return;
        }
        event.preventDefault();
    });

    range.addEventListener("input", function () {
        zoomTo(Number(range.value));
    });

    dialog.querySelectorAll("[data-pe-zoom]").forEach(function (button) {
        button.addEventListener("click", function () {
            var factorStep = Number(button.getAttribute("data-pe-zoom")) > 0 ? 1.15 : 1 / 1.15;
            zoomTo(state.zoom * factorStep);
        });
    });

    dialog.querySelectorAll("[data-pe-rotate]").forEach(function (button) {
        button.addEventListener("click", function () {
            state.turn = (state.turn + Number(button.getAttribute("data-pe-rotate")) + 360) % 360;
            state.x = 0;
            state.y = 0;
            layout();
        });
    });

    dialog.querySelector("[data-pe-reset]").addEventListener("click", function () {
        reset();
        layout();
    });

    ratios.addEventListener("change", function (event) {
        if (event.target.name === "pe-ratio") {
            shape = event.target.value;
            state.x = 0;
            state.y = 0;
            layout();
        }
    });

    window.addEventListener("resize", function () {
        if (dialog.open) {
            layout();
        }
    });

    /** The size of the saved picture. */
    function outputSize() {
        if (kind === "square") {
            return { w: 800, h: 800 };
        }
        if (kind === "cover") {
            return { w: 1584, h: 396 };
        }
        // A post photo keeps the detail it has, up to 2048 pixels on the long side.
        var r = ratio();
        var k = factor(1, 1 / r);
        var w = 1 / k;
        var h = w / r;
        var scale = Math.min(1, POST_SIDE / Math.max(w, h));
        w = Math.round(w * scale);
        h = Math.round(h * scale);
        var grow = Math.max(1, 200 / Math.min(w, h));
        return { w: Math.round(w * grow), h: Math.round(h * grow) };
    }

    confirmButton.addEventListener("click", function () {
        if (!image || !input || done) {
            return;
        }
        confirmButton.disabled = true;
        var size = outputSize();
        var out = document.createElement("canvas");
        out.width = size.w;
        out.height = size.h;
        paint(out, size.w, size.h);
        out.toBlob(function (blob) {
            if (!blob) {
                confirmButton.disabled = false;
                showProblem(dialog.getAttribute("data-failed"));
                return;
            }
            done = true;
            var field = input;
            var name = (kind === "cover" ? "cover" : "photo") + ".jpg";
            var file = new File([blob], name, { type: "image/jpeg", lastModified: Date.now() });
            var transfer = new DataTransfer();
            transfer.items.add(file);
            field.files = transfer.files;
            close();
            field.setAttribute("data-pe-edited", "");
            field.dispatchEvent(new Event("change", { bubbles: true }));
            if (field.hasAttribute("data-photo-submit") && field.form) {
                showChosen(field, file);
                if (typeof field.form.requestSubmit === "function") {
                    field.form.requestSubmit();
                } else {
                    field.form.submit();
                }
            }
        }, "image/jpeg", 0.9);
    });

    /** On the photo and cover pages: the edited picture is shown while it is sent. */
    function showChosen(field, file) {
        var holder = field.form.querySelector("[data-photo-chosen]");
        if (holder) {
            holder.src = URL.createObjectURL(file);
            holder.hidden = false;
        }
    }

    function close() {
        if (dialog.open) {
            dialog.close();
        }
        release();
        pointers = {};
        pinch = null;
    }

    function cancel() {
        var field = input;
        close();
        if (field) {
            field.value = "";
            var label = field.id && document.querySelector("label[for='" + field.id + "']");
            (label || field).focus();
        }
    }

    dialog.querySelectorAll("[data-pe-cancel]").forEach(function (button) {
        button.addEventListener("click", cancel);
    });
    // Escape.
    dialog.addEventListener("cancel", function (event) {
        event.preventDefault();
        cancel();
    });
}());
