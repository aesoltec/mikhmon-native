# Découverte réseau Android

Depuis la liste des routeurs, ouvrir la loupe.

- MNDP local écoute UDP 5678 pendant 35 secondes et renouvelle les demandes de diffusion toutes les 5 secondes. Les résultats apparaissent progressivement. La recherche peut être arrêtée.
- Pour un VPN ou ZeroTier routé, saisir une ou plusieurs plages IPv4 explicitement autorisées, par exemple `172.25.74.0/24,172.26.58.0/24`. Jusqu'à quatre plages /24 à /32 sont acceptées. Choisir le port API 8728 ou API-SSL 8729. La recherche teste uniquement la connexion TCP à ce port. Un port ouvert indique un candidat, sans confirmer qu'il s'agit de RouterOS. Vérifier ensuite avec le formulaire de connexion.
- Un agent RouterOS enregistré peut fournir sa table de voisins IP. La recherche RoMON dépend de sa disponibilité via l'API.

MNDP dépend du domaine de diffusion, des interfaces Android et des réglages RouterOS. Un VPN routé ne transporte généralement pas les diffusions Ethernet. La recherche IP nécessite une route depuis le téléphone et un port API autorisé par le pare-feu du routeur. Aucun identifiant n'est envoyé pendant la recherche de ports. RoMON/MAC ne permet pas encore d'ouvrir une session de gestion dans cette application.
