@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2

import com.sentaroh.jcifs.JcifsAuth
import com.sentaroh.smbsync2.sync.SyncConflictPolicyResolver
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.util.TimeZone

/**
 * Created by sentaroh on 2018/03/21.
 *
 * phase16: converted Java → Kotlin. Pins (SyncTaskItemTest +
 * SyncTaskItemSerialFormTest + SyncTaskItemIsSameTest +
 * SyncTaskItemFixtureTest + SerializableBoundaryInventoryTest):
 * - private field NAMES feed the serialisation wire (svUID 1L; 105
 *   fields since phase34 — the conflict-policy field is the 105th; the FULLWIDTH-K identifier `syncTasｋGroup` U+FF4B is
 *   preserved byte-for-byte — DO NOT "clean" it, the ObjectStreamClass
 *   pin + fixture byte-identity catch any rename);
 * - syncTaskIsRunning IS a serialised field (despite the "//Not save
 *   variables" comment it rides the stream — pinned);
 * - clone() is the serialisation-based deep copy, public, typed return;
 * - the three static *ValueArray helpers + getSyncFilter*ByIndex keep
 *   exact sentinel behaviour (out-of-range falls to the SIZE type's
 *   "NONE" for SizeUnit+DateType — an upstream copy-paste quirk, pinned
 *   verbatim; SizeType's else is its own legit NONE default);
 * - @JvmField on the public static String[]/int[] arrays: Java callers
 *   consume them directly, indexed positionally
 *   (SYNC_OPTION_OFFSET_OF_DST_LIST[i] in SyncTaskEditor) — element
 *   order is spinner-position-load-bearing (pinned by
 *   SyncTaskItemValueArrayOrderTest);
 * - public constants: companion `const val` exposes real static fields the
 *   Java callers bind to (SyncTaskItem.SYNC_TASK_TYPE_MIRROR etc.);
 * - the status aliases to SyncHistoryItem's constants are kept as
 *   compile-time references;
 * - isSame() keeps its exact participant set, including the
 *   commented-out isSyncTaskNameError discriminator preserved verbatim
 *   in the body (vintage upstream quirk);
 * - NO data class: auto equals diverges from isSame()/serialisation.
 *
 * ktlint suppression (reviewed, load-bearing):
 * - property-naming: the private field names are the serialisation
 *   wire (all 104, incl. the fullwidth-k field), and a few vintage
 *   upstream non-camelCase identifiers are kept verbatim (the capital-S
 *   SyncOptionEnsureTargetIsExactMirror field; clone()'s ba_buff and
 *   isSame()'s ff_/df_/wap_/wad_cmp1/2 locals) — renaming mints
 *   serial-form drift or rewrites the serialisation deep-copy body.
 */
@Suppress("ktlint:standard:property-naming")
class SyncTaskItem :
    Serializable,
    Cloneable {
    private var syncTaskName = ""

    // THE fullwidth-k field (U+FF4B in syncTasｋGroup) — pinned verbatim
    private var syncTasｋGroup = ""

    private var syncTaskEnabled = true
    private var isChecked = false

    private var syncOptionSyncTestMode = false

    private var syncTaskPosition = 0

    private var syncTaskType: String = SYNC_TASK_TYPE_DEFAULT

    private var syncTwoWayConflictOption: String = SYNC_TASK_TWO_WAY_OPTION_DEFAULT
    private var syncTwoWayConflictKeepConflictFile = false

    private var syncTaskMasterFolderType: String = SYNC_FOLDER_TYPE_DEFAULT

    private var syncTaskMasterFolderDirName = ""
    private var syncTaskMasterLocalMountPoint = ""
    private var syncTaskMasterFolderSmbShareName = ""
    private var syncTaskMasterFolderSmbIpAddress = ""
    private var syncTaskMasterFolderSmbHostName = ""
    private var syncTaskMasterFolderSmbPortNumber: String = SYNC_FOLDER_SMB_PORT_DEFAULT
    private var syncTaskMasterFolderSmbUserName = ""
    private var syncTaskMasterFolderSmbPassword = ""
    private var syncTaskMasterFolderSmbDomain = ""
    private var syncTaskMasterFolderSmbProtocol: String = SYNC_FOLDER_SMB_PROTOCOL_DEFAULT
    private var syncTaskMasterFolderSmbIpcSigningEnforced = true

    private var syncTaskMasterFolderSmbUseSmb2Negotiation = false

    private var syncTaskMasterFolderRemovableStorageID = ""

    private var syncTaskTargetFolderType: String = SYNC_FOLDER_TYPE_INTERNAL
    private var syncTaskTargetFolderDirName = ""
    private var syncTaskTargetLocalMountPoint = ""
    private var syncTaskTargetFolderSmbShareName = ""
    private var syncTaskTargetFolderSmbIpAddress = ""
    private var syncTaskTargetFolderSmbHostName = ""
    private var syncTaskTargetFolderSmbPortNumber = ""
    private var syncTaskTargetFolderSmbUserName = ""
    private var syncTaskTargetFolderSmbPassword = ""
    private var syncTaskTargetFolderSmbDomain = ""
    private var syncTaskTargetFolderSmbProtocol: String = SYNC_FOLDER_SMB_PROTOCOL_DEFAULT
    private var syncTaskTargetFolderSmbIpcSigningEnforced = true

    private var syncTaskTargetFolderSmbUseSmb2Negotiation = false

    private var syncTaskTargetFolderRemovableStorageID = ""

    private var syncTaskTargetZipFileName = ""
    private var syncTaskTargetZipCompOptionCompLevel: String = ZIP_OPTION_COMP_LEVEL_DEFAULT
    private var syncTaskTargetZipCompOptionCompMethod: String = ZIP_OPTION_COMP_METHOD_DEFAULT
    private var syncTaskTargetZipCompOptionEncrypt: String = ZIP_OPTION_ENCRYPT_DEFAULT
    private var syncTaskTargetZipCompOptionPassword = ""
    private var syncTaskTargetZipCompOptionEncoding = "UTF-8"
    private var syncTaskTargetZipUseSdcard = false
    private var syncTaskTargetZipUseUsb = false

    private var syncFileTypeAudio = false
    private var syncFileTypeImage = false
    private var syncFileTypeVideo = false

    private var syncFileFilter: ArrayList<String> = ArrayList()
    private var syncDirFilter: ArrayList<String> = ArrayList()

    private var syncOptionRootDirFileToBeProcessed = true
    private var syncOptionProcessOverrideCopyMove = true
    private var syncOptionConfirmOverrideDelete = true
    private var syncOptionForceLastModifiedUseSmbsync = false
    private var syncOptionNotUsedLastModifiedForRemote = false

    private var syncOptionRetryCount: String = NETWORK_ERROR_RETRY_COUNT_DEFAULT
    private var syncOptionSyncEmptyDir = true
    private var syncTaskTargetUseTakenDateTimeForDirectoryNameKeyword = false
    private var syncOptionSyncHiddenFile = true
    private var syncOptionSyncHiddenDir = true
    private var syncOptionSyncSubDir = true

    private var syncOptionUseSmallIoBuffer = false

    private var syncOptionDeterminChangedFileBySize = true
    private var syncOptionDeterminChangedFileByTime = true
    private var syncOptionDeterminChangedFileByTimeValue: Int = SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_DEFAULT // Seconds

    private var syncOptionDoNotUseRenameWhenSmbFileWrite = false

    private var syncOptionUseExtendedDirectoryFilter1 = false

    private var syncOptionDeleteFirstWhenMirror = false
    private var SyncOptionEnsureTargetIsExactMirror = false

    private var syncOptionWifiStatus: String = SYNC_WIFI_STATUS_WIFI_DEFAULT
    private var syncTaskSkipIfConnectAnotherWifiSsid = false

    private var syncOptionSyncOnlyCharging = false

    private var syncOptionSyncAllowGlobalIpAddress = false

    private var syncLastSyncTime = ""
    private var syncLastSyncResult = SYNC_STATUS_DEFAULT

    // Not save variables
    private var syncTaskIsRunning = false

    private var syncTaskArchiveRenameFileTemplate = "DSC_%DATE%"
    private var syncTaskArchiveSaveDirectoryTemplate: String = PICTURE_ARCHIVE_RENAME_KEYWORD_YEAR

    private var syncTaskArchiveRenameWhenArchive = true

    private var syncTaskArchiveRetentionPeriod: Int = PICTURE_ARCHIVE_RETAIN_FOR_A_DEFAULT

    private var syncTaskArchiveCreateDirectory = false

    private var syncTaskArchiveEnable = true

    private var syncTaskArchiveSuffixDigit = PICTURE_ARCHIVE_SUFFIX_DIGIT_DEFAULT.toString()

    private var syncOptionDeterminChangedFileSizeGreaterThanTargetFile = false

    private var syncSyncOptionIgnoreFileSize0ByteFile = false

    private var syncSyncOptionMaxFileNameLength = 255

    private var syncFilterFileSizeValue: String = FILTER_FILE_SIZE_VALUE_DEFAULT

    private var syncFilterFileSizeType: String = FILTER_FILE_SIZE_TYPE_DEFAULT

    private var syncFilterFileSizeUnit: String = FILTER_FILE_SIZE_UNIT_DEFAULT

    private var syncFilterFileDateValue: String = FILTER_FILE_DATE_VALUE_DEFAULT

    private var syncFilterFileDateType: String = FILTER_FILE_DATE_TYPE_DEFAULT

    private var syncOptionUseDirectoryFilterV2 = false

    private var syncOptionWifiConnectedAccessPointWhiteList: ArrayList<String> = ArrayList()

    private var syncOptionWifiConnectedAddressWhiteList: ArrayList<String> = ArrayList()

    private var syncOptionConfirmNotExistsExifDate = true

    private var syncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile = false

    private var syncOptionIgnoreDstDifference = false

    private var syncOptionOffsetOfDst: Int = SYNC_OPTION_OFFSET_OF_DST_DEFAULT

    private var syncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters = false

    private var syncOptionMoveOnlyRemoveMasterDirectoryIfEmpty = false

    // phase34: per-task "Conflict policy for pre-existing destination
    // files" (SyncConflictPolicyResolver owns the decision core).
    // DEFAULT "OW" = the absence-of-field behaviour — existing tasks
    // stay byte-identical to 3.3.0 semantics.
    //
    // NULLABLE-BACKED BY NECESSITY (witnessed red-first by the v1
    // fixture round of SyncTaskItemFixtureTest): Java deserialisation
    // does NOT run field initialisers — an OLD (pre-phase34, 104-field)
    // stream deserialises this field as Java null, whatever the
    // declared type says. The absence-of-field default is therefore
    // modelled by the ACCESSOR's elvis, never by the initialiser; a
    // non-null-typed field here would hand a null to Kotlin
    // non-null parameters downstream (the phase15 Intrinsics-boundary
    // crash class). The wire descriptor is unaffected ("L" +
    // Ljava/lang/String; for String? and String alike); NEW writers
    // store a domain value in practice (initialiser + text-reader
    // domain guard + the 34e editor spinner binding the pinned value
    // array — the SETTER stores as-given; re-import validation is the
    // reader guard's job), so only old streams carry null, and only
    // the accessor + isSame's accessor-pair ever observe it.
    private var syncOptionConflictPolicy: String? =
        SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_OVERWRITE

    private var syncMasterFolderError: Int = SyncTaskItem.SYNC_FOLDER_ERROR_NO_ERROR
    private var syncTargetFolderError: Int = SyncTaskItem.SYNC_FOLDER_ERROR_NO_ERROR
    private var isSyncTaskNameError = false
    private var isSyncTaskWifiOptionError = false

    constructor(stn: String, pfa: Boolean, ic: Boolean) {
        syncTaskName = stn
        syncTaskEnabled = pfa
        isChecked = ic
        initOffsetOfDst()
    }

    constructor() {
        initOffsetOfDst()
    }

    fun initOffsetOfDst() {
        if (TimeZone.getDefault().useDaylightTime()) {
            setSyncOptionOffsetOfDst(TimeZone.getDefault().getDSTSavings() / (60 * 1000))
        } else {
            setSyncOptionOffsetOfDst(SYNC_OPTION_OFFSET_OF_DST_DEFAULT)
        }
    }

    public override fun clone(): SyncTaskItem {
        var npfli: SyncTaskItem? = null
        try {
            val baos = ByteArrayOutputStream()
            val oos = ObjectOutputStream(baos)
            oos.writeObject(this)
            oos.flush()
            oos.close()
            baos.flush()
            val ba_buff = baos.toByteArray()
            baos.close()
            val bais = ByteArrayInputStream(ba_buff)
            val ois = ObjectInputStream(bais)
            npfli = ois.readObject() as SyncTaskItem
            ois.close()
            bais.close()
        } catch (e: IOException) {
            e.printStackTrace()
        } catch (e: ClassNotFoundException) {
            e.printStackTrace()
        }
        return npfli!!
    }

    fun getSyncTaskName(): String = syncTaskName

    fun getSyncTaskType(): String = syncTaskType

    fun setSyncTaskType(p: String) {
        syncTaskType = p
    }

    fun setSyncTaskAuto(p: Boolean) {
        syncTaskEnabled = p
    }

    fun isSyncTaskAuto(): Boolean = syncTaskEnabled

    fun getSyncTaskGroup(): String = syncTasｋGroup

    fun setSyncTaskGroup(grp_name: String) {
        syncTasｋGroup = grp_name
    }

    fun setSyncTwoWayConflictFileRule(p: String) {
        syncTwoWayConflictOption = p
    }

    fun getSyncTwoWayConflictFileRule(): String = syncTwoWayConflictOption

    fun setSyncTwoWayKeepConflictFile(keep_file: Boolean) {
        syncTwoWayConflictKeepConflictFile = keep_file
    }

    fun isSyncTwoWayKeepConflictFile(): Boolean = syncTwoWayConflictKeepConflictFile

    fun getMasterSmbUserName(): String = syncTaskMasterFolderSmbUserName

    fun getMasterSmbPassword(): String = syncTaskMasterFolderSmbPassword

    fun getMasterSmbShareName(): String = syncTaskMasterFolderSmbShareName

    fun getMasterDirectoryName(): String = syncTaskMasterFolderDirName

    fun getMasterLocalMountPoint(): String = syncTaskMasterLocalMountPoint

    fun getMasterSmbAddr(): String = syncTaskMasterFolderSmbIpAddress

    fun getMasterSmbPort(): String = syncTaskMasterFolderSmbPortNumber

    fun getMasterSmbHostName(): String = syncTaskMasterFolderSmbHostName

    fun getMasterSmbDomain(): String = syncTaskMasterFolderSmbDomain

    fun getMasterSmbProtocol(): String = syncTaskMasterFolderSmbProtocol

    fun setMasterSmbProtocol(proto: String) {
        syncTaskMasterFolderSmbProtocol = proto
    }

    fun getMasterRemovableStorageID(): String = syncTaskMasterFolderRemovableStorageID

    fun isMasterSmbIpcSigningEnforced(): Boolean = syncTaskMasterFolderSmbIpcSigningEnforced

    fun setMasterSmbIpcSigningEnforced(enforced: Boolean) {
        syncTaskMasterFolderSmbIpcSigningEnforced = enforced
    }

    fun isMasterSmbUseSmb2Negotiation(): Boolean = syncTaskMasterFolderSmbUseSmb2Negotiation

    fun setMasterSmbUseSmb2Negotiation(smb2: Boolean) {
        syncTaskMasterFolderSmbUseSmb2Negotiation = smb2
    }

    fun getMasterFolderType(): String = syncTaskMasterFolderType

    fun getTargetSmbUserName(): String = syncTaskTargetFolderSmbUserName

    fun getTargetSmbPassword(): String = syncTaskTargetFolderSmbPassword

    fun getTargetSmbShareName(): String = syncTaskTargetFolderSmbShareName

    fun getTargetDirectoryName(): String = syncTaskTargetFolderDirName

    fun getTargetLocalMountPoint(): String = syncTaskTargetLocalMountPoint

    fun getTargetSmbAddr(): String = syncTaskTargetFolderSmbIpAddress

    fun getTargetSmbPort(): String = syncTaskTargetFolderSmbPortNumber

    fun getTargetSmbHostName(): String = syncTaskTargetFolderSmbHostName

    fun getTargetSmbDomain(): String = syncTaskTargetFolderSmbDomain

    fun getTargetSmbProtocol(): String = syncTaskTargetFolderSmbProtocol

    fun setTargetSmbProtocol(proto: String) {
        syncTaskTargetFolderSmbProtocol = proto
    }

    fun isTargetSmbIpcSigningEnforced(): Boolean = syncTaskTargetFolderSmbIpcSigningEnforced

    fun setTargetSmbIpcSigningEnforced(enforced: Boolean) {
        syncTaskTargetFolderSmbIpcSigningEnforced = enforced
    }

    fun isTargetSmbUseSmb2Negotiation(): Boolean = syncTaskTargetFolderSmbUseSmb2Negotiation

    fun setTargetSmbUseSmb2Negotiation(smb2: Boolean) {
        syncTaskTargetFolderSmbUseSmb2Negotiation = smb2
    }

    fun getTargetRemovableStorageID(): String = syncTaskTargetFolderRemovableStorageID

    fun getTargetZipOutputFileName(): String = syncTaskTargetZipFileName

    fun getTargetFolderType(): String = syncTaskTargetFolderType

    fun getTargetZipCompressionLevel(): String = syncTaskTargetZipCompOptionCompLevel

    fun setTargetZipCompressionLevel(p: String) {
        syncTaskTargetZipCompOptionCompLevel = p
    }

    fun getTargetZipCompressionMethod(): String = syncTaskTargetZipCompOptionCompMethod

    fun setTargetZipCompressionMethod(p: String) {
        syncTaskTargetZipCompOptionCompMethod = p
    }

    fun getTargetZipEncryptMethod(): String = syncTaskTargetZipCompOptionEncrypt

    fun setTargetZipEncryptMethod(p: String) {
        syncTaskTargetZipCompOptionEncrypt = p
    }

    fun getTargetZipPassword(): String = syncTaskTargetZipCompOptionPassword

    fun setTargetZipPassword(p: String) {
        syncTaskTargetZipCompOptionPassword = p
    }

    fun isTargetZipUseExternalSdcard(): Boolean = syncTaskTargetZipUseSdcard

    fun setTargetZipUseExternalSdcard(p: Boolean) {
        syncTaskTargetZipUseSdcard = p
    }

    fun isTargetZipUseUsb(): Boolean = syncTaskTargetZipUseUsb

    fun setTargetZipUseUsb(p: Boolean) {
        syncTaskTargetZipUseUsb = p
    }

    fun getTargetZipFileNameEncoding(): String = syncTaskTargetZipCompOptionEncoding

    fun setTargetZipFileNameEncoding(p: String) {
        syncTaskTargetZipCompOptionEncoding = p
    }

    fun getArchiveSuffixOption(): String = syncTaskArchiveSuffixDigit

    fun setArchiveSuffixOption(digit: String) {
        syncTaskArchiveSuffixDigit = digit
    }

    fun getArchiveRenameFileTemplate(): String = syncTaskArchiveRenameFileTemplate

    fun setArchiveRenameFileTemplate(template: String) {
        syncTaskArchiveRenameFileTemplate = template
    }

    fun getArchiveCreateDirectoryTemplate(): String = syncTaskArchiveSaveDirectoryTemplate

    fun setArchiveCreateDirectoryTemplate(template: String) {
        syncTaskArchiveSaveDirectoryTemplate = template
    }

    fun isArchiveUseRename(): Boolean = syncTaskArchiveRenameWhenArchive

    fun setArchiveUseRename(rename: Boolean) {
        syncTaskArchiveRenameWhenArchive = rename
    }

    fun getArchiveRetentionPeriod(): Int = syncTaskArchiveRetentionPeriod

    fun setArchiveRetentionPeriod(period: Int) {
        syncTaskArchiveRetentionPeriod = period
    }

    fun isArchiveCreateDirectory(): Boolean = syncTaskArchiveCreateDirectory

    fun setArchiveCreateDirectory(cretae: Boolean) {
        syncTaskArchiveCreateDirectory = cretae
    }

    fun isSyncDifferentFileSizeGreaterThanTagetFile(): Boolean = syncOptionDeterminChangedFileSizeGreaterThanTargetFile

    fun setSyncDifferentFileSizeGreaterThanTagetFile(p: Boolean) {
        syncOptionDeterminChangedFileSizeGreaterThanTargetFile = p
    }

    fun getFileFilter(): ArrayList<String> = syncFileFilter

    fun getDirFilter(): ArrayList<String> = syncDirFilter

    fun isSyncProcessRootDirFile(): Boolean = syncOptionRootDirFileToBeProcessed

    fun setSyncProcessRootDirFile(p: Boolean) {
        syncOptionRootDirFileToBeProcessed = p
    }

    fun isSyncOverrideCopyMoveFile(): Boolean = syncOptionProcessOverrideCopyMove

    fun setSyncOverrideCopyMoveFile(p: Boolean) {
        syncOptionProcessOverrideCopyMove = p
    }

    fun isSyncConfirmOverrideOrDelete(): Boolean = syncOptionConfirmOverrideDelete

    fun setSyncConfirmOverrideOrDelete(p: Boolean) {
        syncOptionConfirmOverrideDelete = p
    }

    fun isSyncDetectLastModifiedBySmbsync(): Boolean = syncOptionForceLastModifiedUseSmbsync

    fun setSyncDetectLastModidiedBySmbsync(p: Boolean) {
        syncOptionForceLastModifiedUseSmbsync = p
    }

    fun isSyncOptionIgnoreFileSize0ByteFile(): Boolean = syncSyncOptionIgnoreFileSize0ByteFile

    fun setSyncOptionIgnoreFileSize0ByteFile(p: Boolean) {
        syncSyncOptionIgnoreFileSize0ByteFile = p
    }

    fun isChecked(): Boolean = isChecked

    fun setChecked(p: Boolean) {
        isChecked = p
    }

    fun isSyncDoNotResetFileLastModified(): Boolean = syncOptionNotUsedLastModifiedForRemote

    fun setSyncDoNotResetFileLastModified(p: Boolean) {
        syncOptionNotUsedLastModifiedForRemote = p
    }

    fun setSyncTaskName(p: String) {
        syncTaskName = p
    }

    fun setMasterSmbUserName(p: String) {
        syncTaskMasterFolderSmbUserName = p
    }

    fun setMasterSmbPassword(p: String) {
        syncTaskMasterFolderSmbPassword = p
    }

    fun setMasterSmbShareName(p: String) {
        syncTaskMasterFolderSmbShareName = p
    }

    fun setMasterDirectoryName(p: String) {
        syncTaskMasterFolderDirName = p
    }

    fun setMasterLocalMountPoint(mp: String) {
        syncTaskMasterLocalMountPoint = mp
    }

    fun setMasterSmbAddr(p: String) {
        syncTaskMasterFolderSmbIpAddress = p
    }

    fun setMasterSmbPort(p: String) {
        syncTaskMasterFolderSmbPortNumber = p
    }

    fun setMasterSmbHostName(p: String) {
        syncTaskMasterFolderSmbHostName = p
    }

    fun setMasterSmbDomain(p: String) {
        syncTaskMasterFolderSmbDomain = p
    }

    fun setMasterRemovableStorageID(p: String) {
        syncTaskMasterFolderRemovableStorageID = p
    }

    fun setMasterFolderType(p: String) {
        syncTaskMasterFolderType = p
    }

    fun setTargetZipOutputFileName(p: String) {
        syncTaskTargetZipFileName = p
    }

    fun setTargetSmbUserName(p: String) {
        syncTaskTargetFolderSmbUserName = p
    }

    fun setTargetSmbPassword(p: String) {
        syncTaskTargetFolderSmbPassword = p
    }

    fun setTargetSmbShareName(p: String) {
        syncTaskTargetFolderSmbShareName = p
    }

    fun setTargetDirectoryName(p: String) {
        syncTaskTargetFolderDirName = p
    }

    fun setTargetLocalMountPoint(mp: String) {
        syncTaskTargetLocalMountPoint = mp
    }

    fun setTargetSmbAddr(p: String) {
        syncTaskTargetFolderSmbIpAddress = p
    }

    fun setTargetSmbPort(p: String) {
        syncTaskTargetFolderSmbPortNumber = p
    }

    fun setTargetSmbHostname(p: String) {
        syncTaskTargetFolderSmbHostName = p
    }

    fun setTargetSmbDomain(p: String) {
        syncTaskTargetFolderSmbDomain = p
    }

    fun setTargetRemovableStorageID(p: String) {
        syncTaskTargetFolderRemovableStorageID = p
    }

    fun setTargetFolderType(p: String) {
        syncTaskTargetFolderType = p
    }

    fun isTargetUseTakenDateTimeToDirectoryNameKeyword(): Boolean = syncTaskTargetUseTakenDateTimeForDirectoryNameKeyword

    fun setTargetUseTakenDateTimeToDirectoryNameKeyword(p: Boolean) {
        syncTaskTargetUseTakenDateTimeForDirectoryNameKeyword = p
    }

    fun isSyncFileTypeAudio(): Boolean = syncFileTypeAudio

    fun setSyncFileTypeAudio(p: Boolean) {
        syncFileTypeAudio = p
    }

    fun isSyncFileTypeImage(): Boolean = syncFileTypeImage

    fun setSyncFileTypeImage(p: Boolean) {
        syncFileTypeImage = p
    }

    fun isSyncFileTypeVideo(): Boolean = syncFileTypeVideo

    fun setSyncFileTypeVideo(p: Boolean) {
        syncFileTypeVideo = p
    }

    fun setFileFilter(p: ArrayList<String>) {
        syncFileFilter = p
    }

    fun setDirFilter(p: ArrayList<String>) {
        syncDirFilter = p
    }

    fun getSyncOptionMaxFileNameLength(): Int = syncSyncOptionMaxFileNameLength

    fun getSyncFilterFileSizeValue(): String = syncFilterFileSizeValue

    fun setSyncFilterFileSizeValue(p: String) {
        syncFilterFileSizeValue = p
    }

    fun getSyncFilterFileSizeType(): String = syncFilterFileSizeType

    fun setSyncFilterFileSizeType(p: String) {
        syncFilterFileSizeType = p
    }

    fun getSyncFilterFileSizeUnit(): String = syncFilterFileSizeUnit

    fun setSyncFilterFileSizeUnit(p: String) {
        syncFilterFileSizeUnit = p
    }

    fun getSyncFilterFileDateValue(): String = syncFilterFileDateValue

    fun setSyncFilterFileDateValue(p: String) {
        syncFilterFileDateValue = p
    }

    fun getSyncFilterFileDateType(): String = syncFilterFileDateType

    fun setSyncFilterFileDateType(p: String) {
        syncFilterFileDateType = p
    }

    fun getSyncOptionRetryCount(): String = syncOptionRetryCount

    fun setSyncOptionRetryCount(p: String) {
        syncOptionRetryCount = p
    }

    fun isSyncOptionSyncEmptyDirectory(): Boolean = syncOptionSyncEmptyDir

    fun setSyncOptionSyncEmptyDirectory(p: Boolean) {
        syncOptionSyncEmptyDir = p
    }

    fun isSyncOptionSyncHiddenFile(): Boolean = syncOptionSyncHiddenFile

    fun setSyncOptionSyncHiddenFile(p: Boolean) {
        syncOptionSyncHiddenFile = p
    }

    fun isSyncOptionSyncHiddenDirectory(): Boolean = syncOptionSyncHiddenDir

    fun setSyncOptionSyncHiddenDirectory(p: Boolean) {
        syncOptionSyncHiddenDir = p
    }

    fun isSyncOptionSyncSubDirectory(): Boolean = syncOptionSyncSubDir

    fun setSyncOptionSyncSubDirectory(p: Boolean) {
        syncOptionSyncSubDir = p
    }

    fun isSyncOptionUseSmallIoBuffer(): Boolean = syncOptionUseSmallIoBuffer

    fun setSyncOptionUseSmallIoBuffer(p: Boolean) {
        syncOptionUseSmallIoBuffer = p
    }

    fun isSyncTestMode(): Boolean = syncOptionSyncTestMode

    fun setSyncTestMode(p: Boolean) {
        syncOptionSyncTestMode = p
    }

    fun isSyncOptionDifferentFileBySize(): Boolean = syncOptionDeterminChangedFileBySize

    fun setSyncOptionDifferentFileBySize(p: Boolean) {
        syncOptionDeterminChangedFileBySize = p
    }

    fun isSyncOptionDifferentFileByTime(): Boolean = syncOptionDeterminChangedFileByTime

    fun setSyncOptionDifferentFileByTime(p: Boolean) {
        syncOptionDeterminChangedFileByTime = p
    }

    fun getSyncOptionDifferentFileAllowableTime(): Int = syncOptionDeterminChangedFileByTimeValue

    fun setSyncOptionDifferentFileAllowableTime(p: Int) {
        syncOptionDeterminChangedFileByTimeValue = p
    }

    fun isSyncOptionUseExtendedDirectoryFilter1(): Boolean = syncOptionUseExtendedDirectoryFilter1

    fun setSyncOptionUseExtendedDirectoryFilter1(p: Boolean) {
        syncOptionUseExtendedDirectoryFilter1 = p
    }

    fun isSyncOptionUseDirectoryFilterV2(): Boolean = syncOptionUseDirectoryFilterV2

    fun setsyncOptionUseDirectoryFilterV2(p: Boolean) {
        syncOptionUseDirectoryFilterV2 = p
    }

    fun getSyncOptionWifiStatusOption(): String = syncOptionWifiStatus

    fun setSyncOptionWifiStatusOption(p: String) {
        syncOptionWifiStatus = p
    }

    fun getSyncOptionWifiConnectedAccessPointWhiteList(): ArrayList<String> = syncOptionWifiConnectedAccessPointWhiteList

    fun setSyncOptionWifiConnectedAccessPointWhiteList(p: ArrayList<String>) {
        syncOptionWifiConnectedAccessPointWhiteList = p
    }

    fun getSyncOptionWifiConnectedAddressWhiteList(): ArrayList<String> = syncOptionWifiConnectedAddressWhiteList

    fun setSyncOptionWifiConnectedAddressWhiteList(p: ArrayList<String>) {
        syncOptionWifiConnectedAddressWhiteList = p
    }

    fun isSyncOptionTaskSkipIfConnectAnotherWifiSsid(): Boolean = syncTaskSkipIfConnectAnotherWifiSsid

    fun setSyncOptionTaskSkipIfConnectAnotherWifiSsid(skip: Boolean) {
        syncTaskSkipIfConnectAnotherWifiSsid = skip
    }

    fun setSyncOptionSyncWhenCharging(charging: Boolean) {
        syncOptionSyncOnlyCharging = charging
    }

    fun isSyncOptionSyncWhenCharging(): Boolean = syncOptionSyncOnlyCharging

    fun setSyncOptionDeleteFirstWhenMirror(first: Boolean) {
        syncOptionDeleteFirstWhenMirror = first
    }

    fun isSyncOptionDeleteFirstWhenMirror(): Boolean = syncOptionDeleteFirstWhenMirror

    fun setSyncOptionEnsureTargetIsExactMirror(first: Boolean) {
        SyncOptionEnsureTargetIsExactMirror = first
    }

    fun isSyncOptionEnsureTargetIsExactMirror(): Boolean = SyncOptionEnsureTargetIsExactMirror

    fun setSyncOptionConfirmNotExistsExifDate(enabled: Boolean) {
        syncOptionConfirmNotExistsExifDate = enabled
    }

    fun isSyncOptionConfirmNotExistsExifDate(): Boolean = syncOptionConfirmNotExistsExifDate

    fun setSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile(enabled: Boolean) {
        syncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile = enabled
    }

    fun isSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile(): Boolean =
        syncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile

    fun setSyncOptionIgnoreDstDifference(enabled: Boolean) {
        syncOptionIgnoreDstDifference = enabled
    }

    fun isSyncOptionIgnoreDstDifference(): Boolean = syncOptionIgnoreDstDifference

    fun setSyncOptionOffsetOfDst(offset: Int) {
        syncOptionOffsetOfDst = offset
    }

    fun getSyncOptionOffsetOfDst(): Int = syncOptionOffsetOfDst

    fun setSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(enabled: Boolean) {
        syncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters = enabled
    }

    fun isSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(): Boolean =
        syncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters

    fun isSyncOptionDoNotUseRenameWhenSmbFileWrite(): Boolean = syncOptionDoNotUseRenameWhenSmbFileWrite

    fun setSyncOptionDoNotUseRenameWhenSmbFileWrite(p: Boolean) {
        syncOptionDoNotUseRenameWhenSmbFileWrite = p
    }

    fun isSyncOptionSyncAllowGlobalIpAddress(): Boolean = syncOptionSyncAllowGlobalIpAddress

    fun setSyncOptionSyncAllowGlobalIpAddress(p: Boolean) {
        syncOptionSyncAllowGlobalIpAddress = p
    }

    fun isSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty(): Boolean = syncOptionMoveOnlyRemoveMasterDirectoryIfEmpty

    fun setSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty(p: Boolean) {
        syncOptionMoveOnlyRemoveMasterDirectoryIfEmpty = p
    }

    fun getSyncOptionConflictPolicy(): String = syncOptionConflictPolicy ?: SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_OVERWRITE

    fun setSyncOptionConflictPolicy(p: String) {
        syncOptionConflictPolicy = p
    }

    fun isSyncTaskError(): Boolean =
        (
            isSyncTaskNameError || isSyncTaskWifiOptionError ||
                (syncMasterFolderError + syncTargetFolderError) != SYNC_FOLDER_ERROR_NO_ERROR
        )

    fun getMasterFolderError(): Int = syncMasterFolderError

    fun setMasterFolderError(error_code: Int) {
        syncMasterFolderError = error_code
    }

    fun getTargetFolderError(): Int = syncTargetFolderError

    fun setTargetFolderError(error_code: Int) {
        syncTargetFolderError = error_code
    }

    fun getSyncTaskNameError(): Boolean = isSyncTaskNameError

    fun setSyncTaskNameError(is_error: Boolean) {
        isSyncTaskNameError = is_error
    }

    fun getSyncTaskWifiOptionError(): Boolean = isSyncTaskWifiOptionError

    fun setSyncTaskWifiOptionError(is_error: Boolean) {
        isSyncTaskWifiOptionError = is_error
    }

    fun setLastSyncTime(p: String) {
        syncLastSyncTime = p
    }

    fun setLastSyncResult(p: Int) {
        syncLastSyncResult = p
    }

    fun getLastSyncTime(): String = syncLastSyncTime

    fun getLastSyncResult(): Int = syncLastSyncResult

    fun setSyncTaskRunning(p: Boolean) {
        syncTaskIsRunning = p
    }

    fun isSyncTaskRunning(): Boolean = syncTaskIsRunning

    fun getSyncTaskPosition(): Int = syncTaskPosition

    fun setSyncTaskPosition(p: Int) {
        syncTaskPosition = p
    }

    fun isArchiveEnabled(): Boolean = syncTaskArchiveEnable // Not used

    fun setArchiveEnabled(enabled: Boolean) {
        syncTaskArchiveEnable = enabled
    } // Not used

    fun setSyncOptionMaxFileNameLength(p: Int) {
        syncSyncOptionMaxFileNameLength = p
    }

    fun isSame(sti: SyncTaskItem): Boolean {
        var result = false
        if ((
                syncTaskName.equals(sti.getSyncTaskName()) &&
                    (syncTasｋGroup.equals(sti.getSyncTaskGroup())) &&
                    (syncTaskEnabled == sti.isSyncTaskAuto()) &&
                    (syncOptionSyncTestMode == sti.isSyncTestMode()) &&
                    (syncTaskType.equals(sti.getSyncTaskType())) &&
                    (syncMasterFolderError == sti.getMasterFolderError()) &&
                    (syncTargetFolderError == sti.getTargetFolderError()) &&
                    // (isSyncTaskNameError==sti.getSyncTaskNameError()) &&
                    (isSyncTaskWifiOptionError == sti.getSyncTaskWifiOptionError()) &&
                    (syncTwoWayConflictOption.equals(sti.getSyncTwoWayConflictFileRule())) &&
                    (syncTwoWayConflictKeepConflictFile == sti.isSyncTwoWayKeepConflictFile())
            ) &&
            (syncTaskMasterFolderType.equals(sti.getMasterFolderType())) &&
            (syncTaskMasterFolderDirName.equals(sti.getMasterDirectoryName())) &&
            (syncTaskMasterLocalMountPoint.equals(sti.getMasterLocalMountPoint())) &&
            (syncTaskMasterFolderSmbShareName.equals(sti.getMasterSmbShareName())) &&
            (syncTaskMasterFolderSmbIpAddress.equals(sti.getMasterSmbAddr())) &&
            (syncTaskMasterFolderSmbHostName.equals(sti.getMasterSmbHostName())) &&
            (syncTaskMasterFolderSmbPortNumber.equals(sti.getMasterSmbPort())) &&
            (syncTaskMasterFolderSmbUserName.equals(sti.getMasterSmbUserName())) &&
            (syncTaskMasterFolderSmbPassword.equals(sti.getMasterSmbPassword())) &&
            (syncTaskMasterFolderSmbDomain.equals(sti.getMasterSmbDomain())) &&
            (syncTaskMasterFolderSmbProtocol.equals(sti.getMasterSmbProtocol())) &&
            (syncTaskMasterFolderSmbIpcSigningEnforced == sti.isMasterSmbIpcSigningEnforced()) &&
            (syncTaskMasterFolderSmbUseSmb2Negotiation == sti.isMasterSmbUseSmb2Negotiation()) &&
            (syncTaskMasterFolderRemovableStorageID.equals(sti.getMasterRemovableStorageID()))
        ) {
            if ((syncTaskTargetFolderType.equals(sti.getTargetFolderType())) &&
                (syncTaskTargetFolderDirName.equals(sti.getTargetDirectoryName())) &&
                (syncTaskTargetLocalMountPoint.equals(sti.getTargetLocalMountPoint())) &&
                (syncTaskTargetFolderSmbShareName.equals(sti.getTargetSmbShareName())) &&
                (syncTaskTargetFolderSmbIpAddress.equals(sti.getTargetSmbAddr())) &&
                (syncTaskTargetFolderSmbHostName.equals(sti.getTargetSmbHostName())) &&
                (syncTaskTargetFolderSmbPortNumber.equals(sti.getTargetSmbPort())) &&
                (syncTaskTargetFolderSmbUserName.equals(sti.getTargetSmbUserName())) &&
                (syncTaskTargetFolderSmbPassword.equals(sti.getTargetSmbPassword())) &&
                (syncTaskTargetFolderSmbDomain.equals(sti.getTargetSmbDomain())) &&
                (syncTaskTargetFolderSmbProtocol.equals(sti.getTargetSmbProtocol())) &&
                (syncTaskTargetFolderSmbIpcSigningEnforced == sti.isTargetSmbIpcSigningEnforced()) &&
                (syncTaskTargetFolderSmbUseSmb2Negotiation == sti.isTargetSmbUseSmb2Negotiation()) &&
                (syncTaskTargetFolderRemovableStorageID.equals(sti.getTargetRemovableStorageID()))
            ) {
                if ((syncTaskTargetZipFileName.equals(sti.getTargetZipOutputFileName())) &&
                    (syncTaskTargetZipCompOptionCompLevel.equals(sti.getTargetZipCompressionLevel())) &&
                    (syncTaskTargetZipCompOptionCompMethod.equals(sti.getTargetZipCompressionMethod())) &&
                    (syncTaskTargetZipCompOptionEncrypt.equals(sti.getTargetZipEncryptMethod())) &&
                    (syncTaskTargetZipCompOptionPassword.equals(sti.getTargetZipPassword())) &&
                    (syncTaskTargetZipCompOptionEncoding.equals(sti.getTargetZipFileNameEncoding())) &&
                    (syncTaskTargetZipUseSdcard == sti.isTargetZipUseExternalSdcard()) &&
                    (syncTaskTargetZipUseUsb == sti.isTargetZipUseUsb()) &&
                    (syncTaskArchiveRenameWhenArchive == sti.isArchiveUseRename()) &&
                    (syncTaskArchiveRenameFileTemplate.equals(sti.getArchiveRenameFileTemplate())) &&
                    (syncTaskArchiveRetentionPeriod == sti.getArchiveRetentionPeriod()) &&
                    (syncTaskArchiveCreateDirectory == sti.isArchiveCreateDirectory()) &&
                    (syncTaskArchiveSaveDirectoryTemplate.equals(sti.getArchiveCreateDirectoryTemplate())) &&
                    (syncTaskArchiveSuffixDigit.equals(sti.getArchiveSuffixOption())) &&
                    (syncTaskArchiveEnable == sti.isArchiveEnabled()) &&
                    (syncFileTypeAudio == sti.isSyncFileTypeAudio()) &&
                    (syncFileTypeImage == sti.isSyncFileTypeImage()) &&
                    (syncFileTypeVideo == sti.isSyncFileTypeVideo()) &&

                    (syncSyncOptionIgnoreFileSize0ByteFile == sti.isSyncOptionIgnoreFileSize0ByteFile()) &&

                    (syncSyncOptionMaxFileNameLength == sti.getSyncOptionMaxFileNameLength()) &&

                    (syncFilterFileSizeValue.equals(sti.getSyncFilterFileSizeValue())) &&
                    (syncFilterFileSizeType.equals(sti.getSyncFilterFileSizeType())) &&
                    (syncFilterFileSizeUnit.equals(sti.getSyncFilterFileSizeUnit())) &&
                    (syncFilterFileDateValue.equals(sti.getSyncFilterFileDateValue())) &&
                    (syncFilterFileDateType.equals(sti.getSyncFilterFileDateType())) &&

                    (syncOptionRootDirFileToBeProcessed == sti.isSyncProcessRootDirFile()) &&
                    (syncOptionProcessOverrideCopyMove == sti.isSyncOverrideCopyMoveFile()) &&
                    (syncOptionConfirmOverrideDelete == sti.isSyncConfirmOverrideOrDelete()) &&
                    (syncOptionForceLastModifiedUseSmbsync == sti.isSyncDetectLastModifiedBySmbsync()) &&
                    (syncOptionNotUsedLastModifiedForRemote == sti.isSyncDoNotResetFileLastModified()) &&
                    (syncOptionDeterminChangedFileSizeGreaterThanTargetFile == sti.isSyncDifferentFileSizeGreaterThanTagetFile()) &&
                    (syncOptionRetryCount.equals(sti.getSyncOptionRetryCount())) &&
                    (syncOptionSyncEmptyDir == sti.isSyncOptionSyncEmptyDirectory()) &&
                    (syncTaskTargetUseTakenDateTimeForDirectoryNameKeyword == sti.isTargetUseTakenDateTimeToDirectoryNameKeyword()) &&
                    (syncOptionSyncHiddenFile == sti.isSyncOptionSyncHiddenFile()) &&
                    (syncOptionSyncHiddenDir == sti.isSyncOptionSyncHiddenDirectory()) &&
                    (syncOptionSyncSubDir == sti.isSyncOptionSyncSubDirectory()) &&
                    (syncOptionUseSmallIoBuffer == sti.isSyncOptionUseSmallIoBuffer()) &&
                    (syncOptionDeterminChangedFileBySize == sti.isSyncOptionDifferentFileBySize()) &&
                    (syncOptionDeterminChangedFileByTime == sti.isSyncOptionDifferentFileByTime()) &&
                    (syncOptionDeterminChangedFileByTimeValue == sti.getSyncOptionDifferentFileAllowableTime()) &&
//                        (syncOptionUseFileCopyByTempName==sti.isSyncUseFileCopyByTempName()) &&
                    (syncOptionDeleteFirstWhenMirror == sti.isSyncOptionDeleteFirstWhenMirror()) &&
                    (SyncOptionEnsureTargetIsExactMirror == sti.isSyncOptionEnsureTargetIsExactMirror()) &&
                    (syncOptionConfirmNotExistsExifDate == sti.isSyncOptionConfirmNotExistsExifDate()) &&

                    (syncOptionUseExtendedDirectoryFilter1 == sti.isSyncOptionUseExtendedDirectoryFilter1()) &&
                    (syncOptionUseDirectoryFilterV2 == sti.isSyncOptionUseDirectoryFilterV2()) &&

                    (
                        syncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile ==
                            sti.isSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile()
                    ) &&

                    (syncOptionIgnoreDstDifference == sti.isSyncOptionIgnoreDstDifference()) &&

                    (syncOptionOffsetOfDst == sti.getSyncOptionOffsetOfDst()) &&

                    (
                        syncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters ==
                            sti.isSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters()
                    ) &&

                    (syncOptionDoNotUseRenameWhenSmbFileWrite == sti.isSyncOptionDoNotUseRenameWhenSmbFileWrite()) &&

                    (syncOptionWifiStatus.equals(sti.getSyncOptionWifiStatusOption())) &&

                    (syncTaskSkipIfConnectAnotherWifiSsid == sti.isSyncOptionTaskSkipIfConnectAnotherWifiSsid()) &&

                    (syncOptionSyncAllowGlobalIpAddress == sti.isSyncOptionSyncAllowGlobalIpAddress()) &&

                    (syncOptionMoveOnlyRemoveMasterDirectoryIfEmpty == sti.isSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty()) &&

                    // accessor-on-accessor on purpose: this side may hold
                    // the raw null of an old-stream deserialisation, the
                    // elvis normalises BOTH sides to effective values
                    // (null == "OW" here — semantics, not wire bytes)
                    (getSyncOptionConflictPolicy() == sti.getSyncOptionConflictPolicy()) &&

                    (syncOptionSyncOnlyCharging == sti.isSyncOptionSyncWhenCharging())
                ) {
                    val ff_cmp1 = StringBuilder()
                    for (item in syncFileFilter) ff_cmp1.append(item)

                    val ff_cmp2 = StringBuilder()
                    for (item in sti.getFileFilter()) ff_cmp2.append(item)

                    val df_cmp1 = StringBuilder()
                    for (item in syncDirFilter) df_cmp1.append(item)

                    val df_cmp2 = StringBuilder()
                    for (item in sti.getDirFilter()) df_cmp2.append(item)

                    val wap_cmp1 = StringBuilder()
                    for (item in syncOptionWifiConnectedAccessPointWhiteList) wap_cmp1.append(item)

                    val wap_cmp2 = StringBuilder()
                    for (item in sti.getSyncOptionWifiConnectedAccessPointWhiteList()) wap_cmp2.append(item)

                    val wad_cmp1 = StringBuilder()
                    for (item in syncOptionWifiConnectedAddressWhiteList) wad_cmp1.append(item)

                    val wad_cmp2 = StringBuilder()
                    for (item in sti.getSyncOptionWifiConnectedAddressWhiteList()) wad_cmp2.append(item)

                    if ((ff_cmp1.toString() == ff_cmp2.toString()) &&
                        (df_cmp1.toString() == df_cmp2.toString()) &&
                        (wap_cmp1.toString() == wap_cmp2.toString()) &&
                        (wad_cmp1.toString() == wad_cmp2.toString())
                    ) {
                        result = true
                    }
                }
            }
        }
        return result
    }

    companion object {
        private const val serialVersionUID: Long = 1L

        const val SYNC_TASK_TYPE_MIRROR = "M" // index 0 (Indexes position from SYNC_TASK_TYPE_LIST not used for now)
        const val SYNC_TASK_TYPE_COPY = "C" // index 1
        const val SYNC_TASK_TYPE_MOVE = "X" // index 2
        const val SYNC_TASK_TYPE_SYNC = "S" // index 3
        const val SYNC_TASK_TYPE_ARCHIVE = "A" // index 4
        const val SYNC_TASK_TYPE_DEFAULT = SYNC_TASK_TYPE_COPY
        const val SYNC_TASK_TYPE_DEFAULT_DESCRIPTION = "COPY"

        @JvmField
        val SYNC_TASK_TYPE_LIST =
            arrayOf(SYNC_TASK_TYPE_MIRROR, SYNC_TASK_TYPE_COPY, SYNC_TASK_TYPE_MOVE, SYNC_TASK_TYPE_SYNC, SYNC_TASK_TYPE_ARCHIVE)

        const val SYNC_TASK_TWO_WAY_OPTION_ASK_USER = "0"
        const val SYNC_TASK_TWO_WAY_OPTION_COPY_NEWER = "1"
        const val SYNC_TASK_TWO_WAY_OPTION_COPY_OLDER = "2"
        const val SYNC_TASK_TWO_WAY_OPTION_SKIP_SYNC_FILE = "3"
        const val SYNC_TASK_TWO_WAY_OPTION_DEFAULT = SYNC_TASK_TWO_WAY_OPTION_ASK_USER

        @JvmField
        val SYNC_TASK_TWO_WAY_OPTION_LIST =
            arrayOf(
                SYNC_TASK_TWO_WAY_OPTION_ASK_USER,
                SYNC_TASK_TWO_WAY_OPTION_COPY_NEWER,
                SYNC_TASK_TWO_WAY_OPTION_COPY_OLDER,
                SYNC_TASK_TWO_WAY_OPTION_SKIP_SYNC_FILE,
            )
        const val SYNC_TASK_TWO_WAY_CONFLICT_FILE_SUFFIX = ".smbsync2_conflict"

        // phase34: per-task conflict policy — the VALUE ARRAY is the
        // persisted domain (text column 102 + serial field); index 0 is
        // the editor spinner default and the absence-of-field behaviour
        // (ORDER IS LOAD-BEARING, pinned by SyncTaskItemValueArrayOrderTest).
        const val SYNC_OPTION_CONFLICT_POLICY_OVERWRITE =
            SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_OVERWRITE // index 0 (spinner label: Overwrite)
        const val SYNC_OPTION_CONFLICT_POLICY_ASK =
            SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_ASK // index 1 (spinner label: Confirm each)
        const val SYNC_OPTION_CONFLICT_POLICY_KEEP_BOTH =
            SyncConflictPolicyResolver.CONFLICT_POLICY_VALUE_KEEP_BOTH // index 2 (spinner label: Keep both)

        @JvmField
        val SYNC_OPTION_CONFLICT_POLICY_LIST =
            arrayOf(
                SYNC_OPTION_CONFLICT_POLICY_OVERWRITE,
                SYNC_OPTION_CONFLICT_POLICY_ASK,
                SYNC_OPTION_CONFLICT_POLICY_KEEP_BOTH,
            )

        const val SYNC_FOLDER_TYPE_INTERNAL = "INT"
        const val SYNC_FOLDER_TYPE_SDCARD = "EXT"
        const val SYNC_FOLDER_TYPE_USB = "USB"
        const val SYNC_FOLDER_TYPE_SMB = "SMB"
        const val SYNC_FOLDER_TYPE_ZIP = "ZIP"
        const val SYNC_FOLDER_TYPE_DEFAULT = SYNC_FOLDER_TYPE_INTERNAL

        @JvmField
        val SYNC_FOLDER_TYPE_LIST =
            arrayOf(SYNC_FOLDER_TYPE_INTERNAL, SYNC_FOLDER_TYPE_SDCARD, SYNC_FOLDER_TYPE_USB, SYNC_FOLDER_TYPE_ZIP, SYNC_FOLDER_TYPE_SMB)

        const val SYNC_FOLDER_SMB_PORT_DEFAULT = "" // default is not specified
        const val SYNC_FOLDER_SMB_PORT_DEFAULT_DESCRIPTION = "Autodetect SMB port"
        const val SYNC_FOLDER_SMB_PROTOCOL_SYSTEM = "0"
        const val SYNC_FOLDER_SMB_PROTOCOL_SMB1 = JcifsAuth.JCIFS_FILE_SMB1.toString()
        const val SYNC_FOLDER_SMB_PROTOCOL_SMB201 = JcifsAuth.JCIFS_FILE_SMB201.toString()
        const val SYNC_FOLDER_SMB_PROTOCOL_SMB211 = JcifsAuth.JCIFS_FILE_SMB211.toString()
        const val SYNC_FOLDER_SMB_PROTOCOL_SMB212 = JcifsAuth.JCIFS_FILE_SMB212.toString()
        const val SYNC_FOLDER_SMB_PROTOCOL_SMB214 = JcifsAuth.JCIFS_FILE_SMB214.toString()
        const val SYNC_FOLDER_SMB_PROTOCOL_DEFAULT = SYNC_FOLDER_SMB_PROTOCOL_SMB214

        @JvmField
        val SYNC_FOLDER_SMB_PROTOCOL_LIST =
            arrayOf(
                SYNC_FOLDER_SMB_PROTOCOL_SMB1,
                SYNC_FOLDER_SMB_PROTOCOL_SMB201,
                SYNC_FOLDER_SMB_PROTOCOL_SMB211,
                SYNC_FOLDER_SMB_PROTOCOL_SMB212,
                SYNC_FOLDER_SMB_PROTOCOL_SMB214,
            )

        const val SYNC_FOLDER_SMB_PROTOCOL_DEFAULT_DESCRIPTION = "SMB214"

        const val ZIP_OPTION_COMP_LEVEL_FASTEST = "FASTEST" // 0
        const val ZIP_OPTION_COMP_LEVEL_FAST = "FAST" // 1
        const val ZIP_OPTION_COMP_LEVEL_NORMAL = "NORMAL" // 2
        const val ZIP_OPTION_COMP_LEVEL_MAXIMUM = "MAXIMUM" // 3
        const val ZIP_OPTION_COMP_LEVEL_ULTRA = "ULTRA" // 4
        const val ZIP_OPTION_COMP_LEVEL_DEFAULT = ZIP_OPTION_COMP_LEVEL_NORMAL
        const val ZIP_OPTION_COMP_LEVEL_DEFAULT_ITEM_INDEX = 2

        @JvmField
        val ZIP_OPTION_COMP_LEVEL_LIST =
            arrayOf(
                ZIP_OPTION_COMP_LEVEL_FASTEST,
                ZIP_OPTION_COMP_LEVEL_FAST,
                ZIP_OPTION_COMP_LEVEL_NORMAL,
                ZIP_OPTION_COMP_LEVEL_MAXIMUM,
                ZIP_OPTION_COMP_LEVEL_ULTRA,
            )

        const val ZIP_OPTION_COMP_METHOD_STORE = "STORE"
        const val ZIP_OPTION_COMP_METHOD_DEFLATE = "DEFLATE"
        const val ZIP_OPTION_COMP_METHOD_DEFAULT = ZIP_OPTION_COMP_METHOD_DEFLATE

        @JvmField
        val ZIP_OPTION_COMP_METGOD_LIST = arrayOf(ZIP_OPTION_COMP_METHOD_STORE, ZIP_OPTION_COMP_METHOD_DEFLATE)

        const val ZIP_OPTION_ENCRYPT_NONE = "NONE" // 0
        const val ZIP_OPTION_ENCRYPT_STANDARD = "STANDARD" // 1
        const val ZIP_OPTION_ENCRYPT_AES128 = "AES128" // 2
        const val ZIP_OPTION_ENCRYPT_AES256 = "AES256" // 3
        const val ZIP_OPTION_ENCRYPT_DEFAULT = ZIP_OPTION_ENCRYPT_NONE
        const val ZIP_OPTION_ENCRYPT_DEFAULT_ITEM_INDEX = 0

        @JvmField
        val ZIP_OPTION_ENCRYPT_LIST =
            arrayOf(ZIP_OPTION_ENCRYPT_NONE, ZIP_OPTION_ENCRYPT_STANDARD, ZIP_OPTION_ENCRYPT_AES128, ZIP_OPTION_ENCRYPT_AES256)

        const val NETWORK_ERROR_RETRY_COUNT = "3"
        const val NETWORK_ERROR_RETRY_COUNT_DEFAULT = NETWORK_ERROR_RETRY_COUNT

        @JvmField
        val NETWORK_ERROR_RETRY_COUNT_LIST = arrayOf(NETWORK_ERROR_RETRY_COUNT_DEFAULT)

        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_0 = 0
        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_1 = 1
        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_2 = 3 // For FAY32/VFAT/FAT
        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_3 = 5
        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_4 = 10 // For compatibility
        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_DEFAULT = SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_2 // For compatibility
        const val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST_DEFAULT_ITEM_INDEX = 2 // For compatibility

        @JvmField
        val SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST =
            intArrayOf(
                SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_0,
                SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_1,
                SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_2,
                SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_3,
                SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_4,
            )

        const val SYNC_WIFI_STATUS_WIFI_OFF = "0" // list index 0
        const val SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP = "1" // list index 1
        const val SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_AP = "2" // list index 2 (deprecated)
        const val SYNC_WIFI_STATUS_WIFI_CONNECT_PRIVATE_ADDR = "3" // list index 3
        const val SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR = "4" // list index 4
        const val SYNC_WIFI_STATUS_WIFI_DEFAULT = SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP
        const val SYNC_WIFI_STATUS_WIFI_DEFAULT_DESCRIPTION = "Conn any AP"

        @JvmField
        val SYNC_WIFI_STATUS_WIFI_LIST =
            arrayOf(
                SYNC_WIFI_STATUS_WIFI_OFF,
                SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP,
                SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_AP,
                SYNC_WIFI_STATUS_WIFI_CONNECT_PRIVATE_ADDR,
                SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR,
            )

        const val SYNC_STATUS_SUCCESS = SyncHistoryItem.SYNC_STATUS_SUCCESS
        const val SYNC_STATUS_CANCEL = SyncHistoryItem.SYNC_STATUS_CANCEL
        const val SYNC_STATUS_ERROR = SyncHistoryItem.SYNC_STATUS_ERROR
        const val SYNC_STATUS_WARNING = SyncHistoryItem.SYNC_STATUS_WARNING
        const val SYNC_STATUS_DEFAULT = SYNC_STATUS_SUCCESS
        const val SYNC_STATUS_DEFAULT_DESCRIPTION = "Success"

        @JvmField
        val SYNC_STATUS_LIST = intArrayOf(SYNC_STATUS_SUCCESS, SYNC_STATUS_CANCEL, SYNC_STATUS_ERROR, SYNC_STATUS_WARNING)

        const val PICTURE_ARCHIVE_RENAME_KEYWORD_DATE = "%DATE%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_TIME = "%TIME%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_YYYYMMDD = "%YYYYMMDD%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_HHMMSS = "%HHMMSS%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_ORIGINAL_NAME = "%ORIGINAL-NAME%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_YEAR = "%YEAR%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_MONTH = "%MONTH%"
        const val PICTURE_ARCHIVE_RENAME_KEYWORD_DAY = "%DAY%"

        @JvmField
        val PICTURE_ARCHIVE_RENAME_KEYWORD_LIST =
            arrayOf(
                PICTURE_ARCHIVE_RENAME_KEYWORD_DATE,
                PICTURE_ARCHIVE_RENAME_KEYWORD_TIME,
                PICTURE_ARCHIVE_RENAME_KEYWORD_ORIGINAL_NAME,
                PICTURE_ARCHIVE_RENAME_KEYWORD_YEAR,
                PICTURE_ARCHIVE_RENAME_KEYWORD_MONTH,
                PICTURE_ARCHIVE_RENAME_KEYWORD_DAY,
            )

        const val PICTURE_ARCHIVE_RETAIN_FOR_A_0_DAYS = 0
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_7_DAYS = 1
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_30_DAYS = 2
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_60_DAYS = 3
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_90_DAYS = 4
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_180_DAYS = 5
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_1_YEARS = 6
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_DEFAULT = PICTURE_ARCHIVE_RETAIN_FOR_A_180_DAYS
        const val PICTURE_ARCHIVE_RETAIN_FOR_A_DEFAULT_DESCRIPTION = "180 Days"

        @JvmField
        val PICTURE_ARCHIVE_RETAIN_FOR_A_LIST =
            intArrayOf(
                PICTURE_ARCHIVE_RETAIN_FOR_A_0_DAYS,
                PICTURE_ARCHIVE_RETAIN_FOR_A_7_DAYS,
                PICTURE_ARCHIVE_RETAIN_FOR_A_30_DAYS,
                PICTURE_ARCHIVE_RETAIN_FOR_A_60_DAYS,
                PICTURE_ARCHIVE_RETAIN_FOR_A_90_DAYS,
                PICTURE_ARCHIVE_RETAIN_FOR_A_180_DAYS,
                PICTURE_ARCHIVE_RETAIN_FOR_A_1_YEARS,
            )

        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_NOT_USED = 0
        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_2_DIGIT = 2
        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_3_DIGIT = 3
        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_4_DIGIT = 4
        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_5_DIGIT = 5
        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_6_DIGIT = 6
        const val PICTURE_ARCHIVE_SUFFIX_DIGIT_DEFAULT = PICTURE_ARCHIVE_SUFFIX_DIGIT_4_DIGIT

        @JvmField
        val PICTURE_ARCHIVE_SUFFIX_DIGIT_LIST =
            intArrayOf(
                PICTURE_ARCHIVE_SUFFIX_DIGIT_NOT_USED,
                PICTURE_ARCHIVE_SUFFIX_DIGIT_2_DIGIT,
                PICTURE_ARCHIVE_SUFFIX_DIGIT_3_DIGIT,
                PICTURE_ARCHIVE_SUFFIX_DIGIT_4_DIGIT,
                PICTURE_ARCHIVE_SUFFIX_DIGIT_5_DIGIT,
                PICTURE_ARCHIVE_SUFFIX_DIGIT_6_DIGIT,
            )

        const val FILTER_FILE_SIZE_VALUE_DEFAULT = "1"

        const val FILTER_FILE_SIZE_TYPE_NONE = "NONE"
        const val FILTER_FILE_SIZE_TYPE_GREATER_THAN = "GT"
        const val FILTER_FILE_SIZE_TYPE_LESS_THAN = "LT"
        const val FILTER_FILE_SIZE_TYPE_DEFAULT = FILTER_FILE_SIZE_TYPE_NONE

        @JvmField
        val syncFilterFileSizeTypeValueArray =
            arrayOf(FILTER_FILE_SIZE_TYPE_NONE, FILTER_FILE_SIZE_TYPE_LESS_THAN, FILTER_FILE_SIZE_TYPE_GREATER_THAN)

        @JvmStatic
        fun getSyncFilterFileSizeTypeByIndex(index: Int): String =
            if (index >= 0 && index <= 2) syncFilterFileSizeTypeValueArray[index] else FILTER_FILE_SIZE_TYPE_NONE

        const val FILTER_FILE_SIZE_UNIT_BYTE = "BYTE"
        const val FILTER_FILE_SIZE_UNIT_KIB = "KiB"
        const val FILTER_FILE_SIZE_UNIT_MIB = "MiB"
        const val FILTER_FILE_SIZE_UNIT_GIB = "GiB"
        const val FILTER_FILE_SIZE_UNIT_DEFAULT = FILTER_FILE_SIZE_UNIT_BYTE

        @JvmField
        val syncFilterFileSizeUnitValueArray =
            arrayOf(FILTER_FILE_SIZE_UNIT_BYTE, FILTER_FILE_SIZE_UNIT_KIB, FILTER_FILE_SIZE_UNIT_MIB, FILTER_FILE_SIZE_UNIT_GIB)

        @JvmStatic
        fun getSyncFilterFileSizeUnitByIndex(index: Int): String =
            if (index >= 0 && index <= 3) syncFilterFileSizeUnitValueArray[index] else FILTER_FILE_SIZE_TYPE_NONE

        const val FILTER_FILE_DATE_VALUE_DEFAULT = "1"

        const val FILTER_FILE_DATE_TYPE_NONE = "NONE"
        const val FILTER_FILE_DATE_TYPE_OLDER_THAN = "OLDER"
        const val FILTER_FILE_DATE_TYPE_NEWER_THAN = "NEWER"
        const val FILTER_FILE_DATE_TYPE_AFTER_SYNC_BEGIN_DAY = "SYNC_BEGIN_DAY"
        const val FILTER_FILE_DATE_TYPE_DEFAULT = FILTER_FILE_DATE_TYPE_NONE

        @JvmField
        val syncFilterFileDateTypeValueArray =
            arrayOf(
                FILTER_FILE_DATE_TYPE_NONE,
                FILTER_FILE_DATE_TYPE_OLDER_THAN,
                FILTER_FILE_DATE_TYPE_NEWER_THAN,
                FILTER_FILE_DATE_TYPE_AFTER_SYNC_BEGIN_DAY,
            )

        @JvmStatic
        fun getSyncFilterFileDateTypeByIndex(index: Int): String =
            if (index >= 0 && index <= 3) syncFilterFileDateTypeValueArray[index] else FILTER_FILE_SIZE_TYPE_NONE

        const val SYNC_OPTION_OFFSET_OF_DST_10_MIN = 10 // index 0
        const val SYNC_OPTION_OFFSET_OF_DST_20_MIN = 20 // index 1
        const val SYNC_OPTION_OFFSET_OF_DST_30_MIN = 30 // index 2
        const val SYNC_OPTION_OFFSET_OF_DST_40_MIN = 40 // index 3
        const val SYNC_OPTION_OFFSET_OF_DST_50_MIN = 50 // index 4
        const val SYNC_OPTION_OFFSET_OF_DST_60_MIN = 60 // index 5
        const val SYNC_OPTION_OFFSET_OF_DST_70_MIN = 70 // index 6
        const val SYNC_OPTION_OFFSET_OF_DST_80_MIN = 80 // index 7
        const val SYNC_OPTION_OFFSET_OF_DST_90_MIN = 90 // index 8
        const val SYNC_OPTION_OFFSET_OF_DST_100_MIN = 100 // index 9
        const val SYNC_OPTION_OFFSET_OF_DST_110_MIN = 110 // index 10
        const val SYNC_OPTION_OFFSET_OF_DST_120_MIN = 120 // index 11
        const val SYNC_OPTION_OFFSET_OF_DST_LIST_DEFAULT_ITEM_INDEX = 5 // default list index

        @JvmField
        val SYNC_OPTION_OFFSET_OF_DST_LIST =
            intArrayOf(
                SYNC_OPTION_OFFSET_OF_DST_10_MIN,
                SYNC_OPTION_OFFSET_OF_DST_20_MIN,
                SYNC_OPTION_OFFSET_OF_DST_30_MIN,
                SYNC_OPTION_OFFSET_OF_DST_40_MIN,
                SYNC_OPTION_OFFSET_OF_DST_50_MIN,
                SYNC_OPTION_OFFSET_OF_DST_60_MIN,
                SYNC_OPTION_OFFSET_OF_DST_70_MIN,
                SYNC_OPTION_OFFSET_OF_DST_80_MIN,
                SYNC_OPTION_OFFSET_OF_DST_90_MIN,
                SYNC_OPTION_OFFSET_OF_DST_100_MIN,
                SYNC_OPTION_OFFSET_OF_DST_110_MIN,
                SYNC_OPTION_OFFSET_OF_DST_120_MIN,
            )

        const val SYNC_OPTION_OFFSET_OF_DST_DEFAULT = SYNC_OPTION_OFFSET_OF_DST_60_MIN

        const val SYNC_FOLDER_ERROR_NO_ERROR = 0
        const val SYNC_FOLDER_ERROR_ACCOUNT_NAME = 1
        const val SYNC_FOLDER_ERROR_ACCOUNT_PASSWORD = 2
        const val SYNC_FOLDER_ERROR_ZIP_PASSWORD = 4
    }
}
