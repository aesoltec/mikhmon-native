# Matrice de parité Mikhmon PHP → Mikhmon Native

Référence : `Mikhmon v7135` (Mikhmon 3.20). Statuts : **Porté** (fonction présente et compilée), **Partiel** (écran/action de base), **À porter**, **N/A** (absent de la source ou sans objet sur Android).

| Module | Source PHP | Écran / composant Android | Statut |
|---|---|---|---|
| Login admin Mikhmon | `admin.php`, `include/login.php` | `AdminLoginScreen` | Porté |
| Mot de passe admin | `settings/sessions.php` | `SettingsScreen` (hash salé) | Porté |
| Déconnexion auto (inactivité) | `js/mikhmon.js` | `IdleTimeoutEffect` | Porté |
| Profils routeurs (CRUD) | `settings/settings.php`, `include/config.php` | `RouterListScreen`, `RouterEditScreen`, `RouterProfileRepository` | Porté |
| Secrets au repos | `encrypt()/decrypt()` base64 | `SecureStore` (Keystore AES/GCM) | Porté (plus sûr) |
| Connexion API TCP | `lib/routeros_api.class.php` | `RouterOsClient` | Porté |
| Connexion API TLS | classe PHP (jamais activée) | `RouterOsClient` (8729, certificat validé) | Porté |
| Login RouterOS v6/v7 | `/login` | `RouterOsClient.connect` | Porté |
| Dashboard ressources/identité | `dashboard/home.php` | `DashboardScreen` | Porté |
| Dashboard journal + live report | `dashboard/aload.php`, `report/livereport.php` | `DashboardScreen` (journal auto-rafraîchi, revenu live jour/mois) | Porté |
| Redémarrage / extinction | `process/reboot.php`, `shutdown.php` | `DashboardScreen` | Porté |
| Utilisateurs Hotspot (liste, filtres) | `hotspot/users.php` | `HotspotUsersScreen` | Porté |
| Ajout utilisateur | `hotspot/adduser.php` | `HotspotUsersScreen` (formulaire) | Porté |
| Édition utilisateur | `hotspot/userbyname.php` | `HotspotUsersScreen` (formulaire) | Porté |
| Activer/désactiver | `process/enable|disablehotspotuser.php` | `HotspotUsersViewModel` | Porté |
| Suppression + nettoyage | `process/removehotspotuser.php` | `HotspotUsersViewModel` | Porté |
| Reset utilisateur | `process/resethotspotuser.php` | `HotspotUsersViewModel` | Porté |
| Suppression expirés / par lot | `process/removeexpiredhotspotuser.php`, `removehotspotuserbycomment.php` | `HotspotUsersViewModel` | Porté |
| Export utilisateurs | `hotspot/exportusers.php` | `HotspotUsersScreen` (partage script/CSV) | Porté |
| Génération utilisateurs | `hotspot/generateuser.php` | `VouchersScreen` | Porté |
| Grille des bons par profil | `hotspot/userbyprofile.php` | `VoucherProfilesScreen` (compteurs, ouvrir, générer) | Porté (responsive) |
| Impression vouchers | `voucher/print.php`, `template*.php` | `VoucherPrintAdapter` (PDF) | Porté (rendu natif) |
| Éditeur de templates | `settings/vouchereditor.php` | `VoucherEditorScreen` (configuration contrôlée + aperçu) | Porté (adapté, sans exécution de PHP) |
| Quick Print | `hotspot/quickprint.php`, `quickuser.php`, `listquickprint.php` | `QuickPrintScreen` | Porté |
| Profils utilisateurs (liste) | `hotspot/userprofile.php` | `ProfilesScreen` | Porté |
| Profils utilisateurs (CRUD + on-login) | `hotspot/adduserprofile.php`, `userprofilebyname.php` | `ProfilesScreen`, `HotspotProfilesViewModel` | Porté |
| Scheduler de surveillance | `system/scheduler.php`, `process/pscheduler.php` | `SchedulerScreen`, `HotspotProfilesViewModel` | Porté |
| Sessions actives | `hotspot/hotspotactive.php` | `ActiveScreen` | Porté |
| Hôtes | `hotspot/hosts.php` | `HostsScreen` (filtres A/P) | Porté |
| Cookies | `hotspot/cookies.php` | `CookiesScreen` | Porté |
| Bindings IP | `hotspot/ipbinding.php`, `process/pipbinding.php` | `BindingsScreen` | Porté |
| Journal hotspot | `hotspot/log.php` | `LogScreen` | Porté |
| Baux DHCP | `dhcp/dhcpleases.php` | `DhcpLeasesScreen` | Porté |
| Monitor trafic | `traffic/trafficmonitor.php`, `traffic.php` | `TrafficScreen` | Porté |
| Rapport de ventes | `report/selling.php` | `ReportsScreen` | Porté (liste, filtres, total, suppression) |
| Impression du rapport | `report/print.php` | `TablePrintAdapter` (PDF Android) | Porté |
| Rapport résumé | `report/resumereport.php` | `ReportsScreen` (onglet Résumé, barres par jour) | Porté |
| Journal utilisateur | `report/userlog.php` | `ReportsScreen` (mode journal) | Porté |
| Statut public du voucher | `status/index.php`, `status.php` | `VouchersScreen` (vérification d'état + repli scheduler) | Partiel (accès public autonome absent) |
| Ping / test TCP | `status/ping-test.php` | `RouterEditScreen` (test API) | Porté (test API) |
| Langues (6) | `lang/*.php` | `res/raw/lang_*.json`, `LangRepository` | Porté |
| Thèmes (5) | `css/mikhmon-ui.*.css` | `Theme.kt` | Porté |
| Logo / ressources graphiques | `img/`, `font/` | `drawable/`, `font/lato_regular.ttf`, `LogoRepository` | Porté |
| Upload de logo | `settings/uplogo.php` | `SettingsScreen` (sélecteur d'image + stockage privé) | Porté |
| Pages PPP | dossier `ppp/` | — | N/A (absent de v7135) |

## Parité visuelle

Dashboard : panneaux système et tuiles Hotspot repris de `dashboard/home.php`, avec disposition adaptée au téléphone. Les sections communes utilisent les couleurs d'en-tête des cinq thèmes CSS. Navigation et autres écrans : comparaison visuelle détaillée et validation sur appareil encore nécessaires.

## Écart de sécurité assumé

Le PHP stocke les mots de passe de façon réversible et expose des actions destructrices en GET sans jeton. Le portage utilise : secrets chiffrés par le Keystore, mot de passe admin hashé salé, confirmations explicites pour les actions destructrices, et validation/échappement des valeurs envoyées à l'API.

## Écart de comportement documenté

Le statut d'expiration natif d'un voucher compare `bytes-in + bytes-out` à `limit-bytes-total` (quota réel RouterOS), alors que le PHP ne compare que `bytes-out`. Cette correction est volontaire et consignée dans `MISSION.MD`.

Revue navigation et présentation du 2026-12-24 : voir docs/visual-review-2026-12-24.md. Les menus imbriqués et le graphique de trafic sont présents. La parité visuelle sur appareil et les opérations réelles RouterOS restent à valider.

Utilisateurs : filtres combinables profil, commentaire, expiration et recherche. Regroupement par profil ou commentaire, impression standard/QR/petit et export de la sélection. Voir HotspotUsersScreen.

Complément visuel : tri des colonnes sur les cartes mobiles, commentaire cliquable et barre d'impression. Le générateur dispose des actions de la capture PHP. Les impressions utilisent le dernier lot généré.
