## Découverte réseau Android

Depuis la liste des routeurs, utiliser la loupe. La recherche locale écoute MNDP sur UDP 5678 pendant 10 secondes et envoie des demandes de découverte sur les adresses de diffusion disponibles. Le téléphone doit être sur le même domaine de diffusion, avec la découverte activée sur RouterOS. Les restrictions Wi-Fi et Android peuvent empêcher la réception.

Pour un réseau routé, sélectionner un routeur déjà enregistré et joignable par API, éventuellement via VPN ou ZeroTier. « Voisins IP » lit sa table /ip/neighbor. Cette table décrit les voisins de cet agent et peut contenir des adresses inaccessibles depuis le téléphone. Ajouter le résultat ouvre le formulaire avec son adresse et son nom.

« RoMON » demande à l'agent /tool/romon/discover avec une durée de 3 secondes. Selon la version et les permissions RouterOS, cette commande peut être indisponible via API. Une erreur est affichée. Les résultats RoMON sans IP nécessitent une adresse de gestion joignable pour enregistrer un profil API. Le transport de gestion RoMON et la connexion MAC de WinBox ne sont pas implémentés. Aucune configuration du routeur ou du VPN n'est modifiée automatiquement.
