package prephire;

import java.util.List;
import java.util.Set;

/** Runs against the packaged app without a server, a database or real resumes. */
public class ResumeScoringChecks {
    private static int checks;

    private static void expect(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
        checks++;
    }

    private static ResumeCheck.Result check(String resume, String job, int expected) {
        var result = ResumeCheck.compare(resume, job).result();
        expect(result.score() == expected, job + " expected " + expected + " but got " + result);
        return result;
    }

    public static void main(String[] args) {
        var required = check("Java, SQL, AWS",
                "Join our team. Required: Java or Python, SQL and Git.\nPreferred skills:\n- AWS\n- Docker", 67);
        expect(required.missing().equals(List.of("Git")), "Only the unmet core requirement is missing");
        expect(required.preferredMatched().equals(List.of("AWS")), "AWS is a bonus");
        expect(required.preferredMissing().equals(List.of("Docker")), "Optional gap");
        check("Java, SQL", "Java or Python, SQL", 100);
        check("AWS", "Java and SQL. AWS is a plus.", 0);
        check("Python", "Required: Java. Nice-to-have: Python.", 0);
        check("Java", "Java is required, Python is preferred.", 100);
        check("Java, SQL", "Required skills: Java, SQL, Docker is a plus.", 100);
        check("Azure", "AWS, Azure, or GCP", 100);
        check("Used React in the client. I don't know Java.", "React and Java", 50);
        check("Java", "Java required. No previous experience with AWS is required.", 100);
        check("Java", "Java, SQL. Preferred: Java, AWS.", 50);
        check("Java", "Java. Preferred skills:\nSQL\nRequirements:\nAWS", 50);
        check("JS", "Optional: JavaScript, Docker", 50);
        check("Java", "Our benefits:\nAWS tuition.\nRequired skills: Java", 100);
        check("No AWS or Docker experience. SQL", "Docker, SQL, AWS", 33);
        check("No experience with Python, but I built APIs using Java.", "Python, Java", 50);
        check("Never used Docker. Deployed apps in Docker later.", "Docker", 100);
        check("java@example.com https://github.com/test/python", "Java, Python, GitHub", 0);
        check("JavaScript, MySQL, NoSQL and GitHub", "Java, SQL, Git", 0);
        check("ReactJS, JS, Postgres, SpringBoot, RESTful APIs, OOPs", "React.js JavaScript PostgreSQL Spring Boot REST API object-oriented programming", 100);
        check("C++, C# and .NET", "C# .NET C++", 100);
        check("VLANs, DNS, TCP IP, VPN", "VLAN, domain name system, TCP/IP, virtual private network", 100);
        check("Cyber security, security information and event management, firewall, Linux", "Cybersecurity SIEM firewalls Linux", 100);
        check("Java Java JAVA Java17".repeat(12), "Java Java17 Java SQL SQL", 50);
        check("Manual testing", "Manual testing, Unit testing", 50);
        check("Java", "Join our team and express your ideas. Help us excel in delivery. Java", 100);
        check("AWS and Docker", "Python and Java", 0);
        check("Python", "Must have one of Java, Python or Kotlin. SQL", 50);

        String resume = "🔎 Proﬁle\nＳＱＬ and Spring\u00a0Boot\nNo Java experience";
        var marked = ResumeCheck.compare(resume, "SQL or Java, Spring Boot");
        expect(marked.resume().stream().map(h -> resume.substring(h.start(), h.end())).toList()
                .equals(List.of("ＳＱＬ", "Spring\u00a0Boot")), "Highlight offsets after Unicode normalization");
        expect(marked.job().stream().noneMatch(h -> !h.matched()), "Alternative is not missing");
        expect(!ResumeCheck.compare("Java ".repeat(100), "").result().passed().contains("At least 80 readable words"),
                "Keyword stuffing is not readable content");
        String complete = "Alex Morgan\nalex@example.org 9876543210\nSkills\nWriting\nEducation\nBachelor of Arts\n"
                + "Work experience\nCreated 5 reports.\n" + "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty ".repeat(4);
        check(complete, "", 100);
        check(complete, "Java, SQL", 0);
        try {
            ResumeCheck.compare(complete, "Join our team!");
            throw new AssertionError("No recognizable skill should produce no score");
        } catch (IllegalArgumentException expected) {
            expect(expected.getMessage().contains("No supported skills"), "Clear feedback for unsupported descriptions");
        }

        int roles = 0;
        for (var company : Questions.COMPANIES) {
            for (var role : company) {
                String name = role.asText();
                var skills = ResumeCheck.roleSkills(name);
                var absent = ResumeCheck.assess("Alex Morgan", name, "");
                expect(Set.copyOf(absent.missing()).equals(Set.copyOf(skills)), "Practice requirements: " + name + " " + absent.missing());
                var covered = ResumeCheck.assess(String.join(", ", skills), name, "");
                expect(covered.score() == 100 && covered.matched().size() == skills.size(), "Profile coverage: " + name);
                roles++;
            }
        }
        System.out.println("Passed " + checks + " checks including " + roles + " company and role combinations.");
    }
}
