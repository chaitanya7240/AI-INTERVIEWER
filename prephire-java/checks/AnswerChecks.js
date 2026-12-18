// Run with node checks/AnswerChecks.js from prephire-java.
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");
const source = fs.readFileSync(path.join(__dirname, "../src/main/resources/static/static/answer_score.js"), "utf8");
const evaluate = vm.runInNewContext(source + "\nevaluateAnswer");
const question = {cat: "Technical", k: ["Java"], q: "Explain a Java concept."};
for (const answer of ["", "I don't know", "JVM runs JVM runs", "JVM"]) {
    const result = evaluate(question, answer, "easy");
    assert.equal(result.score, 0);
    assert.match(result.feedback, /Try next/);
}
const partial = evaluate(question, "Java has interfaces and classes", "easy");
assert.equal(partial.score, 50);
assert.match(partial.feedback, /Covered:.*Try next:/);
const strong = evaluate(question, "The JVM runs compiled Java bytecode on multiple platforms.", "easy");
assert.equal(strong.score, 100);
assert.match(strong.feedback, /All rubric points detected/);
console.log("Answer feedback checks passed.");
