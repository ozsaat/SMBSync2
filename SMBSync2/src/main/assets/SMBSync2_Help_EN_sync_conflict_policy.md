### Conflict policy for pre-existing destination files  
This setting controls how a task handles a destination file that SMBSync2 does not recognize. On internal storage, SMB and ZIP, even a file copied earlier can count as a conflict. SMBSync2 records numbered copies and also tracks ordinary files when it manages modification times. Tasks share this list. For ZIP files the list records the entry name without the archive name. Identical entry names and modification times in different archives can match the same record.

- **Overwrite**  
Keeps the previous SMBSync2 behaviour: the destination file is simply overwritten.  

- **Confirm each**  
During a manually started sync, a dialog asks for every such collision: Overwrite / Don’t copy / “Overwrite all” and “Skip all” apply to the remaining files of the run. When the sync is started automatically (schedule, external trigger, shortcut) no dialog can be shown, so the **Keep both copies** rule below is used instead. Cancelling the dialog cancels the sync task.  

- **Keep both copies**  
The original stays in place. SMBSync2 remembers numbered copies even when a later sync only processes other files. It can update a numbered copy if its path and modification time still match the saved record. If saving the list fails, check the copies before syncing again. For an unrecognized file the following rules apply.
    - same size → the file is skipped (reported as “skipped due to name conflict, same size”), assuming the same content;  
    - different size → the incoming file is saved with a number appended before the extension (“photo (1).jpg”, then “photo (2).jpg”). If no free name is found, the file is skipped and reported.  

If a single folder produces more than 25 such conflicts (configurable in Settings), the remaining collisions in that folder are skipped automatically and reported in the sync messages — the end-of-sync notification shows the number and where to review the list. This prevents a misconfigured first sync from creating hundreds of duplicates.  

### Result reporting  
Every skipped or renamed file is listed in the sync messages (Messages), the task summary shows the counts, and the completion notification shows the number when files were skipped — open the app and check the sync messages (Messages).  
