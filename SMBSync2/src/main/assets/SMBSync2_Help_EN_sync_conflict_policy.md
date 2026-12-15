### Conflict policy for pre-existing destination files  
Sets what happens when the file to be copied would overwrite a destination file that has **never been synced by this task** (not recorded in the task’s sync history/bookkeeping). A destination file previously written by this task is always updated normally — the policy applies only to pre-existing files that the task does not know.  

- **Overwrite**  
Keeps the previous SMBSync2 behaviour: the destination file is simply overwritten.  

- **Confirm each**  
During a manually started sync, a dialog asks for every such collision: Overwrite / Don’t copy / “Overwrite all” and “Skip all” apply to the remaining files of the run. When the sync is started automatically (schedule, external trigger, shortcut) no dialog can be shown, so the **Keep both copies** rule below is used instead. Cancelling the dialog cancels the sync task.  

- **Keep both copies**  
Nothing is ever overwritten. For each collision:  
    - same size → the file is skipped (reported as “skipped due to name conflict, same size”), assuming the same content;  
    - different size → the incoming file is saved with a number appended before the extension (“photo (1).jpg”, then “photo (2).jpg”). If no free name is found, the file is skipped and reported.  

If a single folder produces more than 25 such conflicts (configurable in Settings), the remaining collisions in that folder are skipped automatically and reported in the sync messages — the end-of-sync notification shows the number and where to review the list. This prevents a misconfigured first sync from creating hundreds of duplicates.  

### Result reporting  
Every skipped or renamed file is listed in the sync messages (History), the task summary shows the counts, and the completion notification points to the list when files were skipped.  
