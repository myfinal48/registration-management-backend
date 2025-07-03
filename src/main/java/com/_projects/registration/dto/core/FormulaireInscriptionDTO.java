package com._projects.registration.dto.core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public class FormulaireInscriptionDTO {
    @Valid @NotNull private Etape1DTO infosPersonnelles;
    @Valid
    @NotNull private Etape2DTO coordonnees;
    @Valid @NotNull
    private Etape3DTO formation;
    @Valid @NotNull private Etape4DTO choixFilieres;
    @Valid @NotNull private Etape5DTO documents;

    // Getters and Setters
    public Etape1DTO getInfosPersonnelles() { return infosPersonnelles; }
    public void setInfosPersonnelles(Etape1DTO infosPersonnelles) { this.infosPersonnelles = infosPersonnelles; }
    public Etape2DTO getCoordonnees() { return coordonnees; }
    public void setCoordonnees(Etape2DTO coordonnees) { this.coordonnees = coordonnees; }
    public Etape3DTO getFormation() { return formation; }
    public void setFormation(Etape3DTO formation) { this.formation = formation; }
    public Etape4DTO getChoixFilieres() { return choixFilieres; }
    public void setChoixFilieres(Etape4DTO choixFilieres) { this.choixFilieres = choixFilieres; }
    public Etape5DTO getDocuments() { return documents; }
    public void setDocuments(Etape5DTO documents) { this.documents = documents; }
}
