# SudoCoco

Un sudoku Android tout doux, en français : 5 niveaux (Facile → Impossible), indices qui expliquent le raisonnement, notes, classement, 3 thèmes, mode sans chrono. 100 % hors ligne, sans compte, sans publicité, sans autorisation.

- Kotlin + Jetpack Compose (Material 3), minSdk 26, targetSdk 36
- Les grilles sont générées sur l'appareil (`Engine.kt`), avec solution unique
- Données (scores, partie en cours, réglages) : SharedPreferences, en local

## Construire

```
./gradlew testDebugUnitTest assembleDebug     # tests + APK de debug
./gradlew bundleRelease                       # AAB pour le Play Store
```

Le bundle de release est signé si `keystore.properties` existe (`storeFile`, `storePassword`, `keyAlias`, `keyPassword` ; ignoré par git) ; sinon il reste non signé.

## Play Store

Textes, visuels et réponses aux questionnaires : [`store/`](store/PLAY_CONSOLE.md). [Politique de confidentialité](PRIVACY.md).

## Licences

Police Fredoka : [SIL OFL 1.1](design/fonts/Fredoka-OFL.txt). Le code n'est pas sous licence libre : tous droits réservés, sauf mention contraire.
