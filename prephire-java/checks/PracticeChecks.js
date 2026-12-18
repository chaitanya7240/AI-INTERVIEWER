const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");
const read = name => fs.readFileSync(path.join(__dirname,"../src/main/resources/static/static",name+".js"),"utf8");
const ui = read("practice");
new vm.Script(ui);
const api = vm.runInNewContext([read("answer_score"),read("coach"),read("eligibility"),read("exercises"),
    ui.slice(ui.indexOf("function studyTopics"),ui.indexOf("const focusScores")),
    "({evaluateAnswer,followUpFor,scoreFollowUp,sampleFor,extractRules,compareRules,drills,studyTopics,assignments})"
].join("\n"));
const question = {cat:"Technical",q:"What is Java?",k:["Java"]};
const follow = text => api.followUpFor(question,api.evaluateAnswer(question,text,"medium"),text,"medium");
assert.equal(follow("I do not know").followUp,"example");
const test = follow("The JVM runs compiled bytecode because it supports different platforms.");
assert.equal(test.followUp,"test");
assert.equal(api.scoreFollowUp(test,"I test two inputs and expect the same result.").score,100);
assert.equal(api.scoreFollowUp(test,"test").score,0);
assert.equal(api.followUpFor(test,{}, "", "hard"),null);
assert.equal(follow("I test a Java class because its methods handle requests.").followUp,"trade");
assert.equal(follow("I test a Java class because its methods handle requests but add memory costs."),null);
assert.match(api.sampleFor(question),/Java/);
const rules = api.extractRules("Minimum CGPA: 6.5. Batch of 2025 or 2026. No active backlogs.");
assert.equal(rules.cgpa,"6.5");
assert.equal(rules.backlogs,"0");
assert.equal(rules.years,"2025, 2026");
const student = {cgpa:"6.5",year:"2026",backlogs:"0"};
assert.match(api.compareRules(student,rules),/meet the three/);
assert.match(api.compareRules({...student,backlogs:"1"},rules),/do not match/);
assert.match(api.compareRules(student,api.extractRules("Minimum 60% marks.")),/More information/);
assert.equal(api.extractRules("CGPA: 3.5/4").cgpa,"");
assert.equal(api.extractRules("Batch 2023-2026").years,"");
const topics = api.studyTopics('{"Java":90,"SQL":40,"React":60,"Python":80}');
assert.equal(topics.length,3);
assert.equal(topics[0][0],"SQL");
for (let length of [7,30]) {
    const plan = api.assignments(topics.map(([name])=>name),length);
    assert.equal(plan.length,length);
    assert.match(plan[0],/SQL/);
    assert.match(plan.at(-1),/mock interview/);
}
for (const group of Object.values(api.drills)) {
    const items=Object.values(group).flat();
    assert.equal(items.length,12);
    for (const [prompt,code,answer,others,why] of items) {
        assert.ok(prompt && answer && why);
        assert.equal(new Set([answer,...others]).size,4);
    }
}
console.log("Passed follow-ups, sample answers, eligibility, study plans and 24 exercises.");
