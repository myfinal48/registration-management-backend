package com._projects.registration.service.core;

import com._projects.registration.dto.core.MajorDTO;
import java.util.List;

public interface MajorService {
    MajorDTO createMajor(MajorDTO majorDTO);
    MajorDTO updateMajor(Long id, MajorDTO majorDTO);
    void deleteMajor(Long id);
    MajorDTO getMajorById(Long id);
    List<MajorDTO> getAllMajors();
}
