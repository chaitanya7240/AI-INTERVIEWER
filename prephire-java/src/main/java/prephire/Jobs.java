package prephire;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/jobs")
final class Jobs {
    private final JobFeed feed;

    Jobs(JobFeed feed) {
        this.feed = feed;
    }

    @GetMapping
    String page(HttpSession session, HttpServletResponse response, Model model) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return "redirect:/auth?next=jobs";
        feed.warmUp();
        model.addAttribute("employers", JobFeed.employers());
        return "jobs";
    }

    @GetMapping("/open") @ResponseBody
    ResponseEntity<?> listings(@RequestParam(defaultValue = "false") boolean refresh,
                               @RequestParam(defaultValue = "") String snapshot,
                               @RequestParam(defaultValue = "") Set<String> seen,
                               @SessionAttribute(name = "user", required = false) Accounts.Profile user,
                               HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(feed.current(refresh, snapshot, seen));
    }

    @GetMapping("/{board}/{id}/match")
    String match(@PathVariable String board, @PathVariable String id, Model model,
                 HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("user") == null) return "redirect:/auth";
        String description = "";
        try {
            var posting = feed.posting(board, id);
            if (posting != null) {
                model.addAttribute("listing", posting.listing());
                description = posting.description();
                if (posting.listing().summary() != null)
                    model.addAttribute("problem", "This employer shares a short summary. Paste the full job description for a more complete match.");
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (IOException unavailable) {
            // The user can still paste requirements if the board is unavailable.
        }
        if (description.isBlank()) {
            model.addAttribute("problem", "The posting could not be loaded. Check the employer page and paste the requirements.");
        } else if (description.length() > 12000) {
            description = description.substring(0, 12000);
            model.addAttribute("problem", "Only the first 12,000 characters fit. Check that all requirements are included.");
        }
        model.addAttribute("description", description);
        model.addAttribute("resume", "");
        return "resume-compare";
    }
}
