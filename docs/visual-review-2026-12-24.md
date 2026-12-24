# Revue PHP / Android du 24 décembre 2026

Référence visuelle et fonctionnelle : instance PHP locale Mikhmon v7135.

Source de référence : Mikhmon v7135, session zone1TEST. Revue des menus et formulaires accessibles dans le navigateur et lecture de la source PHP et Kotlin. Les URL d'action destructrices n'ont pas été exécutées. La comparaison Android est une lecture du code, sans capture sur appareil connecté.

## Navigation et parcours

| Menu / parcours PHP | Android | État et observations |
|---|---|---|
| Tableau de bord | DashboardScreen | Ressources, raccourcis Hotspot, journal, rapport live. Graphique Tx/Rx ajouté. Disposition verticale sur téléphone. |
| Hotspot / Utilisateurs / Liste | HotspotUsersScreen | Liste, recherche, édition et actions en masse. Contrôles regroupés sur écran mobile. |
| Hotspot / Utilisateurs / Ajouter | HotspotUsersScreen | Accès direct au formulaire. Champs serveur, nom, mot de passe, profil, limites, commentaire. |
| Hotspot / Utilisateurs / Générer | VouchersScreen | Génération disponible. Le même écran accueille aussi la consultation et l'impression des bons. |
| Hotspot / Profil utilisateur / Liste | ProfilesScreen | Liste et actions sur les profils. |
| Hotspot / Profil utilisateur / Ajouter | ProfilesScreen | Accès direct ajouté. Champs de profil et paramètres de validité via formulaire. |
| Hotspot / Actifs | ActiveScreen | Sessions actives et déconnexion. |
| Hotspot / Hôtes | HostsScreen | Liste et filtres. |
| Hotspot / Liaisons IP | BindingsScreen | Gestion des bindings. |
| Hotspot / Cookies | CookiesScreen | Consultation et suppression. |
| Quick Print | QuickPrintScreen | Prix, profil, génération et impression. |
| Bons | VouchersScreen | Consultation, impression et vérification intégrée. Page publique autonome absente. |
| Journal / Hotspot | LogScreen | Journal du routeur. |
| Journal / Utilisateurs | ReportsScreen | Ouverture directe de l'onglet journal ajoutée. |
| Système / Scheduler | SchedulerScreen | Consultation et gestion du planificateur. |
| Système / Redémarrer / Éteindre | DashboardScreen | Boutons sur le tableau de bord, avec confirmation. |
| DHCP / Baux | DhcpLeasesScreen | Liste des baux et actions disponibles dans l'écran. |
| Trafic | TrafficScreen | Sélection d'interface, mesures Tx/Rx et courbe. |
| Rapport / Ventes | ReportsScreen | Filtres de période, total, impression et suppression avec confirmation. |
| Rapport / Résumé | ReportsScreen | Onglet résumé et graphique par jour. |
| Paramètres / Session | SettingsScreen | Adresse, identifiants API, nom DNS, devise, interface et rafraîchissement. |
| Paramètres / Administrateur | SettingsScreen | Gestion du compte local. |
| Paramètres / Logo | SettingsScreen | Sélection locale d'image par routeur. |
| Paramètres / Éditeur de modèle | VoucherEditorScreen | Aperçu et options contrôlées. Le PHP libre et les dimensions exactes restent à couvrir. |
| À propos | AboutScreen | Informations de l'application. |
| Déconnexion | MikhmonDrawer | Fermeture de session locale. |

## Présentation

Le thème du site est sélectionnable. Les palettes sombre, claire, bleue, verte et rose sont représentées dans le thème Android. Les couleurs sont adaptées aux composants Compose. Les tuiles du dashboard conservent les couleurs et raccourcis du PHP.

Dans le CSS sombre, la barre supérieure mesure 50 px, les cartes ont une marge de 5 px et un rayon de 3 px, les en-têtes ont un padding de 5 px 10 px, les champs un padding de 5 px et les boutons une marge de 5 px. Les couleurs de la barre et des en-têtes sont respectivement #3a4149 et #343b41. Le composant TopAppBar Android utilise sa hauteur Material par défaut de 64 dp.

Sur le site desktop, la barre latérale est permanente et les panneaux peuvent être disposés sur une ligne. Sur Android, le menu s'ouvre dans un tiroir et les tuiles sont réparties sur plusieurs lignes. Les unités CSS et dp ne sont pas directement équivalentes. La taille des textes, espacements, icônes, boutons et impressions nécessite une comparaison sur un appareil de référence.

## Vérifications restantes

- Essais Android sur plusieurs largeurs et densités, captures côte à côte des cinq thèmes.
- Essais d'écriture et lecture sur un routeur de test, génération et expiration de vouchers, scripts et rapports.
- Vérifier chaque dialogue, validation de champ, état vide et erreur réseau en conditions réelles.
- Export/import de configuration et page de statut autonome restent à définir et à implémenter.

## Complément Bons
La grille PHP de users-by-profile est désormais représentée par VoucherProfilesScreen. Les cartes utilisent la palette CSS et proposent Ouvrir et Générer. Le profil sélectionné est transmis au formulaire. Sur téléphone étroit, une carte occupe la largeur disponible.

## Captures de 14 h 22
Sur écran étroit, les actions secondaires de la liste utilisateurs sont regroupées dans un menu. Les modes d'expiration du formulaire de profil utilisent plusieurs lignes. Les captures PHP montrent un tableau desktop et les captures Android des cartes. La disposition reste adaptée à la largeur mobile.
