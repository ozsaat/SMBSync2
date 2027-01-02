### Change execution order  
You can change the order by long-pressing a task to select it, then using Move up or Move down in the selection bar.  
You cannot change the order when multiple tasks are selected. Please deselect the other tasks before reordering.  

### Remove from list  
Long-press a task to enter selection mode, then tap Delete task in the selection bar. Deleted tasks can be restored from the Undo message.  
Undo applies only to the latest deletion. It skips tasks whose names are already in use. If you changed a schedule’s task list, check it after undoing the deletion.

### Add to list  
Tap the add (+) button at the bottom right of the Tasks screen, or tap Create sync task when the task list is empty.  

### Recover the task list
The task list could not be read completely. Tasks and automatic backups are paused. Restart the app to retry or use Import settings to restore a backup.

When you replace an unreadable task list by importing a backup, the app keeps the previous encrypted v10 file, if present, in private app storage. The app never restores it automatically.

### Unsupported version
This version cannot read the task list. Update the app before running or saving tasks.

### Check folders after importing an older backup
Earlier imports from v6 or v7 backups may have used the target volume for the source and internal storage for the target. The app does not automatically correct tasks already imported.

Before running a task or enabling its schedule, open it in Tasks. Compare the storage volume and full folder path for both source and destination with your original setup. Correct any differences and save the task.

The app checks backups locally before showing the import preview. If a record is malformed or the backup exceeds the import limits, no tasks or settings are imported.

If credentials could not be restored, enter them again before syncing. Reconnect the selected storage volumes and check that neither folder contains the other. Keep the output ZIP outside the source folder.

SMBSync2 reopens each export to check it. If saving fails, check storage access and free space. After verifying a new automatic backup, the app removes older automatic backups to keep up to 50. A cleanup warning after a successful save means the new backup is usable, but extra files may remain.
