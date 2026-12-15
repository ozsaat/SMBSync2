### Politique de conflit pour les fichiers de destination préexistants  
Définit ce qui se passe lorsque le fichier à copier écraserait un fichier de destination qui n’a **jamais été synchronisé par cette tâche** (non enregistré dans l’historique/le suivi de la tâche). Un fichier de destination déjà écrit par cette tâche est toujours mis à jour normalement — la politique ne concerne que les fichiers préexistants inconnus de la tâche.  

- **Remplacer**  
Conserve le comportement précédent de SMBSync2 : le fichier de destination est simplement remplacé.  

- **Confirmer à chaque fois**  
Lors d’une synchronisation démarrée manuellement, une boîte de dialogue demande pour chaque collision : Remplacer / Ne pas copier / « Tout remplacer » et « Tout ignorer » s’appliquent aux fichiers restants de l’exécution. Quand la synchronisation démarre automatiquement (planification, déclencheur externe, raccourci), aucune boîte de dialogue ne peut être affichée : la règle **Conserver les deux copies** ci-dessous est alors utilisée. Annuler la boîte de dialogue annule la tâche de synchronisation.  

- **Conserver les deux copies**  
Rien n’est jamais écrasé. Pour chaque collision :  
    - même taille → le fichier est ignoré (signalé comme « ignoré pour conflit de nom, même taille »), considéré comme identique ;  
    - taille différente → le fichier entrant est enregistré avec un numéro ajouté avant l’extension (« photo (1).jpg », puis « photo (2).jpg »). Si aucun nom libre n’est trouvé, le fichier est ignoré et signalé.  

Si un même dossier produit plus de 25 conflits de ce genre (paramétrable dans les paramètres), les collisions restantes de ce dossier sont ignorées automatiquement et signalées dans les messages de synchronisation — la notification de fin de synchronisation affiche le nombre et où consulter la liste. Cela évite qu’une première synchronisation mal configurée crée des centaines de doublons.  

### Signalement des résultats  
Chaque fichier ignoré ou renommé est listé dans les messages de synchronisation (Historique), le résumé de la tâche affiche les compteurs, et la notification de fin pointe vers la liste lorsque des fichiers ont été ignorés.  
