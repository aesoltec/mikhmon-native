# Inventaire des commandes RouterOS utilisées par Mikhmon v7.13.5

Référence : `Mikhmon v7135` (PHP). Ce document sert de base de parité pour le portage Android.

## 0. Mécanique de l'API

| Aspect | Comportement source |
|---|---|
| Connexion | `stream_socket_client('ip:8728')`, timeout 3 s, 5 tentatives, 3 s d'attente |
| Login | `/login` avec `=name`, `=password` ; RouterOS < 6.43 : second `/login` `=response=00<md5(chr(0)+password+challenge)>` |
| Arguments | préfixe `?` → requête (`?key=value`), `~` → filtre, sinon propriété `=key=value` |
| `count-only` | propriété vide `=count-only=` |
| `.id` | `=.id=<id>` (propriété) ou `?.id=<id>` (requête) |
| Mode brut | `write(cmd,false)` puis `write(args)` puis `read()` |

Login de l'application Mikhmon : **local** (identifiants dans `include/config.php`, base64 + clé additive 128), pas un login RouterOS.

## 1. Login / identité / dashboard / système

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/login` | `=name`, `=password` | `lib/routeros_api.class.php` | authentification |
| `/system/identity/print` | — | `index.php` | identité du routeur |
| `/system/clock/print` | — | `dashboard/home.php`, `aload.php`, `report/selling.php`, `print.php` | horloge, fuseau |
| `/system/resource/print` | — | `dashboard/home.php`, `aload.php` | uptime, board, version, CPU, mémoire, disque |
| `/system/routerboard/print` | — | `dashboard/home.php`, `aload.php` | modèle |
| `/system/logging/print` | `?prefix=->` | `dashboard/aload.php` | règle log disque présente ? |
| `/system/logging/add` | `action=disk`, `prefix=->`, `topics=hotspot,info,debug` | `dashboard/aload.php` | créer la règle de log |
| `/log/print` | `?topics=hotspot,info,debug` | `dashboard/aload.php`, `hotspot/log.php` | journal hotspot |
| `/interface/print` | — | `dashboard/home.php`, `traffic/trafficmonitor.php` | interfaces |
| `/interface/monitor-traffic` | `interface=<name>`, `once=` | `traffic/traffic.php` | débit tx/rx |
| `/system/reboot` | — (brut) | `process/reboot.php` | redémarrer |
| `/system/shutdown` | — (brut) | `process/shutdown.php` | éteindre |

## 2. Utilisateurs Hotspot

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/hotspot/user/print` | — | `users.php`, `exportusers.php` | lister |
| `/ip/hotspot/user/print` | `count-only=` | plusieurs | compter |
| `/ip/hotspot/user/print` | `?profile=<p>` | `users.php` | filtrer par profil |
| `/ip/hotspot/user/print` | `?comment=<c>` | `users.php`, `exportusers.php` | filtrer par lot |
| `/ip/hotspot/user/print` | `?limit-uptime=1s` | `users.php`, `removeexpiredhotspotuser.php` | expirés |
| `/ip/hotspot/user/print` | `?name=<n>` / `?.id=<id>` | `userbyname.php`, `voucher/print.php`… | détail |
| `/ip/hotspot/user/print` | `?comment=<id>`, `?uptime=0s` | `voucher/print.php` | vouchers inutilisés |
| `/ip/hotspot/user/print` | `?comment=<c>`, `?uptime=00:00:00` | `removehotspotuserbycomment.php` | utilisateurs inutilisés d'un lot |
| `/ip/hotspot/user/add` | `server`, `name`, `password`, `profile`, `disabled=no`, `limit-uptime`, `limit-bytes-total`, `comment` | `adduser.php` | créer |
| `/ip/hotspot/user/add` | idem sans `disabled` | `generateuser.php`, `quickuser.php` | génération en lot |
| `/ip/hotspot/user/set` | `.id`, `disabled=yes/no` | `disablehotspotuser.php`, `enablehotspotuser.php` | activer/désactiver |
| `/ip/hotspot/user/set` | `.id`, `server`, `name`, `password`, `profile`, `disabled`, `limit-uptime`, `limit-bytes-total`, `comment` | `userbyname.php` | éditer |
| `/ip/hotspot/user/set` | `.id`, `limit-uptime=0`, `comment=""` | `resethotspotuser.php` | réinitialiser |
| `/ip/hotspot/user/reset-counters` | `.id` | `resethotspotuser.php` | compteurs à zéro |
| `/ip/hotspot/user/remove` | `.id` | `removeexpiredhotspotuser.php`, `removehotspotuserbycomment.php`, `removehotspotuser.php` | supprimer |

## 3. Profils utilisateurs Hotspot

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/hotspot/user/profile/print` | — / `?name=` / `?.id=` / `count-only=` | plusieurs | listes et détails |
| `/ip/hotspot/user/profile/add` | `name`, `address-pool`, `rate-limit`, `shared-users`, `status-autorefresh=1m`, `on-login`, `parent-queue` | `adduserprofile.php` | créer |
| `/ip/hotspot/user/profile/set` | idem + `.id` | `userprofilebyname.php` | éditer |
| `/ip/hotspot/user/profile/remove` | `.id` | `removeuserprofile.php` | supprimer (après nettoyage scheduler) |

## 4. Hotspot actifs

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/hotspot/active/print` | — / `?server=` / `count-only=` | `hotspotactive.php` | sessions |
| `/ip/hotspot/active/print` | `?.id=<id>` | `removeuseractive.php` | résoudre le nom |
| `/ip/hotspot/active/remove` | `.id` | `removeuseractive.php` | déconnecter |

## 5. Hôtes Hotspot

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/hotspot/host/print` | — / `count-only=` | `hosts.php` | lister |
| `/ip/hotspot/host/print` | `?bypassed=yes` / `?authorized=yes` | `hosts.php` | onglets |
| `/ip/hotspot/host/remove` | `.id` | `removehost.php` | supprimer |

## 6. Cookies Hotspot

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/hotspot/cookie/print` | — / `count-only=` | `cookies.php` | lister |
| `/ip/hotspot/cookie/print` | `?user=<user>` | `removeuseractive.php` | cookie de l'actif |
| `/ip/hotspot/cookie/remove` | `.id` | `removecookie.php`, `removeuseractive.php` | supprimer |

## 7. Bindings IP Hotspot

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/hotspot/ip-binding/print` | — / `count-only=` | `ipbinding.php` | lister |
| `/ip/hotspot/ip-binding/set` | `.id`, `disabled=no/yes` | `pipbinding.php` | activer/désactiver |
| `/ip/hotspot/ip-binding/remove` | `.id` | `pipbinding.php` | supprimer |

Chaîne de nettoyage après suppression (`process/pipbinding.php`) : `/queue/simple/print` `?name=<mac>` → `/queue/simple/remove` ; `/system/scheduler/print` `?name=<mac>` → remove ; `/ip/arp/print` `?address=<ip>` → remove ; `/ip/dhcp-server/lease/print` `?address=<ip>` → remove.

## 8. Serveurs Hotspot

`/ip/hotspot/print` (listes de serveurs dans les formulaires : `adduser.php`, `generateuser.php`, `listquickprint.php`, `userbyname.php`).

## 9. Baux DHCP

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/ip/dhcp-server/lease/print` | — / `count-only=` | `dhcpleases.php` | lister |
| `/ip/dhcp-server/lease/print` | `?address=<ip>` | `pipbinding.php` | bail de l'IP |
| `/ip/dhcp-server/lease/remove` | `.id` | `pipbinding.php` | supprimer |

## 10. PPP actifs

`/ppp/active/remove` `.id` (`removepactive.php`).

## 11. Files, pools, ARP

| Commande | Paramètres | Fichiers |
|---|---|---|
| `/queue/simple/print` | `?dynamic=false` / `?name=<mac>` | `adduserprofile.php`, `userprofilebyname.php`, `pipbinding.php` |
| `/queue/simple/remove` | `.id` | `pipbinding.php` |
| `/ip/pool/print` | — | `adduserprofile.php`, `userprofilebyname.php` |
| `/ip/arp/print` / `remove` | `?address=<ip>` / `.id` | `pipbinding.php` |

## 12. Scheduler

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/system/scheduler/print` | — / `count-only=` / `?name=` | nombreux | liste et recherche |
| `/sys/sch/print` | `?name=` | `status/status.php` | recherche (chemin abrégé) |
| `/system/scheduler/add` | `name`, `start-time`, `interval`, `on-event`, `disabled`, `comment` | `adduserprofile.php`, `userprofilebyname.php` | moniteur d'expiration |
| `/system/scheduler/set` | `.id` + mêmes champs, ou `disabled=no/yes` | `adduserprofile.php`, `userprofilebyname.php`, `pscheduler.php` | modifier |
| `/system/scheduler/remove` | `.id` | `pscheduler.php`, `pipbinding.php`, `removehotspotuser.php`, `removeuserprofile.php`, `resethotspotuser.php` | supprimer |

## 13. Scripts système

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/system/script/print` | `?name=` | `quickuser.php`, `removehotspotuser.php` | modèle quick-print / script de nettoyage |
| `/system/script/print` | `?comment=QuickPrintMikhmon` | `quickprint.php`, `listquickprint.php` | modèles quick-print |
| `/system/script/print` | `?.id=` | `listquickprint.php` | chargement d'un modèle |
| `/system/script/add` | `name`, `source`, `comment=QuickPrintMikhmon` | `listquickprint.php` | créer |
| `/system/script/set` | `.id`, `name`, `source`, `comment` | `listquickprint.php` | modifier |
| `/system/script/remove` | `.id` | `listquickprint.php`, `removereport.php` | supprimer |

## 14. Rapports

| Commande | Paramètres | Fichiers | But |
|---|---|---|---|
| `/system/script/print` | `?source=<AAAA-MM-JJ>` | `report/selling.php`, `print.php` | ventes du jour |
| `/system/script/print` | `?owner=<MMAAAA>` | `selling.php`, `print.php`, `livereport.php` | ventes du mois |
| `/system/script/print` | `?comment=mikhmon` | `selling.php`, `print.php` | toutes les ventes |
| `/system/script/print` + `/system/script/remove` | `?source=<jour>` `=.proplist=.id` puis `.id` | `selling.php`, `print.php` | supprimer les ventes du jour |
| `/system/script/print` + `/system/script/remove` | `?owner=<mois>` | `selling.php`, `print.php` | supprimer les ventes du mois |
| `/system/script/print` | `?=source=`, `?=owner=`, `?=comment=mikhmon` | `userlog.php` | journal utilisateur |
| `/system/clock/print` | — | `selling.php`, `print.php` | fuseau pour les dates |

Les ventes sont créées **côté RouterOS** par le script `on-login` des profils : `/system script add name="$date-|-$time-|-$user-|-<prix>-|-$address-|-$mac-|-<validité>-|-$profile-|-$comment" owner="$mois$année" source="$date" comment="mikhmon"`.

## 15. Monitor trafic

`/interface/print` ; `/interface/monitor-traffic` `interface=<name>` `once=` (`traffic/traffic.php`).

## 16. Impression vouchers

`/ip/hotspot/user/print` `?name=` ; `?comment=<id>` `?uptime=0s` ; `/ip/hotspot/user/profile/print` `?name=` (shared-users, on-login pour validité/prix).

## 17. Matrice des actions

| Action UI | Opérations API |
|---|---|
| Activer/désactiver utilisateur | `/ip/hotspot/user/set` `.id`, `disabled=no/yes` |
| Supprimer utilisateur | print `?.id` → `/system/script/remove` → `/system/scheduler/remove` → `/ip/hotspot/user/remove` (variante lot avec ids séparés par `~`) |
| Supprimer les expirés | print `?limit-uptime=1s` → remove |
| Supprimer par commentaire de lot | print `?comment`, `?uptime=00:00:00` → remove |
| Réinitialiser utilisateur | set `limit-uptime=0`, `comment=""` → `reset-counters` → scheduler remove |
| Déconnecter un actif | active print `?.id` → cookie print `?user` → cookie remove → active remove |
| Supprimer hôte/cookie | `/ip/hotspot/host/remove`, `/ip/hotspot/cookie/remove` |
| Activer/désactiver binding | `/ip/hotspot/ip-binding/set` `.id`, `disabled=no/yes` |
| Supprimer binding | binding remove + file/scheduler/ARP/bail DHCP |
| Supprimer profil | scheduler print `?name` → profile remove → scheduler remove |
| Scheduler activer/désactiver/supprimer | `/system/scheduler/set` `disabled` ; `remove` |
| Supprimer PPP actif | `/ppp/active/remove` |
| Supprimer données de rapport | `/system/script/remove` (ids multiples) |
| Redémarrer / éteindre | `/system/reboot`, `/system/shutdown` (brut, puis fin de session) |

## 18. Mécanismes non-API

| Mécanisme | Fichier | Détail |
|---|---|---|
| Test TCP | `status/ping-test.php` | `fsockopen($host, $port, …, 5)` |
| Identifiants locaux | `include/config.php` | tableau PHP par session, mot de passe « chiffré » base64 + 128 |
| Auth admin app | `admin.php` | comparaison aux identifiants locaux |
| Scripts on-login | profils | scripts RouterOS créant expiration, verrou MAC, ventes — à conserver à l'identique |

## 19. Pièges pour le portage

1. `?uptime` : `0s` (`voucher/print.php`) vs `00:00:00` (`removehotspotuserbycomment.php`).
2. Les clés de requête `?` sont combinées en ET ; `count-only` est une propriété.
3. `userbyname.php` accepte un `.id` préfixé `*` ou un nom (résolution nom → `.id`).
4. `status/status.php` utilise le chemin abrégé `/sys/sch/print` ; préférer le chemin canonique.
5. Les appels commentés dans `dashboard/home.php` et `report/livereport.php` ne sont pas exécutés ; `dashboard/aload.php` exécute les mêmes appels de logging.
6. Les scripts `on-login` exécutent `/sys sch add`, `/ip hotspot user set`, `/ip hotspot active remove`, `/system script add` côté routeur.
7. `process/reboot.php` et `shutdown.php` instancient `RouterosAPI` eux-mêmes.
8. Tout le trafic source est en API non chiffrée 8728 ; TLS 8729 est supporté par la classe mais jamais activé.
