package com.lynn224.wgoffline.core

enum class WorkflowType(val displayName: String, val sheetPrefix: String) {
    FDT("FDT", "FDT"),
    POLE("Pole", "POLE"),
    OPM("OPM", "OPM"),
    FAT_LINE("FAT Line", "FAT"),
    BEFORE_SPLITTER("Before Splitter", "BEF_SPL"),
    AFTER_SPLITTER("After Splitter", "AFT_SPL"),
    PUNCHLIST("Punchlist", "PUNCH")
}

data class PhotoEntry(
    val fileName: String,
    val entryPath: String,
    val workflow: WorkflowType,
    val label: String,
    val bytes: ByteArray
)

data class GenerationConfig(
    val siteId: String,
    val workflow: WorkflowType,
    val photos: List<PhotoEntry>
)
