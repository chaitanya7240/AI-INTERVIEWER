// Each criterion describes evidence a candidate can include in an answer.
const skillCriteria = {
    sql: ["Describe a database operation", /\b(select|retriev\w*|fetch\w*|quer(?:y|ies|ied)|join\w*|insert\w*|updat\w*|delet\w*|filter\w*|read|store|manag\w*)\b/i,
          "Explain what data it works on", /\b(data|databases?|tables?|rows?|records?|columns?|customers?|orders?)\b/i],
    react: ["Describe building or updating a user interface", /\b(ui|interfaces?|screens?|views?|forms?|pages?)\b/i,
            "Explain a React mechanism", /\b(components?|props|state|hooks?|render\w*|jsx)\b/i],
    git: ["Describe tracking or combining changes", /\b(track\w*|version\w*|histor(?:y|ies)|collaborat\w*|combin\w*)\b/i,
          "Describe a Git operation", /\b(commit\w*|branch\w*|merg\w*|revert\w*|rebas\w*|diff)\b/i],
    mfa: ["Explain verifying identity", /\b(authenticat\w*|identity|verif\w*|login|log in|sign in)\b/i,
          "Explain using independent factors", /\b(two|multiple|second|another)\s+(?:independent\s+)?(?:factors?|methods?|steps?|proofs?)\b|\bpassword\b.*\b(code|token|fingerprint|otp)\b/i]
};
const actionCriterion = ["Describe a concrete action", /\b(buil[dt]|creat\w*|design\w*|implement\w*|test\w*|check\w*|compar\w*|validat\w*|configur\w*|integrat\w*|use[ds]?|measur\w*|isolat\w*|retriev\w*|log\w*)\b/i];
const reasonCriterion = ["Explain a reason, limitation, or consequence", /\b(because|since|so that|allow\w*|enabl\w*|prevent\w*|reduc\w*|improv\w*|trade.off|whereas|however|instead|risk\w*)\b/i];
const verifyCriterion = ["Describe a test or evidence", /\b(test\w*|check\w*|compar\w*|validat\w*|verif\w*|measur\w*|logs?|metrics?|observ\w*|evidence|reproduc\w*)\b/i];

function evaluateAnswer(question, answer, level) {
    const skill = question.cat === "Technical" && question.k[0].toLowerCase();
    const known = Object.hasOwn(skillCriteria, skill);
    let criteria;
    if (known) {
        const [first, pattern, second, otherPattern] = skillCriteria[skill];
        criteria = [[first, pattern], [second, otherPattern]];
    } else {
        criteria = [actionCriterion];
    }
    if (question.cat === "Scenario" || /test|check|evidence|validate/i.test(question.q)) {
        criteria.push(verifyCriterion);
    }
    if (!known || level !== "easy") criteria.push(reasonCriterion);
    const enoughWords = (answer.match(/\S+/g) || []).length >= 4;
    const missing = criteria.filter(([, pattern]) => !enoughWords || !pattern.test(answer));
    const score = Math.round(100 * (criteria.length - missing.length) / criteria.length);
    const label = known ? "Concept coverage" : "Explanation coverage";
    const feedback = missing.length ? missing.map(([hint]) => hint).join(". ") + "." : "You covered all the rubric points.";
    return {score, feedback: label + ": " + score + "/100. " + feedback};
}
