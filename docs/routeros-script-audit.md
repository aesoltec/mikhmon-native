# Audit des scripts RouterOS

Référence utilisée : Mikhmon PHP v7135, notamment `hotspot/adduserprofile.php`. Les modèles Kotlin sont dérivés des expressions PHP de cette version. Les tests comparent le texte produit pour les cinq modes d’expiration, avec et sans verrouillage MAC, ainsi que les deux actions du moniteur.

Pour régénérer les références après une modification du PHP, lancer depuis la racine Android `python tools/generate_php_script_fixtures.py "<dossier Mikhmon PHP>"`. Examiner les différences générées avant validation. L’extracteur reconnaît un sous-ensemble des expressions de cette version et échoue sur une expression inconnue.

## Corrections

- La métadonnée de verrouillage contient Enable ou Disable, conformément au PHP.
- Les limites de temps déjà expirées et les quotas exacts sont conservés lors de l’édition sans modification.
- Le commentaire de date existant est conservé lorsqu’il reste inchangé. Un mot de passe non retourné par l’API est préservé si l’utilisateur ne le modifie pas.
- Les montants des rapports conservent les décimales.

## Limites de validation

Les comparaisons automatiques portent sur les scripts générés avec des paramètres de référence. Elles ne vérifient pas leur exécution par RouterOS, les fuseaux horaires, ni tous les parcours de création des tickets et rapports. Le moniteur dépend de l’horloge et de son intervalle d’exécution. Aucun profil ni ticket existant n’a été modifié sur un routeur pendant cet audit.

Avant déploiement, vérifier sur un routeur de test les modes de suppression et notification, avec et sans comptabilisation et verrouillage MAC. Contrôler la première connexion, la date enregistrée, l’échéance réelle, le scheduler et le rapport après expiration.
