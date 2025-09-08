package com._projects.registration.dto.core;

import com._projects.registration.dto.user.UserDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationDetailsDTO {

    private ApplicationResponseDTO application;
    private UserDTO user;
    private List<StepRegistrationDTO> steps;
    private List<DocumentDTO> documents;
    private MajorDTO primaryMajor;
    private MajorDTO secondaryMajor;

}
