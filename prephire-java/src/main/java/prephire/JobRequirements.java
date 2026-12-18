package prephire;

import java.util.*;
import java.util.regex.Pattern;
import prephire.ResumeSkills.Hit;

/** A requirement is a set of alternatives. "Java or Python" is one requirement. */
record JobRequirements(List<Set<String>> main, List<Set<String>> preferred, List<Hit> hits) {
    private static final String OPTIONAL = "(?:preferred|optional|desirable|nice[ -]to[ -]have|good[ -]to[ -]have|bonus)";
    private static final String CORE = "(?:must[ -]have|required|mandatory|essential|minimum|key|technical|basic|core)";
    private static final Pattern CLAUSE = Pattern.compile(
            "(?i)[;\\r\\n•]+|[.!?](?=\\s|$)|,\\h*(?=(?:" + OPTIONAL + "|" + CORE + ")\\b)"
            + "|,\\h*(?=[^,;\\r\\n.!?]{1,45}\\h+(?:is\\h+)?(?:" + OPTIONAL + "|a plus|not required)\\b)"
            + "|(?<=\\brequired|\\bmandatory|\\bpreferred|\\boptional|\\bplus)(?:,\\h*|\\h+(?:and|but|while)\\h+)");
    private static final Pattern PREF_HEADING = Pattern.compile("(?i)^" + OPTIONAL +
            "(?:\\h+(?:skills|qualifications|experience|requirements|technologies|points|to have))?\\h*(?:[:\\-]|$)");
    private static final Pattern MAIN_HEADING = Pattern.compile("(?i)^(?:" + CORE + "\\h+)?"
            + "(?:skills?|requirements?|qualifications?|responsibilities|experience|what you.ll do|what we need|"
            + "what you.ll bring|job description|role|tech stack|" + CORE + ")\\h*(?:[:\\-]|$)");
    private static final Pattern IGNORE_HEADING = Pattern.compile(
            "(?i)^(?:about us|company overview|(?:our )?benefits|perks|what we offer|how to apply)\\h*(?:[:\\-]|$)");
    private static final Pattern OPTIONAL_CUE = Pattern.compile(
            "(?i)\\b(?:" + OPTIONAL + "|a plus|an advantage|an added advantage|a bonus)\\b");
    private static final Pattern NOT_REQUIRED = Pattern.compile(
            "(?i)\\b(?:not (?:required|necessary|needed|mandatory)|no (?:prior )?.{1,60} (?:required|necessary|needed))\\b");
    private static final Pattern EITHER = Pattern.compile("(?i)\\s*,?\\s*(?:or|and/or)\\s*");
    private static final Pattern LIST = Pattern.compile("(?i)\\b(?:one of|either|any of)\\b|,\\h*or\\b");

    static JobRequirements parse(String description) {
        List<Hit> tokens = ResumeSkills.find(description, false);
        var active = new ArrayList<Hit>();
        var groups = new LinkedHashMap<Set<String>, Boolean>();
        boolean preferredSection = false;
        boolean skipSection = false;
        int start = 0, next = 0;
        var breaks = CLAUSE.matcher(description);
        while (start < description.length()) {
            boolean boundary = breaks.find();
            int end = boundary ? breaks.start() : description.length();
            String clause = description.substring(start, end).strip().replaceFirst("^[-*#]+\\h*", "");
            if (PREF_HEADING.matcher(clause).find()) {
                preferredSection = true;
                skipSection = false;
            } else if (MAIN_HEADING.matcher(clause).find()) {
                preferredSection = skipSection = false;
            } else if (IGNORE_HEADING.matcher(clause).find()) {
                skipSection = true;
            }
            int first = next;
            while (next < tokens.size() && tokens.get(next).start() < end) next++;
            if (!skipSection && first < next && !NOT_REQUIRED.matcher(clause).find()) {
                boolean optional = preferredSection || OPTIONAL_CUE.matcher(clause).find();
                List<Hit> terms = tokens.subList(first, next);
                active.addAll(terms);
                addGroups(groups, description, terms, optional, LIST.matcher(clause).find());
            }
            if (!boundary) break;
            start = breaks.end();
        }

        var main = new ArrayList<Set<String>>();
        var preferred = new ArrayList<Set<String>>();
        groups.forEach((options, optional) -> (optional ? preferred : main).add(options));
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("No supported skills found. Include specific requirements such as DNS, Java or SQL, or clear the description.");
        }
        return new JobRequirements(main, preferred, active);
    }

    private static void addGroups(Map<Set<String>, Boolean> groups, String text, List<Hit> terms,
                                  boolean optional, boolean alternatives) {
        Set<String> group = new LinkedHashSet<>();
        Hit previous = null;
        for (Hit hit : terms) {
            if (previous != null) {
                String gap = text.substring(Math.min(previous.end(), hit.start()), hit.start()).strip();
                boolean either = EITHER.matcher(gap).matches() || (alternatives && gap.equals(","));
                if (!either) {
                    groups.merge(group, optional, Boolean::logicalAnd);
                    group = new LinkedHashSet<>();
                }
            }
            group.add(hit.skill());
            previous = hit;
        }
        // Repeating a skill cannot raise the score. A required mention takes precedence.
        groups.merge(group, optional, Boolean::logicalAnd);
    }
}
