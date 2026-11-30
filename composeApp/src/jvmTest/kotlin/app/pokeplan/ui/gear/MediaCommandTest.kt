package app.pokeplan.ui.gear

import app.pokeplan.app.platform.MediaInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaCommandTest {
    private val both = setOf("h264_mediacodec", "mpeg4", "aac", "ac3", "flac", "pcm_s16le")
    private val noHardware = setOf("mpeg4", "aac", "ac3", "flac", "pcm_s16le")

    private fun clip(width: Int = 1920, height: Int = 1080, fps: Double = 30.0, ms: Long = 60_000, video: String? = "h264", audio: String? = "aac") =
        MediaInfo("clip.mkv", 120_000_000, ms, "matroska", if (video != null) width else 0, if (video != null) height else 0, if (video != null) fps else 0.0, video, audio)

    private fun plan(info: MediaInfo, o: MediaOptions, enc: Set<String> = both): MediaPlan = (MediaCommand.build(info, o, enc) as MediaOutcome.Ok).plan

    private fun refusal(info: MediaInfo, o: MediaOptions, enc: Set<String> = both): String = (MediaCommand.build(info, o, enc) as MediaOutcome.Refused).reason

    private fun List<String>.after(flag: String): String = this[indexOf(flag) + 1]

    @Test
    fun mp4UsesTheHardwareEncoderAndAacAndPutsTheInputFirst() {
        val p = plan(clip(), MediaOptions(MediaTarget.MP4))
        assertEquals("h264_mediacodec", p.args.after("-c:v"))
        assertEquals("aac", p.args.after("-c:a"))
        assertEquals("{in}", p.args.after("-i"))
        assertEquals("{out}", p.args.last())
        assertTrue("+faststart" in p.args)
        // 1920 x 1080 x 30 fps x 0.08 bits a pixel, about 5 Mbit/s
        assertEquals(4_976_640L, p.args.after("-b:v").toLong())
        assertEquals(1920 to 1080, p.outWidth to p.outHeight)
    }

    @Test
    fun withoutAHardwareEncoderTheMp4FallsBackToMpeg4AndSaysSo() {
        val p = plan(clip(), MediaOptions(MediaTarget.MP4), noHardware)
        assertEquals("mpeg4", p.args.after("-c:v"))
        assertTrue(p.notes.any { "MPEG-4" in it })
        assertTrue(refusal(clip(), MediaOptions(MediaTarget.MP4), setOf("aac")).contains("no video encoder"))
    }

    @Test
    fun aviIsMpeg4WithAc3AndAnXvidTag() {
        val p = plan(clip(), MediaOptions(MediaTarget.AVI))
        assertEquals("mpeg4", p.args.after("-c:v"))
        assertEquals("XVID", p.args.after("-vtag"))
        assertEquals("ac3", p.args.after("-c:a"))
        assertEquals("192000", p.args.after("-b:a"))
        assertFalse("+faststart" in p.args)
    }

    @Test
    fun resizingKeepsTheShapeWithEvenSidesAndNeverEnlarges() {
        val p = plan(clip(width = 1920, height = 1080), MediaOptions(height = 720))
        assertEquals(1280 to 720, p.outWidth to p.outHeight)
        assertTrue(p.args.after("-vf").contains("scale=-2:720"))
        val small = plan(clip(width = 640, height = 360), MediaOptions(height = 720))
        assertEquals(640 to 360, small.outWidth to small.outHeight)
        assertFalse("-vf" in small.args)
        val odd = plan(clip(width = 1000, height = 563), MediaOptions(height = 480))
        assertEquals(0, odd.outWidth % 2)
        assertEquals(0, odd.outHeight % 2)
    }

    @Test
    fun turningASideways90SwapsTheSizeBeforeScaling() {
        val p = plan(clip(width = 1920, height = 1080), MediaOptions(turn = MediaTurn.CLOCKWISE, height = 720))
        assertEquals(405 and 1.inv(), 404)
        assertEquals(720, p.outHeight)
        assertEquals(404, p.outWidth) // 1080 wide by 1920 tall, scaled to 720 tall
        assertTrue(p.args.after("-vf").startsWith("transpose=1,"))
    }

    @Test
    fun trimPutsTheStartBeforeTheInputAndTheLengthAfter() {
        val p = plan(clip(), MediaOptions(startMs = 5_500, lengthMs = 10_000))
        assertEquals("5.500", p.args.after("-ss"))
        assertTrue(p.args.indexOf("-ss") < p.args.indexOf("-i"))
        assertEquals("10.000", p.args.after("-t"))
        assertTrue(p.args.indexOf("-i") < p.args.indexOf("-t"))
        assertEquals(10_000L, p.outDurationMs)
        // The length is cut off at the end of the file.
        assertEquals(5_000L, plan(clip(ms = 10_500), MediaOptions(startMs = 5_500, lengthMs = 20_000)).outDurationMs)
    }

    @Test
    fun speedChangesThePictureAndTheSoundTogether() {
        val p = plan(clip(), MediaOptions(speed = 2.0))
        assertTrue(p.args.after("-vf").contains("setpts=PTS/2.0"))
        assertEquals("atempo=2.0", p.args.after("-af"))
        assertEquals(30_000L, p.outDurationMs)
        val fast = plan(clip(), MediaOptions(speed = 3.0))
        assertEquals("atempo=2.0,atempo=1.5", fast.args.after("-af"))
        val slow = plan(clip(), MediaOptions(speed = 0.5))
        assertEquals(120_000L, slow.outDurationMs)
        assertTrue(refusal(clip(), MediaOptions(speed = 5.0)).contains("0.5 to 4"))
    }

    @Test
    fun aTargetSizeSetsTheVideoBitRate() {
        // 8 MB over 60 s: 8,000,000 bytes x 8 x 0.96 / 60 s = 1,024,000 bit/s in all, 128,000 of it sound.
        val p = plan(clip(ms = 60_000), MediaOptions(targetMb = 8))
        assertEquals(896_000L, p.args.after("-b:v").toLong())
        assertTrue(refusal(clip(ms = 3_600_000), MediaOptions(targetMb = 8)).contains("too small"))
    }

    @Test
    fun muteAndAFileWithNoSoundDropTheAudioStream() {
        assertTrue("-an" in plan(clip(), MediaOptions(mute = true)).args)
        assertFalse("-c:a" in plan(clip(), MediaOptions(mute = true)).args)
        assertTrue("-an" in plan(clip(audio = null), MediaOptions()).args)
    }

    @Test
    fun copyingKeepsTheStreamsAndRefusesWhatNeedsEncoding() {
        val p = plan(clip(), MediaOptions(MediaTarget.MP4, copy = true))
        assertEquals("copy", p.args.after("-c"))
        assertFalse("-c:v" in p.args)
        assertTrue(refusal(clip(), MediaOptions(copy = true, height = 720)).contains("Copying cannot"))
        assertTrue(refusal(clip(), MediaOptions(MediaTarget.M4A, copy = true)).contains("video containers only"))
        assertTrue(plan(clip(), MediaOptions(copy = true, startMs = 1000)).notes.any { "key frame" in it })
    }

    @Test
    fun gifUsesAMadeForTheClipPaletteAndStaysSmall() {
        val p = plan(clip(), MediaOptions(MediaTarget.GIF))
        val graph = p.args.after("-vf")
        assertTrue(graph.contains("palettegen"))
        assertTrue(graph.contains("paletteuse"))
        assertTrue(graph.contains("fps=12"))
        assertEquals(480, p.outHeight)
        assertEquals("0", p.args.after("-loop"))
        assertTrue("-an" in p.args)
        val bigger = plan(clip(), MediaOptions(MediaTarget.GIF, height = 720, fps = 30))
        assertTrue(bigger.args.after("-vf").contains("fps=15")) // never above 15
    }

    @Test
    fun audioTargetsTakeTheSoundOnly() {
        val m4a = plan(clip(), MediaOptions(MediaTarget.M4A, quality = MediaQuality.HIGH))
        assertTrue("-vn" in m4a.args)
        assertEquals("aac", m4a.args.after("-c:a"))
        assertEquals("192k", m4a.args.after("-b:a"))
        assertEquals("pcm_s16le", plan(clip(), MediaOptions(MediaTarget.WAV)).args.after("-c:a"))
        assertEquals("flac", plan(clip(), MediaOptions(MediaTarget.FLAC)).args.after("-c:a"))
        assertTrue(refusal(clip(audio = null), MediaOptions(MediaTarget.M4A)).contains("no sound"))
        // An audio file can become audio but not a video.
        val song = clip(video = null)
        assertTrue(refusal(song, MediaOptions(MediaTarget.MP4)).contains("no picture"))
        assertTrue(MediaCommand.build(song, MediaOptions(MediaTarget.WAV), both) is MediaOutcome.Ok)
    }

    @Test
    fun noTypedTextEverReachesTheCommand() {
        // The only free text in a command is the input and output placeholders, filled in by the phone side.
        val p = plan(clip(), MediaOptions(MediaTarget.MP4, startMs = 1000, lengthMs = 2000, height = 480, fps = 24, mute = false, speed = 1.5))
        assertEquals(2, p.args.count { it == "{in}" || it == "{out}" })
        assertTrue(p.args.none { it.contains(" ") })
    }

    @Test
    fun theStartPastTheEndIsRefused() {
        assertTrue(refusal(clip(ms = 5_000), MediaOptions(startMs = 6_000)).contains("past the end"))
    }

    @Test
    fun secondsReadTheWayFfmpegWantsThem() {
        assertEquals("1.500", MediaCommand.seconds(1_500))
        assertEquals("0.050", MediaCommand.seconds(50))
        assertEquals("61.000", MediaCommand.seconds(61_000))
    }
}
