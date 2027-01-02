## 1.Données collectées  
### 1.1.Données fournies par l'utilisateur à SMBSync2  

#### 1.1.1.Données à sauvegarder  
Les données suivantes seront sauvegardées dans l'application.  

- Informations sur les fichiers (nom du répertoire, nom du fichier)  
- Informations sur le serveur SMB si vous utilisez un serveur SMB (nom d'hôte/adresse IP, numéro de port, nom de compte(**<u>\*1</u>**), mot de passe de compte(**<u>\*1</u>**))  
- Informations sur le fichier ZIP en cas d'utilisation d'un fichier ZIP (méthode de compression, méthode de cryptage, mot de passe de cryptage(**<u>\*1</u>**)).  
- Options de paramétrage de l'application (messages d'avertissement, langue et taille de la police, etc.)  
- Mot de passe de l'application(**<u>\*1</u>**)  

**<u>\*1</u>**Les données sont cryptées et stockées.  

Si vous remplacez une liste de tâches illisible en important une sauvegarde, l’application conserve le fichier chiffré v10 précédent, s’il existe, dans son espace de stockage privé. Elle ne le restaure jamais automatiquement.

Lors d’une importation antérieure d’une sauvegarde v6 ou v7, le volume cible a pu être utilisé pour la source et le stockage interne pour la cible. L’application ne corrige pas automatiquement les tâches déjà importées.

L’application vérifie les sauvegardes localement avant d’afficher l’aperçu. Si un enregistrement est incorrect ou si la sauvegarde dépasse les limites d’importation, aucune tâche ni aucun paramètre ne sont importés.

#### 1.1.2.Données à ne pas sauvegarder  
Les données suivantes ne seront pas sauvegardées.  

- Les mots de passe pour protéger les données dans "1.4. Écriture de données en dehors de SMBSync2".  
Le mot de passe sera éliminé et ne sera pas sauvegardé lorsque le processus sera terminé.  

### 1.2.Résultat de l'exécution de SMBSync2  

Pour reconnaître les copies numérotées, SMBSync2 enregistre les chemins de destination ou les noms des entrées ZIP ainsi que les dates de modification dans le dossier de gestion. Ces données peuvent être conservées si la synchronisation ignore un fichier ou si le support est indisponible.

Sauvegarder les données dans la zone de stockage de l'application afin que l'utilisateur puisse vérifier le résultat de l'exécution de SMBSync2.  

- Nom du répertoire, nom du fichier, état d'exécution  
- Taille des fichiers synchronisés, date et heure de mise à jour des fichiers.  
- Informations sur les erreurs  

### 1.3.Fiche d'activité de SMBSync2  

Lorsque l'enregistrement est activé, les données d'activité seront stockées dans la zone de mémoire de l'application pour la vérification des résultats d'exécution de l'application et pour l'assistance technique. Si la journalisation est désactivée, l'enregistrement des données sera arrêté, mais les données déjà enregistrées ne seront pas supprimées.  

- Informations sur le dispositif (nom du fabricant, nom du modèle, version du système d'exploitation, point de montage, répertoire spécifique à l'application, StorageAccessFramework, gestionnaire de stockage, adresse IP, activation/désactivation du WiFi, vitesse de la liaison WiFi)  
- Version de SMBSync2, options d'exécution de SMBSync2  
- Nom du répertoire, nom du fichier, état d'exécution  
- Taille des fichiers synchronisés, date et heure de mise à jour des fichiers.  
- Informations sur le débogage  
- Informations sur les erreurs  

### 1.4 Écriture de données en dehors de SMBSync2

Les fichiers temporaires ont la même protection que l’export. Si le remplacement est interrompu, l’ancien fichier peut subsister sous forme de copie .bak avec sa protection initiale. Les sauvegardes automatiques protègent les identifiants SMB et les mots de passe ZIP avec des clés liées à cette installation. Les autres détails des tâches restent lisibles.

Pendant la synchronisation, le dossier de destination peut contenir des copies temporaires (.tmp) ou la version précédente d’un fichier (.bak). Des fichiers commençant par .smbsync2- peuvent subsister après une interruption. Les personnes ayant accès au dossier peuvent parfois les lire.

SMBSync2 n'envoie pas les journaux, l'historique, les informations système ni d'autres données de diagnostic aux développeurs ou à des destinations externes. Les journaux, l'historique et les informations système sont consultés et gérés localement sur l'appareil. Les connexions SMB et la recherche de serveurs sont limitées aux adresses locales. Si vous utilisez un nom de serveur, le résolveur DNS du système ou un service de noms local peut recevoir ce nom.

Les nouvelles entrées de diagnostic masquent le champ du nom d’utilisateur SMB. Les noms de serveurs, les partages et les chemins de fichiers peuvent encore vous identifier. Les journaux existants restent inchangés.

- En exécutant "Exporter la configuration" à partir du menu, "1.1.Données fournies par l'utilisateur à SMBSync2" sera exporté.  
 Les fichiers de sauvegarde écrits SANS protection par mot de passe ne contiennent ni noms de compte SMB, ni mots de passe de compte SMB, ni mots de passe ZIP (ils doivent être ressaisis après l'importation). Les données de tâches de synchronisation stockées dans l'application sont chiffrées avec une clé conservée dans le trousseau de l'appareil.

### 1.5.supprimer les données stockées dans SMBSync2  

En désinstallant SMBSync2, "1.1. Données fournies par les utilisateurs à SMBSync2" et "1.3. Enregistrement des activités de SMBSync2" seront supprimés de l'appareil.  

- "1.2.Résultat de l'exécution de SMBSync2"  
- Message affiché (environ 5000 lignes)  
- Informations sur la sauvegarde de la liste des tâches  
- Date et heure de la mise à jour du fichier (si le modèle ne permet pas le paramétrage).  
- Informations sauvegardées dans le stockage externe lors de la sauvegarde de la liste des tâches.  

<span style="color : red ;"><u>Avant la version 3.0.0, des données étaient également stockées dans le répertoire "/storage/emulated/0/SMBSync2", qui n'est PAS supprimé lors de la désinstallation — si vous avez mis à niveau depuis une version antérieure, supprimez ce répertoire manuellement dans le gestionnaire de fichiers si vous n'en avez plus besoin.</u></span>

Depuis la version 3.0.0, les fichiers de gestion (résultats d'exécution, messages, données d'horodatage, journaux de résultats) sont stockés dans la zone de stockage privée de l'application (`Android/data/com.sentaroh.android.SMBSync2/files/SMBSync2` par défaut), supprimée automatiquement à la désinstallation et inaccessible aux autres applications.

L’historique et le nettoyage ne peuvent ouvrir ou supprimer que les journaux de résultats dont le nom est généré par l’application et qui se trouvent directement dans le dossier `result_log` du dossier de gestion actuel. Les entrées de l’historique restent visibles même si les journaux sont absents ou stockés ailleurs.

### 2.les autorisations requises pour exécuter l'application.  

### 2.1.Fichiers et stockage  
**Lire le contenu du stockage partagé** / **modifier ou supprimer le contenu du stockage partagé** (Android 10 et antérieur).  
**Autoriser l'application à gérer tous les fichiers de l'appareil** (Android 11 et ultérieur).  
Utilisé pour la synchronisation des fichiers et la lecture/écriture des fichiers de gestion. Sur Android 11 et ultérieur, SMBSync2 nécessite l'« accès à tous les fichiers » pour lire et écrire les fichiers synchronisés dans le stockage interne.

### 2.2.Informations sur la connexion Wi-Fi  
**voir les connexions Wi-Fi**.  
Utilisé pour vérifier l'état du Wi-Fi lorsque la synchronisation commence.  

### 2.3.Autres  
### 2.3.1.View network connections  
Utilisez cette option pour vérifier les connexions réseau lorsque la synchronisation est lancée.  
### 2.3.2.connect and disconnect from Wi-Fi  
Cette fonction est utilisée pour activer/désactiver le Wi-Fi pour la synchronisation programmée sur Andoid 5/6/7/8/9.  
### 2.3.3.Full network access  
Il est utilisé pour synchroniser via le protocole SMB à travers le réseau.  
### 2.3.4.Run at startup  
Utilisé pour effectuer une synchronisation programmée.  
### 2.3.5.Control vibration  
Ceci est utilisé pour notifier l'utilisateur lorsque la synchronisation est terminée.  
### 2.3.6.Prevent device from sleeping  
Utilisé pour démarrer la synchronisation à partir d'une planification ou d'une application externe.  
### 2.3.7.Install shortcuts  
Permet d'ajouter un raccourci de démarrage de la synchronisation sur le bureau.  
### 2.3.8.Alarmes et rappels (accès spécial à l'application, Android 12 et versions ultérieures)  
Utilisé pour démarrer les synchronisations planifiées à l'heure exacte prévue. Si vous ne l'accordez pas, les synchronisations planifiées s'exécutent quand même, mais peuvent démarrer avec jusqu'à une heure de retard environ, et SMBSync2 affiche une notification si le système ne permet pas de démarrer une synchronisation planifiée en arrière-plan.
### 2.3.9.Notifications (Android 13 et versions ultérieures)  
Utilisées pour afficher la progression et les résultats des synchronisations, et pour prévenir lorsqu'une synchronisation planifiée n'a pas pu démarrer en arrière-plan. Si vous ne les accordez pas, les synchronisations et planifications fonctionnent quand même, mais aucune notification n'est affichée. (Sur Android 12 et versions antérieures, les notifications sont affichées sans demande.)