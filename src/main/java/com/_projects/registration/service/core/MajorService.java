package com._projects.registration.service.core;

import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.model.core.Major;
import java.util.List;

public interface MajorService {
    Major createMajor(MajorDTO majorDTO);
    Major updateMajor(Long id, MajorDTO majorDTO);
    void deleteMajor(Long id);
    Major getMajorById(Long id);
    List<Major> getAllMajors();
    List<Major> getActiveMajors();
    MajorDTO setMajorStatus(Long id, boolean isActive);
}
