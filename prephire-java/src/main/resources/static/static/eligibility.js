"use strict";
function extractRules(text) {
    const cgpas = new Set(), years = new Set(), limits = new Set();
    for (const line of text.split(/[\n;]|[.!?]\s+/)) {
        if (/\b(?:preferred|optional|not required|no minimum|or equivalent)\b/i.test(line)) continue;
        const cgpa = line.match(/\b(?:minimum|min\.?|at least|>=)\s*(?:of\s+)?(\d+(?:\.\d+)?)\s*(?:\/\s*10\s*)?CGPA\b/i)
            || line.match(/\b(?:minimum\s+|min\.?\s+)?CGPA\s*(?:of|:|>=|at least|minimum|must be at least)\s*(\d+(?:\.\d+)?)\b/i);
        if (cgpa && Number(cgpa[1]) <= 10 && !/\/\s*(?!10\b)\d|out of\s+(?!10\b)\d|CGPA[^.;]*\sor\s/i.test(line)) cgpas.add(cgpa[1]);
        const batch = line.match(/\b(?:batch(?:es)?|graduation years?|year of (?:passing|graduation)|graduating in|class of)\s*(?:of|:|-)?\s*(20\d{2}(?:\s*(?:,|\/|and|or|&)\s*20\d{2})*)/i)
            || line.match(/\b(20\d{2}(?:\s*(?:,|\/|and|or|&)\s*20\d{2})*)\s+(?:batch(?:es)?|graduates?)\b/i);
        if (batch && !/20\d{2}\s*(?:[-–—]|to|or later|onwards|and above|or earlier)/i.test(line)) {
            for (const year of batch[1].match(/20\d{2}/g)) years.add(year);
        }
        if (/\b(?:no|zero|0)\s+(?:active |pending |standing )?backlogs?\b|\b(?:active )?backlogs?\s*:\s*(?:none|zero|0)\b/i.test(line)) limits.add("0");
        const max = line.match(/\b(?:at most|up to|maximum(?: of)?|max\.?)\s+(\d+)\s+(?:active |pending )?backlogs?\b/i);
        if (max) limits.add(max[1]);
    }
    return {cgpa: cgpas.size === 1 ? [...cgpas][0] : "", years:[...years].join(", "),
        backlogs: limits.size === 1 ? [...limits][0] : ""};
}

function compareRules(person, rules) {
    const years = rules.years.split(",").map(value => value.trim());
    if (rules.years && years.some(year => !/^(?:19|20)\d{2}$|^2100$/.test(year))) {
        return "Enter each allowed year using four digits and separate years with commas.";
    }
    const checks = [
        ["CGPA", person.cgpa, rules.cgpa, Number(person.cgpa) >= Number(rules.cgpa)],
        ["Graduation year", person.year, rules.years, years.includes(person.year)],
        ["Active backlogs", person.backlogs, rules.backlogs, Number(person.backlogs) <= Number(rules.backlogs)]
    ];
    const details = checks.map(([name,value,rule,ok]) => name + " — " +
        (!rule ? "requirement unknown" : !value ? "enter your details" : ok ? "meets requirement" : "outside requirement"));
    const title = checks.some(([,v,r,ok]) => v && r && !ok) ? "One or more requirements do not match."
        : checks.every(([,v,r]) => v && r) ? "You meet the three entered requirements." : "More information needed.";
    return [title,...details].join("\n");
}

if (typeof document !== "undefined") {
    const field = id => document.getElementById(id);
    const form = field("eligibility-form");
    const output = field("elig-result");
    const value = id => field(id).value.trim();
    const description = field("job-text");
    const compare = () => {
        output.textContent = compareRules({cgpa:value("my-cgpa"),year:value("my-year"),backlogs:value("my-backlogs")},
            {cgpa:value("min-cgpa"),years:value("allowed-years"),backlogs:value("max-backlogs")});
    };
    field("read-rules").onclick = () => {
        const rules = extractRules(description.value);
        field("min-cgpa").value = rules.cgpa;
        field("allowed-years").value = rules.years;
        field("max-backlogs").value = rules.backlogs;
        output.textContent = Object.values(rules).some(Boolean)
            ? "Review the suggested requirements, fill any gaps and compare your details."
            : "No clear requirements found. Enter them manually from the employer’s listing.";
    };
    form.onsubmit = event => { event.preventDefault(); compare(); };
    form.oninput = form.onreset = () => { output.textContent = ""; };
    const invalidate = () => {
        if (value("min-cgpa") || value("allowed-years") || value("max-backlogs")) {
            field("min-cgpa").value = field("allowed-years").value = field("max-backlogs").value = "";
            output.textContent = "The description changed. Read the requirements again.";
        }
    };
    description.addEventListener("input",invalidate);
    field("example").addEventListener("click",invalidate);
}
