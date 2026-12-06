# LivreoAty API

API REST Spring Boot de [LivreoAty](https://github.com/Ammi-dev-sudo/LivreoAty), plateforme de gestion et de suivi des livraisons.

## Stack

- Java 21, Spring Boot 4.1
- Spring Web MVC, Spring Security (HTTP Basic), Spring Data JPA
- H2 en mémoire pour le profil `demo`, MySQL en local
- Maven

## Lancer en local

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

L'API écoute sur `http://localhost:8082`. Le profil `demo` utilise une base H2 isolée et charge automatiquement 180 commandes, 14 livreurs, des incidents et des événements de suivi.

Comptes de démonstration :

| Rôle | Identifiant | Mot de passe |
| --- | --- | --- |
| Administrateur | `admin` | `admin` |
| Manager | `manager` | `manager` |
| Opérateur | `operator` | `operator` |
| Client | `client1` | `client1` |
| Entreprise | `entreprise1` | `entreprise1` |
| Livreur | `livreur` | `livreur` |

## Déploiement Render

Le `Dockerfile` et le fichier `render.yaml` sont prêts. Le service gratuit utilise le profil `demo` et le port fourni par Render via la variable `PORT`.

L'application Angular autorisée en CORS est `https://*.vercel.app` (ainsi que `localhost` en développement).

## Configuration

Les variables suivantes sont optionnelles hors profil `demo` :

- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` : connexion MySQL
- `PORT` : port HTTP (défaut `8082`)
