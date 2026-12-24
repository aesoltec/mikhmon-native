# Versions des scripts et PPP

Le formulaire de profil Hotspot propose Mikhmon v3, v7.11.2 et v7.13.5. Le choix s’applique aux scripts on-login et au moniteur du profil enregistré. Les profils existants sont détectés selon la forme du script lorsque possible. Un script personnalisé ou inconnu demande une vérification avant remplacement.

Les références PHP sont Mikhmon v3 (laksa19/mikhmonv3, commit 0743da95b6ab686c6510855c2ba629436a88c10d), le dossier local Mikhmon v7112 et le dossier local Mikhmon v7135. Les tests comparent les sorties pour cinq modes et deux états du verrouillage MAC, et les deux moniteurs. Les modèles dérivés conservent les droits et mentions des sources Mikhmon (GPL).

Le format de date du routeur est déterminant. Vérifier la sortie de /system/clock/print et la compatibilité du script avant de changer un profil. La sélection ne modifie aucun ticket existant à elle seule. L’enregistrement d’un profil remplace son on-login et son moniteur géré.

## PPP

Le menu PPPoE / PPP propose les utilisateurs, profils et connexions actives via l’API RouterOS native. La création d’un utilisateur peut planifier une échéance unique à partir de l’heure locale du routeur. À échéance, le script désactive le compte, désactive son scheduler géré et déconnecte les sessions PPP correspondantes. Cette adaptation évite les scripts de recherche avec des noms non échappés. Une erreur de création du scheduler est signalée après création du compte.

Les échéances PPP existantes restent inchangées lors de l’édition. Le renommage d’un compte associé à un scheduler est bloqué. L’horloge et le fuseau du routeur doivent être corrects. Vérifier le next-run et le comportement après redémarrage sur un routeur de test avant utilisation en production. Les scripts Hotspot et les opérations PPP n’ont pas été exécutés sur un MikroTik réel.

Sources de comparaison supplémentaires

- https://github.com/BNProjectid/MIKHMON-HOTSPOT-PPPOE (commit 876794388d84104917a19d4e8d230da203503883)
- https://github.com/BenMenking/routeros-api (client PHP, commit 5379c80330e788ffa8e9c44e2530f8f11ebfa660)
- https://help.mikrotik.com/docs/spaces/ROS/pages/40992881/Scheduler
