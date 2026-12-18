// Each criterion describes evidence a candidate can include in an answer.
const skillCriteria = {
    java: ["Explain a Java concept", /\b(jvm|bytecode|object[- ]oriented|classes|class|objects?|interfaces?|encapsulation|inheritance|polymorphism|threads?|collections?|exceptions?|streams?|generics?|hashmap|arraylist)\b/i,
           "Connect it to a use or behavior", /\b(reus\w*|portab\w*|platform\w*|compil\w*|runs?|running|applications?|servers?|backend|services?|methods?|implement\w*|handl\w*|stor\w*|process\w*|concurren\w*)\b/i],
    python: ["Identify a Python feature or library", /\b(lists?|dictionaries|dictionary|dict|tuples?|sets?|functions?|modules?|packages?|pandas|numpy|comprehensions?|interpreted|dynamic\w*|generators?|indentation|pip|loops?)\b/i,
             "Give a practical use", /\b(automat\w*|scripts?|data|analysis|analy[sz]\w*|process\w*|pars\w*|web|files?|models?|machine learning|read\w*|transform\w*|filter\w*|stor\w*)\b/i],
    "spring boot": ["Explain a Spring mechanism", /\b(auto[- ]?configur\w*|embedded|starters?|dependency injection|beans?|controllers?|restcontroller|springbootapplication|annotations?|autowired|requestmapping|getmapping|repositories|repository|jpa)\b/i,
                    "Describe its role in an application", /\b(apis?|services?|web|applications?|requests?|endpoints?|http|servers?|tomcat|configur\w*|databases?|microservices?|rest)\b/i],
    javascript: ["Explain a language or browser feature", /\b(events?|dom|listeners?|functions?|promises?|async|await|fetch|callbacks?|arrays?|objects?)\b/i,
                 "Describe a client or server use", /\b(pages?|browsers?|forms?|buttons?|click\w*|requests?|apis?|nodes?|servers?|updat\w*|interactiv\w*|validat\w*)\b/i],
    "manual testing": ["Identify a test condition", /\b(test cases?|scenarios?|boundar\w*|inputs?|steps?|regression|smoke|positive|negative|invalid|valid)\b/i,
                       "Explain how to judge the result", /\b(expected|actual|outputs?|pass(?:es|ed)?|fail\w*|defects?|bugs?|reproduc\w*)\b/i],
    selenium: ["Describe browser automation", /\b(webdriver|browsers?|automat\w*|scripts?|tests?)\b/i,
               "Explain how the test interacts with the page", /\b(locators?|elements?|xpath|selectors?|click\w*|wait\w*|assert\w*|sendkeys)\b/i],
    docker: ["Explain a packaging or runtime concept", /\b(images?|containers?|dockerfile|compose|volumes?|registr\w*)\b/i,
             "Describe how it helps delivery", /\b(build\w*|run\w*|deploy\w*|isolat\w*|portab\w*|ship\w*|environments?|dependencies|versions?|rollback)\b/i],
    "data structures": ["Name a data structure", /\b(arrays?|lists?|stacks?|queues?|trees?|graphs?|sets?|maps?|hash ?maps?|hash tables?|indexes?|indices|dictionaries)\b/i,
                        "Describe an operation or cost", /\b(search\w*|look ?ups?|insert\w*|find\w*|stor\w*|access\w*|retriev\w*|time|space|memory|complexity|faster|sort\w*)\b/i],
    networking: ["Identify a network component or protocol", /\b(dns|tcp|udp|ip(v[46])?|dhcp|icmp|routers?|switch(es)?|packets?|ports?|gateways?|lan|wan|subnets?|vlans?|vpn|ethernet|wi-?fi|osi|firewalls?|mac addresses?|computers?|devices?)\b/i,
                 "Explain communication or a diagnostic check", /\b(ping|traceroute|tracert|nslookup|resolv\w*|translat\w*|forward\w*|communicat\w*|rout(e|es|ing)|latency|packet loss|bandwidth|timeouts?|assign\w*|transmit\w*|transfer\w*|deliver\w*|share\w*|exchange\w*|connect\w*)\b/i],
    cybersecurity: ["Identify a threat or security objective", /\b(phishing|malware|ransomware|threats?|breach\w*|unauthori[sz]ed|suspicious|compromis\w*|attacks?|vulnerabilit\w*|confidentiality|integrity|availability|privacy|incidents?|protect\w*)\b/i,
                    "Explain a protective control or response", /\b(mfa|2fa|multi[- ]?factor|access control|authenticat\w*|encrypt\w*|firewalls?|least privilege|permissions?|patch\w*|siem|alerts?|monitor\w*|isolat\w*|backups?|antivirus|revoke\w*|reset\w*|audit\w*|polic(y|ies))\b/i],
    "system administration": ["Identify a system resource or service", /\b(cpu|memory|ram|disk|storage|process\w*|services?|linux|windows|servers?|permissions?|users?|kernel|systemd)\b/i,
                              "Describe administration or recovery", /\b(monitor\w*|utili[sz]ation|usage|logs?|manage\w*|restart\w*|backup\w*|restor\w*|rollback|roll back|patch\w*|configur\w*|systemctl|top|uptime)\b/i],
    "cloud computing": ["Identify a cloud resource or service", /\b(instances?|virtual machines?|vms?|servers?|storage|compute|containers?|regions?|zones?|iaas|paas|saas|aws|azure|gcp|load balanc\w*)\b/i,
                        "Explain how resources are delivered or protected", /\b(internet|on[- ]demand|scal\w*|elastic\w*|pay[- ]as[- ]you[- ]go|replicat\w*|failover|redundan\w*|high availability|distribut\w*|resilien\w*|provision\w*|backups?)\b/i],
    aws: ["Name an AWS service", /\b(ec2|s3|rds|iam|lambda|cloudwatch|elb|alb|vpc|dynamodb|route 53|eks|ecs|autoscaling|cloudfront)\b/i,
          "Connect the service to a workload", /\b(instances?|objects?|files?|stor\w*|buckets?|databases?|compute|scal\w*|load balanc\w*|traffic|access|permissions?|monitor\w*|requests?|serverless|hosts?|hosting)\b/i],
    "cloud support": ["Identify the affected cloud resource", /\b(buckets?|storage|instances?|workloads?|endpoints?|vpc|subnets?|s3|cloud services?|virtual machines?|containers?)\b/i,
                      "Explain a connectivity or permissions check", /\b(iam|permissions?|roles?|polic(y|ies)|security groups?|dns|routes?|firewalls?|credentials?|access denied|logs?|network|connectivity)\b/i],
    devops: ["Describe a delivery mechanism", /\b(ci[ /-]?cd|continuous integration|continuous delivery|pipelines?|jenkins|github actions|docker|kubernetes|automation|containers?|builds?)\b/i,
             "Explain how you deliver reliable releases", /\b(deploy\w*|release\w*|rollbacks?|roll back|rolling|canary|blue[- ]green|health checks?|monitor\w*|automated tests?|downtime)\b/i],
    troubleshooting: ["Identify the problem or affected user", /\b(users?|customers?|accounts?|workspaces?|errors?|symptoms?|incidents?|tickets?|access|issues?)\b/i,
                      "Describe a diagnosis or resolution step", /\b(reproduc\w*|diagnos\w*|isolat\w*|permissions?|logs?|roles?|membership|configur\w*|root cause|resolv\w*|escalat\w*|reset\w*)\b/i],
    "customer success": ["Describe a customer goal or obstacle", /\b(customers?|clients?|users?|teams?|goals?|blockers?|feedback|pain points?|barriers?)\b/i,
                         "Connect support to adoption or outcomes", /\b(adoption|usage|retention|engagement|onboard\w*|training|demos?|churn|follow[- ]?up|satisfaction|renew\w*)\b/i],
    "data analysis": ["Describe how you prepare or inspect data", /\b(sql|excel|power bi|tableau|filter\w*|group\w*|join\w*|clean\w*|aggregat\w*|duplicates?|nulls?|date range|time zone|sources?)\b/i,
                      "Describe a measure or finding", /\b(totals?|counts?|averages?|metrics?|trends?|patterns?|insights?|dashboards?|reports?|charts?|outliers?|kpis?|discrepanc\w*)\b/i],
    "data engineering": ["Identify a data pipeline component", /\b(etl|elt|pipelines?|batches|batch|streams?|sources?|warehouses?|tables?|partitions?|spark|airflow|kafka|ingest\w*)\b/i,
                         "Explain data processing or reliability", /\b(transform\w*|load\w*|extract\w*|deduplicat\w*|duplicates?|checkpoints?|upserts?|idempoten\w*|unique keys?|retries|retry|backfill\w*|reprocess\w*)\b/i],
    "machine learning": ["Describe data or model training", /\b(features?|train\w*|models?|datasets?|algorithms?|supervised|classif\w*|regression|labels?|samples?)\b/i,
                         "Describe prediction or evaluation", /\b(predict\w*|unseen|held[- ]out|holdout|test set|test data|validat\w*|accuracy|precision|recall|f1|rmse|overfit\w*|patterns?|generaliz\w*)\b/i],
    "risk analysis": ["Identify a risk indicator", /\b(anomal\w*|unusual|suspicious|outliers?|fraud\w*|patterns?|transaction\w*|frequency|amounts?|likelihood|probabilit\w*)\b/i,
                      "Explain how to assess or prioritize risk", /\b(thresholds?|false positives?|false alarms?|impact|severity|scores?|rank\w*|prioriti[sz]\w*|mitigat\w*|review\w*|alerts?)\b/i],
    "mobile development": ["Name a mobile feature or platform", /\b(android|ios|flutter|swift|kotlin|phones?|devices?|mobile|activities|lifecycle|offline|react native)\b/i,
                           "Explain a mobile implementation", /\b(screens?|views?|apps?|applications?|local storage|cache\w*|persist\w*|sqlite|room|sync\w*|drafts?|state|notifications?|permissions?)\b/i],
    "embedded c": ["Identify a hardware or memory constraint", /\b(microcontrollers?|mcu|registers?|sensors?|hardware|memory|ram|gpio|devices?|interrupts?)\b/i,
                   "Describe how the program handles it", /\b(pointers?|volatile|bits?|buffers?|timeouts?|flags?|timers?|firmware|poll\w*|static|allocat\w*|fallback|real[- ]time|control\w*)\b/i],
    iot: ["Identify a connected device or signal", /\b(sensors?|devices?|gateways?|readings?|telemetry|microcontrollers?|actuators?)\b/i,
          "Explain communication or resilience", /\b(mqtt|http|wi-?fi|bluetooth|internet|cloud|connect\w*|publish\w*|subscrib\w*|buffer\w*|queue\w*|cache\w*|retry|sync\w*|send\w*|transmit\w*)\b/i],
    "requirements analysis": ["Identify stakeholder needs", /\b(stakeholders?|clients?|customers?|teams?|users?|business|requirements?|user stories)\b/i,
                              "Explain how to agree on scope", /\b(prioriti[sz]\w*|acceptance criteria|scope|workshops?|interviews?|document\w*|consensus|sign[- ]?off|trade[- ]?offs?|agree\w*|clarif\w*)\b/i],
    sap: ["Identify an SAP business process", /\b(erp|procure\w*|purchase orders?|invoices?|inventory|finance|materials?|goods receipts?|s\/4hana|sales orders?)\b/i,
          "Describe how records or modules interact", /\b(match\w*|reconcil\w*|prices?|quantit\w*|post\w*|integrat\w*|workflow\w*|modules?|approv\w*|master data)\b/i],
    aem: ["Name a content management component", /\b(components?|templates?|content|pages?|assets?|author\w*|dispatcher|sling|jcr)\b/i,
          "Explain how content reaches the user", /\b(publish\w*|replicat\w*|activat\w*|cache\w*|invalidat\w*|render\w*|deliver\w*|websites?|workflows?)\b/i],
    "api design": ["Describe the request contract", /\b(apis?|endpoints?|requests?|routes?|resources?|rest|http|get|post|parameters?)\b/i,
                   "Explain the response or result set", /\b(responses?|status codes?|json|pages?|pagination|cursor\w*|limits?|offsets?|payloads?|versions?)\b/i],
    "software development": ["Identify part of the software lifecycle", /\b(requirements?|design\w*|cod(e|ing)|development|functions?|inputs?|fields?|null|exceptions?|bugs?|software)\b/i,
                             "Describe a concrete implementation or check", /\b(implement\w*|debug\w*|validat\w*|automated tests?|unit tests?|error messages?|guard\w*|handl\w*|deployment|maintenan\w*|releas\w*)\b/i],
    linux: ["Identify a Linux resource or tool", /\b(shell|kernel|terminal|bash|distributions?|ubuntu|processes|files?|directories|chmod|chown|systemctl|grep|sudo)\b/i,
            "Explain an operating system task", /\b(permissions?|access|manage\w*|services?|commands?|administration|users?|servers?|ownership|scripts?|memory|open source|search\w*)\b/i],
    typescript: ["Identify a type system feature", /\b(types?|typed|interfaces?|generics?|unions?|enums?|annotations?)\b/i,
                 "Explain what it helps catch or express", /\b(errors?|compile\w*|javascript|contracts?|checks?|safety|tooling|refactor\w*)\b/i],
    "c++": ["Identify a C++ feature", /\b(classes|objects?|templates?|pointers?|references?|stl|vectors?|raii|constructors?|inheritance|polymorphism)\b/i,
            "Explain behavior or an application", /\b(memory|performance|speed|reus\w*|allocat\w*|resources?|systems?|games?|applications?|compile\w*|efficien\w*)\b/i],
    "c#": ["Identify a C# feature", /\b(dotnet|net|clr|linq|properties|delegates?|async|classes|objects?|interfaces?|generics?)\b/i,
           "Explain how you use it", /\b(applications?|apis?|services?|web|desktop|games?|unity|queries|tasks?|events?|reus\w*)\b/i],
    mongodb: ["Identify MongoDB's data model", /\b(documents?|collections?|bson|json|nosql|schemas?)\b/i,
              "Describe a storage or query operation", /\b(stor\w*|find|quer\w*|index\w*|aggregat\w*|insert\w*|updat\w*|flexible|filter\w*)\b/i],
    html: ["Describe markup", /\b(tags?|elements?|attributes?|semantic|markup|headings?|forms?|links?)\b/i,
           "Explain the structure it provides", /\b(pages?|websites?|content|structure\w*|browsers?|documents?|inputs?|navigation)\b/i],
    css: ["Identify a CSS mechanism", /\b(selectors?|rules?|properties|classes|flexbox|grid|media quer\w*|cascade|stylesheets?|box model)\b/i,
          "Explain the visual result", /\b(styles?|layout\w*|colou?rs?|spacing|fonts?|responsive|align\w*|position\w*|screen\w*|design\w*)\b/i],
    "node.js": ["Describe the runtime", /\b(javascript|runtime|v8|events?|async\w*|non[- ]blocking|event loop|npm)\b/i,
                "Give a server-side use", /\b(servers?|apis?|backend|requests?|connections?|streams?|files?|services?)\b/i],
    express: ["Identify a server mechanism", /\b(routes?|routing|middleware|handlers?|node|endpoints?)\b/i,
              "Describe request handling", /\b(requests?|responses?|apis?|http|authentication|errors?|json|servers?)\b/i],
    flask: ["Identify a Flask feature", /\b(python|microframework|routes?|decorators?|blueprints?|jinja\w*)\b/i,
            "Explain a web use", /\b(web|apis?|applications?|requests?|responses?|templates?|endpoints?|servers?)\b/i],
    fastapi: ["Identify a FastAPI feature", /\b(python|pydantic|async\w*|type hints?|models?|openapi|dependencies|decorators?)\b/i,
              "Explain how an API uses it", /\b(apis?|endpoints?|requests?|responses?|validat\w*|documentation|json)\b/i],
    django: ["Identify a Django component", /\b(models?|views?|templates?|orm|admin|python|urls?|middleware)\b/i,
             "Describe its use in a web application", /\b(web|applications?|requests?|responses?|databases?|quer\w*|authentication|render\w*)\b/i],
    firebase: ["Name a Firebase service", /\b(firestore|authentication|auth|realtime database|cloud messaging|hosting|storage|cloud functions?)\b/i,
               "Connect it to an application feature", /\b(log\s?in|sign[- ]?in|users?|accounts?|data|messages?|notifications?|files?|sync\w*|apps?|applications?)\b/i],
    opencv: ["Identify visual input", /\b(images?|frames?|video|cameras?|pixels?|faces?|eyes?)\b/i,
             "Explain an image processing step", /\b(detect\w*|recogn\w*|track\w*|filter\w*|resize\w*|process\w*|grayscale|cascades?|classif\w*)\b/i],
    tensorflow: ["Describe a model component", /\b(tensors?|layers?|neural networks?|keras|models?|weights?|graphs?)\b/i,
                 "Explain learning or inference", /\b(train\w*|predict\w*|optim\w*|loss|gradients?|inference|classif\w*|machine learning)\b/i],
    sql: ["Describe a database operation", /\b(select|retriev\w*|fetch\w*|quer(?:y|ies|ied)|join\w*|insert\w*|updat\w*|delet\w*|filter\w*|read|store|manag\w*|group by|having)\b/i,
          "Explain what data it works on", /\b(data|databases?|tables?|rows?|records?|columns?|customers?|orders?)\b/i],
    react: ["Describe building or updating a user interface", /\b(ui|interfaces?|screens?|views?|forms?|pages?)\b/i,
            "Explain a React mechanism", /\b(components?|props|state|hooks?|render\w*|jsx)\b/i],
    git: ["Describe tracking or combining changes", /\b(track\w*|version\w*|histor(?:y|ies)|collaborat\w*|combin\w*)\b/i,
          "Describe a Git operation", /\b(commit\w*|branch\w*|merg\w*|revert\w*|rebas\w*|diff)\b/i],
    mfa: ["Explain verifying identity", /\b(authenticat\w*|identity|verif\w*|login|log in|sign in)\b/i,
          "Explain using independent factors", /\b(two|multiple|second|another)\s+(?:independent\s+)?(?:factors?|methods?|steps?|proofs?)\b|\bpassword\b.*\b(code|token|fingerprint|otp)\b/i]
};
// Applied tasks can require different evidence from a definition of the technology.
const scenarioCriteria = {
    networking: ["Identify a path or connectivity issue", /\b(gateways?|routers?|switch(es)?|wan|vpn|dns|dhcp|links?|latency|packet loss|jitter|firewalls?|routing|isp|interfaces?|cables?)\b/i,
                 "Describe a diagnostic measurement", /\b(ping|traceroute|tracert|pathping|mtr|nslookup|packet captur\w*|response times?|round[- ]trip|interface counters?|link status|bandwidth|network logs?)\b/i],
    cybersecurity: ["Investigate the suspicious sign-in", /\b(sign[- ]?in|log[- ]?in|access logs?|audit logs?|siem|alerts?|unusual|suspicious|ip addresses?|session history|verify identity|identity verification)\b/i,
                    "Describe containment or secure recovery", /\b(mfa|2fa|multi[- ]?factor|revok\w*|lock\w*|reset\w*|disabl\w*|invalidat\w*|end sessions?|sign out|recover\w*|block\w*)\b/i],
    java: ["Identify a repeated request", /\b(duplicate\w*|retr(y|ies)|repeated|request id|idempoten\w*|concurrent)\b/i,
           "Explain how to avoid an extra write", /\b(unique|constraints?|transactions?|idempotency keys?|locks?|synchroni[sz]\w*|upsert\w*|deduplicat\w*|existing record)\b/i],
    "spring boot": ["Validate incoming data", /\b(validat\w*|valid|notnull|notblank|constraints?|requestbody|dto)\b/i,
                    "Describe an error response", /\b(400|bad request|status code|errors?|exceptionhandler|controlleradvice|messages?)\b/i],
    javascript: ["Identify the duplicate form action", /\b(submit\w*|click\w*|events?|listeners?|handlers?|requests?)\b/i,
                 "Explain how to prevent repeats", /\b(disabl\w*|debounc\w*|preventdefault|pending|in[- ]flight|once|remov\w*|idempoten\w*)\b/i],
    react: ["Describe client state", /\b(state|cache|props|component\w*|ui|optimistic)\b/i,
            "Describe recovery after an API failure", /\b(roll\w* back|rollback|refetch\w*|revert\w*|restor\w*|invalidat\w*|retry|errors?|catch)\b/i],
    sql: ["Identify duplicate rows or keys", /\b(duplicates?|keys?|rows?|records?|identifiers?)\b/i,
          "Describe how to detect them", /\b(group by|having|count|row_number|window function|partition by|distinct|unique)\b/i],
    "mobile development": ["Preserve unsaved work locally", /\b(local\w*|cache\w*|sqlite|room|persist\w*|drafts?|storage|save\w*)\b/i,
                           "Restore or synchronize on reconnect", /\b(sync\w*|reconnect\w*|online|restor\w*|retry|queue\w*|network returns?)\b/i],
    "data structures": ["Choose a lookup structure", /\b(hash\w*|maps?|trees?|indexes?|indices|dictionaries|binary search|sorted arrays?|sets?)\b/i,
                        "Discuss lookup performance", /\b(search\w*|lookup\w*|complexity|latency|memory|time|faster|cost|o\([^)]*\))\b/i]
};
const skillAliases = new Map([
    ["postgresql", "sql"], ["mysql", "sql"], ["react.js", "react"], ["reactjs", "react"],
    ["springboot", "spring boot"], ["js", "javascript"], ["core java", "java"],
    ["network", "networking"], ["computer networks", "networking"], ["computer networking", "networking"],
    ["network administration", "networking"], ["tcp/ip", "networking"], ["dns", "networking"],
    ["cyber security", "cybersecurity"], ["cyber-security", "cybersecurity"], ["information security", "cybersecurity"],
    ["network security", "cybersecurity"], ["security", "cybersecurity"],
    ["cloud", "cloud computing"], ["azure", "cloud computing"], ["gcp", "cloud computing"],
    ["amazon web services", "aws"], ["ci/cd", "devops"], ["technical support", "troubleshooting"],
    ["data analytics", "data analysis"], ["ml", "machine learning"], ["data science", "machine learning"],
    ["rest api", "api design"], ["rest apis", "api design"], ["nodejs", "node.js"],
    ["quality assurance", "manual testing"], ["qa", "manual testing"], ["software testing", "manual testing"]
]);
const actionCriterion = ["Describe a concrete action", /\b(buil[dt]|creat\w*|design\w*|implement\w*|test\w*|check\w*|compar\w*|validat\w*|configur\w*|integrat\w*|use[ds]?|measur\w*|isolat\w*|retriev\w*|log\w*)\b/i];
const reasonCriterion = ["Explain a reason, limitation, or consequence", /\b(because|since|so that|allow\w*|enabl\w*|prevent\w*|reduc\w*|improv\w*|trade.off|whereas|however|instead|risk\w*)\b/i];
const verifyCriterion = ["Describe a test or evidence", /\b(test\w*|check\w*|compar\w*|validat\w*|verif\w*|measur\w*|logs?|metrics?|observ\w*|evidence|reproduc\w*|monitor\w*|confirm\w*|assert\w*|review\w*|expected|ping|traceroute)\b/i];
const tradeOffCriterion = ["Explain a risk or compare approaches", /\b(risks?|trade[- ]?offs?|alternatives?|versus|whereas|instead|however|but|costs?|limitations?|downside\w*|compared with)\b/i];

function evaluateAnswer(question, answer, level) {
    const topic = question.k[0].trim().toLowerCase();
    const skill = skillAliases.get(topic) || topic;
    const roleTask = question.cat === "Role practice";
    const known = (question.cat === "Technical" || roleTask) && Object.hasOwn(skillCriteria, skill);
    let criteria;
    if (known) {
        const rubric = roleTask && Object.hasOwn(scenarioCriteria, skill) ? scenarioCriteria[skill] : skillCriteria[skill];
        const [first, pattern, second, otherPattern] = rubric;
        criteria = [[first, pattern], [second, otherPattern]];
    } else {
        criteria = [actionCriterion];
    }
    if (question.cat === "Scenario" || roleTask || /\b(test|check|evidence|validate)\b/i.test(question.q)) {
        criteria.push(verifyCriterion);
    }
    if (roleTask && level === "hard") criteria.push(tradeOffCriterion);
    else if (level !== "easy" || (!known && criteria.length === 1)) criteria.push(reasonCriterion);
    const words = answer.toLowerCase().match(/[\p{L}\p{N}+#]+/gu) || [];
    const distinct = new Set(words).size;
    const repeated = words.length >= 4 && (distinct < 3 || (words.length >= 10 && distinct <= 4));
    const skipped = /^(?:i\s+)?(?:don['’]?t know|do not know|no idea|skip|not sure|pass)(?:\s+the answer)?[.!? ]*$/i.test(answer.trim());
    let guidance = "";
    if (!words.length || skipped) guidance = "Try a definition followed by one example from a project.";
    else if (repeated) guidance = "Explain what the terms mean and how you used them instead of repeating keywords.";
    else if (words.length < 4) guidance = "Expand your answer with a specific example.";
    const missing = criteria.filter(([, pattern]) => guidance || !pattern.test(answer));
    // A generic explanation alone cannot establish coverage of a technical topic.
    const hasConcept = !known || criteria.slice(0, 2).some(([, pattern]) => pattern.test(answer));
    const score = hasConcept ? Math.round(100 * (criteria.length - missing.length) / criteria.length) : 0;
    const label = known ? "Concept coverage" : "Explanation coverage";
    const covered = criteria.filter(point => !missing.includes(point)).map(([hint]) => hint);
    const feedback = [guidance,
        covered.length ? "Covered: " + covered.join(" / ") + "." : "",
        missing.length ? "Try next: " + missing.map(([hint]) => hint).join(". ") + "." : "All rubric points detected."
    ].filter(Boolean).join(" ");
    let category = question.cat;
    if (known) category = roleTask ? question.k[0] + " scenario" : question.k[0];
    return {score, category, nextStep: missing[0]?.[0], feedback: label + ": " + score + "/100. " + feedback};
}
