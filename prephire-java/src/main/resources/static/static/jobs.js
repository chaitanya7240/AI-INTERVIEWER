const field = id => document.getElementById(id);
const search = field("search");
const company = field("company");
const role = field("role");
const date = field("date");
const list = field("jobs");
const results = document.querySelector(".results");
const pageSize = 25;
const day = new Intl.DateTimeFormat("en-IN", {timeZone: "Asia/Kolkata", day: "numeric", month: "short", year: "numeric"});
const time = new Intl.DateTimeFormat("en-IN", {timeZone: "Asia/Kolkata", hour: "numeric", minute: "2-digit"});
const internships = /\b(?:interns?|internships?|apprentice(?:ship)?s?)\b/i;
const junior = /\b(?:junior|jr|freshers?|trainee|graduate|new grad|entry[ -]level|early careers?|campus hire|(?:engineer|analyst|developer|specialist|sde|swe)[ -](?:1|i))\b/i;
const senior = /\b(?:senior|sr|principal|staff|lead|manager|director|head|architect|vp)\b/i;
let feed;
let mode = "all";
let limit = pageSize;
let timer;
let fetching = false;


const employers = [...company.options].slice(1).map(option => ({
    name: option.value, board: option.dataset.board, site: option.dataset.site
}));
const aliases = new Map([
    ["cts", "Cognizant"], ["cogzinint", "Cognizant"], ["cognizent", "Cognizant"],
    ["cognizant technology solutions", "Cognizant"], ["phone pe", "PhonePe"],
    ["service now", "ServiceNow"], ["wns", "WNS Global Services"], ["t systems", "T-Systems India"],
    ["techm", "Tech Mahindra"], ["tech m", "Tech Mahindra"], ["techmahindra", "Tech Mahindra"],
    ["kpit technologies", "KPIT"], ["l&t", "L&T (Larsen & Toubro)"], ["l and t", "L&T (Larsen & Toubro)"],
    ["lnt", "L&T (Larsen & Toubro)"], ["larsen and toubro", "L&T (Larsen & Toubro)"],
    ["larsen&toubro", "L&T (Larsen & Toubro)"], ["ltm", "LTM (LTIMindtree)"],
    ["ltimindtree", "LTM (LTIMindtree)"], ["lti mindtree", "LTM (LTIMindtree)"],
    ["ltts", "LTTS (L&T Technology Services)"], ["l&t technology services", "LTTS (L&T Technology Services)"],
    ["hcltech", "HCL"], ["tata consultancy services", "TCS"], ["jp morgan", "JPMorgan Chase"]
]);

function companyQuery(text) {
    const key = normalize(text).trim().replace(/\s+/g, " ").replace(/\s*&\s*/g, "&");
    return normalize(aliases.get(key) || key).replace(/\s*&\s*/g, "&");
}

function directory() {
    const query = companyQuery(field("find-company").value);
    const filtered = employers.filter(entry => companyQuery(entry.name).includes(query));
    const automatic = filtered.filter(entry => entry.board).length;
    field("directory-total").textContent = filtered.length
        ? automatic + " automatic · " + (filtered.length - automatic) + " careers sites"
        : "No companies match this search";
    field("company-list").replaceChildren(...filtered.map(entry => {
        const button = document.createElement("button");
        button.type = "button";
        button.dataset.pick = entry.name;
        button.textContent = entry.name;
        const badge = document.createElement("small");
        badge.textContent = !entry.board ? "Careers site" : entry.board === "techm" ? "Selected jobs"
            : entry.board === "wipro" ? "Indexed jobs" : "Automatic";
        button.append(badge);
        return button;
    }));
}

function browse(open) {
    field("directory").hidden = !open;
    field("browse").setAttribute("aria-expanded", open);
    if (open) {
        field("find-company").value = "";
        directory();
        field("find-company").focus({preventScroll: true});
    }
}

const cognizantPrefix = /^(?:cognizant(?:\s+technology\s+solutions)?|cts|cogzinint|cognizent)\b\s*/i;

function cognizantSearch(site) {
    // Cognizant applies India and keyword filters in the browser. Send only a keyword on click.
    const keyword = search.value.trim().replace(cognizantPrefix, "").trim()
        || ({junior: "Graduate", intern: "Intern"}[role.value] || "");
    const links = document.createElement("span");
    links.className = "shortcuts";
    links.style.justifyContent = "center";
    function addSearch(term, label, primary = false) {
        const url = new URL(site);
        if (term) url.searchParams.set("keyword", term);
        url.hash = "results";
        const anchor = document.createElement("a");
        anchor.href = url.href;
        anchor.target = "_blank";
        anchor.rel = "noopener noreferrer";
        anchor.className = primary ? "button primary" : "button";
        anchor.textContent = label;
        links.append(anchor);
    }
    addSearch(keyword, keyword ? "Search Cognizant India for “" + keyword + "”" : "View all Cognizant India openings", true);
    for (const term of ["Java", "SQL", "Testing", "Graduate", "Intern"]) {
        if (term.toLowerCase() !== keyword.toLowerCase()) addSearch(term, term);
    }
    field("empty-text").replaceChildren(links);
}

function showCompany() {
    const name = companyQuery(company.value || search.value);
    const selected = !company.value && cognizantPrefix.test(search.value.trim())
        ? employers.find(entry => entry.name === "Cognizant")
        : employers.find(entry => companyQuery(entry.name) === name);
    for (const button of document.querySelectorAll(".shortcuts button"))
        button.setAttribute("aria-pressed", button.dataset.pick === selected?.name);
    const info = field("company-info");
    const site = field("company-site");
    info.hidden = !selected?.site;
    if (!info.hidden) {
        const notes = {
            techm: "Selected jobs from Tech Mahindra’s public pages. Search by title on its site for the full list.",
            kpit: "KPIT lists required skills and experience. Check the posting for full requirements.",
            wipro: "These links come from Wipro’s job index. Check availability before applying."
        };
        field("company-note").textContent = selected.name === "Cognizant"
            ? "Search current openings on Cognizant’s India site. Check dates and eligibility there. PrepHire’s date and resume filters don’t apply."
            : !selected.board
            ? "This company lists jobs on its own site. Its openings are outside the automatic feed."
            : notes[selected.board] || "Check the employer’s website for more opportunities.";
        site.href = selected.site;
        site.textContent = selected.name.split(" (")[0] + " careers ↗";
    }
    return selected;
}

field("browse").addEventListener("click", () => browse(field("directory").hidden));
field("find-company").addEventListener("input", directory);
field("directory").addEventListener("keydown", event => {
    if (event.key === "Escape") {
        browse(false);
        field("browse").focus();
    }
});
document.querySelector(".filters").addEventListener("click", event => {
    const button = event.target.closest("button[data-pick]");
    if (!button) return;
    company.value = button.dataset.pick;
    search.value = role.value = date.value = "";
    mode = "all";
    if (!field("directory").hidden) {
        browse(false);
        field("browse").focus();
    }
    filter();
});

const skillForm = field("skill-form");
let selectedSkills = new Set();
let skillRequest = 0;

function matchesFor(job) {
    return (job.skills || []).filter(skill => selectedSkills.has(skill));
}

skillForm.addEventListener("reset", () => {
    ++skillRequest;
    selectedSkills.clear();
    field("skill-status").textContent = "";
    field("rank-jobs").disabled = false;
    filter();
});

skillForm.addEventListener("submit", async event => {
    event.preventDefault();
    const request = ++skillRequest;
    const status = field("skill-status");
    const pdf = field("skill-pdf").files[0];
    if (pdf?.size > 10 * 1024 * 1024) {
        status.textContent = "Choose a PDF up to 10 MB.";
        return;
    }
    if (!pdf && !field("skill-text").value.trim()) {
        status.textContent = "Enter skills or select a PDF.";
        return;
    }
    field("rank-jobs").disabled = true;
    status.textContent = "Checking skills…";
    try {
        const response = await fetch(skillForm.action, {method: "POST", body: new FormData(skillForm)});
        const data = await response.json();
        if (request !== skillRequest) return;
        if (!response.ok) throw new Error(data.msg || "Check your PDF and try again.");
        selectedSkills = new Set(data.skills);
        status.textContent = "Ranking by " + data.skills.join(", ") + ".";
        field("skill-pdf").value = "";
        field("skill-text").value = data.skills.join(", ");
        filter();
    } catch (error) {
        if (request === skillRequest) status.textContent = error.message + " Your previous ranking is unchanged.";
    } finally {
        if (request === skillRequest) field("rank-jobs").disabled = false;
    }
});

function row(job) {
    const item = field("listing").content.firstElementChild.cloneNode(true);
    const initial = item.querySelector(".initial");
    initial.textContent = job.company[0];
    initial.dataset.tone = job.company.charCodeAt(0) % 4;
    item.querySelector("h3").textContent = job.title;
    item.querySelector("strong").textContent = job.company;
    item.querySelector(".location").textContent = job.location;
    if (job.summary) {
        const details = document.createElement("p");
        details.className = "summary";
        details.textContent = [job.summary.experience, job.summary.skills].filter(Boolean).join(" · ");
        item.querySelector(".details").append(details);
    }
    if (job.board === "wipro" || job.board === "techm") {
        const hint = document.createElement("span");
        hint.className = "indexed";
        hint.textContent = job.board === "techm" ? "Search by title on TechM" : "Indexed link · Check availability";
        item.querySelector(".details p").append(hint);
    }
    const matches = matchesFor(job);
    if (matches.length) {
        const reason = document.createElement("p");
        reason.className = "skill-match";
        reason.textContent = "Matched skills · " + matches.join(", ");
        item.querySelector(".details").append(reason);
    }
    const posted = item.querySelector("time");
    if (job.posted) {
        const instant = new Date(job.published || job.posted);
        posted.dateTime = job.published || job.posted;
        posted.title = "Posted " + day.format(instant) + (job.published ? " at " + time.format(instant) + " IST" : "");
        posted.classList.toggle("new", job.posted === feed.today);
        posted.textContent = job.posted === feed.today ? "Today" : day.format(instant);
    } else {
        posted.textContent = "Date unavailable";
    }
    const apply = item.querySelector(".apply");
    apply.href = job.url;
    apply.setAttribute("aria-label", "View and apply for " + job.title + " at " + job.company + " (new tab)");
    if (job.board === "techm") {
        apply.firstChild.textContent = "Find on TechM ";
        apply.setAttribute("aria-label", "Find " + job.title + " on Tech Mahindra’s site (new tab)");
    }
    const match = item.querySelector(".match");
    match.href = "/jobs/" + encodeURIComponent(job.board) + "/" + job.id + "/match";
    match.setAttribute("aria-label", "Match resume and check eligibility for " + job.title + " at " + job.company);
    return item;
}

function normalize(text) {
    return text.toLowerCase().replaceAll("bangalore", "bengaluru").replaceAll("gurgaon", "gurugram");
}

function render() {
    const selected = showCompany();
    const cognizant = selected?.name === "Cognizant";
    const external = selected && (!selected.board || cognizant);
    const terms = (selected && !company.value ? "" : normalize(search.value).trim()
        .replace(/\b(?:cts|cogzinint|cognizent)\b/g, "cognizant")
        .replace(/\btech\s*m(?:ahindra)?\b/g, "tech mahindra")).split(/\s+/);
    const chosenDate = mode === "today" ? feed?.today : date.value;
    field("date-note").hidden = !chosenDate || external;
    if (!feed && !external) return;
    const filtered = external ? [] : feed.jobs.filter(job => {
        if (chosenDate && job.posted !== chosenDate) return false;
        if (selected && job.company !== selected.name) return false;
        if (role.value === "junior") {
            const years = job.summary?.experience.match(/^(\d+)/);
            if (senior.test(job.title) || (years ? Number(years[1]) > 1 : !junior.test(job.title))) return false;
        }
        if (role.value === "intern" && !internships.test(job.title)) return false;
        const text = normalize([job.company, job.title, job.location, job.summary?.skills].join(" "));
        return terms.every(term => text.includes(term));
    });
    field("all").setAttribute("aria-pressed", mode === "all");
    field("today").setAttribute("aria-pressed", mode === "today");
    date.classList.toggle("active", mode === "date");
    let order = "Newest first";
    if (selectedSkills.size && !external) {
        const counts = new Map(filtered.map(job => [job, matchesFor(job).length]));
        filtered.sort((a, b) => counts.get(b) - counts.get(a));
        const hits = filtered.filter(job => counts.get(job)).length;
        order = hits ? hits + " with matching skills first" : "No skill matches · Newest first";
    }
    field("sort-label").textContent = external ? "" : order;
    const size = filtered.length;
    field("count").textContent = cognizant ? "Cognizant India openings" : external ? selected.name
        : size === 0 && feed.pending ? "Checking for openings…"
        : size + (size === 1 ? " opening" : " openings");
    list.replaceChildren(...filtered.slice(0, limit).map(row));
    field("more").hidden = size <= limit;
    field("progress").textContent = "Showing " + Math.min(size, limit) + " of " + size;
    field("empty").hidden = size > 0 || (!external && feed.pending > 0);
    field("show-all").hidden = !feed?.jobs.length && !external;
    if (cognizant) {
        cognizantSearch(selected.site);
    } else if (!size) {
        field("empty-text").textContent = external ? "Use the official careers link above to see openings and apply."
            : selected?.site && feed.unavailable.includes(selected.name)
            ? "We could not load all openings for " + selected.name + ". Check the careers link above."
            : feed.unavailable.length === feed.sources && !feed.jobs.length
            ? "Could not load any employer boards. Try refreshing in a minute."
            : "No listings match these filters. Try another date or show all open jobs.";
    }
}

function filter() {
    limit = pageSize;
    render();
}

function clearFilters() {
    browse(false);
    search.value = company.value = role.value = date.value = "";
    mode = "all";
    filter();
}

function update(data) {
    feed = data;
    const loaded = feed.sources - feed.pending;
    field("total").textContent = feed.jobs.length;
    field("new").textContent = feed.jobs.filter(job => job.posted === feed.today).length;
    date.max = feed.today;
    const checked = new Date(feed.checkedAt);
    field("updated").textContent = day.format(checked) + " · " + time.format(checked) + " IST";
    field("status").textContent = loaded + " of " + feed.sources + " employer boards checked"
        + (feed.pending ? " · Loading more…" : " · Updates every 10 minutes");
    field("warning").hidden = !feed.unavailable.length;
    field("warning").textContent = "Could not fully load " + feed.unavailable.join(", ") + ". Results may be incomplete.";
    render();
}

async function load(refresh = false) {
    if (fetching) return;
    clearTimeout(timer);
    fetching = true;
    field("refresh").disabled = true;
    results.setAttribute("aria-busy", "true");
    let pending = false;
    try {
        const params = new URLSearchParams();
        if (refresh) params.set("refresh", "true");
        if (feed?.pending) {
            params.set("snapshot", feed.checkedAt);
            params.set("seen", [...new Set(feed.jobs.map(job => job.board))].join(","));
        }
        const response = await fetch("/jobs/open" + (params.size ? "?" + params : ""), {cache: "no-store"});
        if (response.status === 401) {
            location.assign("/auth");
            return;
        }
        if (!response.ok) throw new Error();
        const data = await response.json();
        if (feed?.pending && data.checkedAt === feed.checkedAt) {
            // The server only sends newly completed boards during this refresh.
            data.jobs = feed.jobs.concat(data.jobs)
                .filter(job => !job.deadline || Date.parse(job.deadline) > Date.now())
                .sort((a, b) => (b.posted || "").localeCompare(a.posted || "")
                    || (b.published || "").localeCompare(a.published || "")
                    || a.company.localeCompare(b.company) || a.title.localeCompare(b.title));
        }
        pending = data.pending > 0;
        const recent = refresh && feed?.checkedAt === data.checkedAt;
        update(data);
        if (recent && !pending) field("status").textContent += " · Checked within the last minute";
    } catch {
        field("warning").hidden = false;
        field("warning").textContent = "Could not refresh job openings. Check your connection and try again.";
        field("status").textContent = feed ? "Showing the last results received" : "Job boards unavailable";
        if (!feed) field("count").textContent = "Openings unavailable";
    } finally {
        fetching = false;
        field("refresh").disabled = pending;
        results.setAttribute("aria-busy", pending);
        timer = setTimeout(() => load(), pending ? 1600 : 600000);
    }
}

search.addEventListener("input", filter);
for (const control of [role, company]) control.addEventListener("change", filter);
date.addEventListener("change", () => {
    mode = date.value ? "date" : "all";
    filter();
});
for (const id of ["all", "today"]) field(id).addEventListener("click", () => {
    mode = id;
    date.value = "";
    filter();
});
field("reset").addEventListener("click", clearFilters);
field("show-all").addEventListener("click", clearFilters);
field("refresh").addEventListener("click", () => load(true));
field("load-more").addEventListener("click", () => {
    limit += pageSize;
    render();
});
document.addEventListener("visibilitychange", () => {
    if (!document.hidden && (!feed || Date.now() - Date.parse(feed.checkedAt) >= 600000)) load();
});
load();
