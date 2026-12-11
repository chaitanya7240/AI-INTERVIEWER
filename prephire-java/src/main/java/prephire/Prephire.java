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
    public static void main(String[] args) {
        var context = SpringApplication.run(Prephire.class, args);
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
    @GetMapping("/auth") String auth() { return "auth"; }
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
            if(!Accounts.register(form)) return error(409,"That username is already registered.");
            return ResponseEntity.ok(Map.of("status","success","msg","Registered! Please log in."));
        }
        if(!"login".equals(form.get("action"))) return error(400,"Unknown action.");
        var profile=Accounts.login(username,password);
        if(profile==null) return error(401,"Invalid credentials.");
        var session=request.getSession();
        request.changeSessionId();
        session.setAttribute("user",profile);
        return ResponseEntity.ok(Map.of("status","success","redirect","/dashboard"));
    }
    @GetMapping("/dashboard") String dashboard(HttpSession session, Model model) {
        var profile=(Accounts.Profile)session.getAttribute("user");
        if(profile==null) return "redirect:/auth";
        model.addAttribute("name",profile.name());
        model.addAttribute("companies",Questions.COMPANIES.properties().stream().map(Map.Entry::getKey).toList());
        return "dashboard";
    }
    record HistoryEntry(UUID id, java.time.Instant completed, String title, Integer score) {}

    @GetMapping("/history")
    String history(HttpSession session, Model model, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        var profile = (Accounts.Profile) session.getAttribute("user");
        if (profile == null) return "redirect:/auth";

        var entries = new ArrayList<HistoryEntry>();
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
                    if (!Files.isRegularFile(report) || !filename.equals(id + ".pdf")) continue;
                    Integer score = null;
                    String title = "Interview practice";
                    try (var pdf = Loader.loadPDF(report.toFile())) {
                        String subject = pdf.getDocumentInformation().getSubject();
                        if (subject != null && !subject.isBlank()) title = subject;
                        score = Reports.averageScore(pdf);
                    } catch (IOException unreadableMetadata) {
                        // Keep older reports discoverable even when their metadata cannot be read.
                    }
                    entries.add(new HistoryEntry(id, Files.getLastModifiedTime(report).toInstant(), title, score));
                }
            }
        }
        entries.sort(Comparator.comparing(HistoryEntry::completed).reversed()
                .thenComparing(HistoryEntry::id));
        model.addAttribute("entries", entries);
        model.addAttribute("scoredEntries", entries.reversed().stream()
                .filter(entry -> entry.score() != null).toList());
        return "history";
    }

    @GetMapping("/get_roles/{company}") @ResponseBody
    List<String> roles(@PathVariable String company) {
        var roles=new ArrayList<String>();
        Questions.COMPANIES.path(company).forEach(n -> roles.add(n.asText()));
        return roles;
    }
    @PostMapping("/interview")
    String interview(@RequestParam String company,@RequestParam String role,@RequestParam String level,
            @RequestParam(value="resume_pdf",required=false) MultipartFile file,HttpSession session,Model model,RedirectAttributes flash) {
        if(session.getAttribute("user")==null) return "redirect:/auth";
        if(!roles(company).contains(role)||!Set.of("easy","medium","hard").contains(level)) {
            flash.addFlashAttribute("message","Choose a valid company, role, and difficulty.");
            return "redirect:/dashboard";
        }
        String text="";
        if(file!=null&&!file.isEmpty()) {
            try(var pdf=Loader.loadPDF(file.getBytes())) {
                if(!pdf.isEncrypted()) text=new PDFTextStripper().getText(pdf);
            } catch(IOException unreadable) { text=""; }
        }
        var questions=new Questions(level).generate(text);
        if(questions.isEmpty()) {
            flash.addFlashAttribute("message","Upload a PDF with selectable text listing your skills or projects.");
            return "redirect:/dashboard";
        }
        model.addAttribute("company",company);
        model.addAttribute("role",role);
        model.addAttribute("level",level);
        model.addAttribute("questions",questions);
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
        byte[] bytes=Reports.create(profile,data);
        Path folder=Accounts.DATA.resolve("reports").resolve(profile.owner());
        Files.createDirectories(folder);
        String id=UUID.randomUUID()+".pdf";
        Path pending = Files.createTempFile(folder, "report-", ".tmp");
        try {
            Files.write(pending, bytes);
            Files.move(pending, folder.resolve(id));
        } finally {
            Files.deleteIfExists(pending);
        }
        return ResponseEntity.ok(Map.of("status","success","pdf_url","/reports/"+id));
    }
    @GetMapping("/reports/{id}.pdf") @ResponseBody
    ResponseEntity<byte[]> download(@PathVariable UUID id,HttpSession session) throws IOException {
        var profile=(Accounts.Profile)session.getAttribute("user");
        if(profile==null) return ResponseEntity.notFound().build();
        var path=Accounts.DATA.resolve("reports").resolve(profile.owner()).resolve(id+".pdf");
        if(!Files.isRegularFile(path)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .body(Files.readAllBytes(path));
    }
}
