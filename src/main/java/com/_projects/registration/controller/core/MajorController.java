package com._projects.registration.controller.core;

import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.dto.core.MajorStatusUpdateDTO;
import com._projects.registration.model.core.Major;
import com._projects.registration.service.core.MajorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import com._projects.registration.response.ApiResponse;

@RestController
@RequestMapping("${api.prefix}/majors")
public class MajorController {
    @Autowired
    private MajorService majorService;

    @GetMapping
    public List<Major> getAllMajors() {
        return majorService.getAllMajors();
    }

    @GetMapping("/{id}")
    public Major getMajorById(@PathVariable Long id) {
        return majorService.getMajorById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Major createMajor(@Valid @RequestBody MajorDTO majorDTO) {
        return majorService.createMajor(majorDTO);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Major updateMajor(@PathVariable Long id, @Valid @RequestBody MajorDTO majorDTO) {
        return majorService.updateMajor(id, majorDTO);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteMajor(@PathVariable Long id) {
        majorService.deleteMajor(id);
    }

    @GetMapping("/active")
    public List<Major> getActiveMajors() {
        return majorService.getActiveMajors();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse setMajorStatus(@PathVariable Long id, @RequestBody @Valid MajorStatusUpdateDTO dto) {
        Major updatedMajor = majorService.setMajorStatus(id, dto.getIsActive());
        MajorDTO responseDTO = new MajorDTO();
        responseDTO.setId(updatedMajor.getId());
        responseDTO.setName(updatedMajor.getName());
        responseDTO.setCode(updatedMajor.getCode());
        responseDTO.setDescription(updatedMajor.getDescription());
        responseDTO.setActive(updatedMajor.isActive());
        return new ApiResponse("Major status updated successfully", responseDTO);
    }
}
