package com._projects.registration.service.email;

import com._projects.registration.model.email.EmailHistory;
import java.util.List;

public interface EmailHistoryService {
    EmailHistory saveHistory(EmailHistory history);
    List<EmailHistory> getAllHistory();
    void deleteHistory(Long id);
    // Méthode updateHistory supprimée pour garantir l'immutabilité
}
