# Inventaire fonctionnel des pages Mikhmon v7.13.5 (PHP)

Référence : `Mikhmon v7135`. Sert de matrice de parité pour le portage Android.

## 0. Conventions

- Route = paramètres d'URL menant à la page via `index.php` / `admin.php`.
- Toutes les listes sont chargées en entier (pas de pagination), défilement dans un conteneur `max-height: 75vh`.

## 1. Coquille applicative et routage

### 1.1 `index.php`
Point d'entrée de l'UI authentifiée : session, langue, thème, connexion API, puis inclusion de la page selon les paramètres.

Bootstrap : session obligatoire (sinon `admin.php?id=login`), `?session=<router>` obligatoire (sinon `admin.php?id=sessions`), connexion RouterOS, `/system/identity/print`.

Paramètres GET : `session, hotspot, hotspot-user, remove-user-active, remove-host, remove-cookie, remove-ip-binding, remove-hotspot-user(s), remove-user-profile, reset-hotspot-user, remove-hotspot-user-by-comment, remove-hotspot-user-expired, enable/disable-hotspot-user, enable/disable-ip-binding, user-profile, system, enable/disable/remove-scheduler, mac, addr, ppp, secret, ..., srv, profile, comment, server, report, remove-report, interface`.

Routes principales (premier match) :
| Condition | Page |
|---|---|
| `hotspot=logout` | `session_destroy()` + redirection login |
| URL finit par `?session…` ou `hotspot=dashboard` | `dashboard/home.php` |
| `hotspot=log` | `hotspot/log.php` |
| `report=userlog` | `report/userlog.php` |
| `hotspot=about` | `include/about.php` |
| `hotspot=add-user` / `hotspot-user=add` | `hotspot/adduser.php` |
| `hotspot=users&profile=all/<p>` | `hotspot/users.php` |
| `hotspot=users&comment=<c>` | `hotspot/users.php` |
| `hotspot=users-by-profile` | `hotspot/userbyprofile.php` |
| `hotspot=export-users` | `hotspot/exportusers.php` |
| `hotspot=quick-print` | `hotspot/quickprint.php` |
| `hotspot=list-quick-print` | `hotspot/listquickprint.php` |
| `hotspot-user=generate` | `hotspot/generateuser.php` |
| `hotspot-user=<id/name>` | `hotspot/userbyname.php` |
| `remove-hotspot-user(s)` | `process/removehotspotuser.php` |
| `remove-hotspot-user-by-comment` | `process/removehotspotuserbycomment.php` |
| `remove-hotspot-user-expired` | `process/removeexpiredhotspotuser.php` |
| `reset-hotspot-user` | `process/resethotspotuser.php` |
| `enable/disable-hotspot-user` | `process/enablehotspotuser.php` / `disablehotspotuser.php` |
| `hotspot=user-profiles` | `hotspot/userprofile.php` |
| `user-profile=add` | `hotspot/adduserprofile.php` |
| `user-profile=<id/name>` | `hotspot/userprofilebyname.php` |
| `remove-user-profile` | `process/removeuserprofile.php` |
| `hotspot=active` | `hotspot/hotspotactive.php` |
| `hotspot=dhcp-leases` | `dhcp/dhcpleases.php` |
| `interface=traffic-monitor` | `traffic/trafficmonitor.php` |
| `hotspot=hosts/hostp/hosta` | `hotspot/hosts.php` |
| `hotspot=cookies` | `hotspot/cookies.php` |
| `hotspot=ipbinding` | `hotspot/ipbinding.php` |
| `remove-cookie` / `remove-host` / `remove-user-active` | process correspondants |
| `remove-ip-binding`, `enable/disable-ip-binding` | `process/pipbinding.php` |
| `report=selling` | `report/selling.php` |
| `report=resume-report` | `report/resumereport.php` |
| `remove-report` | `process/removereport.php` |
| `system=scheduler` | `system/scheduler.php` |
| `remove/enable/disable-scheduler` | `process/pscheduler.php` |

### 1.2 `admin.php`
| Route | Comportement |
|---|---|
| `id=login` | formulaire de login admin (POST `user`, `pass`), session `mikhmon`, redirection `id=sessions` |
| `id=sessions` | liste des routeurs (`settings/sessions.php`) |
| `id=settings&session=<x>` | paramètres de session (`settings/settings.php`) |
| `id=connect&session=<x>` | test de connexion RouterOS puis redirection `?session=<x>` |
| `id=uplogo&session=<x>` | upload du logo |
| `id=reboot` / `id=shutdown` | process reboot/shutdown |
| `id=remove-session&session=<x>` | réécrit `include/config.php` pour supprimer la session |
| `id=about` / `id=logout` | à propos / déconnexion |
| `id=editor&session=<x>` | éditeur de vouchers |

### 1.3 `include/menu.php`
- Barre : marque, hamburger, titre page, logout, sélecteur de thème, sélecteur de langue, sélecteur de routeur, compte à rebours d'inactivité.
- Menu latéral (hotspot) : Dashboard ; Hotspot (utilisateurs liste/ajout/génération, profils liste/ajout, actifs, hôtes, bindings IP, cookies) ; Quick Print ; Vouchers ; Journal (log hotspot, journal utilisateur) ; Système (scheduler, reboot, shutdown) ; Baux DHCP ; Monitor trafic ; Rapport ; Paramètres (session, admin, logo, éditeur de template) ; À propos.

### 1.4 `js/mikhmon.js`
`loadpage/dellSelected` (AJAX), tri de tableaux, `RequiredV`, `defUserl`, `loader`, `notify`, `connect`, `stheme`, `printBT`, minuteur d'inactivité (logout automatique), fade-in.

### 1.5 Modèle de configuration
`$data[<session>]` : `1` IP[:port] (`!`), `2` utilisateur API (`@|@`), `3` mot de passe chiffré (`#|#`), `4` nom hotspot (`%`), `5` DNS (`^`), `6` devise (`&`), `7` auto-reload (`*`), `8` interface (`(`), `9` info login (`)`), `10` idle timeout (`=`), `11` live report (`@!@enable|disable`). `$data['mikhmon']` : admin (`<|<`, `>|>`).

## 2. Dashboard

- `dashboard/home.php` : `/system/clock/print`, `/system/resource/print`, `/system/routerboard/print`, compteurs utilisateurs/actifs. Trois encarts info, tuiles hotspot (actifs, utilisateurs, ajout, génération), graphique trafic Highcharts (20 points, poll 8 s via `traffic/traffic.php`), rapport live (`#r_4`, 65 432 ms), journal hotspot (`#r_3`, `aload.php`, `$areload` s).
- `dashboard/aload.php?load=sysresource|hotspot|logs` : fragments AJAX ; `logs` crée la règle `/system/logging/add action=disk prefix=-> topics=hotspot,info,debug` si absente puis affiche les 20 derniers `/log/print ?topics=hotspot,info,debug`.

## 3. Hotspot

### 3.1 `users.php`
- API : `/ip/hotspot/user/print` (all, `?profile`, `?comment`, `?limit-uptime=1s`), compteurs, profils.
- Colonnes : suppr/verrou · Server · Name · Print · Profile · MAC · Uptime · Bytes In · Bytes Out · Comment.
- En-tête : Ajouter, Générer, export Script/CSV ; filtres recherche, profil, commentaire ; bouton supprimer par commentaire ; bouton utilisateurs expirés.
- Ligne : supprimer (confirmation), verrouiller/déverrouiller, éditer, imprimer (QR/normal), filtre commentaire/expiré.

### 3.2 `adduser.php`
Formulaire : Server (all + serveurs), Name, Password (avec affichage), Profile, Time Limit, Data Limit (nombre + MB/GB), Comment, aperçu validité/prix.
Envoi `/ip/hotspot/user/add` (`server, name, password, profile, disabled=no, limit-uptime, limit-bytes-total, comment`), commentaire préfixé `vc-` si nom = mot de passe sinon `up-`, limites vides → `0`, données × unité, puis redirection vers l'utilisateur créé.

### 3.3 `generateuser.php`
Formulaire : Qty (1–560), Server, User Mode (`up`/`vc`), User Length (3–8), Prefix (6 max), Character (jeux lower/upper/upplow/num/mix…), Profile, Time Limit, Data Limit + unité, Comment, aperçu validité/prix/lock.
Séquence : lit `on-login` du profil (validité `[3]`, prix `[2]`, prix de vente `[4]`, lock `[6]`), écrit `voucher/temp.php` (métadonnées chiffrées), génère qty utilisateurs, `/ip/hotspot/user/add` pour chacun avec commentaire de lot `"<user>-<rand 100-999>-<m.d.y>-<comment>"`, redirige. Carte « Last Generate » alimentée depuis `temp.php`.

### 3.4 `userbyname.php` (édition)
Champs : Enabled, Server, Name, Password, Profile, MAC (affiché non posté), Uptime (désactivé), Bytes In/Out (désactivé), Time Limit, Data Limit + unité, Comment (+ comment2 si commentaire d'expiration), Price, Selling Price, Validity (désactivés).
Envoi `/ip/hotspot/user/set` (`.id, server, name, password, profile, disabled, limit-uptime, limit-bytes-total, comment`) avec logique de conservation du commentaire d'expiration.
Boutons : fermer, enregistrer, supprimer, imprimer, QR, reset (si expiré), partage WhatsApp, impression Bluetooth.

### 3.5 `userprofile.php`
Table : suppr · Name (édition + pastille verte/orange selon moniteur) · Shared Users · Rate Limit · Expired Mode (rem/ntf/remc/ntfc) · Validity · Price · Selling Price · Lock User. Lien utilisateurs par profil.

### 3.6 `adduserprofile.php` / `userprofilebyname.php`
Champs : Name, Address Pool, Shared Users, Rate limit [up/down], Expired Mode (None/rem/ntf/remc/ntfc), Validity, Grace period (lu mais non utilisé), Price, Selling Price, Lock User, Parent Queue.
Envoi `/ip/hotspot/user/profile/add|set` avec `on-login` généré (mode d'expiration, prix, validité, prix de vente, verrou MAC, enregistrement du rapport) puis création/mise à jour/suppression du scheduler « Monitor Profile <name> » (intervalle ~2 min, start aléatoire).

### 3.7 `hotspotactive.php`
`/ip/hotspot/active/print` (option `?server`), compteur. Colonnes : suppr · Server · User · Address · MAC · Uptime · Bytes In/Out · Time Left · Login By · Comment. Suppression sans confirmation → `remove-user-active`. Auto-refresh `$areload`.

### 3.8 `hosts.php`
`/ip/hotspot/host/print` (+ `?authorized=yes` / `?bypassed=yes`), compteur. Filtres All/A/P. Colonnes : suppr · flags · MAC · Address · To Address · Server · Comment. Suppression sans confirmation.

### 3.9 `cookies.php`
`/ip/hotspot/cookie/print`, compteur. Colonnes : suppr · User · MAC · Domain · Expires In. Suppression sans confirmation.

### 3.10 `ipbinding.php`
`/ip/hotspot/ip-binding/print`, compteur. Colonnes : suppr/verrou · flag P · Name · MAC · Address · To Address · Server. Suppression (confirmation) avec nettoyage file/scheduler/ARP/bail. Activer/désactiver sans confirmation.

### 3.11 `log.php`
`/log/print ?topics=hotspot,info,debug` inversé. Colonnes Time · Users (IP) · Messages. Rechargement manuel.

### 3.12 Quick Print
- `quickprint.php` : cartes des scripts `/system/script/print ?comment=QuickPrintMikhmon`.
- `listquickprint.php` : éditeur de package (Name, Server, User Mode, Length, Prefix, Character, Profile, Time Limit, Data Limit, Comment) stocké en script `Quick_Print_<name>` avec source séparée par `#`.
- `quickuser.php` : génère un utilisateur depuis un package et lance l'impression.

### 3.13 `exportusers.php`
`?export=script|csv` : commandes MikroTik ou CSV (Username, Password, Profile, Time Limit, Data Limit, Comment).

### 3.14 `userbyprofile.php`
Tuiles par profil (et « all ») avec compteur, liens Ouvrir/Générer.

## 4. DHCP (`dhcpleases.php`)

`/ip/dhcp-server/lease/print`, compteur. Colonnes : flag D/S · Address · MAC · Server · Active Address · Active MAC · Active Host Name · Status. Lecture seule, recherche et tri.

## 5. Trafic

- `trafficmonitor.php` : sélecteur d'interface (`/interface/print`), graphique Tx/Rx, poll 3 s de `traffic.php`.
- `traffic.php?iface=` : `/interface/monitor-traffic interface=<iface> once=` → JSON `[{name:Tx,data:[...]},{name:Rx,data:[...]}]`.

## 6. Rapports

- `selling.php` : source `/system/script/print` (`?source`, `?owner`, `?comment=mikhmon`). Filtres jour/mois/année/préfixe, boutons aide, CSV, tous, résumé, impression, suppression des données. Table Date · Time · User · Profile · Comment · Price ; total calculé en JS. Suppression des scripts du jour ou du mois.
- `print.php` : version imprimable, mêmes filtres (+ comment, range).
- `resumereport.php` : graphique de la synthèse du mois depuis la session (pas d'appel API).
- `userlog.php` : même source de scripts, colonnes Date · Time · User · Address · MAC · Validity, CSV, filtres période.
- `livereport.php` : revenu du jour et du mois depuis `/system/script/print ?owner=<MMYYYY>`.

## 7. Système

- `scheduler.php` : `/system/scheduler/print`, compteur. Colonnes : suppr/verrou · Name · Start Date · Start Time · Interval · Next Run · Run Count · Comment. Suppression (confirmation), activer/désactiver sans confirmation.
- `process/reboot.php` / `shutdown.php` : page de confirmation POST puis `/system/reboot` / `/system/shutdown`, destruction de session.

## 8. Statut

- `status/index.php` : page publique de vérification d'un voucher (nom → détails, expiration).
- `status/status.php` : fragment de recherche d'expiration (`/ip/hotspot/user/print ?name`, sinon `/sys/sch/print ?name`).
- `status/ping-test.php` : test `fsockopen(host, port, 5)`.

## 9. Endpoints process

| Fichier | Déclencheur | Actions API |
|---|---|---|
| `removehotspotuser.php` | `remove-hotspot-user(s)` | script remove + scheduler remove + user remove |
| `removehotspotuserbycomment.php` | `remove-hotspot-user-by-comment` | user print `?comment ?uptime=00:00:00` → remove |
| `removeexpiredhotspotuser.php` | `remove-hotspot-user-expired` | user print `?limit-uptime=1s` → remove |
| `resethotspotuser.php` | `reset-hotspot-user` | set `limit-uptime=0`, `comment=""` ; reset-counters ; scheduler remove |
| `enable/disablehotspotuser.php` | idem | set `disabled=no/yes` |
| `removeuserprofile.php` | `remove-user-profile` | scheduler remove + profile remove |
| `removeuseractive.php` | `remove-user-active` | cookie remove + active remove |
| `removehost.php` / `removecookie.php` | idem | host/cookie remove |
| `pipbinding.php` | `remove/enable/disable-ip-binding` | binding set/remove + file/scheduler/ARP/bail |
| `removepactive.php` | `remove-pactive` | `/ppp/active/remove` |
| `removereport.php` | `remove-report` | `/system/script/remove` |
| `pscheduler.php` | `remove/enable/disable-scheduler` | scheduler remove/set |
| `reboot.php` / `shutdown.php` | `admin.php?id=…` | `/system/reboot`, `/system/shutdown` |
| `getvalidprice.php` | AJAX | profil → validité/prix |

## 10. Vouchers

- `voucher/print.php?user=<vc|up>-<name>` ou `?id=<comment>` (+ `qr`, `small`) : imprime les vouchers (seulement `uptime=0s` pour un lot), logo, profil, limites, prix, validité, commentaire, QR `http://<dns>/login?username=…&password=…`, numéro. Template thermal pour un seul, small si `small`, sinon standard ; `window.print()` au chargement.
- `vpreview.php` : aperçu d'un voucher factice dans l'éditeur.
- `printbt.php` : reçu texte pour l'application Android Quick Printer (`intent://…#Intent;scheme=quickprinter;…`).
- `temp.php` / `variable.php` : métadonnées de génération et documentation des variables de template (`$logo, $hotspotname, $username, $password, $validity, $timelimit, $datalimit, $price, $profile, $comment, $dnsname, $qrcode, $num`).

## 11. Comportements transverses

- Recherche client `#filterTable`, tri par colonne, aucune pagination.
- Opérations de lot : génération, suppression par commentaire, suppression des expirés, impression par commentaire, export, suppression de rapports.
- Confirmations : suppression utilisateur/profil/binding/scheduler, suppression par commentaire/expirés. Sans confirmation : verrouillage, déconnexion active, hôte, cookie, scheduler, binding, reset. Reboot/shutdown via page dédiée.
- Auto-refresh : dashboard et actifs (`$areload`), trafic dashboard 8 s, monitor trafic 3 s, rapport live 65 432 ms.
- QR : QRious local pour les vouchers.
- Références mortes dans cette version : `hotspot/binding.php`, `process/makebinding.php`, dossier `ppp/`, `report/export.php`, `include/info.php`, `MikhmonRemoveReportSelected()`, `remSpace()` sur la page d'édition de profil.
- Chaque requête se reconnecte à l'API RouterOS ; pas de connexion persistante en PHP.
