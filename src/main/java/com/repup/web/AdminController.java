package com.repup.web;

import com.repup.service.wger.WgerSyncService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin-only page (SPEC §5): shows the last wger sync and starts a new one by hand.
 * {@code /admin/**} needs the ADMIN role (SecurityConfig). Make a user admin in the database:
 * {@code UPDATE app_user SET role = 'ADMIN' WHERE email = '...';}
 */
@Controller
public class AdminController {

    private final WgerSyncService sync;

    public AdminController(WgerSyncService sync) {
        this.sync = sync;
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        boolean running = sync.isRunning();
        java.util.Map<String, Object> last = sync.lastRun().orElse(null);
        String status;
        if (running) {
            status = "A sync is running now.";
        } else if (last == null) {
            status = "No sync has finished yet.";
        } else {
            java.time.Instant finished = ((java.sql.Timestamp) last.get("finished_at")).toInstant();
            status = "Last sync: " + java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'UTC'", java.util.Locale.ENGLISH)
                    .withZone(java.time.ZoneOffset.UTC).format(finished) + ", " + last.get("saved") + " exercises saved.";
        }
        model.addAttribute("status", status);
        model.addAttribute("running", running);
        return "admin/index";
    }

    @PostMapping("/admin/wger-sync")
    public String startSync(RedirectAttributes redirect) {
        if (sync.isRunning()) {
            redirect.addFlashAttribute("message", "A sync is already running.");
        } else {
            sync.syncInBackground();
            redirect.addFlashAttribute("message", "Sync started. It takes a few minutes; refresh this page to see the result.");
        }
        return "redirect:/admin";
    }
}
