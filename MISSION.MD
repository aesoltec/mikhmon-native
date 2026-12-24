# MISSION — Cahier des charges Mikhmon Native

Dernière mise à jour : 2026-12-24 — reprise visuelle du dashboard

## 1. Mission

Créer une application Android native en Kotlin qui remplace Mikhmon PHP pour l'administration des routeurs MikroTik depuis un smartphone. L'application ne doit pas nécessiter de serveur PHP, AWebServer ou serveur web installé sur le téléphone.

La référence de parité principale est `../Mikhmon v7135`. Les dossiers `../Mikhmon v7112`, `../Mikhmon v3` et les fichiers hotspot à la racine servent de références historiques et visuelles. Conserver les comportements, options, termes, langues, thèmes, modèles de vouchers et règles RouterOS présents dans ces sources, en adaptant seulement les mécanismes qui dépendent du serveur web.

## 2. Résultat attendu

- Un projet Android Studio compilable et installable sur smartphone.
- Une interface Android native Kotlin/Jetpack Compose, utilisable sur petit écran.
- Une communication directe avec RouterOS par l'API MikroTik, sans serveur PHP local.
- Les principales fonctions de Mikhmon v7135 portées et reliées à leurs actions RouterOS.
- La configuration, les routeurs, préférences et données Mikhmon persistés localement de façon adaptée à Android.
- Parité fonctionnelle et visuelle documentée par module; ne pas annoncer un clone 100 % tant que toutes les fonctions et variantes n'ont pas été implémentées et vérifiées.

## 3. Sources à examiner

- `../Mikhmon v7135/`: version principale à porter.
- `../Mikhmon v7112/` et `../Mikhmon v3/`: comparaison des versions et fonctions.
- `../index.html`, `../style.css`, `../assets/`, `../font/`: portail hotspot et identité visuelle présents à la racine.
- En particulier: `admin.php`, `index.php`, `include/`, `hotspot/`, `dhcp/`, `dashboard/`, `report/`, `settings/`, `status/`, `system/`, `traffic/`, `voucher/`, `process/`, `lang/`, `lib/`.

## 4. Exigences fonctionnelles

### 4.1 Accès et routeurs

- Porter l'accès administrateur Mikhmon et la gestion de session applicative.
- Ajouter, modifier, sélectionner et supprimer plusieurs profils de routeur.
- Configurer hôte, port API, TLS, identifiant, mot de passe et paramètres de connexion.
- Vérifier la connexion et afficher les erreurs RouterOS de façon compréhensible.
- Protéger les secrets au repos avec le stockage sécurisé Android; ne jamais journaliser les mots de passe.
- Gérer reconnexion, expiration, déconnexion et état hors ligne.

### 4.2 Dashboard et administration RouterOS

- Tableau de bord et identité, ressources et informations d'état du routeur.
- Statut, test ping et informations de disponibilité.
- Fonctions système, scheduler et actions existantes dans les scripts PHP.
- Confirmer dans l'interface les opérations destructrices ou interrompant le routeur.

### 4.3 Hotspot

- Listes/recherche et détails des utilisateurs, profils, sessions actives, hôtes, cookies, bindings et journaux.
- Création, édition, génération en lot, export, activation/désactivation, réinitialisation et suppression d'utilisateurs.
- Gestion des profils et autres actions offertes par les pages et contrôleurs PHP.
- Actions de suppression/déconnexion par élément, sélection multiple et commentaires selon le comportement source.
- Prendre en charge les options, durées, limites, prix, commentaires et champs conservés par Mikhmon.

### 4.4 DHCP

- Liste, détails et actions correspondant à `dhcp/dhcpleases.php`.

### 4.5 Rapports et trafic

- Rapports de ventes, résumé, rapport en direct, journaux utilisateurs et impression.
- Filtres, période, calculs et suppressions conformes aux pages PHP.
- Surveillance du trafic et présentation des données en direct.

### 4.6 Vouchers

- Génération, prévisualisation et impression/export de vouchers.
- Porter les templates standard, small et thermal et les variables prises en charge.
- Adapter l'impression aux capacités Android (PDF/partage/imprimantes) sans perdre les dimensions et contenus configurés.
- Porter l'éditeur de template lorsqu'il est présent dans les paramètres.

### 4.7 Paramètres, langues et thèmes

- Sessions, configuration, paramètres, logo, scheduler, éditeur de vouchers et actions associées.
- Langues source: anglais, espagnol, français, indonésien, tagalog et turc; conserver les chaînes et le changement de langue.
- Thèmes source: bleu, sombre, vert, clair et rose.
- Préserver les ressources graphiques et polices applicables.

## 5. Exigences techniques

- Kotlin natif Android; interface Jetpack Compose.
- Aucun serveur PHP/web local requis à l'exécution.
- Implémenter le protocole RouterOS API dans un composant isolé, avec gestion correcte des phrases, erreurs, timeouts et versions de protocole.
- Réseau hors thread UI; opérations longues annulables et états chargement/vide/erreur explicites.
- Séparer interface, logique de domaine, transport RouterOS et persistance locale.
- Valider et encoder les entrées avant les commandes RouterOS; éviter l'injection de mots de commande.
- Prendre en charge API TCP et API TLS avec validation de certificat; ne pas désactiver la validation TLS par défaut.
- Définir les permissions et versions Android minimales/cibles; fournir une configuration reproductible et un APK de debug une fois le build rétabli.
- Garder les données utilisateurs et routeurs isolées et prévoir export/import de configuration si pertinent.

## 6. État d'avancement

### Réalisé

- Projet Gradle Android avec Kotlin et Jetpack Compose, manifeste, permission réseau et wrapper Gradle reproductible ; compilation `:app:assembleDebug` validée.
- Architecture séparée : transport RouterOS (`core/routeros`), stockage sécurisé (`core/security`), formats et générateurs (`core/util`), impression (`core/print`), dépôts (`data`), session (`domain`), interface (`ui`).
- Client RouterOS API binaire persistant : TCP 8728 et TLS 8729 avec validation de certificat par défaut, login moderne et ancien défi MD5, gestion des `!trap`/`!fatal`, timeouts, erreurs explicites.
- Profils routeurs multiples persistés et secrets chiffrés AES/GCM via le Keystore Android (hôte, port, TLS, certificat, identifiants, hotspot, DNS, devise, interface, idle timeout, rapport live).
- Accès administrateur Mikhmon (compte par défaut `mikhmon`/`1234`, mot de passe hashé salé), déconnexion automatique après inactivité, sélection de session.
- Dashboard : identité, ressources, horloge, compteurs hotspot, journal hotspot auto-rafraîchi, redémarrage/extinction avec confirmation.
- Hotspot utilisateurs : liste, recherche, filtres profil/commentaire/expirés, création, édition, activation/désactivation, suppression avec nettoyage scripts/schedulers, reset, export script/CSV, suppression par lot.
- Hotspot profils : liste, création/édition avec script `on-login` porté (expiration, prix, validité, verrouillage MAC, enregistrement des ventes) et scheduler « Monitor Profile », suppression.
- Sessions actives (déconnexion), hôtes, cookies, bindings IP (activation/désactivation/suppression avec nettoyage file/scheduler/ARP/bail), journal hotspot.
- Baux DHCP, scheduler système (activation/désactivation/suppression), monitor de trafic par interface.
- Rapports de ventes (lecture des scripts RouterOS, filtres jour/mois, total, suppression), journal utilisateur, impression PDF des rapports et résumé graphique par jour.
- Vouchers : génération en lot (modes `up`/`vc`, longueur, préfixe, jeux de caractères, limites, commentaire de lot), vérification d'état d'un voucher, éditeur de gabarits (options + aperçu), Quick Print (packages stockés en scripts RouterOS), logo par routeur, impression PDF Standard/Small/Thermal avec QR code via `PrintManager`.
- 6 langues (`en, es, fr, id, tl, tr`) converties des fichiers PHP, 5 thèmes Mikhmon (`dark, light, blue, green, pink`), police Lato et favicon d'origine.
- Tests unitaires JVM : protocole RouterOS contre un faux routeur local (login moderne, défi MD5, `!re`, `!trap`, `ret` scalaire), formats, générateurs de codes et générateur de vouchers (16 tests, tous verts).
- Documentation de parité extraite de la source : `docs/php-page-inventory.md`, `docs/routeros-commands.md`, `docs/php-config-and-ui.md`.
- Revue du 2026-12-23 : retrait de l'affichage du mot de passe admin par défaut sur l'écran de connexion ; désactivation de la sauvegarde Android (`allowBackup=false`, `fullBackupContent=false` et règles d'extraction excluant cloud backup et transfert d'appareil) pour ne pas exporter les profils chiffrés sans la clé Keystore.

### En cours / limites connues

- Revue visuelle du 2026-12-24 : première reprise du dashboard d'après `dashboard/home.php` (panneaux système, tuiles Hotspot colorées et raccourcis), en-têtes des sections communes selon les cinq CSS Mikhmon. La parité visuelle des autres écrans et la comparaison sur téléphone restent à vérifier.

- Aucune validation sur un vrai routeur MikroTik ni sur un appareil Android ; seul le build est vérifié. `adb devices` ne détecte aucun appareil.
- L'impression des vouchers utilise un rendu PDF natif proche des templates PHP ; les dimensions exactes des gabarits restent à affiner, et l'éditeur adapte le template en options contrôlées plutôt qu'en PHP libre.
- Les scripts RouterOS embarqués (`on-login`, moniteur d'expiration) sont portés littéralement mais doivent être testés sur plusieurs versions de RouterOS.
- La compatibilité des pages PPP, `report/export.php`, `hotspot/binding.php` et `process/makebinding.php` n'est pas pertinente : ces fichiers sont absents de la source v7135.
- La connexion TLS nécessite un certificat valide côté routeur ; l'option « accepter un certificat non vérifié » est explicitement disponible par profil mais désactivée par défaut.
- Revue de conformité du 2026-12-23 : build isolé `:app:assembleDebug :app:testDebugUnitTest` réussi (41 tâches, les résultats étaient à jour); aucune cible Android n'est connectée (`adb devices` vide), donc pas de validation sur téléphone ni routeur.
- Complément OpenCode/SubQ revu : `allowBackup=false`, `fullBackupContent=false` et `dataExtractionRules` excluent la sauvegarde cloud et le transfert d'appareil. Les attributs sont présents dans le manifeste binaire de l'APK; dernière compilation et 16 tests unitaires réussis (`BUILD SUCCESSFUL`, 41 tâches; 4 suites, 0 échec).
- Limites de parité restantes : aucune validation réelle sur téléphone/routeur, dimensions exactes des gabarits de vouchers, scripts RouterOS `on-login` non testés en production, portail hotspot (HTML/CSS à la racine) non embarqué, export/import de configuration non implémenté. La parité fonctionnelle/visuelle à 100 % n'est donc pas atteinte.
- Revue du lot OpenCode/SubQ : éditeur de gabarits, logo par routeur, impression/résumé des rapports, Quick Print et vérification enrichie de voucher sont présents et compilent. Corrections après comparaison au PHP : sérialisation Quick Print des prix séparée par `_`, et calcul de quota expiré incluant octets entrants et sortants. Test du générateur clarifié : longueur configurée sans préfixe, préfixe ajouté en plus. Dernier build vert; avertissements Compose de dépréciation sans échec.
- Revue source PHP/Kotlin du 2026-12-23 : Quick Print utilise maintenant le séparateur `_` du `listquickprint.php`; profil/prix/validité et génération suivent les champs PHP. Le contrôle quota natif somme `bytes-in` et `bytes-out` (correction du test PHP qui compare seulement `bytes-out`). Le dashboard crée la règle `/system/logging` manquante comme `dashboard/aload.php` et affiche le revenu live de `report/livereport.php`. Revue complémentaire : correction de la comparaison du jour du revenu live pour utiliser `yyyy-MM-dd` comme les noms de scripts de vente et le PHP, au lieu de comparer au champ `date` brut de l'horloge RouterOS. La vérification voucher reprend le repli vers le `next-run` du scheduler comme `status.php`. Reste ouvert : la page publique autonome de statut voucher (la vérification reste intégrée à l'application connectée).

## 7. Plan de réalisation

1. **Build reproductible et architecture** — wrapper Gradle, build Android, structure domaines/dépôts, gestion d'erreurs et configuration réseau.
2. **Connexion et gestion des routeurs** — TLS, stockage sûr, profils multiples, reconnexion et test sur routeurs/versions compatibles.
3. **Parité Hotspot** — comparer chaque page PHP, porter les formulaires et actions, puis vérifier les commandes API.
4. **Dashboard, DHCP, statut et système** — porter tous les champs, filtres et opérations correspondants.
5. **Rapports et trafic** — porter calculs, périodes, graphiques et rafraîchissement.
6. **Vouchers** — génération, modèles, aperçu, édition et impression Android.
7. **Paramètres et finition** — langues, thèmes, logo, préférences, accessibilité et responsive.
8. **Vérification de parité** — matrice de traçabilité source→écran/action, validation des erreurs, compilation et essais sur appareils et routeurs.

## 8. Critères d'acceptation

- L'application s'installe et s'ouvre sans serveur local.
- Un routeur de test peut être ajouté et joint via API TCP et TLS avec certificats validés.
- Chaque fonction PHP retenue est reliée à un écran/action Android et apparaît dans la matrice de parité.
- Les opérations d'écriture affichent le résultat et les erreurs renvoyées par RouterOS; les actions destructrices demandent confirmation.
- Les préférences et informations requises persistent après fermeture, les secrets étant protégés.
- Les langues, thèmes et formats de vouchers source sont représentés et vérifiés.
- La compilation Android et les parcours fonctionnels critiques sont exécutés avec résultats consignés.
- La mention « clone 100 % » ne peut être retenue qu'après couverture de tous les éléments applicables de la source et essais documentés.

## 9. Mise à jour du cahier

À chaque changement substantiel, mettre à jour la date, l'état des fonctions concernées, les limites connues et les critères vérifiés. Déplacer les éléments entre « non commencé », « en cours », « réalisé » et « vérifié » sans confondre implémentation et validation sur appareil/routeur.

### Revue visuelle et navigation du 2026-12-24
Comparaison de la session PHP zone1TEST et du code Android. Ajout de menus imbriqués, accès direct au formulaire de profil et au journal utilisateur, graphique Tx/Rx sur le dashboard et le moniteur. Détails dans docs/visual-review-2026-12-24.md. Disposition mobile adaptée et page publique de statut encore absente. Validation sur appareil et routeur restante.
Validation du lot : assembleDebug et testDebugUnitTest réussis, 16 tests et 0 échec. Aucun appareil Android connecté.

### Correction Bons du 24 décembre 2026
La capture PHP montre une grille de profils. Ajout d'un écran Bons avec compteurs par profil, couleurs CSS, ouverture de la liste filtrée et génération avec profil présélectionné. La grille s'adapte à la largeur disponible. Le formulaire reste accessible depuis Utilisateurs / Générer. Validation sur téléphone et routeur restante.

### Ajustements des captures de 14 h 22
Le menu des actions utilisateurs évite le texte Expirés coupé sur écran étroit. L'icône d'actualisation est corrigée. Les modes d'expiration du profil passent à la ligne pour rester accessibles. Validation visuelle sur téléphone encore nécessaire.

### Découverte réseau
Ajout de la découverte MNDP locale et de la consultation des voisins via un agent API enregistré, y compris sur un VPN ou ZeroTier routé. Recherche RoMON demandée à l'agent lorsque disponible via API. Le transport de gestion RoMON/MAC reste absent. Voir docs/network-discovery.md pour les limites et prérequis.
Validation du lot découverte : build réussi, 18 tests réussis. Aucun appareil Android connecté pour l'essai réseau réel.

### Recherche et regroupement des utilisateurs
La liste conserve l'inventaire complet pour proposer les profils et commentaires. Recherche combinable avec profil, commentaire et expiration, regroupement par profil ou commentaire, impression individuelle ou de la sélection et export de la sélection. Les suppressions globales restent confirmées.
Validation du lot utilisateurs : build réussi, 20 tests réussis. Les parcours sur routeur et téléphone restent à vérifier.

### Complément des captures Utilisateurs et Générer
Ajout du tri des utilisateurs par nom, serveur, profil, MAC, durée, octets et commentaire. Les commentaires sont cliquables pour filtrer les lots. Les impressions standard, QR et petit sont visibles pour la sélection. Le générateur propose Fermer, Liste des utilisateurs, Générer et les trois impressions, activées après génération.

### Correction de découverte réseau
Écoute MNDP prolongée à 35 s avec demandes répétées et résultats progressifs. Ajout d'une recherche explicite des ports API sur des plages IPv4 routées, notamment via VPN/ZeroTier. Les candidats TCP doivent être vérifiés avec les identifiants du routeur. Aucun essai sur le téléphone de l'utilisateur disponible.
Validation du correctif découverte : build réussi, 21 tests réussis. Accents de trois écrans corrigés. Essai sur VPN réel restant.

### Audit des scripts et expirations

Comparaison des modèles de profil et du moniteur avec les expressions PHP v7135. Ajout de références générées et de tests de comparaison, correction des métadonnées MAC et préservation des limites et commentaires lors de l’édition. Les rapports conservent les décimales. Détails et limites dans docs/routeros-script-audit.md.

La validation sur routeur réel reste nécessaire pour les échéances, les fuseaux, les tickets et la comptabilisation. Aucun changement appliqué aux routeurs existants.

### Filtres Utilisateurs et Rapport

Les sélecteurs Profil et Commentaire filtrent la liste des utilisateurs séparément ou ensemble. La recherche reste combinable. Le sélecteur de commentaires propose une recherche et le retour à tous les commentaires. Dans les rapports, la recherche couvre aussi le profil, le commentaire et la date. Build et tests unitaires réussis. Vérification visuelle sur téléphone restante.

### Versions Mikhmon et PPP

Ajout du choix v3, v7.11.2 et v7.13.5 par profil Hotspot pour les scripts on-login et moniteurs. Comparaisons automatiques avec les trois sources PHP. Ajout des écrans PPP utilisateurs, profils et actifs, avec échéance facultative à la création. Détails, différences et limites dans docs/versions-et-ppp.md. Build et 29 tests réussis. Validation sur routeur réel restante.
