# Mise en ligne sur Google Play — réponses et étapes

Ce que je ne peux pas faire à votre place : créer le compte développeur, remplir la Play Console et envoyer le bundle.
Tout ce qu'il faut y recopier est ici.

## 1. Avant de commencer
- **Compte développeur Google Play** : 25 $ (une fois). Un compte *personnel* créé depuis novembre 2023 doit d'abord faire un **test fermé avec au moins 12 testeurs pendant 14 jours** avant de pouvoir publier en production. Un compte *organisation* en est dispensé.
- **Identifiant de l'appli** : `io.github.ez3ki33l.sudococo` — **définitif** dès le premier envoi.
- **Bundle à envoyer** : `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`. Signé avec la clé d'envoi `~/.sudococo/upload.jks` (mots de passe dans `keystore.properties`, ignoré par git). **Sauvegardez ces deux fichiers ailleurs** : sans la clé, impossible de publier des mises à jour sans passer par le support Google.
- Activez **Play App Signing** (proposé par défaut au premier envoi).
- **Version** : `versionCode` à incrémenter à chaque envoi (`app/build.gradle.kts`).

## 2. Fiche du Store
Textes : `store/listing-fr.md`. Visuels : `store/icon-512.png`, `store/feature-graphic-1024x500.png`, `store/screenshots/phone/`.

## 3. Mentions obligatoires
| Où | Quoi |
|---|---|
| Contenu de l'appli › Politique de confidentialité | `https://github.com/EZ3ki33l/SuCoCo/blob/Main/PRIVACY.md` |
| Fiche › Coordonnées | E-mail de contact (public) — à saisir vous-même ; site web facultatif : `https://github.com/EZ3ki33l/SuCoCo` |
| Compte › Statut de professionnel (DSA, UE) | Déclarez si vous agissez en tant que professionnel ou non. Une appli gratuite sans revenu → « non-professionnel » ; sinon votre adresse sera affichée publiquement. |
| Licences | Police Fredoka : SIL OFL 1.1 (`design/fonts/Fredoka-OFL.txt`) ; Jetpack Compose/AndroidX : Apache 2.0. Ni l'une ni l'autre n'impose d'écran de mentions dans l'appli. |

## 4. Questionnaires (Contenu de l'appli)
- **Accès à l'appli** : tout est accessible sans identifiant.
- **Publicités** : l'appli ne contient pas de publicités.
- **Classification du contenu (IARC)** : catégorie « Jeu » ; violence, sexe, langage grossier, drogue, jeux d'argent, contenu généré par les utilisateurs, partage de position, achats : **non** à tout → PEGI 3 / Tous publics.
- **Public cible** : tranche « 13 ans et plus » (évite les obligations du programme « Famille »).
- **Sécurité des données** : *L'appli collecte-t-elle ou partage-t-elle des données utilisateur ?* → **Non**. (Aucune donnée n'est envoyée : pas d'autorisation Internet.) Chiffrement en transit / suppression : sans objet.
- **Appli d'actualités / santé / finance / gouvernement** : non.
- **ID de publicité** : l'appli ne l'utilise pas.
- **Tarif** : gratuit, sans achat intégré.

## 5. À savoir avant de publier : l'image de vos proches
L'appli affiche le portrait de Coco (icône, accueil) et des personnages caricaturés de plusieurs personnes (écran de victoire). Publier ces images sur le Store les rend publiques : vérifiez que chaque personne représentée est d'accord pour une diffusion publique, ou remplacez-les par des illustrations libres de droits.
