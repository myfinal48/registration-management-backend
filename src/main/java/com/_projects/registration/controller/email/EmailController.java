package com._projects.registration.controller.email;

import com._projects.registration.service.email.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("${api.prefix}/emails")
@RequiredArgsConstructor
@Tag(name = "email-controller", description = "API pour l'envoi d'emails")
public class EmailController {

    private final EmailService emailService;

    @Operation(
            summary = "Envoyer un email simple",
            description = "Envoie un email texte sans pièce jointe",
            parameters = {
                    @Parameter(
                            name = "to",
                            description = "Adresse email du destinataire",
                            required = true,
                            example = "etudiant@univ.edu"
                    ),
                    @Parameter(
                            name = "subject",
                            description = "Sujet de l'email",
                            required = true,
                            example = "Votre relevé de notes"
                    ),
                    @Parameter(
                            name = "body",
                            description = "Contenu du message",
                            required = true,
                            example = "Bonjour, veuillez trouver ci-joint votre relevé."
                    )
            }
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Email envoyé avec succès",
                    content = @Content(schema = @Schema(implementation = String.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erreur d'envoi de l'email"
            )
    })
    @PostMapping("/simple")
    public ResponseEntity<String> sendSimpleEmail(
            @RequestParam String to,
            @RequestParam String subject,
            @RequestParam String body) {

        emailService.sendEmail(to, subject, body);
        return ResponseEntity.ok("Email envoyé avec succès");
    }

    @Operation(
            summary = "Envoyer un email avec pièce jointe",
            description = "Envoie un email avec un fichier attaché",
            parameters = {
                    @Parameter(
                            name = "to",
                            description = "Adresse email du destinataire",
                            required = true,
                            example = "etudiant@univ.edu"
                    ),
                    @Parameter(
                            name = "subject",
                            description = "Sujet de l'email",
                            required = true,
                            example = "Relevé de notes semestriel"
                    ),
                    @Parameter(
                            name = "body",
                            description = "Contenu du message",
                            required = true,
                            example = "Veuillez trouver votre relevé en pièce jointe."
                    ),
                    @Parameter(
                            name = "file",
                            description = "Fichier à attacher",
                            required = true
                    )
            }
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Email avec pièce jointe envoyé",
                    content = @Content(schema = @Schema(implementation = String.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Fichier invalide ou manquant"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erreur d'envoi de l'email"
            )
    })
    @PostMapping(value = "/upload-attachment", consumes = "multipart/form-data")
    public ResponseEntity<String> sendEmailWithFile(
            @RequestParam String to,
            @RequestParam String subject,
            @RequestParam String body,
            @RequestPart("file") MultipartFile file) throws IOException {

        emailService.sendEmailWithAttachment(
                to,
                subject,
                body,
                file.getBytes(),
                file.getOriginalFilename()
        );
        return ResponseEntity.ok("Email avec fichier joint envoyé");
    }
}
