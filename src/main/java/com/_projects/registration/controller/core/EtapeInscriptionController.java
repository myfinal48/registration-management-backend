package com._projects.registration.controller.core;

import com._projects.registration.service.core.EtapeInscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com._projects.registration.model.security.User;

import java.util.Map;

@RestController
@RequestMapping("/etapes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDAT')")
public class EtapeInscriptionController {

    private final EtapeInscriptionService service;

    @PostMapping("/{numero}")
    public ResponseEntity<?> enregistrerEtape(@PathVariable int numero, @RequestBody Map<String, Object> donnees, @AuthenticationPrincipal User user) {
        service.saveOrUpdateStep(user.getId(), numero, donnees);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{numero}")
    public ResponseEntity<?> getEtape(@PathVariable int numero, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getStepByUserAndNumero(user.getId(), numero));
    }

    @GetMapping("/progression")
    public ResponseEntity<?> progression(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getProgression(user.getId()));
    }
}
