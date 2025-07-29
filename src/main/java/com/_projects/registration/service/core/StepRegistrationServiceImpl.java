package com._projects.registration.service.core;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.dto.core.RegistrationFormDTO;
import com._projects.registration.dto.core.StepRegistrationDTO;
import com._projects.registration.dto.core.SubmissionStatusDTO;
import com._projects.registration.exceptions.ApiException;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.model.core.enums.ApplicationStatus;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.repository.security.UserRepository;
import com._projects.registration.service.audit.AuditLogService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import com._projects.registration.exceptions.StepRegistrationException;
import com._projects.registration.exceptions.StepModificationNotAllowedException;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.dto.core.ApplicationSubmissionResponseDTO;
import com._projects.registration.dto.core.DocumentInfoDTO;
import com._projects.registration.dto.core.MajorInfoDTO;
import com._projects.registration.dto.core.StepInfoDTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.core.JsonProcessingException;

@Service
@RequiredArgsConstructor
public class StepRegistrationServiceImpl implements StepRegistrationService {
    private static final Logger logger = LoggerFactory.getLogger(StepRegistrationServiceImpl.class);
    private final StepRegistrationRepository stepRepo;
    private final ApplicationRepository applicationRepo;
    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;
    private final PaymentService paymentService;
    private final DocumentService documentService;
    private final AuditLogService auditLogService;
    private final StepValidationService stepValidationService;

    @Override
    public StepRegistration saveOrUpdateStep(Long userId, int stepNumber, Map<String, Object> data, Long agentId) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (stepNumber <= 0) {
            throw new StepRegistrationException("Invalid step number", null);
        }
        if (data == null) {
            throw new StepRegistrationException("Step data cannot be null", null);
        }
        if (!canModifyStep(userId, stepNumber)) {
            throw new StepModificationNotAllowedException(
                "Step " + stepNumber + " cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new StepRegistrationException("No application found. Please create your application first.", null);
        }
        Application application = apps.get(0);
        // Authorization check: l'utilisateur doit être propriétaire de l'application
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to modify this application", null);
        }
        // Restriction: seul l'agent assigné peut valider une étape
        if (agentId != null && application.getAssignedAgent() != null && !application.getAssignedAgent().getId().equals(agentId)) {
            throw new StepRegistrationException("Only the assigned agent can validate this step", null);
        }
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
                .orElse(new StepRegistration(stepNumber, application));
        step.setStatus(StepStatus.IN_PROGRESS);
        step.setLastModifiedDate(LocalDateTime.now());
        try {
            step.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("JSON serialization error", e);
        }
        return stepRepo.save(step);
    }

    // Nouvelles méthodes avec DTOs typés pour saveOrUpdateStep
    @Override
    public StepRegistration saveOrUpdateStep1(Long userId, com._projects.registration.dto.core.Step1DTO dto, Long agentId) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (dto == null) {
            throw new StepRegistrationException("Step data cannot be null", null);
        }
        if (!canModifyStep(userId, 1)) {
            throw new StepModificationNotAllowedException(
                "Step 1 cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }
        
        // Get or create application for the user
        Application application = getOrCreateApplication(userId, true);
        
        // Authorization check: user must be the owner of the application
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to modify this application", null);
        }
        
        // Restriction: only the assigned agent can validate a step
        if (agentId != null && application.getAssignedAgent() != null && !application.getAssignedAgent().getId().equals(agentId)) {
            throw new StepRegistrationException("Only the assigned agent can validate this step", null);
        }
        
        // Find existing step or create new one
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, 1)
                .orElse(new StepRegistration(1, application));
        
        // Update step data
        step.setStatus(StepStatus.IN_PROGRESS);
        step.setLastModifiedDate(LocalDateTime.now());
        
        try {
            // Convert DTO to JSON string
            step.setData(objectMapper.writeValueAsString(dto));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("JSON serialization error", e);
        }
        
        // Save and return the updated step
        return stepRepo.save(step);
    }

    @Override
    public StepRegistration saveOrUpdateStep2(Long userId, com._projects.registration.dto.core.Step2DTO dto, Long agentId) {
        return saveOrUpdateStep(userId, 2, objectMapper.convertValue(dto, Map.class), agentId);
    }

    @Override
    public StepRegistration saveOrUpdateStep3(Long userId, com._projects.registration.dto.core.Step3DTO dto, Long agentId) {
        return saveOrUpdateStep(userId, 3, objectMapper.convertValue(dto, Map.class), agentId);
    }

    @Override
    public StepRegistration getStepByUserAndNumber(Long userId, int stepNumber) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (stepNumber <= 0) {
            throw new StepRegistrationException("Invalid step number", null);
        }
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException("Candidate application not found for userId: " + userId, HttpStatus.NOT_FOUND, null);
        }
        Application application = apps.get(0);
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to access this application", null);
        }
        
        // Traitement spécial pour l'étape 4 (documents)
        if (stepNumber == 4) {
            return getOrCreateStep4WithDocuments(application);
        }
        
        return stepRepo.findByApplicationAndStepNumber(application, stepNumber).orElse(null);
    }

    @Override
    public boolean checkAllStepsValidated(Long userId) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException("Candidate application not found for userId: " + userId, HttpStatus.NOT_FOUND, null);
        }
        Application application = apps.get(0);
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to access this application", null);
        }
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        return steps.stream().allMatch(e -> e.getStatus() == StepStatus.VALIDATED);
    }

    @Override
    public List<StepStatus> getProgress(Long userId) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            // Retourne un tableau de statuts par défaut (5 étapes toutes à NOT_STARTED)
            return java.util.Arrays.asList(
                StepStatus.NOT_STARTED,
                StepStatus.NOT_STARTED,
                StepStatus.NOT_STARTED,
                StepStatus.NOT_STARTED,  // Étape documents
                StepStatus.NOT_STARTED   // Étape choix filière
            );
        }
        Application application = apps.get(0);
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        
        // Compléter avec les étapes manquantes pour avoir 5 étapes au total
        List<StepStatus> allSteps = new java.util.ArrayList<>();
        
        // Étapes 1, 2, 3 (étapes normales)
        for (int i = 1; i <= 3; i++) {
            final int stepNumber = i;
            StepStatus status = steps.stream()
                    .filter(step -> step.getStepNumber() == stepNumber)
                    .map(StepRegistration::getStatus)
                    .findFirst()
                    .orElse(StepStatus.NOT_STARTED);
            allSteps.add(status);
        }
        
        // Étape 4 : Documents uploadés
        List<UploadedDocument> docs = documentService.getDocumentsByApplicationId(application.getId());
        boolean allDocsUploaded = java.util.Arrays.stream(DocumentType.values())
                .allMatch(type -> docs.stream().anyMatch(doc -> doc.getType() == type));
        allSteps.add(allDocsUploaded ? StepStatus.VALIDATED : StepStatus.NOT_STARTED);
        
        // Étape 5 : Choix des filières
        boolean majorSelected = application.getPrimaryMajor() != null;
        allSteps.add(majorSelected ? StepStatus.VALIDATED : StepStatus.NOT_STARTED);
        
        return allSteps;
    }

    @Override
    public double getProgressPercentage(Long userId) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            return 0.0;
        }
        
        Application application = apps.get(0);
        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        
        double percentage = 0.0;
        
        // Étapes 1, 2, 3 - 20% chacune
        for (int i = 1; i <= 3; i++) {
            final int stepNumber = i;
            boolean stepCompleted = steps.stream()
                    .filter(step -> step.getStepNumber() == stepNumber)
                    .anyMatch(step -> step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED);
            
            if (stepCompleted) {
                percentage += 20.0;
            }
        }
        
        // Étape 4 : Documents - 20%
        List<UploadedDocument> docs = documentService.getDocumentsByApplicationId(application.getId());
        DocumentType[] requiredTypes = java.util.Arrays.stream(DocumentType.values())
                .filter(type -> type != DocumentType.DIPLOME_SUP)
                .toArray(DocumentType[]::new);
        
        boolean allDocsUploaded = java.util.Arrays.stream(requiredTypes)
                .allMatch(type -> docs.stream().anyMatch(doc -> doc.getType() == type));
        
        boolean someDocsUploaded = docs.size() > 0;
        
        if (allDocsUploaded || someDocsUploaded) {
            percentage += 20.0;
        }
        
        // Étape 5 : Soumission avec choix de filière - 20%
        boolean isSubmitted = application.getApplicationStatus() == ApplicationStatus.SUBMITTED ||
                            application.getApplicationStatus() == ApplicationStatus.APPROVED ||
                            application.getApplicationStatus() == ApplicationStatus.PAID;
        
        if (isSubmitted && application.getPrimaryMajor() != null) {
            percentage += 20.0;
        }
        
        return Math.min(percentage, 100.0);
    }

    @Override
    public void saveCompleteForm(Long userId, RegistrationFormDTO form) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (form == null) {
            throw new StepRegistrationException("Registration form cannot be null", null);
        }
        saveOrUpdateStep(userId, 1, objectMapper.convertValue(form.getPersonalInfo(), Map.class), null);
        saveOrUpdateStep(userId, 3, objectMapper.convertValue(form.getEducation(), Map.class), null);
    }

    @Override
    public boolean canModifyStep(Long userId, int stepNumber) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (stepNumber <= 0) {
            throw new StepRegistrationException("Invalid step number", null);
        }
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) return stepNumber == 1;
        Application application = apps.get(0);
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to modify this application", null);
        }
        if (application.getApplicationStatus() == ApplicationStatus.APPROVED ||
                application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            return false;
        }
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber).orElse(null);
        return step == null || (step.getStatus() != StepStatus.VALIDATED && step.getStatus() != StepStatus.REJECTED);
    }

    @Override
    public StepRegistration updateStep(Long userId, int stepNumber, Map<String, Object> data) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (stepNumber <= 0) {
            throw new StepRegistrationException("Invalid step number", null);
        }
        if (data == null) {
            throw new StepRegistrationException("Step data cannot be null", null);
        }
        if (!canModifyStep(userId, stepNumber)) {
            throw new StepModificationNotAllowedException(
                "Step " + stepNumber + " cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new StepRegistrationException("No application found. Please create your application first.", null);
        }
        Application application = apps.get(0);
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to modify this application", null);
        }
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
                .orElseThrow(() -> new StepRegistrationException("Step not found", null));
        step.setLastModifiedDate(LocalDateTime.now());
        try {
            step.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("JSON serialization error", e);
        }
        StepRegistration savedStep = stepRepo.save(step);
        
        // Auto-validate step 5 if this is step 5 and conditions are met
        if (stepNumber == 5) {
            stepValidationService.autoValidateStep5(userId);
        }
        
        return savedStep;
    }

    // Nouvelles méthodes avec DTOs typés pour updateStep
    @Override
    public StepRegistration updateStep1(Long userId, com._projects.registration.dto.core.Step1DTO dto) {
        if (userId == null || userId <= 0) {
            throw new StepRegistrationException("Invalid userId", null);
        }
        if (dto == null) {
            throw new StepRegistrationException("Step data cannot be null", null);
        }
        if (!canModifyStep(userId, 1)) {
            throw new StepModificationNotAllowedException(
                "Step 1 cannot be updated because it is already validated/rejected or the application is approved/submitted");
        }
        
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new StepRegistrationException("No application found. Please create your application first.", null);
        }
        
        Application application = apps.get(0);
        if (!application.getUser().getId().equals(userId)) {
            throw new StepRegistrationException("User is not authorized to modify this application", null);
        }
        
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, 1)
                .orElseThrow(() -> new StepRegistrationException("Step not found", null));
        
        step.setLastModifiedDate(LocalDateTime.now());
        
        try {
            step.setData(objectMapper.writeValueAsString(dto));
        } catch (JsonProcessingException e) {
            throw new StepRegistrationException("JSON serialization error", e);
        }
        
        return stepRepo.save(step);
    }

    @Override
    public StepRegistration updateStep2(Long userId, com._projects.registration.dto.core.Step2DTO dto) {
        return updateStep(userId, 2, objectMapper.convertValue(dto, Map.class));
    }

    @Override
    public StepRegistration updateStep3(Long userId, com._projects.registration.dto.core.Step3DTO dto) {
        return updateStep(userId, 3, objectMapper.convertValue(dto, Map.class));
    }

    @Override
    public boolean isReadyForSubmission(Long userId) {
        SubmissionStatusDTO status = getSubmissionStatus(userId);
        return status.isAllStepsCompleted() && status.isAllDocsUploaded() && status.isMajorSelected();
    }

    @Override
    public SubmissionStatusDTO getSubmissionStatus(Long userId) {
        try {
            List<Application> apps = applicationRepo.findAllByUserId(userId);
            if (apps.isEmpty()) {
                return new SubmissionStatusDTO(false, false, false, false, false, false, "No application found");
            }
            Application application = apps.get(0);

            // Check all steps are completed (IN_PROGRESS ou VALIDATED)
            List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
            boolean allStepsCompleted = steps.stream()
                    .allMatch(step -> step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED);

            // Check all required documents are uploaded (par application)
            List<UploadedDocument> docs = documentService.getDocumentsByApplicationId(application.getId());
            boolean allDocsUploaded = java.util.Arrays.stream(DocumentType.values())
                    .allMatch(type -> docs.stream().anyMatch(doc -> doc.getType() == type));

            // Check if major is selected
            boolean majorSelected = application.getPrimaryMajor() != null;

            boolean readyForSubmission = allStepsCompleted && allDocsUploaded && majorSelected;
            String message = readyForSubmission ? "Ready for submission" :
                    "Missing: " +
                            (!allStepsCompleted ? "steps completion " : "") +
                            (!allDocsUploaded ? "documents upload " : "") +
                            (!majorSelected ? "major selection " : "");
            return new SubmissionStatusDTO(false, false, allStepsCompleted, allDocsUploaded, majorSelected, readyForSubmission, message);
        } catch (Exception e) {
            logger.error("Error checking submission status for userId: {}", userId, e);
            return new SubmissionStatusDTO(false, false, false, false, false, false, "Error checking status");
        }
    }

    @Override
    public ApplicationSubmissionResponseDTO submitApplication(Long userId) {
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new ApiException("Application not found", HttpStatus.NOT_FOUND, null);
        }
        Application application = apps.get(0);

        List<StepRegistration> steps = stepRepo.findByApplicationId(application.getId());
        List<StepInfoDTO> stepInfos = steps.stream()
                .map(step -> new StepInfoDTO(
                        step.getId(),
                        "Step " + step.getStepNumber() + (step.getStatus() != null ? " (" + step.getStatus().name() + ")" : "")
                        // Ajoutez d'autres attributs si besoin
                ))
                .toList();
        boolean allStepsCompleted = steps.stream()
                .allMatch(step -> step.getStatus() == StepStatus.IN_PROGRESS || step.getStatus() == StepStatus.VALIDATED);

        List<UploadedDocument> docs = documentService.getDocumentsByApplicationId(application.getId());
        List<DocumentInfoDTO> documentInfos = docs.stream()
                .map(doc -> new DocumentInfoDTO(
                        doc.getId(),
                        doc.getFileName() != null ? doc.getFileName() : (doc.getLabel() != null ? doc.getLabel() : doc.getType().name()),
                        doc.getType() != null ? doc.getType().name() : null
                        // Ajoutez d'autres attributs si besoin
                ))
                .toList();
        boolean allDocsUploaded = java.util.Arrays.stream(DocumentType.values())
                .allMatch(type -> docs.stream().anyMatch(doc -> doc.getType() == type));

        List<MajorInfoDTO> majorInfos = new java.util.ArrayList<>();
        if (application.getPrimaryMajor() != null) {
            majorInfos.add(new MajorInfoDTO(
                    application.getPrimaryMajor().getId(),
                    application.getPrimaryMajor().getName()
                    // Ajoutez d'autres attributs si besoin
            ));
        }
        if (application.getSecondaryMajor() != null) {
            majorInfos.add(new MajorInfoDTO(
                    application.getSecondaryMajor().getId(),
                    application.getSecondaryMajor().getName()
                    // Ajoutez d'autres attributs si besoin
            ));
        }
        boolean majorSelected = !majorInfos.isEmpty();

        boolean readyForSubmission = allStepsCompleted && allDocsUploaded && majorSelected;
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (!allStepsCompleted) missing.add("steps");
        if (!allDocsUploaded) missing.add("documents");
        if (!majorSelected) missing.add("majors");

        String message = readyForSubmission ? "Ready for submission" :
                "Missing: " + String.join(", ", missing);

        if (!readyForSubmission) {
            return new ApplicationSubmissionResponseDTO(false, stepInfos, documentInfos, majorInfos, missing, message);
        }

        if (application.getApplicationStatus() == ApplicationStatus.SUBMITTED) {
            throw new ApiException("Application already submitted", HttpStatus.CONFLICT, null);
        }

        // Update application status
        application.setApplicationStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(LocalDateTime.now());
        applicationRepo.save(application);

        // Log the submission action
        AuditLogRequestDTO auditLog = new AuditLogRequestDTO();
        auditLog.setUserId(userId);
        auditLog.setActionType(ActionType.APPLICATION_SUBMITTED);
        auditLog.setTarget("APPLICATION");
        auditLog.setTargetId(application.getId());
        auditLog.setSuccess(true);
        auditLog.setDetails("Application submitted successfully");
        auditLogService.log(auditLog);

        logger.info("Application submitted successfully for userId: {}", userId);

        return new ApplicationSubmissionResponseDTO(true, stepInfos, documentInfos, majorInfos, missing, "Application submitted successfully");
    }

    @Override
    public Application getApplicationByUserId(Long userId) {
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            return null;
        }
        return apps.get(0);
    }

    @Override
    public StepRegistration markStepAsValidated(Long userId, int stepNumber) {
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            throw new StepRegistrationException("No application found. Please create your application first.", null);
        }
        Application application = apps.get(0);
        StepRegistration step = stepRepo.findByApplicationAndStepNumber(application, stepNumber)
            .orElseGet(() -> new StepRegistration(stepNumber, application));
        step.setStatus(StepStatus.VALIDATED);
        step.setLastModifiedDate(LocalDateTime.now());
        stepRepo.save(step);
        return step;
    }
    
    @Override
    public List<StepRegistrationDTO> getAllValidatedStepsByUserId(Long userId) {
        Application application = getApplicationByUserId(userId);
        if (application == null) {
            return java.util.Collections.emptyList();
        }
        
        return stepRepo.findByApplicationId(application.getId()).stream()
            .filter(step -> step.getStatus() == StepStatus.VALIDATED)
            .map(this::convertToDTO)
            .toList();
    }
    
    /**
     * Converts a StepRegistration entity to a StepRegistrationDTO
     * @param step The StepRegistration entity to convert
     * @return The converted StepRegistrationDTO
     */
    private StepRegistrationDTO convertToDTO(StepRegistration step) {
        if (step == null) {
            return null;
        }
        
        StepRegistrationDTO dto = new StepRegistrationDTO();
        dto.setId(step.getId());
        dto.setStepNumber(step.getStepNumber());
        dto.setStatus(step.getStatus());
        dto.setLastModifiedDate(step.getLastModifiedDate());
        dto.setVersion(step.getVersion());
        try {
            dto.setDataObject(step.getDataObject());
        } catch (java.io.IOException e) {
            dto.setDataObject(null);
        }
        if (step.getApplication() != null) {
            dto.setApplicationId(step.getApplication().getId());
        }
        return dto;
    }

    private Application getOrCreateApplication(Long userId, boolean createIfAbsent) {
        List<Application> apps = applicationRepo.findAllByUserId(userId);
        if (apps.isEmpty()) {
            if (!createIfAbsent) throw new StepRegistrationException("Candidate application not found for userId: " + userId, null);
            logger.info("Creating new Application for userId: {}", userId);
            var user = userRepo.findById(userId)
                    .orElseThrow(() -> new StepRegistrationException("User not found for id: " + userId, null));
            Application app = new Application();
            app.setUser(user);
            return applicationRepo.save(app);
        }
        return apps.get(0);
    }
    
    /**
     * Récupère ou crée l'étape 4 avec les IDs des documents
     */
    private StepRegistration getOrCreateStep4WithDocuments(Application application) {
        // Chercher l'étape 4 existante
        StepRegistration step4 = stepRepo.findByApplicationAndStepNumber(application, 4)
                .orElse(null);
        
        // Si elle n'existe pas, la créer
        if (step4 == null) {
            step4 = new StepRegistration(4, application);
            step4.setStatus(StepStatus.NOT_STARTED);
            step4.setLastModifiedDate(LocalDateTime.now());
        }
        
        // Récupérer les documents de l'application
        List<UploadedDocument> documents = documentService.getDocumentsByApplicationId(application.getId());
        
        // Créer un objet avec les IDs des documents
        Map<String, Object> documentsData = new java.util.HashMap<>();
        documentsData.put("documentIds", documents.stream()
                .map(UploadedDocument::getId)
                .collect(java.util.stream.Collectors.toList()));
        
        // Mettre à jour le statut selon les documents présents
        DocumentType[] requiredTypes = java.util.Arrays.stream(DocumentType.values())
                .filter(type -> type != DocumentType.DIPLOME_SUP)
                .toArray(DocumentType[]::new);
        
        boolean allDocsUploaded = java.util.Arrays.stream(requiredTypes)
                .allMatch(type -> documents.stream().anyMatch(doc -> doc.getType() == type));
        
        boolean someDocsUploaded = documents.size() > 0;
        
        if (allDocsUploaded) {
            step4.setStatus(StepStatus.VALIDATED);
        } else if (someDocsUploaded) {
            step4.setStatus(StepStatus.IN_PROGRESS);
        } else {
            step4.setStatus(StepStatus.NOT_STARTED);
        }
        
        // Sauvegarder les données des documents dans l'étape
        try {
            step4.setData(objectMapper.writeValueAsString(documentsData));
        } catch (JsonProcessingException e) {
            logger.error("Erreur lors de la sérialisation des données de l'étape 4", e);
        }
        
        step4.setLastModifiedDate(LocalDateTime.now());
        
        // Sauvegarder l'étape
        return stepRepo.save(step4);
    }
}
