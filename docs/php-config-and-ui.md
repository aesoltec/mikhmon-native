# Configuration, sessions, langues, thèmes et vouchers (Mikhmon v7.13.5)

Référence : `Mikhmon v7135`, version applicative `3.20 06-30-2021`.

## 1. Configuration

### 1.1 Où persiste chaque donnée

| Donnée | Stockage | Écrit par |
|---|---|---|
| Identifiants admin | `include/config.php`, `$data['mikhmon']` | `settings/sessions.php` |
| Profils routeurs (« sessions ») | `include/config.php`, un tableau par routeur | `settings/settings.php`, `admin.php?id=remove-session` |
| Thème courant | `include/theme.php` | `settings/settheme.php` |
| Langue courante | `include/lang.php` | `settings/setlang.php` |
| QR quick-print | `include/quickbt.php` | `settings/sessions.php` |
| Dernier lot de vouchers généré | `voucher/temp.php` (chiffré) | `hotspot/generateuser.php` |
| Logos routeurs | `img/logo-<session>.png` | `settings/uplogo.php` |
| Templates vouchers | `voucher/template*.php` | `settings/vouchereditor.php` |

Aucune base de données : tout est fichier PHP réécrit ou état RouterOS. La copie de référence contient 15 profils routeurs réels, l'UI en français, le thème sombre, QR quick-print désactivé.

### 1.2 Format de `include/config.php`

PHP exécutable, pas du JSON :

```php
$data['mikhmon'] = array('1' => 'mikhmon<|<mikhmon', 'mikhmon>|>aWNlbA==');
$data['PROFILE'] = array(
  '1' => 'PROFILE!10.0.0.1',
  'PROFILE@|@admin',
  'PROFILE#|#<mot de passe base64>',
  'PROFILE%Hotspot',
  'PROFILE^wifi.example',
  'PROFILE&CFA',
  'PROFILE*10',
  'PROFILE(1',
  'PROFILE)',
  'PROFILE=10',
  'PROFILE@!@enable'
);
```

### 1.3 Champs d'un profil routeur

| Idx | Motif | Variable | Sens |
|---|---|---|---|
| 1 | `NAME!HOST` | `$iphost` | IP/DDNS MikroTik (peut contenir `:port`) |
| 2 | `NAME@|@USER` | `$userhost` | utilisateur API |
| 3 | `NAME#|#B64PASS` | `$passwdhost` | mot de passe API (encodage réversible) |
| 4 | `NAME%HOTSPOT` | `$hotspotname` | nom du hotspot |
| 5 | `NAME^DNSNAME` | `$dnsname` | nom DNS/login |
| 6 | `NAME&CURRENCY` | `$currency` | devise |
| 7 | `NAME*RELOAD` | `$areload` | secondes d'auto-refresh (min 10) |
| 8 | `NAME(IFACE` | `$iface` | numéro d'interface trafic |
| 9 | `NAME)INFOLP` | `$infolp` | texte info login (hex), sans UI |
| 10 | `NAME=IDLETO` | `$idleto` | minutes d'inactivité ou `disable` |
| 11 | `NAME@!@LIVE` | `$livereport` | `enable`/`disable` rapport live |

### 1.4 Encodage des identifiants

Ce n'est pas un hash : décalage de chaque octet par la clé répétée `"128"` puis base64. Pour `i = 0`, `substr("128", -1)` vaut `"8"`, donc la séquence est `8,1,2,8,1,2…` soit `key[((i % 3) + 2) % 3]`.

```kotlin
val KEY = "128"
fun encode(plain: ByteArray): String {
    val out = ByteArray(plain.size)
    for (i in plain.indices) out[i] = (plain[i] + KEY[((i % 3) + 2) % 3].code).toByte()
    return Base64.encodeToString(out, Base64.NO_WRAP)
}
fun decode(b64: String): ByteArray {
    val raw = Base64.decode(b64, Base64.DEFAULT)
    val out = ByteArray(raw.size)
    for (i in raw.indices) out[i] = (raw[i] - KEY[((i % 3) + 2) % 3].code).toByte()
    return out
}
```

`aWNlbA==` → `icel` → décalé → `1234`.

### 1.5 Connexion RouterOS

Port 8728 (SSL 8729 non utilisé), timeout 3 s, 5 tentatives, 3 s entre. Hôte utilisé tel quel (un `host:port` casse l'URL en PHP ; en Android, parser le port optionnel). Login moderne et ancien défi MD5.

### 1.6 Identifiants admin par défaut

`mikhmon` / `1234` (stocké `aWNlbA==`). Comparaison en clair.

### 1.7 Sessions et expiration

- Sessions PHP natives, sans réglage propre ; cookie de navigateur, expiration dépendante de `session.gc_maxlifetime`.
- `$_SESSION['mikhmon']` = utilisateur admin connecté.
- Pas de « remember me », pas de régénération d'id, pas de jeton CSRF, pas de limitation des tentatives.
- Déconnexion : `admin.php?id=logout` ou `?hotspot=logout` (`session_destroy()`, nettoyage sessionStorage).
- **Auto-logout côté client uniquement** (`js/mikhmon.js`) : minuteur `MM:SS` depuis `$idleto` (défaut 10 min si vide/0, désactivé si `disable`), réinitialisé au moindre événement, clic sur Logout à 0:00. Aucune contrainte côté serveur.
- Le mot « session » désigne aussi un profil routeur (`?session=<profil>`).

### 1.8 Écriture de la config

`str_replace` sur les délimiteurs, sans verrou ni écriture atomique. Les valeurs contenant un délimiteur ou des guillemets corrompent le fichier.

## 2. Accès administrateur

- `admin.php?id=login` : formulaire `user`/`pass`, `autocomplete=off`, erreurs dans un encart rouge.
- Erreur exacte : `Alert!` / `Invalid username or password.`
- Succès → `admin.php?id=sessions`.
- `index.php` exige la session admin, puis `?session=<router>` (sinon redirection sessions).
- Échec de connexion routeur : alerte `Mikhmon not connected!` avec conseils (variante indonésienne selon la devise).
- Déconnexion : détruit la session, retour au login.

## 3. Langues

- Fichiers : `en, es, fr, id, tl` (+ `tr` dans la copie Mikhmon v3), `isocodelang.php` (194 noms ISO).
- 155 clés `$_...` par fichier + `$langid`, `$langname`, `$language`.
- Chaînes d'aide multi-lignes construites par concaténation avec d'autres clés (à déclarer après).
- Sélecteur de la navbar : `glob('lang/*')` sauf `isocodelang`, libellé via `$isocodelang`.
- `setlang.php` valide contre `$isocodelang`, pas contre la présence du fichier ; **pas de repli** si la clé ou le fichier manque.
- `setlang.php` n'est inclus que par `admin.php` : le changement de langue depuis l'UI principale n'a aucun effet dans le PHP d'origine.
- Défaut : valeur persistée de `include/lang.php` (ici `fr`).

## 4. Thèmes

| Thème | `$themecolor` | CSS/JS |
|---|---|---|
| dark | `#3a4149` | `mikhmon-ui.dark.min.css`, `pace.dark.css`, `hc.dark.js` |
| light | `#008BC9` | équivalents `.light` |
| blue | `#008BC9` | équivalents `.blue` |
| green | `#4dbd74` | équivalents `.green` |
| pink | `#e83e8c` | équivalents `.pink` |

Persisté dans `include/theme.php`, surchargé par `$_SESSION['theme']` pour la session courante. `settheme.php` s'exécute avant le contrôle de login dans `admin.php` (faille connue).

## 5. Templates de vouchers

### 5.1 Fichiers

- `template.php` (défaut), `template-small.php`, `template-thermal.php` : templates actifs, éditables.
- `default*.php` : copies d'usine pour la réinitialisation.
- `variable.php` : documentation des variables.
- `settings/vouchereditor.php` : éditeur CodeMirror (source PHP/HTML), sélecteurs de template et de reset, boutons Save / aperçus logo & QR, sauvegarde directe dans le fichier.

### 5.2 Pipeline d'impression

`voucher/print.php?user=…` ou `?id=<commentaire de lot>&qr=yes|no&small=yes` :
1. Connexion RouterOS.
2. Lot : `/ip/hotspot/user/print ?comment=<id> ?uptime=0s` (seulement les inutilisés). Unitaire : `<vc|up>-<nom>` → `/ip/hotspot/user/print ?name=`.
3. Profil : `on-login` découpé par `,` : `[2]` prix, `[3]` validité, `[4]` prix de vente.
4. Boucle d'inclusion du template : `user` fourni → `template-thermal.php` ; sinon `small=yes` → `template-small.php` ; sinon `template.php`.
5. `window.print()` au chargement.

`vpreview.php` : voucher factice (`mikhmon`/`1234`, 6h, 1 GiB, `test`, validité 1d, profil `6Jam`, prix 5000 ou 10).

### 5.3 Variables de template

`$logo` (logo du routeur ou logo par défaut), `$hotspotname`, `$username`, `$password`, `$profile`, `$timelimit`, `$datalimit`, `$comment`, `$validity`, `$price` (prix de vente s'il existe, sinon prix), `$dnsname`, `$qrcode` (canvas QR `http://<dns>/login?username=<u>&password=<p>`), `$num` (numéro du voucher dans le lot), `$usermode` (`vc` = nom = mot de passe, sinon `up`), `$qr` (`yes` si QR demandé).

Stockage : simples fichiers texte PHP/HTML exécutés tels quels. Pour Android : restreindre à un langage de placeholders (ne pas exécuter de PHP arbitraire), templates par défaut équivalents, stockage applicatif chiffré pour les secrets.

## 6. Scheduler

- Page `system/scheduler.php` : `/system/scheduler/print`, compteur, recherche, tri. Colonnes : suppr/verrou · Name · Start Date · Start Time · Interval · Next Run · Run Count · Comment. Suppression avec confirmation ; activer/désactiver sans confirmation (`process/pscheduler.php`).
- Mikhmon crée aussi des schedulers côté routeur : moniteur d'expiration par profil (nom = profil, intervalle ~2 min, commentaire `Monitor Profile <name>`, script on-event d'expiration) et scheduler temporaire par utilisateur pour calculer sa date d'expiration.

## 7. Pages de paramètres

- `settings/sessions.php` (Admin Settings) : liste des routeurs (ouvrir/éditer/supprimer), formulaire admin (utilisateur, mot de passe, QR quick-print), version et vérificateur de mise à jour.
- `settings/settings.php` (Session Settings) : création (`router=new-XXXX` avec valeurs par défaut `Rp, 10, 1, 10, disable`) et édition des champs du profil (nom de session, IP, utilisateur, mot de passe, bouton Connecter, test ping, hotspot, DNS, devise, auto-load 10-3600, idle timeout, interface trafic, rapport live).
- `settings/uplogo.php` : upload `logo-<session>.png` (image réelle, ≤ 2 Mo, nom exact), liste et suppression des logos.
- `settings/setlang.php` / `settheme.php` : bascule langue/thème.

## 8. Checklist de parité pour le portage

- Modèle : `AdminCredential`, `RouterProfile`, `AppSettings`, `VoucherTemplate`, `RouterLogo`.
- Comportements : verrou de login, auto-logout d'inactivité, API 8728 avec login moderne/ancien, auto-refresh, rendu des vouchers, thème/langue persistés, scheduler complet.
- À corriger dans le portage : pas de CSRF/GET destructif dans le PHP, mots de passe réversibles, config en PHP exécutable, erreurs masquées, fixation de session.
