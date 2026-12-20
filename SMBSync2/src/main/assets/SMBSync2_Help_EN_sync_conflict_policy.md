### Conflict policy for pre-existing destination files  
Sets what happens when the file to be copied would overwrite a destination file that is **not recorded in the sync bookkeeping of this task**. Bookkeeping is kept only where modification times cannot be trusted or set (some external storage, or the "obtain last modification time of files from SMBSync2 application custom list" option) — on internal storage, SMB and ZIP destinations every existing destination file counts as pre-existing, **including files this task copied earlier** — with one exception: copies that "Keep both copies" itself saved with a number appended ("photo (1).jpg") are remembered, so a later change to the master updates the kept copy instead of creating a further numbered copy. Under "Keep both copies", a same-size edit of any other such file is skipped as assumed identical. Where bookkeeping is kept, a destination file this task wrote before is always updated normally.  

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
Every skipped or renamed file is listed in the sync messages (Messages), the task summary shows the counts, and the completion notification shows the number when files were skipped — open the app and check the sync messages (Messages).  
