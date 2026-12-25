# Citizen Nutrition

Alimentation réaliste pour le serveur Citizen — NeoForge 21.1.215 / Minecraft 1.21.1 / Java 21.

## Les trois jauges (0 à 100 %)

| Jauge | Se remplit avec | Se vide (par défaut) |
|---|---|---|
| **Protéines** | viande, poulet, poisson, œufs, lait | ~1 h 15 de jeu |
| **Nutriments** | fruits (beaucoup), légumes (un peu), jus | ~1 h 40 de jeu |
| **Hydratation** | fiole d'eau, jus, bière et toute boisson des autres mods | ~50 min de jeu, plus vite en courant, au chaud, dans le Nether |

Les plats complets (burger, ragoût, soupe, sauté…) donnent un peu de tout.
Les plats de la taverne (Citizen Nourriture) ont leurs propres valeurs.

## Gourdes et eau croupie

- **Gourde vide** : fabriquée uniquement par la **Taverne** et la **Menuiserie** (ficelle + 3 cuirs). Les OP peuvent toujours la fabriquer.
- Clic droit sur une source d'eau : elle se remplit d'**eau croupie** (5 gorgées, la barre d'usure montre ce qu'il reste).
- L'eau croupie hydrate mais donne **1 chance sur 3 d'avoir la nausée**. Les fioles d'eau de Minecraft aussi.
- Pose la gourde sur un **feu de camp** (normal ou des âmes) : 30 secondes plus tard elle ressort en **eau pure**, avec le même nombre de gorgées.
- Une gourde vide redevient réutilisable.

## Faim de Minecraft remplacée

La barre de faim de Minecraft ne sert plus : seules les trois jauges comptent.
Quand le joueur est bien nourri et hydraté, sa vie remonte doucement. En carence ou assoiffé, elle ne remonte plus.
(`remplacerFaimMinecraft: false` dans la config pour revenir à la faim normale.)

## Conséquences

- **Carence** (protéines ou nutriments sous 20 %) : toutes les 2 minutes, 1 chance sur 2 d'avoir la **nausée** pendant 12 s. Sous 5 %, la nausée arrive à chaque fois.
- **Soif** (hydratation à 0 %) : le joueur perd **1 cœur toutes les 10 minutes** jusqu'à ce qu'il boive.
- À la mort, les jauges repartent à 70 %.
- Pas de baisse en créatif / spectateur, pas de dégâts en paisible.

## Affichage

- **PC (avec le mod)** : petit cadre à côté de la jauge de poids (Citizen Réalisme) avec les trois jauges (elles clignotent quand elles sont basses), et ce qu'apporte chaque aliment dans son infobulle.
- **Console / sans le mod** : rappel dans la barre d'action quand une jauge est basse, gains affichés après chaque repas, et `/nutrition` pour voir ses jauges.

## Commandes

| Commande | Qui | Effet |
|---|---|---|
| `/nutrition` | tous | voir ses jauges |
| `/cnutrition voir <joueur>` | OP 2 | voir les jauges d'un joueur |
| `/cnutrition remplir <joueur>` | OP 2 | tout remettre à 100 % |
| `/cnutrition set <joueur> <proteines\|nutriments\|hydratation> <0-100>` | OP 2 | régler une jauge |
| `/cnutrition item` | OP 2 | ce qu'apporte l'objet tenu en main |
| `/cnutrition reload` | OP 2 | recharger la config |

## Configuration

Fichier `config/citizennutrition.json` (créé au premier lancement, modifiable par FTP puis `/cnutrition reload`).

- Vitesse de baisse, seuils, chance et durée de nausée, cœurs perdus et intervalle (`minutesEntreDegatsSoif`).
- `carencePerdCoeurs` : mettre `true` pour qu'une carence fasse aussi perdre des cœurs.
- `soifPeutTuer` : mettre `false` pour que la soif s'arrête à un demi-cœur.
- `aliments` : valeurs fixes pour un objet précis, par exemple pour une bière d'un mod de taverne :

```json
"monmod:biere_blonde": { "proteines": 0, "nutriments": 0, "hydratation": 20 }
```

Sans valeur fixe, le mod reconnaît les boissons automatiquement (tout ce qui se boit hydrate) et classe les aliments grâce aux tags communs des mods et aux mots de leur identifiant (`motsViande`, `motsFruit`, `motsAlcool`…, modifiables).

## Compilation

GitHub Actions compile le `.jar` à chaque push et le publie dans les Releases.
