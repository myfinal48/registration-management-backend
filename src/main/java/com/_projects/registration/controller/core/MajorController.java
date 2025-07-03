package com._projects.registration.controller.core;

import com._projects.registration.dto.core.MajorDTO;
import com._projects.registration.service.core.MajorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("${api.prefix}/majors")
public class MajorController {
    @Autowired
    private MajorService majorService;

    @GetMapping
    public List<MajorDTO> getAllMajors() {
        return majorService.getAllMajors();
    }

    @GetMapping("/{id}")
    public MajorDTO getMajorById(@PathVariable Long id) {
        return majorService.getMajorById(id);
    }

    @PostMapping
    public MajorDTO createMajor(@RequestBody MajorDTO majorDTO) {
        return majorService.createMajor(majorDTO);
    }

    @PutMapping("/{id}")
    public MajorDTO updateMajor(@PathVariable Long id, @RequestBody MajorDTO majorDTO) {
        return majorService.updateMajor(id, majorDTO);
    }

    @DeleteMapping("/{id}")
    public void deleteMajor(@PathVariable Long id) {
        majorService.deleteMajor(id);
    }

}
