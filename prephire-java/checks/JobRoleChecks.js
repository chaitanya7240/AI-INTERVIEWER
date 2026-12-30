const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const assets = path.join(__dirname, "../src/main/resources/static/static");
const source = fs.readFileSync(path.join(assets, "job-roles.js"), "utf8");
const {filterOpenings, suggestedRoles} = vm.runInNewContext(source + "\n({filterOpenings, suggestedRoles})");
new vm.Script(fs.readFileSync(path.join(assets, "jobs.js"), "utf8"));

const jobs = [
    {title: "Java Developer", company: "Example", location: "Bengaluru", summary: {experience: "0-1 years", skills: "SQL"}},
    {title: "Senior Java Developer", company: "Example", location: "Bengaluru"},
    {title: "JavaScript Developer", company: "Example", location: "Hyderabad"},
    {title: "Data Analyst", company: "Java Developer", summary: {skills: "Java, SQL"}},
    {title: "Software Development Engineer I", company: "Example", location: "Pune"},
    {title: "SDE-2", company: "Example"},
    {title: "QA Intern", location: "Gurugram"},
    {title: "Quality Assurance Engineer"},
    {title: "SDET"},
    {title: "Java Full-Stack Engineer", summary: {experience: "3+ years"}},
    {title: "Front End Developer"},
    {title: "C++ Developer"},
    {title: "C# Developer"},
    {title: "Java Developer", company: "Other", location: "Pune"}
];

function check(role, expected, extra = {}) {
    const matches = filterOpenings(jobs, {role, ...extra});
    assert.deepEqual(Array.from(matches, job => jobs.indexOf(job)), expected, JSON.stringify({role, ...extra}));
}
check("  JaVa    dev ", [0, 1, 9, 13]);
check("Java Developer", [0], {company: "Example", keyword: "Bangalore SQL", experience: "junior"});
check("Java", [13], {company: "Other"});
check("JavaScript", [2]);
check("C", []);
check("C++", [11]);
check("C#", [12]);
check("SDE", [4, 5]);
check("SDE-1", [4], {experience: "junior"});
check("Software Engineer", [4, 5]);
check("QA", [6, 7, 8]);
check("Quality Assurance", [6], {experience: "intern", keyword: "Gurgaon"});
check("QA eng", [7, 8]);
check("fullstack developer", [9]);
check("fullst", [9]);
check("fronte", [10]);
check("frontend", [10]);
check("analyst data", [3]);
check("SQL", []);
check("", [0, 3], {keyword: "SQL"});
check("  ", jobs.map((_, i) => i));
check("Nonexistent role", []);
check(".*", []);

const java = filterOpenings(jobs, {role: "Java"});
assert.deepEqual([...suggestedRoles(java, "Java")], ["Java Developer", "Java Full-Stack Engineer", "Senior Java Developer"]);
assert.deepEqual([...suggestedRoles(java, "Java Developer")], ["Senior Java Developer", "Java Full-Stack Engineer"]);
assert.equal(suggestedRoles(jobs, "").length, 6);
assert.deepEqual([...suggestedRoles([], "missing")], []);
console.log("Passed role matching, suggestions, skill separation, city, company and experience filters.");
