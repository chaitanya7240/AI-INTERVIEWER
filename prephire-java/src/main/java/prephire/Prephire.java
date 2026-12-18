package prephire;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@SpringBootApplication
@Controller
public class Prephire {
    private final Accounts accounts;

    interface ReportDatabase {
        List<HistoryEntry> history(String owner);
        Optional<byte[]> find(String owner, UUID attempt);
        void save(String owner, HistoryEntry entry, byte[] pdf);
    }

    private final Optional<ReportDatabase> reportDatabase;

    Prephire(Accounts accounts, Optional<ReportDatabase> reportDatabase) {
        this.accounts = accounts;
        this.reportDatabase = reportDatabase;
    }

    public static void main(String[] args) {
        var context = SpringApplication.run(Prephire.class, args);
        if (!context.getEnvironment().getProperty("prephire.open-browser", Boolean.class, true)) return;
        var port = context.getEnvironment().getRequiredProperty("local.server.port");
        String url = "http://127.0.0.1:" + port + context.getEnvironment()
                .getProperty("server.servlet.context-path", "") + "/";
        System.out.println("Open PrepHire at " + url);
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        try {
            if (os.startsWith("windows")) {
                new ProcessBuilder("rundll32.exe", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (IOException e) {
            System.err.println("Could not launch the default browser. Open " + url);
        }
    }

    @GetMapping("/") String landing() { return "landing"; }
    @GetMapping("/health") @ResponseBody
    Map<String,String> health() { return Map.of("status","ok","app","PrepHire"); }
    @GetMapping("/auth")
    String auth(Model model, @org.springframework.beans.factory.annotation.Value("${prephire.temporary:false}") boolean temporary) {
        model.addAttribute("temporary", temporary);
        return "auth";
    }
    @GetMapping("/logout") String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
    private static ResponseEntity<?> error(int status,String message) {
        return ResponseEntity.status(status).body(Map.of("status","error","msg",message));
    }
    @PostMapping("/handle_auth") @ResponseBody
    ResponseEntity<?> authenticate(@RequestParam Map<String,String> form,HttpServletRequest request) throws IOException {
        String username=form.getOrDefault("username","");
        String password=form.getOrDefault("password","");
        if(username.isBlank()||password.isEmpty()) return error(400,"Enter a username and password.");
        if("register".equals(form.get("action"))) {
            for(String key:List.of("name","dept","reg_no","college"))
                if(form.getOrDefault(key,"").isBlank()) return error(400,"Complete all registration fields.");
            if(!accounts.register(form)) return error(409,"That username is already registered.");
            return ResponseEntity.ok(Map.of("status","success","msg","Registered! Please log in."));
        }
        if(!"login".equals(form.get("action"))) return error(400,"Unknown action.");
        var profile=accounts.login(username,password);
        if(profile==null) return error(401,"Invalid credentials.");
        var session=request.getSession();
        request.changeSessionId();
        session.setAttribute("user",profile);
        return ResponseEntity.ok(Map.of("status","success","redirect","/dashboard"));
    }
    @GetMapping("/dashboard")
    String dashboard(HttpSession session, Model model, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        var profile=(Accounts.Profile)session.getAttribute("user");
        if(profile==null) return "redirect:/auth";
        loadProgress(profile, model);
        model.addAttribute("name",profile.name());
        model.addAttribute("companies", Questions.COMPANIES.properties().stream()
                .map(Map.Entry::getKey).sorted(String.CASE_INSENSITIVE_ORDER).toList());
        return "dashboard";
    }
    record HistoryEntry(UUID id, java.time.Instant completed, String title, Integer score) {}

    @GetMapping("/practice")
    String practice(HttpSession session, Model model, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        var profile = (Accounts.Profile) session.getAttribute("user");
        if (profile == null) return "redirect:/auth";
        var history = loadProgress(profile, model);
        model.addAttribute("practiceKey", UUID.nameUUIDFromBytes(
                ("practice:" + profile.owner()).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        String topics = "{}";
        for (var entry : history) {
            if (entry.score() == null) continue;
            var bytes = reportBytes(profile, entry.id());
            if (bytes == null) continue;
            try (var pdf = Loader.loadPDF(bytes)) {
                var saved = pdf.getDocumentInformation().getCustomMetadataValue("PrepHireTopics");
                if (saved != null) topics = saved;
            } catch (IOException unreadable) {
                // A basic plan is still available for older or damaged reports.
            }
            break;
        }
        model.addAttribute("topics", topics);
        return "practice";
    }

    @GetMapping("/history")
    String history(HttpSession session, Model model, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        var profile = (Accounts.Profile) session.getAttribute("user");
        if (profile == null) return "redirect:/auth";
        loadProgress(profile, model);
        return "history";
    }

    private List<HistoryEntry> loadProgress(Accounts.Profile profile, Model model) throws IOException {
        var entries = new ArrayList<>(reportDatabase.map(db -> db.history(profile.owner())).orElseGet(List::of));
        var stored = new HashSet<UUID>();
        entries.forEach(entry -> stored.add(entry.id()));
        Path folder = Accounts.DATA.resolve("reports").resolve(profile.owner());
        if (Files.isDirectory(folder)) {
            try (var reports = Files.newDirectoryStream(folder, "*.pdf")) {
                for (Path report : reports) {
                    String filename = report.getFileName().toString();
                    UUID id;
                    try {
                        id = UUID.fromString(filename.substring(0, filename.length() - 4));
                    } catch (IllegalArgumentException invalidName) {
                        continue;
                    }
                    if (stored.contains(id) || !Files.isRegularFile(report) || !filename.equals(id + ".pdf")) continue;
                    Integer score = null;
                    String title = "Interview practice";
                    try (var pdf = Loader.loadPDF(report.toFile())) {
                        String subject = pdf.getDocumentInformation().getSubject();
                        if (subject != null && !subject.isBlank()) title = subject;
                        score = Reports.averageScore(pdf);
                    } catch (IOException unreadableMetadata) {
                        // Keep older reports discoverable even when their metadata cannot be read.
                    }
                    var entry = new HistoryEntry(id, Files.getLastModifiedTime(report).toInstant(), title, score);
                    if (reportDatabase.isPresent()) {
                        reportDatabase.get().save(profile.owner(), entry, Files.readAllBytes(report));
                    }
                    entries.add(entry);
                }
            }
        }
        entries.sort(Comparator.comparing(HistoryEntry::completed).reversed()
                .thenComparing(HistoryEntry::id));
        var scored = entries.reversed().stream().filter(entry -> entry.score() != null).toList();
        model.addAttribute("entries", entries);
        model.addAttribute("scoredEntries", scored);
        model.addAttribute("recent", entries.stream().limit(3).toList());
        model.addAttribute("trend", scored.subList(Math.max(0, scored.size() - 6), scored.size()));
        if (!scored.isEmpty()) {
            var stats = scored.stream().mapToInt(HistoryEntry::score).summaryStatistics();
            model.addAttribute("average", Math.round(stats.getAverage()));
            model.addAttribute("best", stats.getMax());
            model.addAttribute("latest", scored.getLast().score());
        }
        if (scored.size() >= 2) {
            int previous = scored.get(scored.size() - 2).score();
            int change = scored.getLast().score() - previous;
            model.addAttribute("previous", previous);
            model.addAttribute("change", change > 0 ? "+" + change : String.valueOf(change));
            if (previous != 0) {
                double percent = 100.0 * change / previous;
                model.addAttribute("relativeChange", String.format(Locale.ROOT,
                        change > 0 ? "+%.1f%%" : "%.1f%%", percent));
            }
        }
        return entries;
    }

    @GetMapping("/get_roles/{company}") @ResponseBody
    List<String> roles(@PathVariable String company) {
        var roles=new ArrayList<String>();
        Questions.COMPANIES.path(company).forEach(n -> roles.add(n.asText()));
        return roles;
    }
    private static String resumeText(MultipartFile file) {
        if (file == null || file.isEmpty()) return "";
        try (var pdf = Loader.loadPDF(file.getBytes())) {
            if (pdf.isEncrypted()) return "";
            return new PDFTextStripper().getText(pdf).strip();
        } catch (IOException | IllegalArgumentException unreadable) {
            return "";
        }
    }

    private static String pdfProblem(String text) {
        if (text.isBlank() || text.codePoints().noneMatch(Character::isLetter))
            return "Upload an unlocked résumé PDF with selectable text. Scanned images need text recognition first.";
        return "";
    }

    private static final int MAX_DRAFT = 60000;

    @RequestMapping(path = "/resume-compare", method = {RequestMethod.GET, RequestMethod.POST})
    String comparisonPage(@RequestParam(value = "resume_pdf", required = false) MultipartFile file,
                          @RequestParam(defaultValue = "") String description,
                          @RequestParam(defaultValue = "") String company,
                          @RequestParam(defaultValue = "") String role,
                          Model model, HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return "redirect:/auth";
        String text = resumeText(file);
        if (file != null && !file.isEmpty()) {
            String problem = draftProblem(text);
            if (!problem.isEmpty()) {
                model.addAttribute("problem", problem);
                text = "";
            }
        }
        if (description.isBlank() && roles(company).contains(role)) {
            description = "Practice skills\n\n" + String.join(", ", ResumeCheck.roleSkills(role));
        }
        if (description.length() > 12000) {
            model.addAttribute("problem", "Paste up to 12,000 characters of job requirements.");
            description = "";
        }
        model.addAttribute("description", description);
        model.addAttribute("resume", text);
        return "resume-compare";
    }

    private static String draftProblem(String text) {
        if (text.length() > MAX_DRAFT) return "Paste up to 60,000 characters of resume text.";
        return pdfProblem(text);
    }

    @PostMapping("/jobs/skills") @ResponseBody
    ResponseEntity<?> jobSkills(@RequestParam(defaultValue = "") String skills,
                                @RequestParam(value = "resume_pdf", required = false) MultipartFile file,
                                HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return error(401, "Sign in again to match jobs.");
        String text = file == null || file.isEmpty() ? skills : resumeText(file);
        String problem = draftProblem(text);
        if (!problem.isEmpty()) return error(400, problem);
        var matches = ResumeSkills.names(text, true);
        if (matches.isEmpty()) return error(400, "No skills recognized. Try entering skills such as Java or SQL.");
        return ResponseEntity.ok(Map.of("skills", matches));
    }

    @PostMapping("/resume-compare/pdf") @ResponseBody
    ResponseEntity<?> importResume(@RequestParam(value = "resume_pdf", required = false) MultipartFile file,
                                   HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return error(401, "Sign in again to import a resume.");
        String text = resumeText(file);
        String problem = draftProblem(text);
        if (!problem.isEmpty()) return error(400, problem);
        return ResponseEntity.ok(Map.of("text", text));
    }

    @PostMapping("/resume-compare/check") @ResponseBody
    ResponseEntity<?> compareDraft(@RequestParam(defaultValue = "") String resume,
                                   @RequestParam(defaultValue = "") String description,
                                   HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return error(401, "Sign in again to check your resume.");
        if (resume.isBlank() || resume.length() > MAX_DRAFT || resume.codePoints().noneMatch(Character::isLetter))
            return error(400, "Enter readable resume text up to 60,000 characters.");
        if (description.length() > 12000) return error(400, "Use up to 12,000 characters from the job description.");
        try {
            return ResponseEntity.ok(ResumeCheck.compare(resume, description));
        } catch (IllegalArgumentException invalidDescription) {
            return error(400, invalidDescription.getMessage());
        }
    }

    @PostMapping("/resume-check") @ResponseBody
    ResponseEntity<?> checkResume(@RequestParam(value = "resume_pdf", required = false) MultipartFile file,
                                 @RequestParam(defaultValue = "") String company,
                                 @RequestParam(defaultValue = "") String role,
                                 @RequestParam(defaultValue = "") String description,
                                 HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return error(401, "Sign in again to check your résumé.");
        if ((!company.isBlank() || !role.isBlank()) && !roles(company).contains(role)) {
            return error(400, "Choose a valid company and role.");
        }
        if (description.length() > 12000) return error(400, "Use up to 12,000 characters from the job description.");
        String text = resumeText(file);
        String problem = pdfProblem(text);
        if (!problem.isEmpty()) return error(400, problem);
        try {
            return ResponseEntity.ok(ResumeCheck.assess(text, role, description));
        } catch (IllegalArgumentException invalidDescription) {
            return error(400, invalidDescription.getMessage());
        }
    }

    @PostMapping("/interview")
    String interview(@RequestParam String company,@RequestParam String role,@RequestParam String level,
            @RequestParam(value="resume_pdf",required=false) MultipartFile file,HttpSession session,Model model,RedirectAttributes flash) {
        if(session.getAttribute("user")==null) return "redirect:/auth";
        if(!roles(company).contains(role)||!Set.of("easy","medium","hard").contains(level)) {
            flash.addFlashAttribute("message","Choose a valid company, role, and difficulty.");
            return "redirect:/dashboard";
        }
        String text = resumeText(file);
        var questions=new Questions(level).generate(text, company, role);
        if(questions.isEmpty()) {
            flash.addFlashAttribute("message","Upload a PDF with selectable text listing your skills or projects.");
            return "redirect:/dashboard";
        }
        model.addAttribute("company",company);
        model.addAttribute("role",role);
        model.addAttribute("level",level);
        model.addAttribute("questions",questions);
        model.addAttribute("attemptId", UUID.randomUUID().toString());
        return "interview";
    }

    private Vision vision;
    private synchronized Vision detector() throws IOException {
        if(vision==null) vision=new Vision();
        return vision;
    }
    @PostMapping("/detect_gaze") @ResponseBody
    ResponseEntity<?> gaze(@RequestBody JsonNode frame,HttpSession session) {
        if(session.getAttribute("user")==null) return error(401,"Please log in.");
        try {
            return ResponseEntity.ok(Map.of("status",detector().evaluate(frame.path("image").asText())));
        } catch(IllegalArgumentException | org.opencv.core.CvException invalid) {
            return error(400,"Invalid camera frame.");
        } catch(IOException | LinkageError unavailable) {
            return error(503,"Camera detector unavailable.");
        }
    }
    @PostMapping("/process_results") @ResponseBody
    ResponseEntity<?> results(@RequestBody JsonNode data,HttpSession session) throws IOException {
        var profile=(Accounts.Profile)session.getAttribute("user");
        if(profile==null) return error(401,"Please log in again.");
        if(!roles(data.path("company").asText()).contains(data.path("role").asText())
                ||!Reports.valid(data)) return error(400,"Invalid interview results.");
        UUID attempt;
        try {
            attempt = data.has("attemptId") ? UUID.fromString(data.get("attemptId").asText()) : UUID.randomUUID();
        } catch (IllegalArgumentException invalidId) {
            return error(400, "Invalid interview ID.");
        }
        if (reportDatabase.isPresent()) {
            byte[] bytes = Reports.create(profile, data);
            try (var pdf = Loader.loadPDF(bytes)) {
                var entry = new HistoryEntry(attempt, java.time.Instant.now(),
                        pdf.getDocumentInformation().getSubject(), Reports.averageScore(pdf));
                reportDatabase.get().save(profile.owner(), entry, bytes);
            }
        } else {
            Path folder = Accounts.DATA.resolve("reports").resolve(profile.owner());
            Files.createDirectories(folder);
            Path report = folder.resolve(attempt + ".pdf");
            if (!Files.isRegularFile(report)) saveReport(profile, data, report);
        }
        return ResponseEntity.ok(Map.of("status", "success", "pdf_url", "/reports/" + attempt + ".pdf"));
    }

    private void saveReport(Accounts.Profile profile, JsonNode data, Path report) throws IOException {
        byte[] bytes = Reports.create(profile, data);
        Path pending = Files.createTempFile(report.getParent(), "report-", ".tmp");
        try {
            Files.write(pending, bytes);
            try {
                Files.move(pending, report);
            } catch (FileAlreadyExistsException concurrentRetry) {
                // A retry may finish after the original request has saved the same attempt.
                if (!Files.isRegularFile(report)) throw concurrentRetry;
            }
        } finally {
            Files.deleteIfExists(pending);
        }
    }
    private byte[] reportBytes(Accounts.Profile profile, UUID id) throws IOException {
        var path = Accounts.DATA.resolve("reports").resolve(profile.owner()).resolve(id + ".pdf");
        var saved = reportDatabase.flatMap(db -> db.find(profile.owner(), id));
        if (saved.isPresent()) return saved.get();
        return Files.isRegularFile(path) ? Files.readAllBytes(path) : null;
    }

    @GetMapping("/reports/{id}.pdf") @ResponseBody
    ResponseEntity<byte[]> download(@PathVariable UUID id,HttpSession session) throws IOException {
        var profile=(Accounts.Profile)session.getAttribute("user");
        if(profile==null) return ResponseEntity.notFound().build();
        byte[] bytes = reportBytes(profile, id);
        if (bytes == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }
}
