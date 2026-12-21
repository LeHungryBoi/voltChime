package com.example.data

import android.content.Context
import android.net.Uri
import com.example.domain.VoicePack
import com.example.domain.VoicePackImportError
import com.example.domain.VoicePackImportResult
import com.example.domain.VoicePackTake
import com.example.domain.VoicePackTakeClip
import java.io.BufferedInputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Manages imported .zip voice packs inside private app storage, enforcing Zip Slip
 * protection, extension allow-listing, entry/byte limits, and manifest validation.
 */
class VoicePackRepository(private val appContext: Context) {

  private val packsRoot: File
    get() = File(appContext.filesDir, "voice_packs")

  private val _packs = MutableStateFlow<List<VoicePack>>(emptyList())
  val packs: StateFlow<List<VoicePack>> = _packs.asStateFlow()

  suspend fun refresh() {
    val loaded = withContext(Dispatchers.IO) { loadAllPacks() }
    _packs.value = loaded
  }

  fun findByIdSync(packId: String?): VoicePack? {
    if (packId.isNullOrBlank()) return null
    val safeId = sanitizeId(packId)
    return _packs.value.firstOrNull { it.id == packId || it.id == safeId }
      ?: loadSingleBuiltInPack(safeId)
      ?: loadSinglePack(File(packsRoot, safeId))
  }

  suspend fun importZip(uri: Uri): VoicePackImportResult =
    withContext(Dispatchers.IO) {
      val staging = File(appContext.cacheDir, "pack_stage_${UUID.randomUUID()}")
      try {
        staging.mkdirs()
        val stagingCanonical = staging.canonicalPath + File.separator
        val input =
          appContext.contentResolver.openInputStream(uri)
            ?: return@withContext VoicePackImportResult.Failure(VoicePackImportError.INVALID_ZIP)

        var entryCount = 0
        var totalBytes = 0L

        input.use { raw ->
          ZipInputStream(BufferedInputStream(raw)).use { zis ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var entry = zis.nextEntry
            while (entry != null) {
              val entryName = entry.name.replace('\\', '/')
              if (shouldIgnoreEntry(entryName)) {
                zis.closeEntry()
                entry = zis.nextEntry
                continue
              }

              entryCount++
              if (entryCount > MAX_ENTRIES) {
                return@withContext VoicePackImportResult.Failure(VoicePackImportError.TOO_LARGE)
              }

              val outFile = File(staging, entryName)
              val outCanonical = outFile.canonicalPath
              if (!outCanonical.startsWith(stagingCanonical)) {
                return@withContext VoicePackImportResult.Failure(VoicePackImportError.UNSAFE_PATH)
              }

              if (entry.isDirectory) {
                outFile.mkdirs()
              } else {
                val lowerName = outFile.name.lowercase(Locale.ROOT)
                val ext = lowerName.substringAfterLast('.', "")
                val isAllowed = lowerName == MANIFEST_FILE || ext in ALLOWED_AUDIO_EXTENSIONS
                if (isAllowed) {
                  outFile.parentFile?.mkdirs()
                  outFile.outputStream().use { out ->
                    while (true) {
                      val read = zis.read(buffer)
                      if (read <= 0) break
                      totalBytes += read
                      if (totalBytes > MAX_TOTAL_BYTES) {
                        return@withContext VoicePackImportResult.Failure(
                          VoicePackImportError.TOO_LARGE
                        )
                      }
                      out.write(buffer, 0, read)
                    }
                  }
                }
              }
              zis.closeEntry()
              entry = zis.nextEntry
            }
          }
        }

        if (entryCount == 0) {
          return@withContext VoicePackImportResult.Failure(VoicePackImportError.INVALID_ZIP)
        }

        val contentRoot = unwrapSingleRootFolder(staging)
        val manifestFile = File(contentRoot, MANIFEST_FILE)
        if (!manifestFile.isFile) {
          return@withContext VoicePackImportResult.Failure(VoicePackImportError.MISSING_MANIFEST)
        }

        val parsed =
          parseManifestAndClips(contentRoot, manifestFile)
            ?: return@withContext VoicePackImportResult.Failure(VoicePackImportError.BAD_MANIFEST)

        if (parsed.clips.isEmpty() && parsed.takeClips.isEmpty()) {
          return@withContext VoicePackImportResult.Failure(VoicePackImportError.NO_AUDIO_FILES)
        }

        if (!packsRoot.exists()) packsRoot.mkdirs()
        val rawFinalId = sanitizeId(parsed.rawId.ifBlank { parsed.name })
        val finalId =
          if (rawFinalId in builtInPackIds()) "${rawFinalId}_custom" else rawFinalId
        val targetDir = File(packsRoot, finalId)
        if (targetDir.exists()) targetDir.deleteRecursively()
        targetDir.mkdirs()

        contentRoot.copyRecursively(targetDir, overwrite = true)
        File(targetDir, IMPORTED_AT_FILE).writeText(System.currentTimeMillis().toString())

        val pack =
          loadSinglePack(targetDir)
            ?: return@withContext VoicePackImportResult.Failure(VoicePackImportError.BAD_MANIFEST)

        _packs.value = loadAllPacks()
        VoicePackImportResult.Success(pack)
      } catch (_: ZipException) {
        VoicePackImportResult.Failure(VoicePackImportError.INVALID_ZIP)
      } catch (_: Exception) {
        VoicePackImportResult.Failure(VoicePackImportError.INVALID_ZIP)
      } finally {
        staging.deleteRecursively()
      }
    }

  suspend fun deletePack(packId: String) {
    withContext(Dispatchers.IO) {
      val safeId = sanitizeId(packId)
      if (safeId in builtInPackIds()) return@withContext
      val dir = File(packsRoot, safeId)
      if (dir.exists()) dir.deleteRecursively()
      _packs.value = loadAllPacks()
    }
  }

  suspend fun exportStarterTemplate(uri: Uri): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val output =
          appContext.contentResolver.openOutputStream(uri)
            ?: error("Unable to open output stream for template.")
        output.use { raw ->
          ZipOutputStream(raw).use { zos ->
            writeZipText(zos, "my_voice_pack/manifest.json", SAMPLE_MANIFEST_JSON)
            writeZipText(zos, "my_voice_pack/README.txt", TEMPLATE_README)
            zos.putNextEntry(ZipEntry("my_voice_pack/charging/"))
            zos.closeEntry()
          }
        }
      }
    }

  private fun writeZipText(zos: ZipOutputStream, path: String, content: String) {
    zos.putNextEntry(ZipEntry(path))
    zos.write(content.toByteArray(Charsets.UTF_8))
    zos.closeEntry()
  }

  private fun loadAllPacks(): List<VoicePack> {
    val builtIns = loadBuiltInPacks()
    val imported = loadAllFromDisk()
    return builtIns + imported
  }

  private fun builtInPackIds(): Set<String> =
    runCatching { appContext.assets.list(ASSETS_PACKS_DIR)?.toSet().orEmpty() }.getOrDefault(emptySet())

  private fun loadBuiltInPacks(): List<VoicePack> {
    val names = runCatching { appContext.assets.list(ASSETS_PACKS_DIR)?.toList().orEmpty() }.getOrDefault(emptyList())
    val order =
      mapOf(
        "default_en" to 0,
        "default_ja" to 1,
        "chubby_buddy" to 2,
        "xiaomi_en" to 3,
        "mouthbreather_en" to 4,
        "oby_ja_takes" to 5,
        "toby_ja_takes" to 6,
        "regal_monarch_en_takes" to 7,
        "regal_monarch_en" to 8,
        "oby_kouhu_en" to 9,
        "toby_kouhu_en" to 10,
      )
    return names
      .mapNotNull { loadSingleBuiltInPack(it) }
      .sortedWith(compareBy<VoicePack> { order[it.id] ?: Int.MAX_VALUE }.thenBy { it.name })
  }

  private fun loadSingleBuiltInPack(dirName: String): VoicePack? {
    val assetDir = "$ASSETS_PACKS_DIR/$dirName"
    val assets = appContext.assets
    val manifestText =
      runCatching {
          assets.open("$assetDir/$MANIFEST_FILE").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        .getOrNull() ?: return null

    return runCatching {
        val json = JSONObject(manifestText)
        val name = json.optString("name", "").trim()
        if (name.isBlank()) return null

        val author = json.optString("author", "").trim()
        val version = json.optString("version", "1.0").trim().ifBlank { "1.0" }
        val language = json.optString("language", "custom").trim().ifBlank { "custom" }
        val description = json.optString("description", "").trim()

        val takeSpecs = parseTakeSpecs(json)
        val takes = mutableListOf<VoicePackTake>()
        val takeClips = mutableMapOf<String, MutableList<VoicePackTakeClip>>()
        val clips = linkedMapOf<String, String>()
        var totalSizeBytes = 0L

        if (takeSpecs != null) {
          for (spec in takeSpecs) {
            val collected = mutableMapOf<String, MutableList<VoicePackTakeClip>>()
            totalSizeBytes += collectAssetTakeClips("$assetDir/${spec.dir}", spec.id, collected)
            if (collected.isEmpty()) continue
            takes += VoicePackTake(id = spec.id, label = spec.label, sub = spec.sub)
            for ((key, list) in collected) {
              takeClips.getOrPut(key) { mutableListOf() }.addAll(list)
            }
          }
          if (takes.isEmpty()) return null
        } else {
          val relFiles = mutableListOf<String>()
          val rootEntries = assets.list(assetDir).orEmpty()
          for (entry in rootEntries) {
            val ext = entry.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (ext in ALLOWED_AUDIO_EXTENSIONS) {
              relFiles.add(entry)
            } else if (entry.lowercase(Locale.ROOT) == "charging") {
              val chargingEntries = assets.list("$assetDir/$entry").orEmpty()
              for (cEntry in chargingEntries) {
                val cExt = cEntry.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (cExt in ALLOWED_AUDIO_EXTENSIONS) {
                  relFiles.add("$entry/$cEntry")
                }
              }
            }
          }

          for (rel in relFiles) {
            val fullAssetPath = "$assetDir/$rel"
            totalSizeBytes += readAssetSize(fullAssetPath)
            val key = conventionKeyForRelativePath(rel)
            if (key != null) {
              clips.putIfAbsent(key, "$ASSET_URI_PREFIX$fullAssetPath")
            }
          }

          val clipsObj = json.optJSONObject("clips")
          if (clipsObj != null) {
            val keys = clipsObj.keys()
            while (keys.hasNext()) {
              val rawKey = keys.next().trim()
              val normalizedKey = normalizeStepKey(rawKey) ?: continue
              val relPath = clipsObj.optString(rawKey, "").trim().replace('\\', '/')
              if (relPath.isBlank() || relPath.contains("..") || relPath.startsWith("/")) continue
              if (relPath in relFiles) {
                clips[normalizedKey] = "$ASSET_URI_PREFIX$assetDir/$relPath"
              }
            }
          }

          if (clips.isEmpty()) return null
        }

        VoicePack(
          id = sanitizeId(dirName),
          name = name,
          author = author,
          version = version,
          language = language,
          description = description,
          clips = clips,
          sizeBytes = totalSizeBytes,
          importedAtEpochMs = 0L,
          isBuiltIn = true,
          takes = takes,
          takeClips = takeClips.mapValues { it.value.toList() },
        )
      }
      .getOrNull()
  }

  private fun readAssetSize(assetPath: String): Long =
    runCatching { appContext.assets.openFd(assetPath).use { it.length } }
      .getOrElse {
        runCatching {
            appContext.assets.open(assetPath).use { input ->
              val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
              var count = 0L
              while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                count += read
              }
              count
            }
          }
          .getOrDefault(0L)
      }

  private fun loadAllFromDisk(): List<VoicePack> {
    val root = packsRoot
    if (!root.exists()) return emptyList()
    return root
      .listFiles()
      ?.filter { it.isDirectory }
      ?.mapNotNull { loadSinglePack(it) }
      ?.sortedByDescending { it.importedAtEpochMs }
      .orEmpty()
  }

  private fun loadSinglePack(dir: File): VoicePack? {
    if (!dir.isDirectory) return null
    val manifestFile = File(dir, MANIFEST_FILE)
    if (!manifestFile.isFile) return null
    val parsed = parseManifestAndClips(dir, manifestFile) ?: return null
    val importedAt =
      runCatching { File(dir, IMPORTED_AT_FILE).readText().trim().toLong() }
        .getOrElse { dir.lastModified() }
    val sizeBytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    return VoicePack(
      id = dir.name,
      name = parsed.name,
      author = parsed.author,
      version = parsed.version,
      language = parsed.language,
      description = parsed.description,
      clips = parsed.clips,
      sizeBytes = sizeBytes,
      importedAtEpochMs = importedAt,
      takes = parsed.takes,
      takeClips = parsed.takeClips,
    )
  }

  private data class ParsedManifest(
    val rawId: String,
    val name: String,
    val author: String,
    val version: String,
    val language: String,
    val description: String,
    val clips: Map<String, String>,
    val takes: List<VoicePackTake> = emptyList(),
    val takeClips: Map<String, List<VoicePackTakeClip>> = emptyMap(),
  )

  private data class TakeSpec(
    val id: String,
    val label: String,
    val sub: String,
    val dir: String,
  )

  /**
   * Parses the optional multi-take declaration from a manifest. Returns `null` for regular
   * single-clip packs, or the list of take specs (possibly empty when the declaration is invalid).
   */
  private fun parseTakeSpecs(json: JSONObject): List<TakeSpec>? {
    val isMultiTake =
      json.optString("type", "").trim().equals(MULTITAKE_TYPE, ignoreCase = true) ||
        json.optJSONArray("takes") != null
    if (!isMultiTake) return null

    val array = json.optJSONArray("takes") ?: return emptyList()
    val specs = mutableListOf<TakeSpec>()
    val usedIds = mutableSetOf<String>()
    for (index in 0 until array.length()) {
      val obj = array.optJSONObject(index) ?: continue
      val rawDir = obj.optString("dir", "").trim().replace('\\', '/').trim('/')
      if (rawDir.isBlank()) continue
      val parts = rawDir.split('/')
      if (parts.any { it.isBlank() || it == "." || it == ".." }) continue
      val baseId = sanitizeTakeId(obj.optString("id", "").trim().ifBlank { parts.last() })
      if (baseId.isBlank()) continue
      var id = baseId
      var suffix = 2
      while (id in usedIds) {
        id = "${baseId}_$suffix"
        suffix++
      }
      usedIds += id
      specs +=
        TakeSpec(
          id = id,
          label = obj.optString("label", "").trim(),
          sub = obj.optString("sub", "").trim(),
          dir = rawDir,
        )
    }
    return specs
  }

  private fun sanitizeTakeId(raw: String): String =
    raw.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_-]+"), "_").trim('_').take(32)

  private fun collectDiskTakeClips(
    takeDir: File,
    takeId: String,
    into: MutableMap<String, MutableList<VoicePackTakeClip>>,
  ) {
    takeDir
      .walkTopDown()
      .filter { it.isFile && it.extension.lowercase(Locale.ROOT) in ALLOWED_AUDIO_EXTENSIONS }
      .forEach { file ->
        val rel = file.relativeTo(takeDir).path.replace('\\', '/')
        val key = conventionKeyForRelativePath(rel) ?: return@forEach
        val list = into.getOrPut(key) { mutableListOf() }
        if (list.none { it.takeId == takeId }) {
          list.add(VoicePackTakeClip(takeId, file.absolutePath))
        }
      }
  }

  private fun collectAssetTakeClips(
    takeAssetDir: String,
    takeId: String,
    into: MutableMap<String, MutableList<VoicePackTakeClip>>,
  ): Long {
    val assets = appContext.assets
    var totalSizeBytes = 0L
    val entries =
      runCatching { assets.list(takeAssetDir)?.toList().orEmpty() }.getOrDefault(emptyList())
    val relFiles = mutableListOf<String>()
    for (entry in entries) {
      val ext = entry.substringAfterLast('.', "").lowercase(Locale.ROOT)
      if (ext in ALLOWED_AUDIO_EXTENSIONS) {
        relFiles.add(entry)
      } else if (entry.lowercase(Locale.ROOT) == "charging") {
        val chargingEntries =
          runCatching { assets.list("$takeAssetDir/$entry")?.toList().orEmpty() }
            .getOrDefault(emptyList())
        for (cEntry in chargingEntries) {
          val cExt = cEntry.substringAfterLast('.', "").lowercase(Locale.ROOT)
          if (cExt in ALLOWED_AUDIO_EXTENSIONS) relFiles.add("$entry/$cEntry")
        }
      }
    }
    for (rel in relFiles) {
      val key = conventionKeyForRelativePath(rel) ?: continue
      val fullAssetPath = "$takeAssetDir/$rel"
      val list = into.getOrPut(key) { mutableListOf() }
      if (list.none { it.takeId == takeId }) {
        totalSizeBytes += readAssetSize(fullAssetPath)
        list.add(VoicePackTakeClip(takeId, "$ASSET_URI_PREFIX$fullAssetPath"))
      }
    }
    return totalSizeBytes
  }

  private fun parseManifestAndClips(dir: File, manifestFile: File): ParsedManifest? {
    return runCatching {
        val json = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val name = json.optString("name", "").trim()
        if (name.isBlank()) return null

        val rawId = json.optString("id", "").trim()
        val author = json.optString("author", "").trim()
        val version = json.optString("version", "1.0").trim().ifBlank { "1.0" }
        val language = json.optString("language", "custom").trim().ifBlank { "custom" }
        val description = json.optString("description", "").trim()

        val clips = linkedMapOf<String, String>()
        val takes = mutableListOf<VoicePackTake>()
        val takeClips = mutableMapOf<String, MutableList<VoicePackTakeClip>>()
        val rootCanonical = dir.canonicalPath + File.separator

        val takeSpecs = parseTakeSpecs(json)
        if (takeSpecs != null) {
          // Multi-take pack: each take folder follows the same level/charging filename convention.
          for (spec in takeSpecs) {
            val takeDir = File(dir, spec.dir)
            if (!takeDir.isDirectory || !takeDir.canonicalPath.startsWith(rootCanonical)) continue
            val collected = mutableMapOf<String, MutableList<VoicePackTakeClip>>()
            collectDiskTakeClips(takeDir, spec.id, collected)
            if (collected.isEmpty()) continue
            takes += VoicePackTake(id = spec.id, label = spec.label, sub = spec.sub)
            for ((key, list) in collected) {
              takeClips.getOrPut(key) { mutableListOf() }.addAll(list)
            }
          }
          if (takes.isEmpty()) return null
        } else {
          // 1. Discover convention-named audio files (e.g., 80.mp3, 80_charging.wav, charging/80.ogg)
          dir
            .walkTopDown()
            .filter { it.isFile && it.extension.lowercase(Locale.ROOT) in ALLOWED_AUDIO_EXTENSIONS }
            .forEach { file ->
              val rel = file.relativeTo(dir).path.replace('\\', '/')
              val key = conventionKeyForRelativePath(rel)
              if (key != null) {
                clips.putIfAbsent(key, file.absolutePath)
              }
            }

          // 2. Apply explicit overrides from manifest "clips": { "80": "foo.mp3", "80_charging": "bar.mp3" }
          val clipsObj = json.optJSONObject("clips")
          if (clipsObj != null) {
            val keys = clipsObj.keys()
            while (keys.hasNext()) {
              val rawKey = keys.next().trim()
              val normalizedKey = normalizeStepKey(rawKey) ?: continue
              val relPath = clipsObj.optString(rawKey, "").trim()
              if (relPath.isBlank()) continue
              val candidate = File(dir, relPath)
              val canonical = candidate.canonicalPath
              if (
                canonical.startsWith(rootCanonical) &&
                  candidate.isFile &&
                  candidate.extension.lowercase(Locale.ROOT) in ALLOWED_AUDIO_EXTENSIONS
              ) {
                clips[normalizedKey] = candidate.absolutePath
              }
            }
          }
        }

        ParsedManifest(
          rawId = rawId,
          name = name,
          author = author,
          version = version,
          language = language,
          description = description,
          clips = clips,
          takes = takes,
          takeClips = takeClips.mapValues { it.value.toList() },
        )
      }
      .getOrNull()
  }

  private fun conventionKeyForRelativePath(relativePath: String): String? {
    val parts = relativePath.split('/')
    val fileName = parts.lastOrNull() ?: return null
    val stem = fileName.substringBeforeLast('.').lowercase(Locale.ROOT)
    val inChargingDir = parts.size == 2 && parts[0].lowercase(Locale.ROOT) == "charging"

    if (parts.size > 2 || (parts.size == 2 && !inChargingDir)) return null

    return if (inChargingDir) {
      val level = parseValidStep(stem) ?: return null
      "${level}${VoicePack.CHARGING_SUFFIX}"
    } else if (stem.endsWith(VoicePack.CHARGING_SUFFIX)) {
      val level = parseValidStep(stem.removeSuffix(VoicePack.CHARGING_SUFFIX)) ?: return null
      "${level}${VoicePack.CHARGING_SUFFIX}"
    } else {
      val level = parseValidStep(stem) ?: return null
      level.toString()
    }
  }

  private fun normalizeStepKey(rawKey: String): String? {
    val lower = rawKey.lowercase(Locale.ROOT)
    return if (lower.endsWith(VoicePack.CHARGING_SUFFIX)) {
      val level = parseValidStep(lower.removeSuffix(VoicePack.CHARGING_SUFFIX)) ?: return null
      "${level}${VoicePack.CHARGING_SUFFIX}"
    } else {
      val level = parseValidStep(lower) ?: return null
      level.toString()
    }
  }

  private fun parseValidStep(token: String): Int? {
    val value = token.toIntOrNull() ?: return null
    return if (value in 0..100 && value % 10 == 0) value else null
  }

  private fun unwrapSingleRootFolder(staging: File): File {
    if (File(staging, MANIFEST_FILE).isFile) return staging
    val children = staging.listFiles()?.filter { !it.name.startsWith(".") }.orEmpty()
    if (children.size == 1 && children[0].isDirectory) {
      return children[0]
    }
    return staging
  }

  private fun shouldIgnoreEntry(entryName: String): Boolean {
    return entryName.startsWith("__MACOSX/") ||
      entryName.endsWith("/.DS_Store") ||
      entryName == ".DS_Store" ||
      entryName.isBlank()
  }

  private fun sanitizeId(raw: String): String {
    val slug =
      raw
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9_-]+"), "_")
        .trim('_')
        .take(48)
    return slug.ifBlank { "pack_${UUID.randomUUID().toString().take(8)}" }
  }

  companion object {
    const val MANIFEST_FILE = "manifest.json"
    const val ASSETS_PACKS_DIR = "voice_packs"
    const val ASSET_URI_PREFIX = "asset://"
    const val MULTITAKE_TYPE = "multi_take"
    private const val IMPORTED_AT_FILE = ".imported_at"
    private const val MAX_ENTRIES = 400
    private const val MAX_TOTAL_BYTES = 50L * 1024L * 1024L
    val ALLOWED_AUDIO_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "flac", "aac")

    const val SAMPLE_MANIFEST_JSON =
      """{
  "formatVersion": 1,
  "id": "my_custom_voice",
  "name": "My Custom Voice",
  "author": "Your Name",
  "version": "1.0",
  "language": "ja",
  "description": "Custom 10% battery voice pack"
}"""

    const val SAMPLE_LAYOUT_TREE =
      """my_voice_pack.zip
└── my_voice_pack/
    ├── manifest.json
    ├── 10.mp3
    ├── 20.mp3
    ├── ...
    ├── 90.mp3
    ├── 100.mp3
    └── charging/          (optional)
        └── 100.mp3"""

    const val SAMPLE_MULTITAKE_TREE =
      """my_multitake_pack.zip
└── my_multitake_pack/
    ├── manifest.json
    └── takes/
        ├── take1/         (10.mp3 … 100.mp3)
        └── take2/         (10.mp3 … 100.mp3)"""

    const val SAMPLE_MULTITAKE_MANIFEST_JSON =
      """{
  "formatVersion": 2,
  "type": "multi_take",
  "id": "my_multitake_voice",
  "name": "My Multi-Take Voice",
  "language": "ja",
  "takes": [
    { "id": "take1", "label": "Warm", "sub": "V1", "dir": "takes/take1" },
    { "id": "take2", "label": "Calm", "dir": "takes/take2" }
  ]
}"""

    private const val TEMPLATE_README =
      """VoltChime Voice Pack Starter Template
=====================================

1. Edit manifest.json with your pack's id, name, author, version, and language.
2. Place your audio clips in this folder named by 10% increment:
   10.mp3, 20.mp3, 30.mp3, 40.mp3, 50.mp3, 60.mp3, 70.mp3, 80.mp3, 90.mp3, 100.mp3
   (0.mp3 is also supported.)
3. Optional: add charging-specific clips as 80_charging.mp3 or inside charging/80.mp3.
4. Optional: map custom filenames in manifest.json using a "clips" object:
   "clips": { "80": "eighty_percent.wav", "100_charging": "full_power.mp3" }
5. Supported audio formats: MP3, WAV, OGG, M4A, FLAC, AAC.
6. Zip this folder and import the .zip file inside VoltChime -> Voices -> Voice Pack.
   Any percentage without a clip automatically falls back to System TTS.
7. Multi-take packs: set "type": "multi_take" and list each take under "takes"
   ({ "id", "label", "sub", "dir" }); every take folder uses the same 10.mp3-100.mp3 layout.
   In the app you can audition each take and switch takes on/off; playback picks a
   random enabled take for the level (all switched off -> System TTS fallback).
"""
  }
}
