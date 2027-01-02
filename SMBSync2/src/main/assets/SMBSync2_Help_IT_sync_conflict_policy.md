### Politica di conflitto per i file di destinazione preesistenti  
Questa impostazione stabilisce come gestire un file di destinazione che SMBSync2 non riconosce. Nella memoria interna, su SMB e negli archivi ZIP, anche un file già copiato può causare un conflitto. SMBSync2 registra le copie numerate e tiene traccia anche dei file ordinari quando gestisce le date di modifica. Le attività condividono lo stesso elenco. Per i file ZIP viene registrato il nome della voce senza il nome dell’archivio. Voci di archivi diversi con lo stesso nome e la stessa data di modifica possono corrispondere alla stessa registrazione.

- **Sovrascrivere**  
Mantiene il comportamento precedente di SMBSync2: il file di destinazione viene semplicemente sovrascritto.  

- **Conferma ogni volta**  
Durante una sincronizzazione avviata manualmente, una finestra di dialogo chiede per ogni collisione: «Sovrascrivi» / «Non copiare» / «Sovrascrivi tutto» e «Salta tutto» si applicano ai file rimanenti dell’esecuzione. Quando la sincronizzazione parte automaticamente (pianificazione, avvio esterno, scorciatoia), nessuna finestra può essere mostrata: viene quindi utilizzata la regola **Mantieni entrambe le copie** qui sotto. Annullare la finestra di dialogo annulla l’attività di sincronizzazione.  

- **Mantieni entrambe le copie**  
Il file originale rimane al suo posto. SMBSync2 ricorda le copie numerate anche se una sincronizzazione successiva elabora solo altri file. Può aggiornare una copia se il percorso e la data di modifica corrispondono ancora ai dati salvati. Se il salvataggio dell’elenco non riesce, controlla le copie prima di sincronizzare di nuovo. Per i file non riconosciuti valgono le regole seguenti.
    - stessa dimensione → il file viene saltato (segnalato come «saltato per conflitto di nome, stessa dimensione»), considerato identico;  
    - dimensione diversa → il file in arrivo viene salvato con un numero aggiunto prima dell’estensione («photo (1).jpg», poi «photo (2).jpg»). Se nessun nome libero viene trovato, il file viene saltato e segnalato.  

Se una singola cartella produce più di 25 conflitti di questo tipo (configurabile nelle impostazioni), le collisioni rimanenti in quella cartella vengono saltate automaticamente e segnalate nei messaggi di sincronizzazione — la notifica di fine sincronizzazione mostra il numero e dove consultarlo. Ciò impedisce che una prima sincronizzazione mal configurata crei centinaia di duplicati.  

### Segnalazione dei risultati  
Ogni file saltato o rinominato è elencato nei messaggi di sincronizzazione (Messaggi), il riepilogo dell’attività mostra i conteggi e la notifica di completamento mostra il numero quando dei file sono stati saltati — aprire l’app e controllare i messaggi di sincronizzazione (Messaggi).  
