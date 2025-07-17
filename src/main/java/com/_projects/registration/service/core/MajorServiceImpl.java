package com._projects.registration.service.core;

import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.exceptions.BadRequestException;
import com._projects.registration.exceptions.ResourceNotFoundException;
import com._projects.registration.model.core.Major;
import com._projects.registration.repository.core.MajorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MajorServiceImpl implements MajorService {
    @Autowired
    private MajorRepository majorRepository;

    private Major toEntity(MajorDTO dto) {
        return new Major(null, dto.getName(), dto.getDescription(), dto.getCode(), dto.isActive());
    }

    @Override
    public Major createMajor(MajorDTO majorDTO) {
        if (majorRepository.existsByName(majorDTO.getName())) {
            throw new BadRequestException("A major with this name already exists");
        }
        if (majorRepository.existsByCode(majorDTO.getCode())) {
            throw new BadRequestException("A major with this code already exists");
        }
        Major major = toEntity(majorDTO);
        return majorRepository.save(major);
    }

    @Override
    public Major updateMajor(Long id, MajorDTO majorDTO) {
        Major existing = majorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Major Not Found"));
        if (majorRepository.existsByNameAndIdNot(majorDTO.getName(), id)) {
            throw new BadRequestException("A major with this name already exists");
        }
        if (majorRepository.existsByCodeAndIdNot(majorDTO.getCode(), id)) {
            throw new BadRequestException("A major with this code already exists");
        }
        existing.setName(majorDTO.getName());
        existing.setDescription(majorDTO.getDescription());
        existing.setCode(majorDTO.getCode());
        existing.setActive(majorDTO.isActive());
        return majorRepository.save(existing);
    }

    @Override
    public void deleteMajor(Long id) {
        if (!majorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Major Not Found");
        }
        majorRepository.deleteById(id);
    }

    @Override
    public Major getMajorById(Long id) {
        return majorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Major Not Found"));
    }

    @Override
    public List<Major> getAllMajors() {
        return majorRepository.findAll();
    }

    @Override
    public MajorDTO setMajorStatus(Long id, boolean isActive) {
        Major major = majorRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Major Not Found"));
        major.setActive(isActive);
        Major updatedMajor = majorRepository.save(major);

        MajorDTO responseDTO = new MajorDTO();
        responseDTO.setId(updatedMajor.getId());
        responseDTO.setName(updatedMajor.getName());
        responseDTO.setCode(updatedMajor.getCode());
        responseDTO.setDescription(updatedMajor.getDescription());
        responseDTO.setActive(updatedMajor.isActive());
        return responseDTO;
    }

    @Override
    public List<Major> getActiveMajors() {
        return majorRepository.findByIsActiveTrue();
    }
}
