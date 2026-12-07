package app.pokeplan.ui.gear

import app.pokeplan.app.platform.MediaInfo
import app.pokeplan.app.platform.MediaWorkshop
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class MediaKind { VIDEO, GIF, AUDIO }

/** What the Media Converter can write with the bundled LGPL ffmpeg build (GEAR 5.22). */
enum class MediaTarget(val label: String, val extension: String, val mime: String, val kind: MediaKind) {
    MP4("MP4", "mp4", "video/mp4", MediaKind.VIDEO),
    MKV("MKV", "mkv", "video/x-matroska", MediaKind.VIDEO),
    MOV("MOV", "mov", "video/quicktime", MediaKind.VIDEO),
    AVI("AVI", "avi", "video/x-msvideo", MediaKind.VIDEO),
    GIF("GIF", "gif", "image/gif", MediaKind.GIF),
    M4A("M4A (AAC audio)", "m4a", "audio/mp4", MediaKind.AUDIO),
    WAV("WAV (uncompressed audio)", "wav", "audio/x-wav", MediaKind.AUDIO),
    FLAC("FLAC (lossless audio)", "flac", "audio/flac", MediaKind.AUDIO),
}

/** How much data each picture gets; also the audio bit rate. */
enum class MediaQuality(val label: String, val bitsPerPixel: Double, val audioKbps: Int) {
    HIGH("High", 0.14, 192),
    MEDIUM("Medium", 0.08, 128),
    LOW("Low", 0.04, 96),
}

enum class MediaTurn(val label: String, val filter: String?) {
    NONE("No turn", null),
    CLOCKWISE("90 degrees clockwise", "transpose=1"),
    COUNTER("90 degrees anticlockwise", "transpose=2"),
    HALF("180 degrees", "transpose=1,transpose=1"),
}

enum class MediaFlip(val label: String, val filter: String?) {
    NONE("No flip", null),
    LEFT_RIGHT("Left to right", "hflip"),
    UP_DOWN("Top to bottom", "vflip"),
}

/**
 * Everything a person can set. [lengthMs] 0 means to the end; [height] 0 keeps the size; [fps] 0 keeps the rate; [targetMb] 0 uses
 * [quality]. [copy] writes the same streams into another container without re-encoding, so it cannot also resize or change speed.
 */
data class MediaOptions(
    val target: MediaTarget = MediaTarget.MP4,
    val copy: Boolean = false,
    val startMs: Long = 0,
    val lengthMs: Long = 0,
    val height: Int = 0,
    val fps: Int = 0,
    val quality: MediaQuality = MediaQuality.MEDIUM,
    val targetMb: Int = 0,
    val mute: Boolean = false,
    val turn: MediaTurn = MediaTurn.NONE,
    val flip: MediaFlip = MediaFlip.NONE,
    val speed: Double = 1.0,
)

/** The finished command and what it will make. */
class MediaPlan(val args: List<String>, val outWidth: Int, val outHeight: Int, val outDurationMs: Long, val estimatedBytes: Long, val notes: List<String>)

sealed interface MediaOutcome {
    class Ok(val plan: MediaPlan) : MediaOutcome
    class Refused(val reason: String) : MediaOutcome
}

/**
 * Builds the ffmpeg argument list ([MediaPlan]) for one conversion from typed options (never from typed text), and says when the file or the
 * build cannot do what was asked. Pure, so it is tested without ffmpeg or a phone.
 */
object MediaCommand {
    val HEIGHTS = listOf(0, 1080, 720, 480, 360)
    val FRAME_RATES = listOf(0, 30, 24, 15, 10)
    val SPEEDS = listOf(0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 4.0)
    val TARGET_SIZES_MB = listOf(0, 8, 16, 25, 50, 100)

    private const val MIN_VIDEO_BPS = 100_000L
    private const val MAX_VIDEO_BPS = 40_000_000L
    private const val GIF_DEFAULT_HEIGHT = 480
    private const val GIF_DEFAULT_FPS = 12
    private const val GIF_MAX_FPS = 15
    private const val H264 = "h264_mediacodec"
    private const val MPEG4 = "mpeg4"

    /** Seconds with milliseconds, the way ffmpeg reads them: 1500 ms is "1.500". */
    fun seconds(ms: Long): String = "${ms / 1000}.${(ms % 1000).toString().padStart(3, '0')}"

    fun build(info: MediaInfo, o: MediaOptions, encoders: Set<String>): MediaOutcome {
        val kind = o.target.kind
        if (kind != MediaKind.AUDIO && !info.hasVideo) return MediaOutcome.Refused("This file has no picture, so it can only become audio.")
        if (kind == MediaKind.AUDIO && !info.hasAudio) return MediaOutcome.Refused("This file has no sound to take out.")
        if (info.durationMs <= 0) return MediaOutcome.Refused("Could not read the length of this file. Pick another.")
        if (o.startMs >= info.durationMs) return MediaOutcome.Refused("The start is past the end of the file.")
        if (o.speed < 0.5 || o.speed > 4.0) return MediaOutcome.Refused("Speed can be 0.5 to 4 times.")
        val clipMs = (if (o.lengthMs > 0) min(o.lengthMs, info.durationMs - o.startMs) else info.durationMs - o.startMs).coerceAtLeast(1)
        val outDurationMs = (clipMs / o.speed).roundToLong().coerceAtLeast(1)
        val notes = ArrayList<String>()
        val args = ArrayList<String>()
        args += listOf("-y", "-hide_banner")
        if (o.startMs > 0) args += listOf("-ss", seconds(o.startMs))
        args += listOf("-i", MediaWorkshop.IN)
        if (o.lengthMs > 0 || o.startMs > 0) args += listOf("-t", seconds(clipMs))

        if (o.copy) {
            if (kind != MediaKind.VIDEO) return MediaOutcome.Refused("Copying without re-encoding works between video containers only.")
            if (o.height != 0 || o.fps != 0 || o.targetMb != 0 || o.turn != MediaTurn.NONE || o.flip != MediaFlip.NONE || o.speed != 1.0)
                return MediaOutcome.Refused("Copying cannot also resize, change the rate, turn, flip or change speed. Turn copying off for those.")
            args += listOf("-map", "0:v:0")
            if (o.mute) args += "-an" else args += listOf("-map", "0:a:0?")
            args += listOf("-sn", "-c", "copy")
            if (o.target == MediaTarget.MP4 || o.target == MediaTarget.MOV) args += listOf("-movflags", "+faststart")
            args += MediaWorkshop.OUT
            if (o.startMs > 0) notes += "Without re-encoding, the cut can only start on a key frame, so it may begin a little early."
            return MediaOutcome.Ok(MediaPlan(args, info.width, info.height, clipMs, info.bytes * clipMs / info.durationMs, notes))
        }

        return when (kind) {
            MediaKind.AUDIO -> audio(info, o, args, outDurationMs, notes)
            MediaKind.GIF -> gif(info, o, args, outDurationMs, notes)
            MediaKind.VIDEO -> video(info, o, args, outDurationMs, encoders, notes)
        }
    }

    /** The size the picture has after turning and scaling, with even sides (video codecs need them). */
    private fun outSize(info: MediaInfo, o: MediaOptions, defaultHeight: Int = 0): Pair<Int, Int> {
        val turned = o.turn == MediaTurn.CLOCKWISE || o.turn == MediaTurn.COUNTER
        val w = if (turned) info.height else info.width
        val h = if (turned) info.width else info.height
        val want = if (o.height > 0) o.height else defaultHeight
        val outH = if (want in 1 until h) want else h
        val outW = if (outH == h) w else (w.toDouble() * outH / h).roundToInt()
        return (outW and 1.inv()).coerceAtLeast(2) to (outH and 1.inv()).coerceAtLeast(2)
    }

    private fun pictureFilters(info: MediaInfo, o: MediaOptions, outW: Int, outH: Int, outFps: Int?): List<String> {
        val f = ArrayList<String>()
        o.turn.filter?.let { f += it }
        o.flip.filter?.let { f += it }
        if (o.speed != 1.0) f += "setpts=PTS/${o.speed}"
        if (outFps != null) f += "fps=$outFps"
        val turned = o.turn == MediaTurn.CLOCKWISE || o.turn == MediaTurn.COUNTER
        val h = if (turned) info.width else info.height
        if (outH != (h and 1.inv())) f += "scale=-2:$outH"
        return f
    }

    private fun audioFilters(o: MediaOptions): List<String> {
        val s = o.speed
        return when {
            s == 1.0 -> emptyList()
            s > 2.0 -> listOf("atempo=2.0", "atempo=${s / 2}")
            else -> listOf("atempo=$s")
        }
    }

    private fun video(info: MediaInfo, o: MediaOptions, args: MutableList<String>, outDurationMs: Long, encoders: Set<String>, notes: MutableList<String>): MediaOutcome {
        val avi = o.target == MediaTarget.AVI
        val encoder = if (!avi && H264 in encoders) H264 else if (MPEG4 in encoders) MPEG4 else return MediaOutcome.Refused("This phone's ffmpeg has no video encoder it can use for that.")
        if (encoder == MPEG4 && !avi) notes += "This phone has no hardware H.264 encoder here, so the picture is made as MPEG-4, which is bigger for the same quality."
        val inFps = if (info.fps > 0) info.fps else 30.0
        val outFps = if (o.fps > 0) min(o.fps.toDouble(), inFps).roundToInt().coerceAtLeast(1) else inFps.roundToInt().coerceAtLeast(1)
        val (w, h) = outSize(info, o)
        val keepsAudio = info.hasAudio && !o.mute
        val audioBps = if (!keepsAudio) 0L else (if (avi) 192 else o.quality.audioKbps) * 1000L
        var videoBps = (w.toLong() * h * outFps * o.quality.bitsPerPixel).roundToLong()
        if (o.targetMb > 0) {
            val totalBits = o.targetMb * 8_000_000.0 * 0.96
            videoBps = (totalBits / (outDurationMs / 1000.0)).roundToLong() - audioBps
            if (videoBps < MIN_VIDEO_BPS) return MediaOutcome.Refused("${o.targetMb} MB is too small for ${outDurationMs / 1000} seconds of picture and sound. Pick a bigger size, a shorter clip or a smaller picture.")
        }
        videoBps = videoBps.coerceIn(MIN_VIDEO_BPS, MAX_VIDEO_BPS)

        args += listOf("-map", "0:v:0")
        if (keepsAudio) args += listOf("-map", "0:a:0") else args += "-an"
        args += "-sn"
        val vf = pictureFilters(info, o, w, h, if (o.fps > 0 && outFps < inFps.roundToInt()) outFps else null)
        if (vf.isNotEmpty()) args += listOf("-vf", vf.joinToString(","))
        args += listOf("-c:v", encoder, "-b:v", videoBps.toString())
        if (avi) args += listOf("-vtag", "XVID")
        if (keepsAudio) {
            val af = audioFilters(o)
            if (af.isNotEmpty()) args += listOf("-af", af.joinToString(","))
            args += listOf("-c:a", if (avi) "ac3" else "aac", "-b:a", audioBps.toString(), "-ac", "2")
        }
        if (o.target == MediaTarget.MP4 || o.target == MediaTarget.MOV) args += listOf("-movflags", "+faststart")
        args += MediaWorkshop.OUT
        val bytes = (videoBps + audioBps) * outDurationMs / 8000
        return MediaOutcome.Ok(MediaPlan(args, w, h, outDurationMs, bytes, notes))
    }

    private fun gif(info: MediaInfo, o: MediaOptions, args: MutableList<String>, outDurationMs: Long, notes: MutableList<String>): MediaOutcome {
        val inFps = if (info.fps > 0) info.fps else 30.0
        val outFps = (if (o.fps > 0) o.fps else GIF_DEFAULT_FPS).coerceAtMost(GIF_MAX_FPS).coerceAtMost(max(1, inFps.roundToInt()))
        val (w, h) = outSize(info, o, GIF_DEFAULT_HEIGHT)
        val pre = ArrayList<String>()
        o.turn.filter?.let { pre += it }
        o.flip.filter?.let { pre += it }
        if (o.speed != 1.0) pre += "setpts=PTS/${o.speed}"
        pre += "fps=$outFps"
        pre += "scale=$w:$h:flags=lanczos"
        val graph = pre.joinToString(",") + ",split[a][b];[a]palettegen=max_colors=256:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=3:diff_mode=rectangle"
        args += listOf("-map", "0:v:0", "-an", "-sn", "-vf", graph, "-loop", "0", MediaWorkshop.OUT)
        if (o.speed != 1.0 || o.height == 0) notes += "GIFs are limited to 256 colours and big ones get very large, so the picture is kept at $h px high unless you choose another size."
        val frames = max(1L, outDurationMs * outFps / 1000)
        return MediaOutcome.Ok(MediaPlan(args, w, h, outDurationMs, w.toLong() * h * frames / 4, notes))
    }

    private fun audio(info: MediaInfo, o: MediaOptions, args: MutableList<String>, outDurationMs: Long, notes: MutableList<String>): MediaOutcome {
        args += listOf("-map", "0:a:0", "-vn", "-sn")
        val af = audioFilters(o)
        if (af.isNotEmpty()) args += listOf("-af", af.joinToString(","))
        val bytes: Long
        when (o.target) {
            MediaTarget.M4A -> {
                args += listOf("-c:a", "aac", "-b:a", "${o.quality.audioKbps}k", "-ac", "2")
                bytes = o.quality.audioKbps * 1000L * outDurationMs / 8000
            }
            MediaTarget.WAV -> {
                args += listOf("-c:a", "pcm_s16le", "-ac", "2")
                bytes = 48_000L * 2 * 2 * outDurationMs / 1000
                notes += "WAV is not compressed, so the file is large."
            }
            else -> {
                args += listOf("-c:a", "flac", "-ac", "2")
                bytes = 48_000L * 2 * 2 * outDurationMs / 1000 * 6 / 10
            }
        }
        args += MediaWorkshop.OUT
        return MediaOutcome.Ok(MediaPlan(args, 0, 0, outDurationMs, bytes, notes))
    }
}
