## 1.Dati raccolti  
### 1.1.Dati forniti dall'utente a SMBSync2  

#### 1.1.1.Dati da salvare  
I seguenti dati saranno salvati nell'applicazione.  

- Informazioni sul file (nome della directory, nome del file)  
- Informazioni sul server SMB se si usa un server SMB (nome host/indirizzo IP, numero di porta, nome dell'account(**<u>\*1</u>**), password dell'account(**<u>\*1</u>**))  
- Informazioni sul file ZIP se si usa un file ZIP (metodo di compressione, metodo di crittografia, password di crittografia(**<u>\*1</u>**))  
- Opzioni di impostazione delle applicazioni (messaggi di avviso, lingua e dimensione dei caratteri, ecc.)  
- Password dell'applicazione(**<u>\*1</u>**)  

**<u>\*1</u>**I dati sono criptati e conservati.  

Quando sostituisci un elenco di attività illeggibile importando un backup, l’app conserva il precedente file v10 crittografato, se presente, nella memoria privata dell’app. Non lo ripristina mai automaticamente.

Le precedenti importazioni da backup v6 o v7 potrebbero aver usato il volume di destinazione per la sorgente e la memoria interna per la destinazione. L’app non corregge automaticamente le attività già importate.

L’app verifica i backup in locale prima di mostrare l’anteprima. Se un record non è valido o il backup supera i limiti di importazione, non vengono importate attività né impostazioni.

#### 1.1.2.Dati da non salvare  
I seguenti dati non saranno salvati.  

- Le password di protezione dei dati in "1.4. Scrittura di dati al di fuori di SMBSync2".  
La password sarà scartata e non salvata al termine del processo.  

### 1.2.Risultato dell'esecuzione di SMBSync2  

Per riconoscere le copie numerate, SMBSync2 salva nella cartella di gestione i percorsi di destinazione o i nomi delle voci ZIP e le date di modifica. Questi dati possono rimanere memorizzati se la sincronizzazione salta un file o se il supporto non è disponibile.

Salva i dati nell'area di memorizzazione dell'applicazione in modo che l'utente possa controllare il risultato dell'esecuzione di SMBSync2.  

- Nome della directory, nome del file, stato di esecuzione  
- Dimensione dei file sincronizzati, data e ora di aggiornamento dei file  
- Informazioni di errore  

### 1.3.Registro di attività di SMBSync2  

Quando la registrazione è abilitata, i dati dell'attività saranno memorizzati nell'area di memoria dell'app per la verifica dei risultati di esecuzione dell'app e per il supporto tecnico. Se la registrazione è disabilitata, la registrazione dei dati verrà interrotta, ma i dati già registrati non verranno cancellati.  

- Informazioni sul dispositivo (nome del produttore, nome del modello, versione del sistema operativo, punto di montaggio, directory specifica dell'applicazione, StorageAccessFramework, gestore dello storage, indirizzo IP, abilitazione/disab  
- Versione SMBSync2, opzioni di esecuzione SMBSync2  
- Nome della directory, nome del file, stato di esecuzione  
- Dimensione dei file sincronizzati, data e ora di aggiornamento dei file  
- Informazioni di debug  
- Informazioni di errore  

### 1.4.Scrittura di dati al di fuori di SMBSync2

I file temporanei hanno la stessa protezione del file esportato. Se la sostituzione viene interrotta, il vecchio file può rimanere come copia .bak con la protezione originale. I backup automatici proteggono le credenziali SMB e le password ZIP con chiavi legate a questa installazione. Gli altri dettagli delle attività restano leggibili.

Durante la sincronizzazione, la cartella di destinazione può contenere copie temporanee (.tmp) o la versione precedente di un file (.bak). I file con prefisso .smbsync2- possono rimanere dopo un’interruzione. Chi ha accesso alla cartella potrebbe leggerli.

SMBSync2 non invia log, cronologia, informazioni di sistema o altri dati diagnostici agli sviluppatori o a destinazioni esterne. I log, la cronologia e le informazioni di sistema vengono visualizzati e gestiti localmente sul dispositivo. Le connessioni SMB e la ricerca di server sono limitate agli indirizzi locali. Se usi un nome di server, il resolver DNS del sistema o un servizio di risoluzione locale può ricevere tale nome.

Le nuove voci di diagnostica nascondono il campo del nome utente SMB. I nomi dei server, le condivisioni e i percorsi dei file possono comunque identificarti. I log esistenti restano invariati.

- Eseguendo "Impostazioni di esportazione" dal menu, "1.1.Dati forniti dall'utente a SMBSync2" saranno esportati.  
 I file di backup scritti SENZA protezione tramite password non contengono nomi di account SMB, password di account SMB o password ZIP (devono essere reinseriti dopo l'importazione). I dati delle attività di sincronizzazione memorizzati nell'app sono crittografati con una chiave conservata nel keystore del dispositivo.

### 1.5.Cancellare i dati memorizzati in SMBSync2  

Disinstallando SMBSync2, "1.1. Dati forniti dagli utenti a SMBSync2" e "1.3. Record di attività di SMBSync2" saranno cancellati dal dispositivo.  

- "1.2.Risultato dell'esecuzione di SMBSync2"  
- Messaggio visualizzato (circa 5000 linee)  
- Informazioni sul salvataggio dell'elenco delle attività  
- Data e ora dell'aggiornamento del file (se il modello non permette l'impostazione)  
- Informazioni salvate nella memoria esterna salvando l'elenco attività  

<span style="color: red;"><u>Prima della versione 3.0.0, i dati venivano memorizzati anche nella directory "/storage/emulated/0/SMBSync2", che NON viene cancellata alla disinstallazione — se hai aggiornato da una versione precedente, elimina quella directory manualmente dal file manager se non ti serve più.</u></span>

Dalla versione 3.0.0, i file di gestione (risultati di esecuzione, messaggi, dati di data/ora di modifica, log dei risultati) vengono memorizzati nell'area di memoria privata dell'applicazione (`Android/data/com.sentaroh.android.SMBSync2/files/SMBSync2` per impostazione predefinita), cancellata automaticamente alla disinstallazione e non accessibile ad altre applicazioni.

La cronologia e la pulizia possono aprire o eliminare solo i log dei risultati con nomi generati dall’app che si trovano direttamente nella cartella `result_log` della cartella di gestione corrente. Le voci della cronologia restano visibili anche se i log mancano o si trovano altrove.

### 2.Permessi richiesti per eseguire l'applicazione  

### 2.1.File e archiviazione  
**leggere il contenuto della memoria condivisa** / **modificare o cancellare il contenuto della memoria condivisa** (Android 10 e precedenti).  
**consentire all'app di gestire tutti i file sul dispositivo** (Android 11 e successivi).  
Utilizzato per la sincronizzazione dei file e la lettura/scrittura di file di gestione. Su Android 11 e successivi, SMBSync2 richiede l'« accesso a tutti i file » per leggere e scrivere i file da sincronizzare nella memoria interna.

### 2.2.Informazioni sulla connessione Wi-Fi  
**vedi le connessioni Wi-Fi**.  
Utilizzato per controllare lo stato del Wi-Fi quando inizia la sincronizzazione.  

### 2.3.Altri  
### 2.3.1.View network connections  
Usalo per controllare le connessioni di rete quando viene avviata la sincronizzazione.  
### 2.3.2.connect and disconnect from Wi-Fi  
Questa funzione è usata per attivare/disattivare il Wi-Fi per la sincronizzazione programmata su Andoid 5/6/7/8/9.  
### 2.3.3.Full network access  
Questo è usato per sincronizzare tramite il protocollo SMB attraverso la rete.  
### 2.3.4.Run at startup  
Utilizzato per eseguire la sincronizzazione programmata.  
### 2.3.5.Control vibration  
Questo è usato per notificare all'utente quando la sincronizzazione è finita.  
### 2.3.6.Prevent device from sleeping  
Utilizzato per avviare la sincronizzazione da una pianificazione o da un'applicazione esterna.  
### 2.3.7.Install shortcuts  
Utilizzato per aggiungere un collegamento di avvio della sincronizzazione al desktop.  
### 2.3.8.Sveglie e promemoria (accesso speciale dell'app, Android 12 e versioni successive)  
Utilizzato per avviare le sincronizzazioni pianificate all'ora esatta prevista. Se non lo concedi, le sincronizzazioni pianificate vengono comunque eseguite, ma possono partire con fino a circa un'ora di ritardo, e SMBSync2 mostra una notifica se il sistema non consente di avviare una sincronizzazione pianificata in background.
### 2.3.9.Notifiche (Android 13 e versioni successive)  
Utilizzate per mostrare l'avanzamento e i risultati delle sincronizzazioni e per avvisare quando una sincronizzazione pianificata non può essere avviata in background. Se non le concedi, sincronizzazioni e pianificazioni vengono comunque eseguite, ma non viene mostrata alcuna notifica. (Su Android 12 e versioni precedenti, le notifiche vengono mostrate senza alcuna richiesta.)