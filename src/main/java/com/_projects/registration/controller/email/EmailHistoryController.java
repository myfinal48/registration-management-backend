package com._projects.registration.controller.email;

import com._projects.registration.model.email.EmailHistory;
import com._projects.registration.service.email.EmailHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("${api.prefix}/emails/history")
@RequiredArgsConstructor
public class EmailHistoryController {
    private final EmailHistoryService emailHistoryService;

    @GetMapping
    public List<EmailHistory
            > getAllHistory() {
        return emailHistoryService.getAllHistory();
    }

    @DeleteMapping("/{id}")
    public void deleteHistory(@PathVariable Long id) {
        emailHistoryService.deleteHistory(id);
    }

    @PutMapping("/{id}")
    public EmailHistory updateHistory(@PathVariable Long id, @RequestBody EmailHistory updated) {
        return null; // Méthode supprimée pour garantir l'immutabilité de l'historique
    }
}
