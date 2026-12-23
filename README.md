# Mikhmon Native

Application Android native en Kotlin / Jetpack Compose qui remplace l'interface PHP de Mikhmon pour administrer les routeurs MikroTik en Hotspot. Aucun serveur PHP ni serveur web local n'est nécessaire : l'application parle directement à RouterOS via l'API binaire.

La référence fonctionnelle est `../Mikhmon v7135` (Mikhmon 3.20). Les documents de parité extraits du PHP sont dans `docs/` :

- `docs/php-page-inventory.md` : inventaire page par page, formulaires, actions, workflows.
- `docs/routeros-commands.md` : toutes les commandes RouterOS utilisées par la source PHP.
- `docs/php-config-and-ui.md` : configuration, sessions, login admin, langues, thèmes, templates de vouchers, scheduler.

## Architecture

```
app/src/main/java/com/aesoltec/mikhmon/
  MainActivity.kt / MikhmonApplication.kt     point d'entrée, conteneur de dépendances
  core/
    routeros/   RouterOsClient (API binaire TCP/TLS, login v6/v7, traps), RouterOsException
    security/   SecureStore (AES/GCM + Keystore Android pour les secrets)
    util/       formats RouterOS (durées, octets, prix), générateurs de codes voucher
    print/      rendu PDF et impression Android des vouchers (PrintManager), QR codes
  data/
    PreferencesRepository.kt                  langue, thème, accès admin, idle timeout
    RouterProfileRepository.kt                profils routeurs chiffrés
    model/                                    RouterProfile, Voucher
  domain/
    RouterSessionManager.kt                   session socket unique, commandes sérialisées
  ui/
    AppViewModel, MainShell, navigation, thèmes (5), i18n (6 langues)
    screens/    login, routeurs, dashboard, hotspot, dhcp, scheduler, trafic,
                rapports, vouchers, paramètres
```

## Fonctions portées

- Accès administrateur Mikhmon (compte par défaut `mikhmon` / `1234`, mot de passe hashé salé), déconnexion automatique après inactivité.
- Gestion de plusieurs profils routeurs : hôte, port, API ou API-SSL, certificat, identifiants, hotspot, DNS, devise, interface, idle timeout, rapport live. Secrets chiffrés par le Keystore Android.
- Connexion RouterOS TCP/8728 et TLS/8729, validation du certificat par défaut, login moderne et ancien (défi MD5).
- Dashboard : identité, ressources, horloge, compteurs hotspot, redémarrage/extinction avec confirmation.
- Hotspot : utilisateurs (liste, recherche, filtres profil/commentaire/expirés, création, édition, activation, suppression, reset, export script/CSV), profils (CRUD, script on-login d'expiration/prix/validité/verrouillage, scheduler de surveillance), sessions actives, hôtes, cookies, bindings IP (avec nettoyage associé), journal.
- Baux DHCP, scheduler système, monitor de trafic par interface.
- Rapports de ventes (lecture des scripts RouterOS, filtres jour/mois, total, suppression) et journal utilisateur.
- Vouchers : génération en lot (modes `up`/`vc`, longueur, préfixe, jeux de caractères, limites), impression PDF Standard/Small/Thermal avec QR code.
- 6 langues (`en, es, fr, id, tl, tr`) converties des fichiers PHP et 5 thèmes Mikhmon (`dark, light, blue, green, pink`).

## Build

Ouvrir le dossier dans Android Studio (plugin Android/Kotlin) ou compiler en ligne de commande :

```
gradlew.bat :app:assembleDebug
```

L'APK de debug est produit dans `app/build/outputs/apk/debug/`. Une copie de l'APK compilé est publiée dans `dist/mikhmon-native-debug.apk`. `local.properties` doit pointer vers le SDK Android (`sdk.dir=...`).

## Limites connues

- Aucune validation sur un vrai routeur MikroTik n'a encore été effectuée.
- Quick Print, éditeur de templates de vouchers, upload de logo et réinitialisation de mot de passe via routeur restent à porter.
- Les scripts RouterOS embarqués (`on-login`, moniteur d'expiration) sont portés littéralement mais doivent être testés sur plusieurs versions de RouterOS.
