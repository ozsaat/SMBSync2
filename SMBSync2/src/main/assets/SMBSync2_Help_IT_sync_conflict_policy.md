### Politica di conflitto per i file di destinazione preesistenti  
Definisce cosa succede quando il file da copiare sovrascriverebbe un file di destinazione che non è **mai stato sincronizzato da questa attività** (non registrato nello storico/gestione dell’attività). Un file di destinazione già scritto da questa attività viene sempre aggiornato normalmente — la politica si applica solo ai file preesistenti sconosciuti all’attività.  

- **Sovrascrivere**  
Mantiene il comportamento precedente di SMBSync2: il file di destinazione viene semplicemente sovrascritto.  

- **Conferma ogni volta**  
Durante una sincronizzazione avviata manualmente, una finestra di dialogo chiede per ogni collisione: «Sovrascrivi» / «Non copiare» / «Sovrascrivi tutto» e «Salta tutto» si applicano ai file rimanenti dell’esecuzione. Quando la sincronizzazione parte automaticamente (pianificazione, avvio esterno, scorciatoia), nessuna finestra può essere mostrata: viene quindi utilizzata la regola **Mantieni entrambe le copie** qui sotto. Annullare la finestra di dialogo annulla l’attività di sincronizzazione.  

- **Mantieni entrambe le copie**  
Nulla viene mai sovrascritto. Per ogni collisione:  
    - stessa dimensione → il file viene saltato (segnalato come «saltato per conflitto di nome, stessa dimensione»), considerato identico;  
    - dimensione diversa → il file in arrivo viene salvato con un numero aggiunto prima dell’estensione («photo (1).jpg», poi «photo (2).jpg»). Se nessun nome libero viene trovato, il file viene saltato e segnalato.  

Se una singola cartella produce più di 25 conflitti di questo tipo (configurabile nelle impostazioni), le collisioni rimanenti in quella cartella vengono saltate automaticamente e segnalate nei messaggi di sincronizzazione — la notifica di fine sincronizzazione mostra il numero e dove consultarlo. Ciò impedisce che una prima sincronizzazione mal configurata crei centinaia di duplicati.  

### Segnalazione dei risultati  
Ogni file saltato o rinominato è elencato nei messaggi di sincronizzazione (Cronologia), il riepilogo dell’attività mostra i conteggi e la notifica di completamento rimanda all’elenco quando dei file sono stati saltati.  
