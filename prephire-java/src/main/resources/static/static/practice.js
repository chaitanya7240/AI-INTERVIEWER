"use strict";
const get = id => document.getElementById(id);
const main = document.querySelector("main");
const create = (tag, text) => {
    const el = document.createElement(tag);
    el.textContent = text;
    return el;
};

function studyTopics(raw) {
    let scores;
    try { scores = JSON.parse(raw); } catch { scores = {}; }
    return Object.entries(scores || {}).filter(([topic, score]) =>
        topic.length <= 40 && topic.trim() && Number.isFinite(score) && score >= 0 && score <= 100
    ).sort((a,b) => a[1] - b[1]).slice(0,3);
}

function assignments(topics, total) {
    const actions = [
        "Write a two-sentence explanation of @ and give one practical example.",
        "Solve a beginner problem on @ and explain your first step aloud.",
        "List three common mistakes in @. Show how you would catch one.",
        "Describe a project decision involving @. Compare it with one alternative.",
        "Practice a 60-second answer on @. Include why you chose your approach.",
        "Create a test for @ with a normal input, a boundary and a failure case.",
        "Answer a mock question on @ without notes. Rewrite the least clear part.",
        "Draw a step-by-step example of @ and explain each step to a beginner.",
        "Find a limitation of @. Explain when a different approach would help.",
        "Revisit your first @ example. Add a measurable outcome and a way to verify it."
    ];
    return Array.from({length:total}, (_, i) => {
        if (i === total - 1) return "Take a new mock interview. Compare your feedback and choose your next focus.";
        if (total === 30 && (i + 1) % 7 === 0) return "Review this week's notes. Retry your missed aptitude and coding questions.";
        const topic = topics[i % topics.length];
        const round = Math.floor(i / topics.length);
        const context = ["", "Using a different project, ", "Under a two-minute time limit, "][Math.floor(round / actions.length)];
        const task = actions[round % actions.length].replace("@", () => topic);
        return context ? context + task[0].toLowerCase() + task.slice(1) : task;
    });
}

const focusScores = studyTopics(main.dataset.topics);
const accountKey = "prephire.plan." + main.dataset.key;
function showPlan() {
    const total = Number(get("duration").value);
    const focus = focusScores.length ? focusScores.map(([name]) => name) : ["Java", "SQL", "problem solving"];
    get("plan-source").textContent = focusScores.length
        ? "Based on the lowest topic scores in your latest scored interview. Allow about 20 minutes a day."
        : "Start with this general plan. Complete a new mock interview to personalize the topics.";
    get("topics").replaceChildren(...focusScores.map(([name,score]) => create("span",name + " · " + Math.round(score) + "/100")));
    const key = accountKey + "." + total + "." + JSON.stringify(focusScores);
    let done = new Set();
    const warn = () => get("storage-note").textContent = "Browser storage is unavailable. Progress lasts until you leave this page.";
    try {
        const saved = JSON.parse(localStorage.getItem(key) || "[]");
        done = new Set(saved.filter(i => Number.isInteger(i) && i >= 0 && i < total));
    } catch { warn(); }
    function progress() {
        get("completed").max = total;
        get("completed").value = done.size;
        get("plan-progress").textContent = done.size + " of " + total + " days complete";
    }
    get("days").replaceChildren(...assignments(focus,total).map((task,i) => {
        const row = document.createElement("li");
        const label = document.createElement("label");
        const box = document.createElement("input");
        box.type = "checkbox";
        box.checked = done.has(i);
        box.addEventListener("change", () => {
            if (box.checked) done.add(i); else done.delete(i);
            progress();
            try { localStorage.setItem(key, JSON.stringify([...done])); } catch { warn(); }
        });
        const text = create("span",task);
        text.prepend(create("strong","Day " + (i + 1)));
        label.append(box,text);
        row.append(label);
        return row;
    }));
    progress();
}
get("duration").onchange = showPlan;
showPlan();

let mode, questions, index, missed, checked;
function start(items) {
    const group = drills[mode];
    questions = items || (get("category").value ? group[get("category").value] : Object.values(group).flat());
    index = 0;
    missed = [];
    get("summary").hidden = true;
    get("exercise").hidden = false;
    get("quiz-progress").max = questions.length;
    renderExercise();
}
function renderExercise() {
    checked = false;
    const [prompt,code,answer,others] = questions[index];
    get("position").textContent = "Question " + (index+1) + " of " + questions.length;
    get("quiz-progress").value = index;
    get("challenge").textContent = prompt;
    get("snippet").textContent = code;
    get("snippet").hidden = !code;
    const choices = [answer,...others];
    for (let i = choices.length - 1; i > 0; --i) {
        const j = Math.floor(Math.random() * (i + 1));
        [choices[i],choices[j]] = [choices[j],choices[i]];
    }
    get("answers").replaceChildren(create("legend","Choose one answer"),...choices.map(value => {
        const label = document.createElement("label");
        const option = document.createElement("input");
        option.type = "radio";
        option.name = "choice";
        option.required = true;
        option.value = value;
        label.append(option,create(code ? "code" : "span",value));
        return label;
    }));
    get("answers").disabled = get("check").hidden = false;
    get("explanation").hidden = get("next").hidden = true;
    get("next").textContent = index + 1 === questions.length ? "See results" : "Next question";
}
get("exercise").onsubmit = event => {
    event.preventDefault();
    if (checked) return;
    checked = true;
    const item = questions[index];
    const correct = new FormData(event.target).get("choice") === item[2];
    if (!correct) missed.push(item);
    const result = get("explanation");
    result.textContent = (correct ? "Correct. " : "Correct answer: " + item[2] + ". ") + item[4];
    result.classList.toggle("missed",!correct);
    result.hidden = get("next").hidden = false;
    get("quiz-progress").value = index + 1;
    get("answers").disabled = get("check").hidden = true;
    get("next").focus();
};
get("next").onclick = () => {
    if (!checked) return;
    if (++index < questions.length) return renderExercise();
    checked = false;
    get("exercise").hidden = true;
    get("summary").hidden = false;
    get("position").textContent = "Practice complete";
    get("final-score").textContent = (questions.length - missed.length) + " of " + questions.length + " correct";
    get("advice").textContent = missed.length ? "Try the missed questions again without looking at your notes." : "You got every answer right. Try another topic.";
    get("retry").hidden = !missed.length;
};
get("retry").onclick = () => start(missed);
get("restart").onclick = get("category").onchange = () => start();
function switchMode() {
    mode = location.hash.slice(1);
    if (!Object.hasOwn(drills,mode)) mode = "plan";
    document.querySelectorAll(".practice-nav a").forEach(a => {
        if (a.hash === "#" + mode) a.setAttribute("aria-current","page");
        else a.removeAttribute("aria-current");
    });
    get("plan").hidden = mode !== "plan";
    get("quiz").hidden = mode === "plan";
    if (mode === "plan") return;
    get("quiz-title").textContent = mode === "aptitude" ? "Aptitude" : "Coding practice";
    get("category").replaceChildren(new Option("All topics",""),...Object.keys(drills[mode]).map(name => new Option(name,name)));
    start();
}
window.addEventListener("hashchange",switchMode);
switchMode();
