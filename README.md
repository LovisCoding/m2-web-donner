# Donner

Plateforme de dons d'objets (TP Web Serveur, M2).

## Lancer

```sh
./run.sh run    # http://localhost:2221
./run.sh test
./run.sh build
```

Base H2 embarquée en développement (`./data/donner`), console sur `/h2-console`.

### Docker

```sh
docker compose up -d --build         # http://localhost:2221
PORT=8080 docker compose up -d       # autre port hôte
docker compose down                  # (-v pour effacer la base)
```

La base H2 est conservée dans le volume `donner-data`.

Au premier démarrage avec une base vide, les données de démo sont créées : 8 comptes (`camille@example.fr`, `yanis@example.fr`, `lea@example.fr`... avec comme mot de passe `password`) et 10 annonces. `DEMO_DATA=false` les désactive.

## Routes

| URL | Méthodes | Description |
|---|---|---|
| `/annonces` | GET | Liste des annonces, filtres `q`, `zone`, `etat`, `motCle`, pagination `page`, `size`, tri `sort` (`date`, `titre`, `zone`) |
| `/annonces/{id}` | GET | Détail d'une annonce |
| `/annonces/nouvelle` | GET | Formulaire de dépôt (connecté) |
| `/annonces` | POST | Création d'une annonce (connecté) |
| `/annonces/{id}/modifier` | GET | Formulaire de modification (propriétaire) |
| `/annonces/{id}` | POST | Modification (propriétaire) |
| `/annonces/{id}/supprimer` | POST | Suppression (propriétaire) |
| `/annonces/{id}/favoris` | POST | Ajout aux favoris (connecté) |
| `/annonces/{id}/favoris/supprimer` | POST | Retrait des favoris (connecté) |
| `/annonces/{id}/messages` | POST | Message au donateur (`contenu`, connecté) |
| `/recherches` | POST | Sauvegarde de la recherche courante (connecté) |
| `/recherches/{id}/notifications` | POST | Active/désactive les notifications (`actif`, propriétaire) |
| `/recherches/{id}/supprimer` | POST | Suppression d'une recherche (propriétaire) |
| `/lots` | POST | Création d'un lot (`nom`, connecté) |
| `/lots/{id}/supprimer` | POST | Suppression d'un lot (propriétaire) |
| `/lots/{id}/annonces` | POST | Ajout d'une de ses annonces au lot (`annonceId`, propriétaire) |
| `/lots/{id}/annonces/{annonceId}/supprimer` | POST | Retrait d'une annonce du lot (propriétaire) |
| `/mon-espace` | GET | Mes annonces et favoris (paginés : `pageAnnonces`, `pageFavoris`), recherches et lots (connecté) |
| `/messages` | GET | Boîte de réception, une ligne par conversation (connecté) |
| `/messages/{personId}` | GET, POST | Fil de conversation / réponse (`contenu`, connecté) |
| `/inscription` | GET, POST | Création de compte |
| `/login`, `/logout` | GET, POST | Connexion / déconnexion |

## API REST (HAL)

Authentification HTTP Basic (e-mail + mot de passe). Sans identifiants : 401, sur la ressource d'un autre : 403.

| URL | Méthodes | Description |
|---|---|---|
| `/api/annonces` | GET, POST | Liste paginée (mêmes paramètres que `/annonces`, liens `prev`/`next`, public) / création |
| `/api/annonces/{id}` | GET, PUT, DELETE | Détail (public) / modification et suppression (propriétaire) |
| `/api/personnes` | GET, POST | Liste / inscription (`{"name", "email", "password"}`, public) |
| `/api/personnes/{id}` | GET | Détail d'une personne |
| `/api/personnes/{id}/favoris` | GET | Favoris de la personne (elle seule) |
| `/api/personnes/{id}/favoris/{annonceId}` | POST, DELETE | Ajout / retrait d'un favori |
| `/api/personnes/{id}/recherches` | GET, POST | Recherches sauvegardées (`{"query", "area", "state", "keyword"}`) |
| `/api/recherches/{id}` | GET, PUT, DELETE | Détail / modification / suppression (propriétaire) |
| `/api/recherches/{id}/notifications` | PATCH | `{"notifications": false}` |
| `/api/personnes/{id}/lots` | GET, POST | Lots de la personne (`{"name"}`, elle seule) |
| `/api/lots/{id}` | GET, DELETE | Détail / suppression d'un lot (propriétaire) |
| `/api/lots/{lotId}/annonces/{annonceId}` | POST, DELETE | Ajout / retrait d'une annonce (même propriétaire, sinon 400) |
| `/api/personnes/{id}/messages` | GET | Messages envoyés et reçus (elle seule) |
| `/api/messages` | POST | Envoi (`{"recipientId", "listingId", "content"}`, `listingId` facultatif) |
| `/api/messages/{id}` | GET | Détail (expéditeur ou destinataire) |

## Négociation de contenu et cache

`/annonces`, `/annonces/{id}` et `/personnes/{id}/{favoris|recherches|lots|messages}` renvoient du HTML, ou du JSON/HAL si le header `Accept` demande `application/hal+json` ou `application/json`.

Toutes les réponses GET ont un `ETag` : un `If-None-Match` identique renvoie `304 Not Modified`. Les annonces sont envoyées avec `Cache-Control: max-age=30, public` et `Vary: Accept` (`private` pour une page HTML d'une personne connectée, qui contient ses boutons).

Supprimer une annonce garde les messages qui étaient liés.

À la création d'une annonce, les recherches sauvegardées correspondantes (notifications actives, hors propriétaire) sont notifiées ; la notification est simulée dans les logs.

Exemple :

```sh
curl -u moi@example.fr:motdepasse -H 'Content-Type: application/json' \
  -d '{"title":"Lampe","state":"BON","area":"Rouen","deliveryMode":"ENVOI","keywords":"déco, lumière"}' \
  http://localhost:2221/api/annonces
```
