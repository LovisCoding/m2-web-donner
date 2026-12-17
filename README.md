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
| `/annonces/nouvelle` | GET | Formulaire de dépôt |
| `/annonces` | POST | Création d'une annonce |
