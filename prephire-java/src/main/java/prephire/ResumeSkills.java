package prephire;

import com.fasterxml.jackson.databind.JsonNode;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Shared skill recognition for job descriptions, PDFs and editable drafts. */
final class ResumeSkills {
    record Hit(int start, int end, String skill) {}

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
                "Encryption", "Authentication", "Access control", "Penetration testing", ".NET",
                "J2EE", "Servlets", "JSP", "Mockito", "Redis", "Kafka", "GraphQL", "Next.js", "Vue.js",
                "Playwright", "Cypress", "TestNG", "API testing", "SQL Server", "NoSQL",
                "VLAN", "LAN", "WAN", "BGP", "OSPF", "NAT", "HTTPS", "TLS", "IDS", "IPS", "EDR",
                "Risk management", "Vulnerability management", "Threat detection", "Endpoint security")) {
            variants.putIfAbsent(term, new LinkedHashSet<>(List.of(term)));
        }
        variants.get("Java").addAll(List.of("Java8", "Java11", "Java17", "Java21", "Java25"));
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
        variants.get("Joins").addAll(List.of("inner join", "left join", "right join", "outer join", "cross join", "self join"));
        variants.get("Data structures").add("DSA");
        variants.get("Algorithms").add("DSA");
        variants.get("HTML").add("HTML5");
        variants.get("CSS").add("CSS3");
        variants.get("TCP/IP").addAll(List.of("TCP IP", "TCP-IP", "TCP / IP"));
        variants.get("JavaScript").addAll(List.of("JS", "Java Script", "ECMAScript"));
        variants.get("TypeScript").add("Type Script");
        variants.get("React").add("React JS");
        variants.get("Express").addAll(List.of("Express.js", "ExpressJS"));
        variants.get("Next.js").add("NextJS");
        variants.get("Vue.js").add("VueJS");
        variants.get("PostgreSQL").add("Postgres");
        variants.get("SQL Server").addAll(List.of("MSSQL", "MS SQL Server"));
        variants.get("REST API").addAll(List.of("RESTful web services", "RESTful web service"));
        variants.get("Kubernetes").add("K8s");
        variants.get("GCP").addAll(List.of("Google Cloud Platform", "Google Cloud"));
        variants.get("Excel").addAll(List.of("Microsoft Excel", "MS Excel"));
        variants.get("OOP").addAll(List.of("object oriented programming", "object-oriented programming"));
        variants.get("Servlets").add("Servlet");
        variants.get("SIEM").add("security information and event management");
        variants.get("DNS").add("domain name system");
        variants.get("DHCP").add("dynamic host configuration protocol");
        variants.get("VPN").add("virtual private network");
        variants.get("VLAN").add("VLANs");
        variants.get("SOC").addAll(List.of("security operations center", "security operations centre"));
        variants.get("MFA").add("multi factor authentication");
        variants.get("IAM").add("identity and access management");
        variants.get("IDS").add("intrusion detection system");
        variants.get("IPS").add("intrusion prevention system");
        variants.get("EDR").add("endpoint detection and response");
        Map<String, Pattern> patterns = new LinkedHashMap<>();
        variants.forEach((label, forms) -> {
            String alternatives = String.join("|", forms.stream()
                    .sorted(Comparator.comparingInt(String::length).reversed())
                    .map(form -> String.join("[\\s\\p{Zs}]+", Arrays.stream(form.split(" ")).map(Pattern::quote).toList()))
                    .toList());
            patterns.put(label, Pattern.compile("(?<![\\p{L}\\p{N}_+#])(?:" + alternatives + ")(?![\\p{L}\\p{N}_+#])",
                    Pattern.CASE_INSENSITIVE));
        });
        return patterns;
    }

    static List<String> roleSkills(String role) {
        String domain = RolePractice.forRole(role).skill();
        var skills = new ArrayList<String>();
        for (var term : PROFILES.required(domain)) skills.add(term.asText());
        return skills;
    }

    private static final Pattern CONTACT = Pattern.compile(
            "(?i)(?:[^\\s@]{1,128}@\\S+|(?:https?://|www\\.|(?:github|linkedin)\\.com/)\\S+)");
    private static final Pattern NEGATED = Pattern.compile(
            "(?i)\\b(?:(?:no|without|lack(?:ing)?|do(?:es)? not (?:know|have)|don['’]t (?:know|have)) "
            + "(?:(?:prior|hands-on|practical|professional|working|any) )*"
            + "(?:(?:experience|knowledge|skills?|exposure|background|proficiency|understanding) "
            + "(?:(?:with|of|in|using|to) )?)?|(?:not|never|haven['’]t|hasn['’]t|have not|has not) "
            + "(?:(?:used|worked with|familiar with|experienced in|proficient in|skilled in|know|learned) )?)$");
    private static final Pattern CONNECTOR = Pattern.compile("(?i)\\h*(?:,\\h*(?:and|or)?|and|or|nor|/)\\h*");
    private static final Pattern ORDINARY_VERB = Pattern.compile(
            "(?i)^\\h+(?:yourself|themselves|your|quickly|ideas|interest|our team|to changes|to incidents)\\b");
    private static final Pattern EXCEL_VERB = Pattern.compile("(?i)^\\h+(?:at|in|as)\\b");

    // Keep a map to original UTF-16 indices. A PDF ligature can expand to several letters.
    private record SearchText(String text, int[] offsets) {
        static SearchText from(String input) {
            StringBuilder text = new StringBuilder(input.length());
            int[] offsets = new int[input.length() + 1];
            for (int i = 0; i < input.length();) {
                int code = input.codePointAt(i);
                int start = text.length();
                if (code < 128) text.append((char) code);
                else if (code != 0x00ad && code != 0x200b && code != 0xfeff)
                    text.append(Normalizer.normalize(Character.toString(code), Normalizer.Form.NFKC));
                if (text.length() >= offsets.length) offsets = Arrays.copyOf(offsets, text.length() * 2 + 1);
                Arrays.fill(offsets, start, text.length(), i);
                i += Character.charCount(code);
            }
            offsets[text.length()] = input.length();
            String normalized = text.toString().replaceAll("[\u2010-\u2014]", "-");
            StringBuilder masked = new StringBuilder(normalized);
            var contact = CONTACT.matcher(normalized);
            while (contact.find()) {
                for (int i = contact.start(); i < contact.end(); i++) masked.setCharAt(i, ' ');
            }
            return new SearchText(masked.toString(), offsets);
        }
    }

    static List<String> names(String text, boolean resume) {
        return find(text, resume).stream().map(Hit::skill).distinct().toList();
    }

    static List<Hit> find(String input, boolean resume) {
        var source = SearchText.from(input);
        var text = source.text();
        var hits = new ArrayList<Hit>();
        KEYWORDS.forEach((skill, pattern) -> {
            var match = pattern.matcher(text);
            while (match.find()) {
                int start = match.start(), end = match.end();
                if (skill.equals("Excel") && match.group().equals("excel")
                        && EXCEL_VERB.matcher(text).region(end, text.length()).find()) continue;
                if ((skill.equals("Express") || skill.equals("React"))
                        && ORDINARY_VERB.matcher(text).region(end, text.length()).find()) continue;
                hits.add(new Hit(start, end, skill));
            }
        });
        hits.sort(Comparator.comparingInt(Hit::start).thenComparing(Comparator.comparingInt(Hit::end).reversed()));
        var found = new ArrayList<Hit>();
        Hit previous = null;
        boolean negated = false;
        for (var hit : hits) {
            // "Unit testing" is one requirement. DSA is an explicit synonym for two skills.
            if (previous != null && hit.start() < previous.end()
                    && (previous.start() != hit.start() || previous.end() != hit.end())) continue;
            if (resume && (previous == null || hit.start() != previous.start())) {
                String before = text.substring(Math.max(0, hit.start() - 110), hit.start()).replaceAll("\\s+", " ");
                negated = NEGATED.matcher(before).find() || (negated && previous != null
                        && CONNECTOR.matcher(text).region(previous.end(), hit.start()).matches());
            }
            previous = hit;
            if (!negated) found.add(new Hit(source.offsets()[hit.start()], source.offsets()[hit.end()], hit.skill()));
        }
        return found;
    }
}
