package com._projects.registration.service.core;

import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.model.core.Major;
import com._projects.registration.repository.core.MajorRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class MajorServiceImpl implements MajorService {

    private MajorRepository majorRepository;

    private Major toEntity(MajorDTO dto) {
        return new Major(dto.getId(), dto.getName(), dto.getDescription(), dto.getCode());
    }

    private MajorDTO toDto(Major entity) {
        return new MajorDTO(entity.getId(), entity.getName(), entity.getDescription(), entity.getCode());
    }

    @Override
    public MajorDTO createMajor(MajorDTO majorDTO) {
        Major major = toEntity(majorDTO);
        Major saved = majorRepository.save(major);
        return toDto(saved);
    }

    @Override
    public MajorDTO updateMajor(Long id, MajorDTO majorDTO) {
        Major existing = majorRepository.findById(id).orElseThrow(() -> new RuntimeException("Major Not Found"));
        existing.setName(majorDTO.getName());
        existing.setDescription(majorDTO.getDescription());
        existing.setCode(majorDTO.getCode());
        Major updated = majorRepository.save(existing);
        return toDto(updated);
    }

    @Override
    public void deleteMajor(Long id) {
        majorRepository.deleteById(id);
    }

    @Override
    public MajorDTO getMajorById(Long id) {
        Major major = majorRepository.findById(id).orElseThrow(() -> new RuntimeException("Major Not Found"));
        return toDto(major);
    }

    @Override
    public List<MajorDTO> getAllMajors() {
        return majorRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }
}
