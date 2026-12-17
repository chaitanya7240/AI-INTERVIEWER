package prephire;

import com.fasterxml.jackson.databind.JsonNode;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

final class ResumeCheck {
    record Result(int score, String basis, int keywordPoints, int resumePoints,
                  List<String> matched, List<String> missing, List<String> passed, List<String> suggestions) {}
    record Highlight(int start, int end, boolean matched) {}
    record Comparison(Result result, List<Highlight> job, List<Highlight> resume) {}

    private record Check(String label, Pattern pattern, String suggestion) {
        Check(String label, String regex, String suggestion) {
            this(label, Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE), suggestion);
        }
    }

    private static final List<Check> CHECKS = List.of(
        new Check("Email address", "[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}",
                "Include an email address as selectable text."),
        new Check("Phone number", "(?<!\\d)(?:\\+?\\d[ .()\\-]*){9,14}\\d(?!\\d)",
                "Include a phone number with an area or country code."),
        new Check("Skills section", "^\\h*(?:(?:core|key|technical|professional)\\h+)?(?:skills|competencies|expertise|technologies)\\b",
                "Use a clear Skills heading for your tools and technologies."),
        new Check("Education section", "^\\h*(?:education\\w*|qualifications?|academic\\h+(?:background|details|qualifications?))\\b",
                "Add an Education heading above your qualifications."),
        new Check("Projects or experience", "^\\h*(?:(?:academic|personal|major|key|selected|professional|work|relevant|technical)\\h+)?(?:projects?|experience|employment|internships?)\\b",
                "Add a Projects, Internships or Work Experience section."),
        new Check("Action verbs", "\\b(?:built|created|developed|led|analy[sz]ed|designed|tested|implemented|automated|managed|improved|maintained|resolved|integrated|configured|deployed|supported|reduced|increased|wrote|optimized)\\b",
                "Describe what you did using a specific verb such as built, tested or resolved."),
        new Check("Measurable work", "\\b(?:improved|reduced|increased|cut|saved|decreased|grew|achieved|boosted)\\b.{0,80}?\\d+(?:\\.\\d+)?\\h*%"
                + "|\\b\\d+(?:[.,]\\d+)?\\+?\\h*(?:users?|requests?|records?|screens?|pages?|applications?|reports?|workflows?|projects?|tickets?|test cases?|(?:rest(?:ful)? )?apis?|endpoints?|customers?|devices?|hours?|minutes?|seconds?|ms)\\b",
                "Add a verified result or count, such as how many features you built or test cases you ran.")
    );

    private static final JsonNode PROFILES = Questions.resource("RESUME_PROFILES");
    private static final Map<String, Pattern> KEYWORDS = keywordPatterns();

    private static Map<String, Pattern> keywordPatterns() {
        // Group spelling variants before matching so repeating a keyword never adds points.
        Map<String, Set<String>> variants = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        PROFILES.forEach(profile -> profile.forEach(term ->
                labels.putIfAbsent(Questions.skillKey(term.asText()), term.asText())));
        Questions.SKILLS.forEach(term -> labels.putIfAbsent(Questions.skillKey(term.asText()), term.asText()));
        for (String term : labels.values()) variants.put(term, new LinkedHashSet<>(List.of(term)));
        Questions.SKILLS.forEach(term -> variants.get(labels.get(Questions.skillKey(term.asText()))).add(term.asText()));
        for (String term : List.of("Hibernate", "JDBC", "Maven", "JUnit", "Jenkins", "Microservices",
                "GitHub", "Angular", "Kotlin", "Swift", "Android", "Flutter", "Power BI", "Tableau",
                "NumPy", "Hadoop", "GCP", "Terraform", "Ansible", "Bash", "PowerShell", "Jira", "Postman",
                "DHCP", "VPN", "CCNA", "Wireshark", "Active Directory", "Splunk", "SOC", "OWASP",
                "Encryption", "Authentication", "Access control", "Penetration testing", ".NET")) {
            variants.putIfAbsent(term, Set.of(term));
        }
        variants.get("Java").addAll(List.of("Java8", "Java11", "Java17", "Java21"));
        variants.get("OOP").addAll(List.of("OOPs", "object oriented", "object-oriented"));
        variants.get("SQL").add("Structured Query Language");
        variants.get("Spring Boot").addAll(List.of("SpringBoot", "Spring-Boot"));
        variants.get("REST API").addAll(List.of("REST APIs", "RESTful API", "RESTful APIs", "RESTful services"));
        variants.get("Node.js").addAll(List.of("NodeJS", "Node JS"));
        variants.get("React").addAll(List.of("ReactJS", "React.js"));
        variants.get("Cybersecurity").add("Cyber-security");
        variants.get("Networking").add("Computer networking");
        variants.get("AWS").add("Amazon Web Services");
        variants.get("CI/CD").addAll(List.of("CI CD", "CI-CD", "continuous integration"));
        variants.get("Machine learning").add("ML");
        variants.get("MFA").addAll(List.of("multi-factor authentication", "multifactor authentication"));
        variants.get("Firewalls").add("Firewall");
        variants.get("Unit testing").addAll(List.of("unit tests", "unit test"));
        variants.get("Test automation").add("Automation testing");
        variants.get("Test cases").add("Test case");
        variants.get("Joins").add("Join");
        variants.get("Data structures").add("DSA");
        variants.get("Algorithms").add("DSA");
        variants.get("HTML").add("HTML5");
        variants.get("CSS").add("CSS3");
        variants.get("TCP/IP").add("TCP IP");
        Map<String, Pattern> patterns = new LinkedHashMap<>();
        variants.forEach((label, forms) -> {
            String alternatives = String.join("|", forms.stream()
                    .sorted(Comparator.comparingInt(String::length).reversed())
                    .map(form -> String.join("[\\s\\p{Zs}]+", Arrays.stream(form.split(" ")).map(Pattern::quote).toList()))
                    .toList());
            patterns.put(label, Pattern.compile("(?<![\\w+#])(?:" + alternatives + ")(?![\\w+#])",
                    Pattern.CASE_INSENSITIVE));
        });
        return patterns;
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).replaceAll("[\\p{Zs}\\t]+", " ")
                .replaceAll("[‐‑–]", "-");
    }

    private static List<String> descriptionSkills(String description) {
        String text = normalize(description).replaceAll("\\s+", " ");
        var selected = new ArrayList<String>();
        KEYWORDS.forEach((label, pattern) -> {
            if (pattern.matcher(text).find()) selected.add(label);
        });
        if (selected.stream().anyMatch(skill -> skill.endsWith(" testing"))) selected.remove("Testing");
        return selected;
    }

    static List<String> roleSkills(String role) {
        String domain = RolePractice.forRole(role).skill();
        var skills = new ArrayList<String>();
        for (var term : PROFILES.required(domain)) skills.add(term.asText());
        return skills;
    }

    // Return UTF-16 offsets rather than HTML. Both editors keep the user's original text.
    private static List<Highlight> highlights(String input, Result result, boolean job) {
        String text = input.replaceAll("[\u2010\u2011\u2013]", "-");
        var spans = new ArrayList<Highlight>();
        var skills = new ArrayList<>(result.matched());
        if (job) skills.addAll(result.missing());
        for (String skill : skills) {
            var matcher = KEYWORDS.get(skill).matcher(text);
            boolean matched = result.matched().contains(skill);
            while (matcher.find()) spans.add(new Highlight(matcher.start(), matcher.end(), matched));
        }
        // Prefer complete phrases over overlapping shorter keywords.
        spans.sort(Comparator.comparingInt(Highlight::start)
                .thenComparing(Comparator.comparingInt(Highlight::end).reversed()));
        var visible = new ArrayList<Highlight>();
        for (Highlight span : spans) {
            if (visible.isEmpty() || span.start() >= visible.getLast().end()) visible.add(span);
        }
        return visible;
    }

    static Comparison compare(String resume, String description) {
        Result result = assess(resume, "", description);
        return new Comparison(result, highlights(description, result, true), highlights(resume, result, false));
    }

    static Result assess(String resume, String role, String description) {
        String text = normalize(resume);
        String flat = text.replaceAll("\\s+", " ").strip();
        List<String> target = new ArrayList<>();
        String basis = "General résumé readiness";
        if (!description.isBlank()) {
            target = descriptionSkills(description);
            if (target.isEmpty()) {
                throw new IllegalArgumentException("No supported skills found in the description. Include specific requirements such as DNS, Java or SQL, or clear the description.");
            }
            basis = "Pasted job description";
        } else if (!role.isBlank()) {
            target = roleSkills(role);
            basis = role + " practice profile";
        }

        var matched = new ArrayList<String>();
        var missing = new ArrayList<String>();
        for (String term : target) {
            if (KEYWORDS.get(term).matcher(flat).find()) matched.add(term);
            else missing.add(term);
        }
        var passed = new ArrayList<String>();
        var suggestions = new ArrayList<String>();
        for (Check check : CHECKS) {
            if (check.pattern().matcher(text).find()) passed.add(check.label());
            else suggestions.add(check.suggestion());
        }
        if (flat.split(" ").length >= 80) passed.add("At least 80 readable words");
        else suggestions.add("The resume has fewer than 80 readable words. Check for missing text and add details about your work.");

        int keywordPoints = target.isEmpty() ? 0 : Math.round(60f * matched.size() / target.size());
        int resumePoints = Math.round((target.isEmpty() ? 100f : 40f) * passed.size() / (CHECKS.size() + 1));
        return new Result(keywordPoints + resumePoints, basis, keywordPoints, resumePoints,
                matched, missing, passed, suggestions);
    }
}
