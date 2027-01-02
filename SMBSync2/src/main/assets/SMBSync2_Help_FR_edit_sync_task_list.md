### Modifier l'ordre d'exécution  
Vous pouvez modifier l'ordre en appuyant longuement sur une tâche pour la sélectionner, puis en utilisant Monter ou Descendre dans la barre de sélection.  
Vous ne pouvez pas modifier l'ordre lorsque plusieurs tâches sont sélectionnées. Veuillez désélectionner les autres tâches avant de les réordonner.  

### Retirer de la liste  
Appuyez longuement sur une tâche pour entrer en mode sélection, puis appuyez sur Supprimer tâche dans la barre de sélection. Les tâches supprimées peuvent être restaurées depuis le message Annuler.  
Annuler ne concerne que la dernière suppression. Les tâches dont le nom est déjà utilisé ne sont pas restaurées. Si vous avez modifié la liste des tâches d’une planification, vérifiez-la après l’annulation.

### Ajouter à la liste  
Appuyez sur le bouton d'ajout (+) en bas à droite de l'écran Tâches, ou sur Créer tâche de sync lorsque la liste est vide.  

### Récupérer la liste des tâches
Impossible de lire toute la liste des tâches. Les tâches et les sauvegardes automatiques sont suspendues. Redémarrez l’application pour réessayer ou utilisez Importer la configuration pour restaurer une sauvegarde.

Si vous remplacez une liste de tâches illisible en important une sauvegarde, l’application conserve le fichier chiffré v10 précédent, s’il existe, dans son espace de stockage privé. Elle ne le restaure jamais automatiquement.

### Version non prise en charge
Cette version ne peut pas lire la liste des tâches. Mettez à jour l’application avant d’exécuter ou d’enregistrer des tâches.

### Vérifier les dossiers après l’importation d’une ancienne sauvegarde
Lors d’une importation antérieure d’une sauvegarde v6 ou v7, le volume cible a pu être utilisé pour la source et le stockage interne pour la cible. L’application ne corrige pas automatiquement les tâches déjà importées.

Avant d’exécuter une tâche ou d’activer sa planification, ouvrez-la dans Tâches. Comparez le volume de stockage et le chemin complet de chaque dossier, source et destination, avec la configuration d’origine. Corrigez les écarts et enregistrez la tâche.

L’application vérifie les sauvegardes localement avant d’afficher l’aperçu. Si un enregistrement est incorrect ou si la sauvegarde dépasse les limites d’importation, aucune tâche ni aucun paramètre ne sont importés.

Si les identifiants n’ont pas pu être restaurés, saisissez-les à nouveau avant la synchronisation. Reconnectez les volumes sélectionnés et vérifiez qu’aucun dossier ne contient l’autre. Placez le ZIP de sortie hors du dossier source.

SMBSync2 rouvre chaque export pour le vérifier. En cas d’échec, vérifiez les autorisations et l’espace libre. Après vérification d’une nouvelle sauvegarde automatique, l’application supprime les plus anciennes pour en conserver jusqu’à 50. Une alerte de nettoyage après un enregistrement réussi signifie que la nouvelle sauvegarde est utilisable, mais que des fichiers supplémentaires peuvent subsister.
