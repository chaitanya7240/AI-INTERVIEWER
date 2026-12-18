package prephire;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import prephire.ResumeSkills.Hit;

final class ResumeCheck {
    record Result(int score, String basis, List<String> matched, List<String> missing,
                  List<String> preferredMatched, List<String> preferredMissing,
                  List<String> passed, List<String> suggestions) {}
    record Highlight(int start, int end, boolean matched) {}
    record Comparison(Result result, List<Highlight> job, List<Highlight> resume) {}

    private record Check(String label, Pattern pattern, String suggestion) {
        Check(String label, String regex, String suggestion) {
            this(label, Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE), suggestion);
        }
    }

    private static final List<Check> CHECKS = List.of(
        new Check("Email address", "[\\w.+-]{1,64}@[\\w.-]{1,253}\\.[a-z]{2,}",
                "Include an email address as selectable text."),
        new Check("Phone number", "(?<!\\d)(?:\\+?\\d[ .()\\-]*){9,14}\\d(?!\\d)",
                "Include a phone number with an area or country code."),
        new Check("Skills section", "^\\h*(?:(?:core|key|technical|professional)\\h+)?(?:skills|competencies|expertise|technologies|technical proficiencies)\\b",
                "Use a clear Skills heading for your tools and technologies."),
        new Check("Education section", "^\\h*(?:education\\w*|qualifications?|academic\\h+(?:background|details|qualifications?))\\b",
                "Add an Education heading above your qualifications."),
        new Check("Projects or experience", "^\\h*(?:(?:academic|personal|major|key|selected|professional|work|relevant|technical)\\h+)?(?:projects?|experiences?|employment|internships?|work history)\\b",
                "Add a Projects, Internships or Work Experience section."),
        new Check("Action verbs", "\\b(?:built|created|developed|led|analy[sz]ed|designed|tested|implemented|automated|managed|improved|maintained|resolved|integrated|configured|deployed|supported|reduced|increased|wrote|optimized)\\b",
                "Describe what you did using a specific verb such as built, tested or resolved."),
        new Check("Measurable work", "\\b(?:improved|reduced|increased|cut|saved|decreased|grew|boosted)\\b.{0,80}?\\d+(?:\\.\\d+)?\\h*%"
                + "|\\b\\d+(?:[.,]\\d+)?\\+?\\h*(?:users?|requests?|records?|screens?|pages?|applications?|reports?|workflows?|projects?|tickets?|test cases?|(?:rest(?:ful)? )?apis?|endpoints?|customers?|devices?|hours?|minutes?|seconds?|ms)\\b",
                "Add a verified result or count, such as how many features you built or test cases you ran.")
    );

    private static final Pattern WORD = Pattern.compile("\\p{L}[\\p{L}\\p{N}+#'-]*");

    static List<String> roleSkills(String role) {
        return ResumeSkills.roleSkills(role);
    }

    static Result assess(String resume, String role, String description) {
        if (description.isBlank() && !role.isBlank()) description = String.join(", ", roleSkills(role));
        return compare(resume, description).result();
    }

    static Comparison compare(String resume, String description) {
        String text = Normalizer.normalize(resume, Normalizer.Form.NFKC).replaceAll("[\\p{Zs}\\t]+", " ");
        var passed = new ArrayList<String>();
        var suggestions = new ArrayList<String>();
        for (Check check : CHECKS) {
            if (check.pattern().matcher(text).find()) passed.add(check.label());
            else suggestions.add(check.suggestion());
        }
        // Limit the effect of repeating the same keyword in the readability check.
        var counts = new HashMap<String, Integer>();
        var words = WORD.matcher(text.toLowerCase(Locale.ROOT));
        int readable = 0;
        while (readable < 80 && words.find()) {
            if (counts.merge(words.group(), 1, Integer::sum) <= 4) readable++;
        }
        if (readable >= 80) passed.add("At least 80 readable words");
        else suggestions.add("Add details about your work. The 80-word check counts each word up to four times.");

        if (description.isBlank()) {
            int completeness = percent(passed.size(), passed.size() + suggestions.size());
            var result = new Result(completeness, "Resume completeness", List.of(), List.of(),
                    List.of(), List.of(), passed, suggestions);
            return new Comparison(result, List.of(), List.of());
        }

        JobRequirements requirements = JobRequirements.parse(description);
        List<Hit> resumeHits = ResumeSkills.find(resume, true);
        var present = new HashSet<String>();
        for (Hit hit : resumeHits) present.add(hit.skill());
        boolean preferredOnly = requirements.main().isEmpty();
        var primary = preferredOnly ? requirements.preferred() : requirements.main();
        var optional = preferredOnly ? List.<Set<String>>of() : requirements.preferred();

        var matched = new ArrayList<String>();
        var missing = new ArrayList<String>();
        var preferredMatched = new ArrayList<String>();
        var preferredMissing = new ArrayList<String>();
        var included = new HashSet<String>();
        var absent = new HashSet<String>();
        classify(primary, present, matched, missing, included, absent);
        classify(optional, present, preferredMatched, preferredMissing, included, new HashSet<>());

        // Completeness and bonus skills never add points to an unrelated job match.
        int score = percent(matched.size(), primary.size());
        var result = new Result(score, preferredOnly ? "Preferred skill match" : "Estimated ATS skill match",
                matched, missing, preferredMatched, preferredMissing, passed, suggestions);
        return new Comparison(result, highlights(requirements.hits(), included, absent),
                highlights(resumeHits, included, Set.of()));
    }

    private static int percent(int count, int total) {
        return Math.round(100f * count / total);
    }

    private static void classify(List<Set<String>> groups, Set<String> present, List<String> matched,
                                 List<String> missing, Set<String> included, Set<String> absent) {
        for (var choices : groups) {
            var evidence = choices.stream().filter(present::contains).toList();
            if (evidence.isEmpty()) {
                missing.add(String.join(" or ", choices));
                absent.addAll(choices);
            } else {
                matched.add(String.join(" / ", evidence));
                included.addAll(evidence);
            }
        }
    }

    private static List<Highlight> highlights(List<Hit> hits, Set<String> included, Set<String> absent) {
        var spans = new ArrayList<Highlight>();
        for (Hit hit : hits) {
            boolean matched = included.contains(hit.skill());
            if (!matched && !absent.contains(hit.skill())) continue;
            if (!spans.isEmpty() && hit.start() < spans.getLast().end()) continue;
            spans.add(new Highlight(hit.start(), hit.end(), matched));
        }
        return spans;
    }
}
