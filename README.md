# Donner

Plateforme de dons d'objets (TP Web Serveur, M2).

## Lancer

```sh
./run.sh run    # http://localhost:2221
./run.sh test
./run.sh build
```

Base H2 embarquée en développement (`./data/donner`), console sur `/h2-console`.

## Routes

| URL | Méthodes | Description |
|---|---|---|
| `/annonces` | GET | Liste des annonces, filtres `q`, `zone`, `etat`, `motCle` |
| `/annonces/{id}` | GET | Détail d'une annonce |
| `/annonces/nouvelle` | GET | Formulaire de dépôt (connecté) |
| `/annonces` | POST | Création d'une annonce (connecté) |
| `/annonces/{id}/modifier` | GET | Formulaire de modification (propriétaire) |
| `/annonces/{id}` | POST | Modification (propriétaire) |
| `/annonces/{id}/supprimer` | POST | Suppression (propriétaire) |
| `/annonces/{id}/favoris` | POST | Ajout aux favoris (connecté) |
| `/annonces/{id}/favoris/supprimer` | POST | Retrait des favoris (connecté) |
| `/recherches` | POST | Sauvegarde de la recherche courante (connecté) |
| `/recherches/{id}/notifications` | POST | Active/désactive les notifications (`actif`, propriétaire) |
| `/recherches/{id}/supprimer` | POST | Suppression d'une recherche (propriétaire) |
| `/mon-espace` | GET | Mes annonces, favoris et recherches (connecté) |
| `/inscription` | GET, POST | Création de compte |
| `/login`, `/logout` | GET, POST | Connexion / déconnexion |

## API REST (HAL)

Authentification HTTP Basic (e-mail + mot de passe). Sans identifiants : 401, sur la ressource d'un autre : 403.

| URL | Méthodes | Description |
|---|---|---|
| `/api/annonces` | GET, POST | Liste (filtres `q`, `zone`, `etat`, `motCle`, public) / création |
| `/api/annonces/{id}` | GET, PUT, DELETE | Détail (public) / modification et suppression (propriétaire) |
| `/api/personnes` | GET, POST | Liste / inscription (`{"name", "email", "password"}`, public) |
| `/api/personnes/{id}` | GET | Détail d'une personne |
| `/api/personnes/{id}/favoris` | GET | Favoris de la personne (elle seule) |
| `/api/personnes/{id}/favoris/{annonceId}` | POST, DELETE | Ajout / retrait d'un favori |
| `/api/personnes/{id}/recherches` | GET, POST | Recherches sauvegardées (`{"query", "area", "state", "keyword"}`) |
| `/api/recherches/{id}` | GET, PUT, DELETE | Détail / modification / suppression (propriétaire) |
| `/api/recherches/{id}/notifications` | PATCH | `{"notifications": false}` |

À la création d'une annonce, les recherches sauvegardées correspondantes (notifications actives, hors propriétaire) sont notifiées ; la notification est simulée dans les logs.

Exemple :

```sh
curl -u moi@example.fr:motdepasse -H 'Content-Type: application/json' \
  -d '{"title":"Lampe","state":"BON","area":"Rouen","deliveryMode":"ENVOI","keywords":"déco, lumière"}' \
  http://localhost:2221/api/annonces
```
