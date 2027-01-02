## 1. Collected data  
### 1.1.Data provided to SMBSync2 from users.  

#### 1.1.1. Data to be saved  
The following data will be saved in the application.  

- File information (directory name, file name)  
- SMB server information if using SMB server (host name/IP address, port number, account name(**<u>\*1</u>**), account password(**<u>\*1</u>**))  
- ZIP file information if using a ZIP file (compression method, encryption method, encryption password(**<u>\*1</u>**))  
- App setting options (warning messages, language and font size, etc.)  
- Application passwords(**<u>\*1</u>**)  

**<u>\*1</u>**Data is encrypted and stored.  

When you replace an unreadable task list by importing a backup, the app keeps the previous encrypted v10 file, if present, in private app storage. The app never restores it automatically.

Earlier imports from v6 or v7 backups may have used the target volume for the source and internal storage for the target. The app does not automatically correct tasks already imported.

The app checks backups locally before showing the import preview. If a record is malformed or the backup exceeds the import limits, no tasks or settings are imported.

#### 1.1.2.Data not to be saved  
The following data will not be saved.  

- Passwords to protect data in "1.4. Writing data outside SMBSync2".  
The password will be discarded and not saved when the process is finished.  

### 1.2.Execution result of SMBSync2  

To recognize numbered copies, SMBSync2 stores destination paths or ZIP entry names and modification times in the management folder. These records can remain when a sync skips a file or its storage is unavailable.

Save the data to the storage area in the application so that the user can check the execution result of SMBSync2.  

- Directory name, file name, execution status  
- File size of synchronized files, file update date and time  
- Error information  

### 1.3.Activity record of SMBSync2  

When logging is enabled, activity data will be stored in the app's memory area for verification of the app's execution results and for technical support. If logging is disabled, data recording will be stopped, however, data already recorded will not be deleted.  

- Device information (manufacturer name, model name, OS version, mount point, app-specific directory, StorageAccessFramework, Storage manager, IP address, WiFi enable/disable, WiFi link speed)  
- SMBSync2 version, SMBSync2 execution options  
- Directory name, file name, execution status  
- File size of synchronized files, file modification date and time  
- Debugging information  
- Error information  

### 1.4.Writing data outside SMBSync2

Temporary backup files use the same protection as the export. An interrupted replacement may leave the previous file as a .bak copy with its original protection. Automatic backups protect SMB credentials and ZIP passwords with keys tied to this installation. Other task details remain readable.

During a sync, the destination folder may contain temporary copies (.tmp) or the previous version of a file (.bak). Files with the .smbsync2- prefix may remain after an interruption. Anyone with access to the folder may be able to read them.

SMBSync2 does not send logs, history, system information or other diagnostic data to developers or external destinations. Log files, history and system information are viewed and managed locally on the device. SMB connections and server searches are limited to local addresses. When you use a server name, the system DNS resolver or a local name service may receive that name.

New diagnostic entries mask the SMB username field. Server names, shares and file paths may still identify you. Existing logs are unchanged.

- By executing "Export settings" from the menu, "1.1. Data provided to SMBSync2 from users" will be exported.  
 Backup files written WITHOUT password protection do not contain SMB account names, SMB account passwords or ZIP passwords (they must be re-entered after importing). Sync task data stored inside the app is encrypted with a key held in the device keystore.

### 1.5.Delete the data stored in SMBSync2  

By uninstalling SMBSync2, "1.1. Data provided by users to SMBSync2" and "1.3. Activity record of SMBSync2" will be deleted from the device.  

- "1.2.Execution result of SMBSync2"  
- Messages displayed (around 5000 lines)  
- Task list save information  
- Date and time the file was updated (if the model does not allow setting)  
- Information saved in the external storage by saving the task list  

<span style="color: red;"><u>On versions before 3.0.0, data was also stored in the "/storage/emulated/0/SMBSync2" directory, which is NOT deleted by uninstalling — if you upgraded from an older version, delete that directory manually with a file manager if you no longer need it.</u></span>

Since version 3.0.0, the management files (execution results, messages, last-modified-time data, result logs) are stored in the application's private storage area (`Android/data/com.sentaroh.android.SMBSync2/files/SMBSync2` by default), which is deleted automatically on uninstall and is not accessible to other applications.

History and cleanup can open or delete only result logs with app-generated names directly inside the current management folder’s `result_log` directory. History entries remain visible even if their logs are missing or stored elsewhere.

### 2.Permissions required to run the application  

### 2.1.Files and storage  
**read the contents of your shared storage** / **modify or delete the contents of your shared storage** (Android 10 and earlier).  
**allow the app to manage all files on the device** (Android 11 and later).  
Used for file synchronization and reading/writing management files. On Android 11 and later, SMBSync2 requires "All files access" to read and write the files you synchronize in the internal storage.

### 2.2.Wi-Fi connection information  
**view Wi-Fi connections**.  
Used to check the Wi-Fi status when synchronization starts.  

### 2.3.Others  
### 2.3.1.View network connections  
Use this to check network connections when starting synchronization.  
### 2.3.2.connect and disconnect from Wi-Fi  
This function is used to turn Wi-Fi on and off for scheduled synchronization in Andoid 5/6/7/8/9.  
### 2.3.3.Full network access  
Use this to synchronize via SMB protocol through the network.  
### 2.3.4.Run at startup  
Used to perform scheduled synchronization.  
### 2.3.5.Control vibration  
Used to notify the user when synchronization is finished.  
### 2.3.6.Prevent device from sleeping  
Used to start synchronization from a schedule or external app.  
### 2.3.7.Install shortcuts  
Used to add sync start shortcuts to the desktop.  
### 2.3.8.Alarms &amp; reminders (special app access, Android 12 and later)  
Used to start scheduled syncs at the exact scheduled time. If you do not grant it, scheduled syncs still run but may start up to about one hour late, and SMBSync2 shows a notification if the system does not allow a scheduled sync to start in the background.
### 2.3.9.Notifications (Android 13 and later)  
Used to show sync progress and results, and to warn when a scheduled sync could not start in the background. If you do not grant it, syncs and schedules still run, but no notifications are shown. (On Android 12 and earlier, notifications are shown without asking.)