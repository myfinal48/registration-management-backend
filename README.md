


# Architecture Détaillée - Système de Gestion des Inscriptions


## 🏗️ Structure du projet


# registration-management-backend

This repository is dedicated to the registration management backend project.

## 🚀 Lancement du projet

### Prérequis
- Java 17 ou supérieur
- Maven 3.8 ou supérieur
- Docker et Docker Compose
- PostgreSQL 14+
- Node.js 16+ (pour le frontend)

### Configuration initiale

1. **Cloner le dépôt**
   ```bash
   git clone [URL_DU_REPO]
   cd registration-management-backend
   ```

2. **Configurer les variables d'environnement**
   ```bash
   cp env.template .env
   # Éditer le fichier .env selon votre configuration
   ```

3. **Démarrer les services dépendants avec Docker**
   ```bash
   # Démarrer PostgreSQL et d'autres services
   docker-compose up -d postgres
   
   # Démarrer MinIO pour le stockage
   docker-compose up -d minio
   ```

### Construction et exécution

1. **Construire le projet**
   ```bash
   mvn clean install
   ```

2. **Démarrer l'application**
   ```bash
   # Mode développement
   mvn spring-boot:run
   
   # Ou pour un JAR exécutable
   mvn package
   java -jar target/registration-management-backend-0.0.1-SNAPSHOT.jar
   ```

3. **Accéder à l'application**
   - API REST: http://localhost:8080
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - Base de données: localhost:5432 (credentials dans .env)
   - MinIO Console: http://localhost:9001 (credentials dans .env)

### Commandes utiles

```bash
# Lancer les tests
mvn test

# Générer la documentation
mvn javadoc:javadoc

# Vérifier les vulnérabilités de dépendances
mvn dependency:tree
```

## Groupe 48 - Membres du projet

- Loïc Luc KENMOE MBEUKEM
- Belvinard POUADJEU
- Jake Melvin TIOKOU
- Hassan Mahamat DOGO
- Jean Vincent YOUMSSI TOGUEM

```
registration-management-backend/
├── src/main/java/com/_projects/registration/
│   ├── config/                 # Configuration Spring
│   │   ├── SecurityConfig.java     # Sécurité et JWT
│   │   ├── WebSocketConfig.java    # Configuration WebSocket
│   │   ├── MinIoConfig.java        # Configuration stockage
│   │   └── OpenApiConfig.java      # Documentation Swagger
│   ├── controller/             # Contrôleurs REST
│   │   ├── auth/                   # Authentification
│   │   ├── core/                   # Logique métier principale
│   │   ├── audit/                  # Audit et logs
│   │   └── email/                  # Gestion emails
│   ├── dto/                    # Objets de transfert
│   ├── model/                  # Entités JPA
│   │   ├── core/                   # Entités métier
│   │   ├── security/               # Utilisateurs et rôles
│   │   └── audit/                  # Audit et traçabilité
│   ├── repository/             # Accès aux données
│   ├── service/                # Logique métier
│   └── exceptions/             # Gestion des erreurs
```


## 🔐 Système de sécurité


### Authentification JWT
```java
// Configuration JWT
application.security.jwt.secret-key=...
application.security.jwt.expiration=86400000 (24h)
application.security.jwt.refresh-token.expiration=604800000 (7j)
```


### Rôles et permissions
```java
public enum Role {
    ADMIN,     // Accès complet au système
    CANDIDATE, // Gestion de sa candidature
    AGENT,     // Validation des candidatures assignées
    FINANCIAL  // Gestion des aspects financiers
}
```


### Contrôle d'accès
```java
@PreAuthorize("hasRole('ADMIN')")           // Admin uniquement
@PreAuthorize("hasRole('AGENT')")           // Agent uniquement
@PreAuthorize("hasAnyRole('ADMIN', 'AGENT')") // Admin ou Agent
```


## 📋 Processus de validation des candidatures


### Étapes de validation (1-5)


#### Étape 1 : Informations personnelles
```json
{
  "firstName": "string",
  "lastName": "string",
  "dateOfBirth": "date",
  "placeOfBirth": "string",
  "nationality": "string",
  "gender": "string",
  "idType": "CNI|PASSPORT",
  "idNumber": "string"
}
```


#### Étape 2 : Informations de contact
```json
{
  "email": "string",
  "phone": "string",
  "address": "string",
  "city": "string",
  "country": "string",
  "postalCode": "string"
}
```


#### Étape 3 : Informations académiques
```json
{
  "lastDiploma": "string",
  "graduationYear": "number",
  "institution": "string",
  "grade": "string",
  "specialization": "string"
}
```


#### Étape 4 : Documents
```json
{
  "documentIds": [1, 2, 3, 4]
}
```


#### Étape 5 : Conditions générales
```json
{
  "termsAccepted": true,
  "dataProcessingConsent": true,
  "marketingConsent": false
}
```


### Statuts des étapes
```java
public enum StepStatus {
    IN_PROGRESS, // En cours de saisie
    VALIDATED,   // Validée par un agent
    REJECTED     // Rejetée par un agent
}
```


### Statuts des candidatures
```java
public enum ApplicationStatus {
    IN_PROGRESS, // En cours de saisie
    SUBMITTED,   // Soumise pour validation
    APPROVED,    // Approuvée par un agent
    REJECTED,    // Rejetée par un agent
    PAID         // Frais d'inscription payés
}
```


## 💾 Modèle de données détaillé


### Entité Application
```java
@Entity
public class Application {
    @Id @GeneratedValue
    private Long id;
   
    @OneToOne
    private User user;                    // Candidat
   
    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;     // Statut global
   
    private LocalDateTime submissionDate; // Date de soumission
   
    @OneToMany(mappedBy = "application")
    private List<StepRegistration> steps; // Étapes 1-5
   
    @ManyToOne
    private Major primaryMajor;           // Choix principal
   
    @ManyToOne  
    private Major secondaryMajor;         // Choix secondaire
   
    @OneToMany(mappedBy = "application")
    private List<UploadedDocument> documents; // Documents
   
    @ManyToOne
    private Session session;              // Session d'inscription
   
    @ManyToOne
    private User assignedAgent;           // Agent assigné
   
    private String rejectionReason;       // Raison du rejet
   
    @OneToMany(mappedBy = "application")
    private List<Payment> payments;       // Paiements
}
```


### Entité StepRegistration
```java
@Entity
public class StepRegistration {
    @Id @GeneratedValue
    private Long id;
   
    private int stepNumber;               // Numéro d'étape (1-5)
   
    @Enumerated(EnumType.STRING)
    private StepStatus status;            // Statut de l'étape
   
    @Column(columnDefinition = "TEXT")
    private String data;                  // Données JSON
   
    @Column(columnDefinition = "TEXT")
    private String validationComment;     // Commentaire de validation
   
    private LocalDateTime validatedAt;    // Date de validation
    private Long validatedBy;             // ID du validateur
   
    @ManyToOne
    private User validator;               // Validateur
   
    @ManyToOne
    private Application application;      // Candidature
   
    private LocalDateTime lastModifiedDate; // Dernière modification
   
    @Version
    private Long version;                 // Optimistic locking
}
```


## 🔄 Flux de validation


### 1. Création de candidature
```
CANDIDATE → POST /api/v1/applications
         → Status: IN_PROGRESS
         → Création des 5 étapes avec status IN_PROGRESS
```


### 2. Saisie des données
```
CANDIDATE → PUT /api/v1/step-registrations/{stepId}
         → Sauvegarde des données JSON
         → Status reste IN_PROGRESS
```


### 3. Validation par agent
```
AGENT → POST /api/v1/step-registrations/{stepId}/validate
      → Status: VALIDATED ou REJECTED
      → Commentaire obligatoire si REJECTED
```


### 4. Validation automatique étape 5
```
Système → Vérifie si tous les documents sont VALIDATED
        → Si oui et termsAccepted=true → Status: VALIDATED
```


### 5. Soumission candidature
```
CANDIDATE → POST /api/v1/applications/{id}/submit
          → Vérifie que toutes les étapes sont VALIDATED
          → Status: SUBMITTED
```


### 6. Validation finale
```
AGENT → PATCH /api/v1/applications/{id}/validate
      → Status: APPROVED ou REJECTED
      → Commentaire obligatoire si REJECTED
```


### 7. Paiement
```
CANDIDATE → POST /api/v1/payments/create-session
          → Redirection vers Stripe
          → Webhook → Status: PAID
```


## 🔍 Système d'audit


### Entité AuditLog
```java
@Entity
public class AuditLog {
    @Id @GeneratedValue
    private Long id;
   
    private Long userId;                  // Utilisateur qui fait l'action
    private String userRole;              // Rôle de l'utilisateur
    private LocalDateTime timestamp;      // Horodatage
   
    @Enumerated(EnumType.STRING)
    private ActionType actionType;        // Type d'action
   
    private String target;                // Cible de l'action
    private Long targetId;                // ID de la cible
    private Boolean success;              // Succès/Échec
   
    @Column(length = 2000)
    private String details;               // Détails de l'action
}
```


### Types d'actions auditées
```java
public enum ActionType {
    LOGIN, LOGOUT,                        // Authentification
    CREATE, UPDATE, DELETE,               // CRUD
    VALIDATE, REJECT,                     // Validation
    SUBMIT, APPROVE,                      // Workflow
    PAYMENT_CREATED, PAYMENT_COMPLETED,   // Paiements
    DOCUMENT_UPLOADED, DOCUMENT_VALIDATED // Documents
}
```


## 📧 Système de notifications


### Configuration email
```properties
spring.mail.host=${MAIL_HOST}
spring.mail.port=${MAIL_PORT}
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
email.retry.maxAttempts=${MAIL_RETRY_MAX_ATTEMPS}
email.retry.delay=${MAIL_RETRY_DELAY}
```


### Types de notifications
- **Création de compte** : Email de bienvenue
- **Validation d'étape** : Notification au candidat
- **Rejet d'étape** : Notification avec raison
- **Soumission candidature** : Confirmation au candidat
- **Validation finale** : Notification de décision
- **Paiement** : Confirmation de paiement


## 💳 Système de paiement


### Configuration Stripe
```properties
stripe.api.key=${STRIPE_API_KEY}
stripe.payment.currency=${STRIPE_PAYMENT_CURRENCY:xaf}
stripe.success.url=${STRIPE_SUCCESS_URL}
stripe.cancel.url=${STRIPE_CANCEL_URL}
```


### Flux de paiement
```
1. CANDIDATE → POST /api/v1/payments/create-session
2. Système → Crée session Stripe
3. Redirection → Page de paiement Stripe
4. Paiement → Webhook Stripe
5. Système → Met à jour status PAID
6. Notification → Email de confirmation
```


## 🗄️ Stockage des documents


### Configuration MinIO
```properties
minio.url=${MINIO_API_URL}
minio.access-key=${MINIO_USERNAME}
minio.secret-key=${MINIO_PASSWORD}
minio.bucket-name=${MINIO_PROJECT_NAME}
```


### Types de documents
```java
public enum DocumentType {
    IDENTITY_CARD,      // Carte d'identité
    PASSPORT,           // Passeport
    DIPLOMA,            // Diplôme
    TRANSCRIPT,         // Relevé de notes
    BIRTH_CERTIFICATE,  // Acte de naissance
    PHOTO,              // Photo d'identité
    OTHER               // Autre document
}
```


### Statuts des documents
```java
public enum DocumentStatus {
    UPLOADED,    // Uploadé par le candidat
    VALIDATED,   // Validé par un agent
    REJECTED     // Rejeté par un agent
}
```


## 🌐 API REST


### Endpoints principaux


#### Authentification
```
POST /api/v1/auth/login          # Connexion
POST /api/v1/auth/register       # Inscription
POST /api/v1/auth/refresh        # Refresh token
```


#### Candidatures
```
GET    /api/v1/applications                    # Liste (ADMIN)
POST   /api/v1/applications                    # Création (CANDIDATE)
GET    /api/v1/applications/{id}               # Détail (ADMIN/AGENT)
DELETE /api/v1/applications/{id}               # Suppression
POST   /api/v1/applications/{id}/submit        # Soumission (CANDIDATE)
PATCH  /api/v1/applications/{id}/validate      # Validation (AGENT)
```


#### Étapes
```
GET  /api/v1/step-registrations/user/{userId}        # Étapes utilisateur
PUT  /api/v1/step-registrations/{stepId}             # Mise à jour
POST /api/v1/step-registrations/{stepId}/validate    # Validation (AGENT)
```


#### Documents
```
POST   /api/v1/documents/upload                # Upload
GET    /api/v1/documents/application/{appId}   # Liste par candidature
POST   /api/v1/documents/{id}/validate         # Validation (AGENT)
DELETE /api/v1/documents/{id}                  # Suppression
```


#### Paiements
```
POST /api/v1/payments/create-session    # Création session Stripe
POST /api/v1/payments/webhook          # Webhook Stripe
GET  /api/v1/payments/application/{id} # Paiements d'une candidature
```


## 🔧 Configuration et déploiement


### Variables d'environnement
```bash
# Base de données
DATABASE_URL=jdbc:postgresql://localhost:5432/registration
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=password


# MinIO
MINIO_API_URL=http://localhost:9000
MINIO_USERNAME=minioadmin
MINIO_PASSWORD=minioadmin
MINIO_PROJECT_NAME=registration-documents


# Email
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-app-password


# Stripe
STRIPE_API_KEY=sk_test_...
STRIPE_PAYMENT_CURRENCY=xaf


# OAuth2
GOOGLE_CLIENT_ID=your-google-client-id
GOOGLE_CLIENT_SECRET=your-google-client-secret
```


### Docker Compose
```yaml
version: '3.8'
services:
  postgres:
    image: postgres:15
    environment:
      POSTGRES_DB: registration
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: password
    ports:
      - "5432:5432"
     
  minio:
    image: minio/minio
    command: server /data --console-address ":9001"
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    ports:
      - "9000:9000"
      - "9001:9001"
```


Cette architecture garantit un système robuste, sécurisé et évolutif pour la gestion des inscriptions académiques avec validation multi-niveaux.



# Documentation Technique et Fonctionnelle - Système de Gestion des Inscriptions


## 🎯 Objectif


Le système décrit un moteur de validation destiné aux opérations de gestion des inscriptions académiques (création de candidatures, validation des étapes, traitement des paiements, etc.). Il définit des règles pour réduire les risques via des politiques de maker-checker (séparation entre celui qui initie et celui qui valide).


## 🏗️ Principes clés


### Validation Flow
- **Défini par entité et type d'action** : Chaque candidature suit un processus de validation en 5 étapes
- **Déclenché selon certaines conditions** : Validation automatique ou manuelle selon les critères métier


### Validation Step
- **Étape de validation dépendante** : Chaque étape (1-5) dépend de la validation de l'étape précédente
- **Conditions d'entrée** : Vérification des données obligatoires et de leur conformité


### Validator Group
- **Ensemble de règles définissant qui peut valider** :
  - **ADMIN** : Accès complet, peut forcer les validations
  - **AGENT** : Validation des candidatures assignées
  - **FINANCIAL** : Gestion des aspects financiers
  - **CANDIDATE** : Soumission et modification de sa candidature


### Hiérarchie
- Un **ADMIN** peut valider à la place de tous les niveaux inférieurs
- Un **AGENT** peut valider les candidatures qui lui sont assignées
- Un **FINANCIAL** gère les paiements et frais d'inscription


### Restrictions
- **L'initiateur d'une opération ne peut pas la valider** (principe maker-checker)
- **Possibilité de rejeter une opération** avec commentaire obligatoire
- **Possibilité de revenir à une étape précédente** (ADMIN uniquement)
- **Notifications et rappels** envoyés aux validateurs (système d'email)


## 📊 Modèle de données


### Workflows (Applications)
```java
- id : Long (identifiant unique)
- user : User (candidat propriétaire)
- applicationStatus : ApplicationStatus (IN_PROGRESS, SUBMITTED, APPROVED, REJECTED, PAID)
- submissionDate : LocalDateTime
- steps : List<StepRegistration> (étapes 1-5)
- primaryMajor/secondaryMajor : Major (choix de filières)
- documents : List<UploadedDocument>
- session : Session (session d'inscription)
- assignedAgent : User (agent assigné)
- rejectionReason : String
- payments : List<Payment>
```


### Steps (StepRegistration)
```java
- id : Long
- stepNumber : int (1-5)
- status : StepStatus (IN_PROGRESS, VALIDATED, REJECTED)
- data : String (données JSON de l'étape)
- validationComment : String (commentaire de validation/rejet)
- validatedAt : LocalDateTime
- validatedBy : Long (ID du validateur)
- validator : User
- application : Application
- lastModifiedDate : LocalDateTime
- version : Long (optimistic locking)
```


### Validator Groups (Roles)
```java
public enum Role {
    ADMIN,     // Accès complet
    CANDIDATE, // Candidat
    AGENT,     // Agent de validation
    FINANCIAL  // Gestionnaire financier
}
```


### Requests (Validation Requests)
- **ApplicationValidationRequestDTO** : Requête de validation/rejet d'une candidature
- **StepValidationRequestDTO** : Requête de validation d'une étape spécifique


### Results (Audit & History)
```java
- AuditLog : Journalisation de toutes les actions
- EmailHistory : Historique des notifications envoyées
- Payment : Résultats des transactions financières
```


## 💻 Interfaces utilisateur


### Workflows (Applications)
- **Liste** : `/api/v1/applications` (ADMIN)
- **Détails** : `/api/v1/applications/{id}` (ADMIN/AGENT)
- **Activation/Désactivation** : Gestion du statut des candidatures
- **Édition** : Modification des données par le candidat
- **Suppression** : `/api/v1/applications/{id}` (ADMIN/CANDIDATE)


### Steps (Étapes de validation)
- **Configuration des conditions** : Validation automatique des étapes selon les règles métier
- **Liens entre étapes** : Dépendances séquentielles (étape N+1 dépend de N)
- **Groupe de validateurs** : Attribution automatique selon le rôle


### Validator Groups (Gestion des rôles)
- **Création/Modification/Suppression** : Gestion des utilisateurs et rôles
- **Affectation de rôles** : Attribution des permissions selon le profil


### Validation History (Historique)
- **Suivi détaillé** : Audit complet des actions (objet, action, initiateur, étape, validateur, statut, raisons de rejet, date)
- **Journalisation protégée** : Logs immuables avec horodatage


## 🧾 Règles de décision


### Validation des étapes
- **Étape 1** : Informations personnelles (validation manuelle par AGENT)
- **Étape 2** : Informations de contact/adresse (validation manuelle par AGENT)
- **Étape 3** : Informations académiques (validation manuelle par AGENT)
- **Étape 4** : Documents uploadés (validation manuelle par AGENT)
- **Étape 5** : Acceptation des conditions (validation automatique si tous les documents sont validés)


### Consentement
- **Total** : Toutes les étapes doivent être validées pour soumettre la candidature
- **Partiel** : Possibilité de sauvegarder les étapes en cours


### Protection des résultats
- **Journalisation** : Toutes les actions sont auditées
- **Intégrité** : Utilisation d'optimistic locking pour éviter les conflits


## 🔑 Permissions


### Workflows
- **VIEW** : ADMIN, AGENT (candidatures assignées), CANDIDATE (ses candidatures)
- **EDIT** : ADMIN (toutes), CANDIDATE (ses candidatures en cours)
- **DELETE** : ADMIN (toutes), CANDIDATE (ses candidatures)
- **MANAGE** : ADMIN uniquement


### Validation Results
- **VIEW** : ADMIN, AGENT (candidatures assignées), CANDIDATE (ses résultats)
- **VALIDATE** : AGENT (candidatures assignées), ADMIN (toutes)


## 📌 User Stories


### Gestion des groupes de validateurs
- ✅ **Créer/éditer/supprimer un utilisateur** : Interface d'administration complète
- ✅ **Assigner des rôles** : Attribution automatique des permissions selon le rôle


### Gestion des workflows
- ✅ **Créer/éditer/supprimer une candidature** : Interface candidat et administration
- ✅ **Configurer des conditions d'entrée** : Validation selon l'âge, documents requis, etc.


### Validation et suivi
- ✅ **Visualiser l'historique** : Audit complet des validations
- ✅ **Traçabilité des résultats** : Journalisation de toutes les décisions


### Fonctionnalités avancées
- ✅ **Système de paiement** : Intégration Stripe pour les frais d'inscription
- ✅ **Gestion documentaire** : Upload et validation des pièces justificatives
- ✅ **Notifications** : Système d'email avec retry automatique
- ✅ **Chat en temps réel** : Communication WebSocket entre utilisateurs


## 🏛️ Architecture technique


### Stack technologique
- **Backend** : Spring Boot 3.3.11, Java 21
- **Base de données** : PostgreSQL avec JPA/Hibernate
- **Sécurité** : Spring Security + JWT
- **Stockage** : MinIO (S3-compatible) pour les documents
- **Paiement** : Stripe API
- **Communication** : WebSocket pour le chat temps réel
- **Documentation** : OpenAPI/Swagger


### Patterns architecturaux
- **MVC** : Séparation Controller/Service/Repository
- **DTO** : Objets de transfert pour l'API
- **Mapper** : Conversion entre entités et DTOs
- **Exception Handling** : Gestion centralisée des erreurs
- **Audit** : Journalisation automatique des actions


### Sécurité
- **Authentification** : JWT avec refresh tokens
- **Autorisation** : Contrôle d'accès basé sur les rôles (RBAC)
- **OAuth2** : Intégration Google/GitHub
- **Validation** : Validation des données d'entrée
- **CORS** : Configuration pour les appels cross-origin


## 🚀 Déploiement et environnements


### Configuration
- **Profils** : Development, Test, Production
- **Variables d'environnement** : Configuration externalisée via .env
- **Docker** : Containerisation avec docker-compose


### Monitoring
- **Logs** : Journalisation structurée avec SLF4J
- **Audit** : Traçabilité complète des actions utilisateur
- **Métriques** : Suivi des performances et erreurs


## 👉 En résumé


C'est une spécification fonctionnelle et technique complète pour un système de gestion des inscriptions académiques avec validation multi-niveaux, incluant :


- **Gestion des rôles** : ADMIN, AGENT, FINANCIAL, CANDIDATE
- **Conditions de déclenchement** : Validation séquentielle des étapes
- **Interfaces** : API REST complète avec documentation Swagger
- **Règles métier** : Processus de validation maker-checker
- **Journalisation** : Audit complet et traçabilité
- **Permissions** : Contrôle d'accès granulaire selon les rôles


Le système est prêt pour déploiement avec toutes les fonctionnalités essentielles implémentées et testées.



# Guide d'Utilisation - Système de Gestion des Inscriptions


## 👥 Rôles et Responsabilités


### 🎓 CANDIDATE (Candidat)
**Responsabilités :**
- Créer et gérer sa candidature
- Remplir les 5 étapes d'inscription
- Uploader les documents requis
- Soumettre sa candidature complète
- Effectuer le paiement des frais d'inscription


### 👨‍💼 AGENT (Agent de validation)
**Responsabilités :**
- Valider les candidatures qui lui sont assignées
- Vérifier la conformité des documents
- Approuver ou rejeter les étapes et candidatures
- Communiquer avec les candidats via le chat


### 💰 FINANCIAL (Gestionnaire financier)
**Responsabilités :**
- Gérer les aspects financiers
- Suivre les paiements
- Générer les rapports financiers


### 🔧 ADMIN (Administrateur)
**Responsabilités :**
- Gestion complète du système
- Création et gestion des utilisateurs
- Attribution des agents aux candidatures
- Supervision de tous les processus
- Accès aux statistiques et rapports


## 📋 Processus d'inscription pour les CANDIDATS


### 1. Création de compte
```
POST /api/v1/auth/register
{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "SecurePassword123",
  "firstName": "John",
  "lastName": "Doe"
}
```


### 2. Connexion
```
POST /api/v1/auth/login
{
  "username": "john_doe",
  "password": "SecurePassword123"
}
```


### 3. Création d'une candidature
```
POST /api/v1/applications
{
  "userId": 1,
  "sessionId": 1
}
```


### 4. Remplissage des étapes


#### Étape 1 : Informations personnelles
```
PUT /api/v1/step-registrations/{stepId}
{
  "data": {
    "firstName": "John",
    "lastName": "Doe",
    "dateOfBirth": "1995-05-15",
    "placeOfBirth": "Paris",
    "nationality": "Française",
    "gender": "M",
    "idType": "CNI",
    "idNumber": "123456789"
  }
}
```


#### Étape 2 : Informations de contact
```
PUT /api/v1/step-registrations/{stepId}
{
  "data": {
    "email": "john@example.com",
    "phone": "+33123456789",
    "address": "123 Rue de la Paix",
    "city": "Paris",
    "country": "France",
    "postalCode": "75001"
  }
}
```


#### Étape 3 : Informations académiques
```
PUT /api/v1/step-registrations/{stepId}
{
  "data": {
    "lastDiploma": "Baccalauréat Scientifique",
    "graduationYear": 2020,
    "institution": "Lycée Henri IV",
    "grade": "Mention Bien",
    "specialization": "Sciences"
  }
}
```


#### Étape 4 : Upload des documents
```
POST /api/v1/documents/upload
Content-Type: multipart/form-data
- file: [fichier]
- documentType: "IDENTITY_CARD"
- applicationId: 1
```


#### Étape 5 : Acceptation des conditions
```
PUT /api/v1/step-registrations/{stepId}
{
  "data": {
    "termsAccepted": true,
    "dataProcessingConsent": true,
    "marketingConsent": false
  }
}
```


### 5. Soumission de la candidature
```
POST /api/v1/applications/{id}/submit?primaryMajorId=1&secondaryMajorId=2
```


### 6. Paiement des frais
```
POST /api/v1/payments/create-session
{
  "applicationId": 1,
  "amount": 15000,
  "currency": "XAF"
}
```


## 🔍 Processus de validation pour les AGENTS


### 1. Consultation des candidatures assignées
```
GET /api/v1/applications/assigned
```


### 2. Consultation d'une candidature spécifique
```
GET /api/v1/applications/{id}
```


### 3. Validation d'une étape
```
POST /api/v1/step-registrations/{stepId}/validate
{
  "status": "VALIDATED",
  "comment": "Informations conformes"
}
```


### 4. Rejet d'une étape
```
POST /api/v1/step-registrations/{stepId}/validate
{
  "status": "REJECTED",
  "comment": "Document illisible, merci de le re-télécharger"
}
```


### 5. Validation d'un document
```
POST /api/v1/documents/{id}/validate
{
  "status": "VALIDATED",
  "comment": "Document conforme"
}
```


### 6. Validation finale de la candidature
```
PATCH /api/v1/applications/{id}/validate
{
  "status": "APPROVED",
  "comment": "Candidature approuvée"
}
```


### 7. Rejet de la candidature
```
PATCH /api/v1/applications/{id}/validate
{
  "status": "REJECTED",
  "comment": "Documents incomplets"
}
```


## 🔧 Fonctions d'administration pour les ADMINS


### 1. Gestion des utilisateurs
```
# Création d'un agent
POST /api/v1/admin/users
{
  "username": "agent_smith",
  "email": "agent@example.com",
  "password": "SecurePassword123",
  "firstName": "Agent",
  "lastName": "Smith",
  "role": "AGENT"
}


# Liste des utilisateurs
GET /api/v1/admin/users


# Mise à jour d'un utilisateur
PUT /api/v1/admin/users/{id}
```


### 2. Attribution des agents
```
# Assigner un agent à une candidature
PATCH /api/v1/applications/{id}/assign-agent?agentId=2


# Réassigner un agent
PATCH /api/v1/applications/{id}/reassign-agent?newAgentId=3
```


### 3. Gestion des sessions
```
# Création d'une session
POST /api/v1/sessions
{
  "name": "Session 2025",
  "year": "2025",
  "startDate": "2025-01-01",
  "endDate": "2025-12-31",
  "registrationFee": 15000
}


# Liste des sessions
GET /api/v1/sessions
```


### 4. Statistiques et rapports
```
# Statistiques générales
GET /api/v1/statistics


# Export des candidatures
GET /api/v1/export/applications?format=excel&sessionId=1
```


### 5. Actions d'urgence
```
# Forcer la soumission d'une candidature
POST /api/v1/applications/force-submit/{id}?primaryMajorId=1


# Remettre une candidature en cours
POST /api/v1/applications/revert/{userId}


# Réinitialiser toutes les étapes
POST /api/v1/applications/reset-steps/{userId}
```


## 📊 Suivi et monitoring


### 1. Audit des actions
```
GET /api/v1/audit-logs?userId=1&actionType=VALIDATE&startDate=2025-01-01
```


### 2. Historique des emails
```
GET /api/v1/email-history?userId=1&status=SENT
```


### 3. Suivi des paiements
```
GET /api/v1/payments/application/{applicationId}
```


## 🔔 Notifications et communications


### 1. Chat en temps réel
- **WebSocket** : `/ws` pour la communication temps réel
- **Envoi de message** : Via l'interface WebSocket
- **Réception** : Écoute des événements WebSocket


### 2. Notifications email automatiques
- **Création de compte** : Email de bienvenue
- **Validation d'étape** : Notification au candidat
- **Rejet** : Email avec raison du rejet
- **Soumission** : Confirmation de soumission
- **Décision finale** : Notification d'approbation/rejet
- **Paiement** : Confirmation de paiement


## 🚨 Gestion des erreurs courantes


### 1. Erreurs de validation
```json
{
  "status": 400,
  "message": "Validation failed",
  "details": "L'étape précédente doit être validée"
}
```


### 2. Erreurs d'autorisation
```json
{
  "status": 403,
  "message": "Access denied",
  "details": "Vous n'avez pas les permissions pour cette action"
}
```


### 3. Erreurs de ressource non trouvée
```json
{
  "status": 404,
  "message": "Resource not found",
  "details": "Candidature non trouvée"
}
```


## 📱 Bonnes pratiques


### Pour les CANDIDATS
1. **Complétez toutes les étapes** avant de soumettre
2. **Uploadez des documents lisibles** et de bonne qualité
3. **Vérifiez vos informations** avant validation
4. **Suivez les notifications** par email
5. **Contactez un agent** via le chat en cas de problème


### Pour les AGENTS
1. **Vérifiez minutieusement** chaque document
2. **Laissez des commentaires clairs** en cas de rejet
3. **Traitez les candidatures** dans les délais
4. **Utilisez le chat** pour communiquer avec les candidats
5. **Documentez vos décisions** dans les commentaires


### Pour les ADMINS
1. **Assignez équitablement** les candidatures aux agents
2. **Surveillez les statistiques** régulièrement
3. **Gérez les utilisateurs** avec précaution
4. **Sauvegardez régulièrement** les données
5. **Consultez les logs d'audit** pour le suivi


## 🔐 Sécurité et confidentialité


### Authentification
- **Mots de passe forts** obligatoires
- **Tokens JWT** avec expiration
- **Refresh tokens** pour la continuité de session


### Autorisation
- **Contrôle d'accès** basé sur les rôles
- **Séparation des responsabilités** (maker-checker)
- **Audit complet** de toutes les actions


### Protection des données
- **Chiffrement** des données sensibles
- **Stockage sécurisé** des documents
- **Conformité RGPD** pour les données personnelles


Ce guide couvre l'utilisation complète du système pour tous les rôles. Pour plus de détails techniques, consultez la documentation API Swagger disponible à `/swagger-ui.html`.