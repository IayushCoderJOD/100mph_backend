package in.hundredmph.api.freepage;

import in.hundredmph.api.freepage.dto.FreePageResponse;
import in.hundredmph.api.freepage.dto.FreePageSettings;
import in.hundredmph.api.security.AuthPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The free page: open to everyone to read, and to admins to set up. SecurityConfig draws that line by path. */
@RestController
@RequestMapping("/v1")
public class FreePageController {

    private final FreePageService freePage;

    public FreePageController(FreePageService freePage) {
        this.freePage = freePage;
    }

    @GetMapping("/free-page")
    public FreePageResponse publicPage() {
        return freePage.publicPage();
    }

    @GetMapping("/admin/free-page")
    public FreePageSettings settings() {
        return freePage.settings();
    }

    @PutMapping("/admin/free-page")
    public FreePageSettings save(@AuthenticationPrincipal AuthPrincipal principal,
                                 @Valid @RequestBody FreePageSettings request) {
        return freePage.save(request, principal.userId());
    }
}
