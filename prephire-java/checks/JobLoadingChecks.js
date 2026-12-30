// Run the scripts in template order, with only the element IDs the page actually provides.
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");
const read = file => fs.readFileSync(path.join(__dirname, "../src/main/resources", file), "utf8");
const html = read("templates/jobs.html");

class Element {
    dataset = {};
    classList = {toggle() {}};
    listeners = {};
    options = [];
    value = "";
    addEventListener(name, fn) { this.listeners[name] = fn; }
    setAttribute() {}
    removeAttribute() {}
    replaceChildren(...items) { this.children = items; }
    querySelector() { return new Element(); }
    cloneNode() { return new Element(); }
}

const fields = Object.fromEntries([...html.matchAll(/\bid="([^"]+)"/g)].map(([, id]) => [id, new Element()]));
fields.listing.content = {firstElementChild: new Element()};
const document = Object.assign(new Element(), {
    createElement: () => new Element(),
    getElementById: id => fields[id] ?? null,
    querySelectorAll: () => []
});
const checkedAt = "2026-12-30T07:00:00Z";
const listing = (board, title) => ({id: "1", company: board, board, title, location: "India"});
const batch = (jobs, pending) => ({
    status: 200, ok: true, json: async () => ({
        today: "2026-12-30", checkedAt, jobs, pending, sources: 2, unavailable: []
    })
});
const replies = [
    batch([], 2),
    batch([listing("a", "Java Developer")], 1),
    {status: 503, ok: false},
    batch([listing("b", "QA Engineer")], 0),
    {status: 401, ok: false},
    batch([listing("a", "Java Developer")], 0)
];
const requests = [];
const timers = new Set();
const page = vm.createContext({
    document, URLSearchParams, AbortController,
    fetch: async url => { requests.push(url); return replies.shift(); },
    setTimeout(fn, delay) { const timer = {fn, delay}; timers.add(timer); return timer; },
    clearTimeout(timer) { timers.delete(timer); }
});

async function nextPoll(delay) {
    assert.equal(timers.size, 1);
    const [timer] = timers;
    assert.equal(timer.delay, delay);
    timers.delete(timer);
    await timer.fn();
}

async function check() {
    for (const [, file] of html.matchAll(/<script defer th:src="@\{\/static\/([^}]+)\}"/g)) {
        vm.runInContext(read("static/static/" + file), page, {filename: file});
    }
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(requests[0], "/jobs/open");
    await nextPoll(600);
    assert.equal(fields.jobs.children.length, 1);
    await nextPoll(1600);
    assert.equal(fields.jobs.children.length, 1);
    assert.match(fields.warning.textContent, /Retrying/);
    await nextPoll(2000);
    assert.equal(new URL(requests.at(-1), "https://example.org").searchParams.get("seen"), "a");
    assert.equal(fields.jobs.children.length, 2);
    fields["job-role"].value = "Java";
    fields["job-role"].listeners.input();
    assert.equal(fields.jobs.children.length, 1);
    await nextPoll(600000);
    assert.equal(timers.size, 0);
    assert.equal(fields["session-notice"].hidden, false);
    assert.equal(fields.jobs.children.length, 1);
    assert.equal(fields["job-role"].value, "Java");
    document.listeners.visibilitychange();
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(fields["session-notice"].hidden, true);
    assert.equal(replies.length, 0);
    console.log("Passed Jobs startup, partial results, retries, role search and session recovery.");
}
check().catch(error => { console.error(error); process.exitCode = 1; });
