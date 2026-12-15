### Politique de conflit pour les fichiers de destination préexistants  
Définit ce qui se passe lorsque le fichier à copier écraserait un fichier de destination qui n’est **pas enregistré dans le suivi de synchronisation de cette tâche**. Le suivi n’est tenu que là où les heures de modification ne peuvent pas être fiables ou définies (certains stockages externes, ou l’option « Obtenir la date de dernière modification des fichiers par une liste interne de l’application ») — sur les destinations stockage interne, SMB et ZIP, tout fichier de destination existant compte comme préexistant, **y compris les fichiers copiés précédemment par cette tâche** — à une exception près : les copies que « Conserver les deux copies » a lui-même enregistrées avec un numéro ajouté (« photo (1).jpg ») sont mémorisées, si bien qu’une modification ultérieure du fichier source met à jour la copie conservée au lieu de créer une nouvelle copie numérotée. Avec « Conserver les deux copies », une modification de même taille de tout autre tel fichier est ignorée car considérée comme identique. Là où le suivi est tenu, un fichier de destination déjà écrit par cette tâche est toujours mis à jour normalement.  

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
Chaque fichier ignoré ou renommé est listé dans les messages de synchronisation (Historique), le résumé de la tâche affiche les compteurs, et la notification de fin affiche le nombre lorsque des fichiers ont été ignorés — ouvrez l’application et consultez les messages de synchronisation (Historique).  
