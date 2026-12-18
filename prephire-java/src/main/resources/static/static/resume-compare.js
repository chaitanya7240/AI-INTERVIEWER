const byId = id => document.getElementById(id);
const job = byId("job-text");
const resume = byId("resume-text");
const tabs = [...document.querySelectorAll("[role=tab]")];
const editors = [job, resume];
const view = byId("view");
const notice = byId("notice");
const feedback = byId("feedback");
const fileInput = byId("import-file");
const example = byId("example");
let timer;
let activeRequest;

function showTab(id) {
    for (const tab of tabs) {
        const selected = tab.id === id;
        tab.setAttribute("aria-selected", selected);
        tab.tabIndex = selected ? 0 : -1;
        if (selected) tab.focus({preventScroll: true});
    }
    view.setAttribute("aria-labelledby", id);
    byId("job-panel").hidden = id !== "both" && id !== "job";
    byId("resume-panel").hidden = id !== "both" && id !== "resume";
    byId("changes-panel").hidden = id !== "changes";
    byId("review").hidden = id === "changes";
    editors.forEach(syncScroll);
}

tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => showTab(tab.id));
    tab.addEventListener("keydown", event => {
        const targets = {ArrowLeft: index - 1, ArrowRight: index + 1, Home: 0, End: tabs.length - 1};
        if (!Object.hasOwn(targets, event.key)) return;
        event.preventDefault();
        showTab(tabs[(targets[event.key] + tabs.length) % tabs.length].id);
    });
});
byId("review").addEventListener("click", () => showTab("changes"));
byId("revise").addEventListener("click", () => {
    showTab("resume");
    resume.focus();
});

// The textareas handle selection, typing and undo. Only the background layer is marked up.
function syncScroll(editor) {
    const layer = editor.previousElementSibling;
    layer.scrollTop = editor.scrollTop;
    layer.scrollLeft = editor.scrollLeft;
}

function paint(editor, spans) {
    const text = editor.value;
    const content = document.createDocumentFragment();
    let start = 0;
    for (const span of spans) {
        content.append(text.slice(start, span.start));
        const mark = document.createElement("mark");
        if (!span.matched) mark.className = "missing";
        mark.textContent = text.slice(span.start, span.end);
        content.append(mark);
        start = span.end;
    }
    content.append(text.slice(start), text.endsWith("\n") ? "\n" : "");
    editor.previousElementSibling.replaceChildren(content);
    syncScroll(editor);
}

function fillList(id, items) {
    byId(id).replaceChildren(...items.map(item => {
        const row = document.createElement("li");
        row.textContent = item;
        return row;
    }));
}

function display({result, job: jobSpans, resume: resumeSpans}) {
    const total = result.matched.length + result.missing.length;
    const checks = result.passed.length + result.suggestions.length;
    byId("score-bar").hidden = false;
    byId("score-basis").textContent = result.basis;
    byId("score").textContent = result.score + "/100";
    byId("breakdown").textContent = total
        ? result.matched.length + " of " + total + " recognized skill requirements matched"
        : "Add a job description to match skills";
    const optional = result.preferredMatched.length + result.preferredMissing.length;
    byId("match-count").textContent = total
        ? "Resume checks " + result.passed.length + "/" + checks
            + (optional ? " · Preferred " + result.preferredMatched.length + "/" + optional : "")
        : result.passed.length + " of " + checks + " resume checks passed";
    byId("score-note").textContent = total
        ? (total < 3 ? "Few skills recognized. Check that the full requirements are included. " : "")
            + "The score measures skill mentions only. It cannot verify experience or predict shortlisting."
        : "Each check counts equally. A job match needs a role or job description.";
    byId("optional-review").hidden = !optional;
    byId("optional-found").textContent = "Found in your resume — " + (result.preferredMatched.join(", ") || "None");
    byId("optional-missing").textContent = "Not found — " + (result.preferredMissing.join(", ") || "None");
    byId("empty-changes").hidden = true;
    byId("recommendations").hidden = false;
    byId("skill-review").hidden = !total;
    fillList("matched", result.matched);
    fillList("missing", result.missing);
    byId("no-matched-skills").hidden = result.matched.length > 0;
    byId("missing-title").textContent = result.missing.length ? "Skills missing from your resume" : "All skills matched";
    byId("missing-note").textContent = result.missing.length
        ? "Only add a skill if you can describe how you used it."
        : "Your resume covers all scored skill requirements.";
    fillList("suggestions", result.suggestions.length ? result.suggestions : ["All resume checks passed."]);
    byId("checks-title").textContent = result.passed.length + " of " + checks + " resume checks passed";
    fillList("checks", result.passed);
    paint(job, jobSpans);
    paint(resume, resumeSpans);
}

async function post(path, body, signal) {
    const response = await fetch("/resume-compare/" + path, {method: "POST", body, signal});
    if (!response.headers.get("content-type")?.includes("application/json")) {
        throw new Error("Could not read the response. Check your connection and try again.");
    }
    const data = await response.json();
    if (!response.ok) throw new Error(data.msg || "Check your input and try again.");
    return data;
}

function resetResult() {
    byId("score-bar").hidden = true;
    byId("recommendations").hidden = true;
    byId("empty-changes").hidden = false;
    for (const editor of editors) editor.previousElementSibling.replaceChildren();
}

async function analyze() {
    const request = new AbortController();
    activeRequest = request;
    try {
        // URLSearchParams preserves textarea LF offsets. Multipart encoding would convert each LF to CRLF.
        const fields = new URLSearchParams({resume: resume.value, description: job.value});
        const result = await post("check", fields, request.signal);
        if (request.signal.aborted) return;
        display(result);
    } catch (error) {
        if (request.signal.aborted) return;
        resetResult();
        feedback.textContent = error.message;
    } finally {
        if (request === activeRequest) {
            view.removeAttribute("aria-busy");
            activeRequest = null;
        }
    }
}

function update(delay = 0) {
    clearTimeout(timer);
    activeRequest?.abort();
    activeRequest = null;
    feedback.textContent = "";
    byId("copy-status").textContent = "";
    byId("copy").disabled = !resume.value.trim();
    for (const editor of editors) {
        const words = editor.value.trim().match(/\S+/g)?.length || 0;
        byId(editor === job ? "job-count" : "resume-count").textContent = words + (words === 1 ? " word" : " words");
    }
    example.textContent = job.value || resume.value ? "Clear both" : "Try an example";
    if (!resume.value.trim()) {
        view.removeAttribute("aria-busy");
        resetResult();
        return;
    }
    view.setAttribute("aria-busy", "true");
    timer = setTimeout(analyze, delay);
}

const resizing = new ResizeObserver(entries => entries.forEach(({target}) => syncScroll(target)));
for (const editor of editors) {
    resizing.observe(editor);
    editor.addEventListener("scroll", () => syncScroll(editor));
    editor.addEventListener("input", () => {
        notice.textContent = "";
        editor.previousElementSibling.replaceChildren();
        update(350);
    });
}

example.addEventListener("click", () => {
    if (job.value || resume.value) {
        if (!confirm("Clear the job description and resume, including your edits?")) return;
        resume.value = job.value = "";
    } else {
        job.value = "Junior Java Developer\n\nAbout the role\nBuild web services for an online learning platform. Work with the product team to improve course search and enrollment.\n\nKey skills\nJava, Spring Boot, SQL, Git and Docker\n\nResponsibilities\nBuild and test REST APIs. Write unit tests and deploy services on AWS.";
        resume.value = "Alex Morgan\nalex@example.com  ·  202-555-0142\n\nSUMMARY\nComputer science graduate with experience building web applications using Java and Spring Boot.\n\nSKILLS\nJava, SQL, Git, Spring Boot and PostgreSQL\n\nPROJECTS\nCourse finder\nBuilt 4 REST APIs for course search and enrollment. Used SQL to filter courses by start date and subject.\n\nEDUCATION\nBachelor of Science in Computer Science";
    }
    notice.textContent = "";
    showTab("both");
    update();
});

byId("upload").addEventListener("click", () => fileInput.click());
fileInput.addEventListener("change", async () => {
    const file = fileInput.files[0];
    fileInput.value = "";
    if (!file) return;
    if (file.size > 10 * 1024 * 1024) {
        notice.textContent = "Choose a PDF that is 10 MB or smaller.";
        return;
    }
    if (resume.value && !confirm("Replace the current resume text with this PDF?")) return;
    const data = new FormData();
    data.append("resume_pdf", file);
    notice.textContent = "Reading your PDF…";
    byId("upload").disabled = example.disabled = resume.readOnly = true;
    try {
        const imported = await post("pdf", data);
        resume.value = imported.text;
        resume.scrollTop = 0;
        notice.textContent = "";
        if (byId("resume-panel").hidden) showTab("both");
        update();
    } catch (error) {
        notice.textContent = error.message;
    } finally {
        byId("upload").disabled = example.disabled = resume.readOnly = false;
    }
});

const paper = resume.parentElement;
byId("wrap").addEventListener("click", () => {
    const nowrap = paper.classList.toggle("unwrapped");
    resume.wrap = nowrap ? "off" : "soft";
    byId("wrap").setAttribute("aria-pressed", !nowrap);
    syncScroll(resume);
});
function stepper(decrease, increase, property, value, min, max, step, unit) {
    function adjust(delta) {
        value = Math.round((value + delta) * 10) / 10;
        paper.style.setProperty(property, value + unit);
        byId(decrease).disabled = value <= min;
        byId(increase).disabled = value >= max;
        syncScroll(resume);
    }
    byId(decrease).addEventListener("click", () => adjust(-step));
    byId(increase).addEventListener("click", () => adjust(step));
}
stepper("smaller", "larger", "--size", 15, 12, 24, 1, "px");
stepper("tighter", "looser", "--leading", 1.8, 1.2, 2.4, .2, "");
byId("edit").addEventListener("click", () => resume.focus());
byId("copy").addEventListener("click", async () => {
    try {
        await navigator.clipboard.writeText(resume.value);
        byId("copy-status").textContent = "Resume copied.";
    } catch {
        resume.select();
        byId("copy-status").textContent = "Text selected. Use your device’s Copy command.";
    }
});
update();
