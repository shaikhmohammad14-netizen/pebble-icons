package com.pebble.icons.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "icon_styles")
data class IconStyle(
    @PrimaryKey val packageName: String,
    val activityName: String = "",
    val appLabel: String,
    val presetName: String = "Custom",
    // Source configuration
    val sourceType: String = "ORIGINAL", // ORIGINAL, PACK, GLYPH, EMOJI, IMAGE
    val sourcePackId: String? = null,
    val sourceDrawableName: String? = null,
    val sourceGlyphKey: String? = null,
    val sourceEmojiText: String? = null,
    val sourceImagePath: String? = null,
    // Backdrop configuration
    val backdropType: String = "GRADIENT", // SOLID, GRADIENT, MESH, GLASS, TRANSPARENT
    val gradientStyle: String = "LINEAR", // LINEAR, RADIAL, SWEEP
    val gradientAngleDeg: Float = 135f,
    val backdropColorsCsv: String = "#FF2563EB,#FFC8297D",
    // Glyph adjustments
    val glyphTintHex: Long = 0xFFFFFFFFL,
    val glyphTintEnabled: Boolean = false,
    val glyphScale: Float = 0.72f,
    val glyphOffsetX: Float = 0f,
    val glyphOffsetY: Float = 0f,
    val glyphRotation: Float = 0f,
    val glyphFlipX: Boolean = false,
    val glyphFlipY: Boolean = false,
    val glyphOpacity: Float = 1f,
    // Effects
    val dropShadow: Float = 0.35f,
    val innerGlow: Float = 0.64f,
    val glassBlur: Float = 18f,
    val noiseGrain: Float = 0f,
    val outlineWidth: Float = 0f,
    val outlineColorHex: Long = 0xFFFFFFFFL,
    val duotoneAmount: Float = 0f,
    val bevelHighlight: Float = 0.25f,
    // Persisted rendered PNG path (512px)
    val renderedPngPath: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
    // v2 additive fields (preserved via non-destructive migration 1 -> 2)
    val shapeType: String = "PEBBLE", // ORIGINAL, PEBBLE, ROUNDED, CIRCLE, TEARDROP
    val isFavorite: Boolean = false,
    val category: String = "Custom", // Apps, Social, Media, Tools, System, Custom
)

@Entity(
    tableName = "layers",
    foreignKeys = [
        ForeignKey(
            entity = IconStyle::class,
            parentColumns = ["packageName"],
            childColumns = ["ownerPackage"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ownerPackage")],
)
data class LayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerPackage: String,
    val name: String,
    val kind: String, // BACKDROP, GLYPH, HIGHLIGHT, GRAIN, BADGE
    val sortOrder: Int,
    val opacity: Float = 1f,
    val blendModeName: String = "SRC_OVER",
    val locked: Boolean = false,
    val visible: Boolean = true,
)

@Entity(tableName = "packs")
data class PackEntity(
    @PrimaryKey val packId: String,
    val name: String,
    val packageName: String,
    val versionName: String = "1.0",
    val author: String = "Unknown",
    val isZipImport: Boolean = false,
    val zipExtractDir: String? = null,
    val iconCount: Int = 0,
    val matchedCount: Int = 0,
    val totalAppsCount: Int = 0,
    val priorityOrder: Int = 0,
    val licenseNote: String = "",
    val lastScannedMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "applied_state")
data class AppliedState(
    @PrimaryKey val id: Int = 1,
    val lastAppliedAtMs: Long = 0L,
    val lastLauncherName: String = "None yet",
    val lastLauncherPackage: String = "",
    val appliedCount: Int = 0,
    val pinnedPackagesCsv: String = "",
    val isApplied: Boolean = false,
)

data class InstalledAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val componentString: String = "ComponentInfo{$packageName/$activityName}",
)
