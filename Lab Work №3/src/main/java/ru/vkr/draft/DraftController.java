package ru.vkr.draft;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static ru.vkr.draft.Model.*;

@RestController
@RequestMapping("/api/specialists/{specialistId}/drafts")
public class DraftController {
    private final AccessControl access;
    private final DraftService service;

    public DraftController(AccessControl access, DraftService service) {
        this.access = access;
        this.service = service;
    }

    @PostMapping(headers = "X-Draft-Request=1")
    @ResponseStatus(CREATED)
    public Draft create(@AuthenticationPrincipal AccountPrincipal user,
                        @PathVariable long specialistId,
                        @RequestParam LocalDate week, @RequestParam Mode mode) {
        access.checkOwner(user, specialistId);
        if (week.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new ResponseStatusException(BAD_REQUEST, "Week must start on Monday");
        }
        return service.generate(specialistId, week, mode);
    }
}
