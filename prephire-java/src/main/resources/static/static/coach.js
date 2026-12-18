// Illustrative answers, never attributed to the candidate.
const examples = {
    java: "I would give each request a unique key and enforce it with a database constraint. In Java I would catch a duplicate and return the original result. I would send the same request twice and check that only one row exists.",
    "spring boot": "I would put validation annotations on the request object and use @Valid in the controller. A missing required field should return HTTP 400 before the service writes anything. I would test both valid and empty input.",
    javascript: "I would disable Submit while the request is pending and re-enable it in finally. I would also use a server-side request key because multiple tabs can bypass the button. A double-click test should create one record.",
    react: "I keep the old state before an optimistic update. If the API fails, I restore it and show a retry button. I would test a failed request and check that the page agrees with the server.",
    sql: "I would group imported rows by the business key and use HAVING COUNT(*) > 1. This returns repeated keys without deleting data. I would confirm the result with a sample containing one duplicate and one distinct key.",
    "data structures": "I would build a hash map from record IDs to records. It costs extra memory but usually avoids scanning every record. I would compare lookup times on the same dataset and test a missing ID.",
    "api design": "I would return a limited page of records with a cursor based on a stable sort key. This keeps responses small. I would check for gaps and duplicates when new records arrive between requests.",
    "software development": "I would validate the input before using it and return a clear message for a blank value. I would test null, whitespace and valid values to confirm the fix.",
    python: "I use a Python dictionary to count repeated values. Each input updates its own counter, so one pass is enough. I would test an empty list and a list with duplicates.",
    "manual testing": "I would test a valid login, a wrong password and empty credentials. Only the valid case should open the dashboard. I would compare the actual result with the expected page and record any mismatch.",
    selenium: "I would check the failure screenshot and use an explicit wait for the element to be clickable. This avoids relying on a fixed delay. I would repeat the test under slower network conditions.",
    networking: "I would compare latency and packet loss at both offices, starting at the local gateway. A traceroute during the issue helps narrow the affected link. I would repeat the measurements after the fix.",
    cybersecurity: "I would verify the sign-in alert against audit logs, follow the incident procedure to revoke suspicious sessions and help the owner recover access. I would verify MFA and monitor for new alerts.",
    "system administration": "I would compare CPU, memory, disk and latency before and after deployment. If the release caused the slowdown, I would follow the rollback plan and verify recovery against the baseline.",
    "cloud computing": "I would spread instances across availability zones and use health checks to route traffic away from failed instances. A controlled failover test would confirm the remaining capacity.",
    aws: "I would place an Auto Scaling group behind a load balancer and set a scaling policy based on request volume. A load test should confirm acceptable latency and scale-down after the spike.",
    "cloud support": "I would verify the endpoint, network route and service permissions separately. A read of a sample object with the workload identity would confirm the fix without granting broad access.",
    devops: "I would release to a small share of traffic first, monitor error rates and latency, and roll back if either degrades. This limits impact while I verify the new build.",
    troubleshooting: "I would reproduce the issue with a test account and check workspace membership and permissions. A successful login only proves identity. I would verify that access works for the right role and stays blocked for others.",
    "customer success": "I would ask which task became difficult, demonstrate the shortest workflow and agree on a success measure. I would check usage after a week and ask whether the blocker was resolved.",
    "data analysis": "I would compare date ranges, time zones, filters and join keys. I would reconcile one day of source records so that I could identify which calculation changed the total.",
    "data engineering": "I would restart from a verified checkpoint and upsert records using a stable key. I would compare row counts and check for duplicate keys after replaying a batch.",
    "machine learning": "I would evaluate on unseen examples kept separate from training. I would compare precision and recall against a baseline and review errors to see where the model fails.",
    "risk analysis": "I would rank payments by risk signals and send uncertain cases for review. Testing the threshold on labelled cases shows the trade-off between missed fraud and false alarms.",
    "mobile development": "I would save edits locally in a queue and sync them on reconnect using unique IDs. I would test offline edits followed by two retries to check that nothing is lost or duplicated.",
    "embedded c": "I would use a timeout and a small fixed buffer to flag missing sensor readings. This bounds memory use. I would disconnect a test sensor and check that stale data is marked invalid.",
    iot: "I would buffer readings locally with timestamps and sequence numbers until connectivity returns. I would simulate a network outage and check for missing or repeated samples after sync.",
    "requirements analysis": "I would ask both teams for a concrete example and list where their expected results differ. I would agree on priorities with the owner and verify them with shared acceptance tests.",
    sap: "I would compare the purchase order, goods receipt and invoice by item, quantity and price. I would hold the mismatch for authorized review and verify the corrected totals before release.",
    aem: "I would check the published version, replication status and cache separately. Comparing the publisher response with the cached page tells me where the update was lost.",
    git: "I make changes on a branch, review the diff, commit the focused change and run tests before merging. This keeps the change easy to review and revert.",
    html: "I connect a label to an input using matching for and id values. This gives the input an accessible name. I check that selecting the label focuses the right field.",
    css: "I use a grid for a two-column layout and a media query to stack it on narrow screens. I check for overflow with long labels and at increased zoom.",
    linux: "I compare CPU and memory use with top, then check the service logs for the same time period. This helps connect a resource spike to a specific operation.",
    typescript: "I define a type for the API response and handle missing values explicitly. This catches incorrect property names at compile time. I still validate external JSON at runtime.",
    "c++": "I use a vector when the number of elements can grow. It manages storage automatically, but reallocation can invalidate references. I test empty and large inputs.",
    "c#": "I use async and await for database calls so the calling thread can handle other work. I test delayed responses and cancellation.",
    mongodb: "I store a product and its small, related attributes in one document. I would check the query plan before adding an index and compare how many documents the search examines.",
    "node.js": "I use asynchronous file reads to avoid blocking other requests. I test a missing file and confirm that the server responds with a clear error.",
    express: "I use Express middleware to validate the request body before the route runs. A request without a required field should return a 400 response.",
    flask: "I use a Flask route to receive a form and return JSON. I validate the input first and use the test client to check both valid and invalid requests.",
    fastapi: "I declare a request model so FastAPI can validate input before it reaches the handler. I test a missing required field and check the validation response.",
    django: "I use a Django model to describe a table and migrations to update its schema. I test the migration on a sample database before applying it.",
    firebase: "I use Firebase Authentication for sign-in and access rules to protect each account. I test that a different signed-in user cannot read another profile.",
    opencv: "I convert a camera frame to grayscale and run a face detector. I test different lighting conditions because missed detections can change with lighting.",
    tensorflow: "I train a small model on the training set and compare validation loss across epochs. Rising validation loss while training loss falls suggests overfitting.",
    mfa: "I combine a password with a second factor such as an authenticator code. I check that an expired code cannot complete sign-in.",
    docker: "I package the app and runtime in a container image to make deployments repeatable. I start a fresh container and check the health endpoint to verify the build."
};

const projectExamples = {
    Contribution: "I built the dashboard form and connected it to the roles API. I checked that changing the company cleared old roles so users could not submit a mismatched choice.",
    Implementation: "I started with one valid request and inspected the returned data. Then I added validation and tested an empty response so the page could recover without a reload.",
    Scenario: "I would demonstrate one small working example, change one input and compare the output with the expected result. This makes the effect of each step visible.",
    Reflection: "I learned to reproduce an issue before changing code. A small repeatable test helped me identify the cause and verify that the fix worked."
};

function sampleFor(question) {
    if (question.followUp) return followTypes[question.followUp].sample;
    if (Object.hasOwn(projectExamples, question.cat)) return projectExamples[question.cat] + " This example connects a specific action to its outcome. Use your own project details.";
    const topic = question.k[0].trim().toLowerCase();
    const key = skillAliases.get(topic) || topic;
    if (Object.hasOwn(examples, key)) return examples[key] + " This links an approach to a reason or a check.";
    return "Answer structure for " + question.k[0] + ": explain its purpose, then describe one real use. For example, I tested a small change against a known input and compared the result with the previous version. This gives evidence for the choice.";
}

const followTypes = {
    example: {
        ask: "Can you give one concrete example of what you would do and why?",
        checks: [actionCriterion, reasonCriterion],
        sample: "I would validate the request before saving it because missing fields can create incomplete records. That connects an action with the problem it prevents."
    },
    test: {
        ask: "What test would you run, and what outcome would show that it worked?",
        checks: [verifyCriterion, ["State an expected result", /\b(expect\w*|should|would return|pass|fail|result|output|only|remains?|exactly|match\w*|reject\w*)\b/i]],
        sample: "I would repeat the same request twice and expect exactly one saved record. A measurable expected result makes the test easy to verify."
    },
    trade: {
        ask: "What alternative would you consider, and what limitation would affect your choice?",
        checks: [tradeOffCriterion, ["Name a constraint or cost", /\b(memory|time|cost|slow\w*|complex\w*|maintain\w*|latency|load|risk\w*|accuracy|budget|speed|reliab\w*)\b/i]],
        sample: "I could cache the result instead of recalculating it, but that costs memory and risks stale data. I would choose based on how often the data changes."
    }
};

function followUpFor(question, result, text, level) {
    if (question.followUp || !["Technical", "Role practice"].includes(question.cat)) return null;
    const kind = result.score < 60 ? "example" : !verifyCriterion[1].test(text) ? "test"
        : level !== "easy" && !tradeOffCriterion[1].test(text) ? "trade" : null;
    if (!kind) return null;
    const anchor = text.match(/\b(?:hash ?map|arraylist|database|api|index|cache|query|logs?|test cases?|validation|latency|network|controller|exception|loop|class|component|server|method|function|request|interface|authentication|sql)\b/i);
    const context = anchor && result.score >= 60 ? "You mentioned " + anchor[0] + ". " : "For " + question.k[0] + ", ";
    const prompt = followTypes[kind].ask;
    return {cat:"Follow-up", q:context + (context.endsWith(", ") ? prompt[0].toLowerCase() + prompt.slice(1) : prompt),
        k:question.k, followUp:kind, parentTopic:result.category};
}

function scoreFollowUp(question, text) {
    const {checks} = followTypes[question.followUp];
    const words = text.toLowerCase().match(/[\p{L}\p{N}]+/gu) || [];
    const missing = checks.filter(([, pattern]) => words.length < 4 || new Set(words).size < 3 || !pattern.test(text));
    const score = 100 - missing.length * 50;
    return {category:question.parentTopic, score, feedback:"Follow-up " + score + "/100. " +
        (missing.length ? missing.map(([hint]) => hint).join(". ") + "." : "Both points detected.")};
}
