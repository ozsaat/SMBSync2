### Politique de conflit pour les fichiers de destination préexistants  
Ce réglage détermine comment une tâche traite un fichier de destination que SMBSync2 ne reconnaît pas. Sur le stockage interne, sur SMB et dans les archives ZIP, même un fichier déjà copié peut provoquer un conflit. SMBSync2 enregistre les copies numérotées et suit aussi les fichiers ordinaires lorsqu’il gère les dates de modification. Les tâches partagent cette liste. Pour les fichiers ZIP, seul le nom de l’entrée est enregistré, sans le nom de l’archive. Deux entrées de même nom ayant la même date de modification dans des archives différentes peuvent correspondre au même enregistrement.

- **Remplacer**  
Conserve le comportement précédent de SMBSync2 : le fichier de destination est simplement remplacé.  

- **Confirmer à chaque fois**  
Lors d’une synchronisation démarrée manuellement, une boîte de dialogue demande pour chaque collision : Remplacer / Ne pas copier / « Tout remplacer » et « Tout ignorer » s’appliquent aux fichiers restants de l’exécution. Quand la synchronisation démarre automatiquement (planification, déclencheur externe, raccourci), aucune boîte de dialogue ne peut être affichée : la règle **Conserver les deux copies** ci-dessous est alors utilisée. Annuler la boîte de dialogue annule la tâche de synchronisation.  

- **Conserver les deux copies**  
Le fichier d’origine reste en place. SMBSync2 garde en mémoire les copies numérotées même si une synchronisation ultérieure ne traite que d’autres fichiers. Une copie peut être mise à jour si son chemin et sa date de modification correspondent encore à l’enregistrement. Si l’enregistrement de la liste échoue, vérifiez les copies avant la prochaine synchronisation. Pour un fichier non reconnu, les règles suivantes s’appliquent.
    - même taille → le fichier est ignoré (signalé comme « ignoré pour conflit de nom, même taille »), considéré comme identique ;  
    - taille différente → le fichier entrant est enregistré avec un numéro ajouté avant l’extension (« photo (1).jpg », puis « photo (2).jpg »). Si aucun nom libre n’est trouvé, le fichier est ignoré et signalé.  

Si un même dossier produit plus de 25 conflits de ce genre (paramétrable dans les paramètres), les collisions restantes de ce dossier sont ignorées automatiquement et signalées dans les messages de synchronisation — la notification de fin de synchronisation affiche le nombre et où consulter la liste. Cela évite qu’une première synchronisation mal configurée crée des centaines de doublons.  

### Signalement des résultats  
Chaque fichier ignoré ou renommé est listé dans les messages de synchronisation (Messages), le résumé de la tâche affiche les compteurs, et la notification de fin affiche le nombre lorsque des fichiers ont été ignorés — ouvrez l’application et consultez les messages de synchronisation (Messages).  
