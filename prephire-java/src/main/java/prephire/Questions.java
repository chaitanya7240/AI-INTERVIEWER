package prephire;

import com.fasterxml.jackson.databind.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;

final class Questions {
    static final ObjectMapper JSON = new ObjectMapper();
    static JsonNode resource(String name) {
        try (var input = Questions.class.getResourceAsStream("/" + name + ".json")) {
            return JSON.readTree(Objects.requireNonNull(input, name));
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    static final JsonNode COMPANIES = resource("COMPANY_ROLES");
    private static final JsonNode PROMPTS = resource("INTERVIEW_PROMPTS");
    private static final JsonNode ACTIONS = resource("ACTION_FORMS");
    static final JsonNode SKILLS = resource("SKILLS");
    private static final Pattern PROJECT = Pattern.compile("(?i)(?:(?:academic|personal|technical|major|selected|key) )?projects?(?:\\s*\\d+)?\\s*(?:[:–-]\\s*(.+))?");
    record Question(String cat, String q, List<String> k) {}
    private final List<Question> questions = new ArrayList<>();
    private final Map<String,List<String>> remaining = new HashMap<>();
    private final JsonNode prompts;
    Questions(String level) { prompts = PROMPTS.required(level); }
    private void ask(String kind, String topic, List<String> terms) {
        var pool = remaining.computeIfAbsent(kind, k -> new ArrayList<>());
        if (pool.isEmpty()) {
            prompts.required(kind).forEach(p -> pool.add(p.asText()));
            Collections.shuffle(pool);
        }
        questions.add(new Question(kind, pool.removeLast().replace("{topic}", topic),terms));
    }
    private static List<String> skillsIn(String text) {
        var found = new ArrayList<String>();
        SKILLS.forEach(skill -> {
            if (Pattern.compile("(?i)(?<![\\w+#])" + Pattern.quote(skill.asText()) + "(?![\\w+#])").matcher(text).find())
                found.add(skill.asText());
        });
        return found;
    }
    private record DeclaredSkill(String name, String category) {}
    static String skillKey(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "cyber security", "cyber-security" -> "cybersecurity";
            case "computer networks", "computer networking", "network" -> "networking";
            case "data analytics" -> "data analysis";
            case "springboot" -> "spring boot";
            case "react.js", "reactjs" -> "react";
            case "nodejs" -> "node.js";
            default -> lower;
        };
    }

    private static void flush(StringBuilder buffer, Map<String,DeclaredSkill> skills, String category) {
        for (String part : buffer.toString().split("[,;|•]")) {
            String item = part.replaceAll("^[ .-]+|[ .-]+$", "");
            if (!item.isBlank() && item.length() <= 100)
                skills.putIfAbsent(skillKey(item), new DeclaredSkill(item,category));
        }
        buffer.setLength(0);
    }
    List<Question> generate(String resume, String company, String role) {
        var skills = new LinkedHashMap<String,DeclaredSkill>();
        var projects = new LinkedHashSet<String>();
        var actions = new LinkedHashSet<String>();
        var buffer = new StringBuilder();
        String section = "";
        String category = "";
        for (String raw : resume.split("\\R")) {
            String line = raw.replaceFirst("^[\\s•▪–-]+","").strip().replaceAll("\\s+"," ");
            if (line.isBlank()) continue;
            var project = PROJECT.matcher(line);
            String[] pair = line.split(":",2);
            String label = pair[0].strip();
            String verb = line.split(" ",2)[0].toLowerCase(Locale.ROOT);
            if (project.matches()) {
                flush(buffer,skills,category);
                section = "projects";
                if (project.group(1)!=null) projects.add(project.group(1));
            } else if (label.matches("(?i)(?:(?:work|professional) )?experience|education|certifications?|internships?|achievements|awards|summary|interests|references|profile")) {
                flush(buffer,skills,category);
                section = "";
            } else if (ACTIONS.has(verb)) {
                flush(buffer,skills,category);
                if (section.equals("skills")) section="";
                actions.add(ACTIONS.get(verb).asText()+line.substring(verb.length(),Math.min(180,line.length())).replaceAll("[.,;]+$",""));
            } else if (!line.contains("@") && !line.contains("://")) {
                boolean heading = label.matches("(?i)(?:(?:technical|professional|core|key) )?(skills|competencies|expertise)");
                boolean categoryLabel = label.matches("(?i).*\\b(languages|programming|frontend|backend|development|databases?|cloud|tools|compliance|security|cybersecurity|frameworks|technologies|documentation|testing|analytics)\\b.*");
                if (heading || pair.length==2 && label.length()<=60 && !label.matches(".*\\d$") && (categoryLabel || section.equals("skills"))) {
                    flush(buffer,skills,category);
                    if (heading || !section.equals("projects")) section="skills";
                    category=label;
                    if (pair.length==2) buffer.append(pair[1].strip());
                } else if (section.equals("skills")) {
                    if (raw.stripLeading().matches("^[•-].*")) flush(buffer,skills,category);
                    buffer.append(" ").append(line);
                } else if (section.equals("projects") && line.length()<=100 && !line.endsWith(".")) {
                    flush(buffer,skills,category);
                    projects.add(line);
                }
            }
        }
        flush(buffer,skills,category);
        for (String skill : skillsIn(resume)) {
            skills.putIfAbsent(skillKey(skill), new DeclaredSkill(skill, ""));
        }
        skills.values().forEach(skill -> {
            String topic=skill.name().equalsIgnoreCase("applications")&&!skill.category().isBlank()
                    ?"applications in "+skill.category().toLowerCase(Locale.ROOT):skill.name();
            ask("Technical",topic,List.of(skill.name(),"example","result"));
        });
        projects.forEach(p -> ask("Contribution",p,List.of("problem","built","implemented")));
        actions.forEach(a -> {
            var terms=skillsIn(a);
            ask("Implementation",a,terms.isEmpty()?List.of("implemented","tested","result"):terms);
        });
        var topics = new ArrayList<>(projects.isEmpty() ? skills.isEmpty()
                ? actions : skills.values().stream().map(DeclaredSkill::name).toList() : projects);
        if (!topics.isEmpty()) {
            Collections.shuffle(topics);
            ask("Scenario",topics.getFirst(),List.of("test","check","result"));
            ask("Reflection",topics.getLast(),List.of("learned","changed","improve"));
        }
        if (questions.isEmpty()) return List.of();
        var focus = RolePractice.forRole(role);
        if (!skills.containsKey(skillKey(focus.skill()))) {
            ask("Technical", focus.skill(), List.of(focus.skill(), "example", "result"));
        }
        Collections.shuffle(questions);
        String task = focus.scenario(company, role);
        int questionIndex = new Random().nextInt(prompts.required("Role practice").size());
        String prompt = prompts.required("Role practice").get(questionIndex).asText();
        questions.addFirst(new Question("Role practice", task + " " + prompt, List.of(focus.skill())));
        return questions;
    }
}
