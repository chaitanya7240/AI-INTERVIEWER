"use strict";

// Only job titles belong in this index. Skills and locations have a separate filter.
const titleIndex = new WeakMap();
const internships = /\b(?:interns?|internships?|apprentice(?:ship)?s?)\b/i;
const junior = /\b(?:junior|jr|freshers?|trainee|graduate|new grad|entry[ -]level|early careers?|campus hire|(?:engineer|analyst|developer|specialist|sde|swe)(?:[ -]i|[ -]?1))\b/i;
const senior = /\b(?:senior|sr|principal|staff|lead|manager|director|head|architect|vp)\b/i;

function roleWords(text) {
    return text.normalize("NFKC").toLowerCase()
        .replace(/\b(front|back)end\b/g, "$1 end")
        .replace(/\bfullstack\b/g, "full stack")
        .replace(/\b(sde|swe)(?=\d)/g, "$1 ")
        .replace(/\b(jr|sr)\b/g, word => word === "jr" ? "junior" : "senior")
        .replace(/(?<=[\s-])i{1,3}\b/g, word => word.length)
        .match(/[\p{L}\p{N}]+(?:\+\+|#)?/gu) || [];
}

function titleWords(job) {
    if (titleIndex.has(job)) return titleIndex.get(job);
    const words = roleWords(job.title);
    const has = word => words.includes(word);
    // Keep compact spellings searchable while someone is still typing "fullst" or "fronte".
    if (has("full") && has("stack")) words.push("fullstack");
    if (has("front") && has("end")) words.push("frontend");
    if (has("back") && has("end")) words.push("backend");
    const testing = has("qa") || has("sdet") || (has("quality") && has("assurance")) ||
        has("tester") || ((has("test") || has("testing")) && has("engineer"));
    if (testing) {
        words.push("qa", "quality", "assurance", "test", "testing", "tester");
        if (has("sdet")) words.push("engineer", "automation");
    } else if (has("sde") || has("swe") || (has("software") && (has("engineer") || has("developer")))) {
        words.push("software", "engineer", "developer", "development", "sde", "swe");
    } else if (["java", "python", "javascript", "web", "frontend", "backend", "fullstack"].some(has)) {
        if (has("developer") || has("engineer")) words.push("engineer", "developer");
    }
    if (has("developer")) words.push("dev");
    if (has("engineer")) words.push("eng");
    titleIndex.set(job, words);
    return words;
}

// Allow an unfinished last word, without turning Java into JavaScript or C into C++.
const wholeTerms = new Set(["java", "c", "c++", "c#", "go", "it", "sql", "data", "qa", "dev", "sde", "swe"]);
function matchesRole(query) {
    if (!query.trim()) return () => true;
    const terms = roleWords(query.trim());
    if (!terms.length) return () => false;
    const last = terms.at(-1);
    const prefix = !wholeTerms.has(last) && !/^\d+$/.test(last);
    return job => {
        const words = titleWords(job);
        return terms.every((term, i) => prefix && i === terms.length - 1
            ? words.some(word => word.startsWith(term)) : words.includes(term));
    };
}

function normalize(text) {
    return text.toLowerCase().replaceAll("bangalore", "bengaluru").replaceAll("gurgaon", "gurugram");
}

function filterOpenings(jobs, {role = "", company, experience, keyword = ""}) {
    const matchesTitle = matchesRole(role);
    const terms = normalize(keyword).trim()
        .replace(/\b(?:cts|cogzinint|cognizent)\b/g, "cognizant")
        .replace(/\btech\s*m(?:ahindra)?\b/g, "tech mahindra").split(/\s+/).filter(Boolean);
    return jobs.filter(job => {
        if (company && job.company !== company) return false;
        if (!matchesTitle(job)) return false;
        if (experience === "junior") {
            const years = job.summary?.experience?.match(/^(\d+)/);
            if (senior.test(job.title) || (years ? Number(years[1]) > 1 : !junior.test(job.title))) return false;
        }
        if (experience === "intern" && !internships.test(job.title)) return false;
        if (!terms.length) return true;
        const text = normalize([job.company, job.title, job.location, job.summary?.skills].join(" "));
        return terms.every(term => text.includes(term));
    });
}

function suggestedRoles(jobs, query) {
    const titles = new Map();
    const typed = query.trim().toLowerCase();
    for (const {title} of jobs) {
        const key = title.toLowerCase();
        if (key === typed) continue;
        if (!titles.has(key)) titles.set(key, {title, starts: key.startsWith(typed), count: 0});
        titles.get(key).count++;
    }
    return [...titles.values()].sort((a, b) => b.starts - a.starts || b.count - a.count
        || a.title.length - b.title.length || a.title.localeCompare(b.title))
        .slice(0, 6).map(entry => entry.title);
}
