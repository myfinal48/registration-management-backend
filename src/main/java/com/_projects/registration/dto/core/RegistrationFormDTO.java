package com._projects.registration.dto.core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public class RegistrationFormDTO {
    @Valid @NotNull private Step1DTO personalInfo;
    @Valid @NotNull private Step2DTO contactInfo;
    @Valid @NotNull private Step3DTO education;
    @Valid @NotNull private Step4DTO majorChoices;

    // Getters and Setters
    public Step1DTO getPersonalInfo() { return personalInfo; }
    public void setPersonalInfo(Step1DTO personalInfo) { this.personalInfo = personalInfo; }
    public Step2DTO getContactInfo() { return contactInfo; }
    public void setContactInfo(Step2DTO contactInfo) { this.contactInfo = contactInfo; }
    public Step3DTO getEducation() { return education; }
    public void setEducation(Step3DTO education) { this.education = education; }
    public Step4DTO getMajorChoices() { return majorChoices; }
    public void setMajorChoices(Step4DTO majorChoices) { this.majorChoices = majorChoices; }
}
