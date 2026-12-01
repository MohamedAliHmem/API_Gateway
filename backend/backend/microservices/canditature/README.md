# Microservice Candidature (`canditature`)

Microservice Spring Boot (port `8085`, enregistré sous `CANDITATURE` dans Eureka) permettant à un candidat de postuler à une offre d'emploi en communiquant de manière synchrone avec `CANDIDAT` (`:8081`) et `JOB` (`:8082`) via **OpenFeign** et **Spring Cloud LoadBalancer**.

## Prérequis & Ordre de démarrage

1. Base de données MySQL (`candidature_db` créée automatiquement si absente, `job_db` pour `job`).
2. `eureka-server` (`http://localhost:8761`).
3. `candidat` (`:8081`, nom Eureka `CANDIDAT`) et `job` (`:8082`, nom Eureka `JOB`).
4. `canditature` (`:8085`, nom Eureka `CANDITATURE`).

## Clients OpenFeign

* `CandidatClient` (`@FeignClient(name = "CANDIDAT")`) : `GET /mic1/candidates/{id}`
* `JobClient` (`@FeignClient(name = "JOB")`) : `GET /api/jobs/{id}`

## Endpoints exposés (`/mic3/candidature`)

| Méthode | URL | Description |
| --- | --- | --- |
| `GET` | `/mic3/candidature/candidat/{id}` | Récupère un candidat via `CandidatClient` |
| `GET` | `/mic3/candidature/applications` | Liste des candidatures (filtres optionnels `candidateId`, `jobId`) |
| `GET` | `/mic3/candidature/applications/{id}` | Candidature enrichie avec le candidat et le job (2 appels Feign) |
| `POST` | `/mic3/candidature/applications` | Crée une candidature (règles 1 à 5) |
| `PUT` | `/mic3/candidature/applications/{id}` | Met à jour `motivation` et/ou `applicationDate` |
| `DELETE` | `/mic3/candidature/applications/{id}` | Supprime une candidature |

## Règles métier & Codes d'erreur

* `404 Not Found` : candidat, job (`FeignException.NotFound`) ou candidature introuvable.
* `409 Conflict` : offre fermée (`available = false`) ou candidature en doublon sur `(candidateId, jobId)`.
* `400 Bad Request` : `motivation` vide/absente ou `applicationDate` dans le futur.
* `502 Bad Gateway` : réponse JSON illisible (`DecodeException`).
* `503 Service Unavailable` : microservice distant arrêté ou absent d'Eureka (`RetryableException` / `FeignException`).
