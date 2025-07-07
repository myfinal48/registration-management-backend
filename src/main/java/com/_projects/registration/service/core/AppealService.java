package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AppealService {
    private final CandidateApplicationRepository applicationRepo;

    public void submitAppeal(Long userId, String reason) {
        CandidateApplication app = applicationRepo.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (app.getApplicationStatus() != ApplicationStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Appeal is only allowed for rejected applications");
        }
        if (app.isAppealRequested()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An appeal has already been submitted for this application");
        }
        app.setAppealRequested(true);
        app.setAppealReason(reason);
        app.setAppealDate(LocalDateTime.now());
        app.setAppealResolved(false);
        applicationRepo.save(app);
    }

    public void respondToAppeal(Long applicationId, String response, boolean approved) {
        CandidateApplication app = applicationRepo.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (!app.isAppealRequested() || app.isAppealResolved()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No pending appeal to respond to");
        }
        app.setAppealResponse(response);
        app.setAppealResponseDate(LocalDateTime.now());
        app.setAppealResolved(true);
        if (approved) {
            app.setApplicationStatus(ApplicationStatus.ACCEPTED);
        } else {
            app.setApplicationStatus(ApplicationStatus.REJECTED);
        }
        applicationRepo.save(app);
    }
} 