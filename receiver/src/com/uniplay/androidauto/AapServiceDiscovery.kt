// Adapted by AetherSync Technology, 2026-12-31. See compliance/NOTICE and receiver/CHANGES.md.
package com.uniplay.androidauto

import android.view.KeyEvent
import com.andrerinas.openheadunit.aap.protocol.proto.Common
import com.andrerinas.openheadunit.aap.protocol.proto.Control
import com.andrerinas.openheadunit.aap.protocol.proto.Media
import com.andrerinas.openheadunit.aap.protocol.proto.Sensors

/**
 * Builds the official Google Android Auto Service Discovery Response protobuf message.
 * Conforms to standard Google AAP Channel mapping & capabilities.
 */
object AapServiceDiscovery {

    const val CHANNEL_CONTROL = 0
    const val CHANNEL_SENSOR = 1
    const val CHANNEL_VIDEO = 2
    const val CHANNEL_INPUT = 3
    const val CHANNEL_AUDIO_SPEECH = 4
    const val CHANNEL_AUDIO_SYSTEM = 5
    const val CHANNEL_AUDIO_MEDIA = 6
    const val CHANNEL_MIC = 7
    const val CHANNEL_MEDIA_PLAYBACK = 9
    const val CHANNEL_NAVIGATION_STATUS = 10

    private val SUPPORTED_KEYCODES = listOf(
        KeyEvent.KEYCODE_SOFT_LEFT,
        KeyEvent.KEYCODE_SOFT_RIGHT,
        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_MEDIA_PLAY,
        KeyEvent.KEYCODE_MEDIA_PAUSE,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        KeyEvent.KEYCODE_MEDIA_NEXT,
        KeyEvent.KEYCODE_MEDIA_PREVIOUS,
        KeyEvent.KEYCODE_SEARCH,
        KeyEvent.KEYCODE_CALL,
        KeyEvent.KEYCODE_MUSIC,
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_TAB,
        KeyEvent.KEYCODE_SPACE,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_HOME,
        KeyEvent.KEYCODE_HEADSETHOOK,
        KeyEvent.KEYCODE_MEDIA_STOP
    )

    fun buildResponse(
        width: Int = 1280,
        height: Int = 720,
        densityDpi: Int = 160,
        marginWidth: Int = 0,
        marginHeight: Int = 0,
        hasLocation: Boolean = false, microphone: Boolean = false
    ): Control.ServiceDiscoveryResponse {
        val builder = Control.ServiceDiscoveryResponse.newBuilder()
            .setMake("AetherDrive")
            .setModel("AetherDrive Auto")
            .setYear("2026")
            .setVehicleId("local")
            .setHeadUnitMake("AetherDrive")
            .setHeadUnitModel("AutoReceiver")
            .setHeadUnitSoftwareBuild("0.2.0")
            .setHeadUnitSoftwareVersion("0.2.0")
            .setDriverPosition(Control.DriverPosition.DRIVER_POSITION_LEFT)
            .setCanPlayNativeMediaDuringVr(false)
            .setHideProjectedClock(false)
            .setDisplayName("AetherDrive")
            .setHeadunitInfo(
                Common.HeadUnitInfo.newBuilder()
                    .setHeadUnitMake("AetherDrive")
                    .setHeadUnitModel("AutoReceiver")
                    .setMake("AetherDrive")
                    .setModel("AetherDrive Auto")
                    .setYear("2026")
                    .setVehicleId("local")
                    .setHeadUnitSoftwareBuild("0.2.0")
                    .setHeadUnitSoftwareVersion("0.2.0")
                    .build()
            )

        // 1. Sensor Service (Channel 1)
        val sensorService = Control.Service.newBuilder().apply {
            id = CHANNEL_SENSOR
            sensorSourceService = Control.Service.SensorSourceService.newBuilder().apply {
                addSensors(
                    Control.Service.SensorSourceService.Sensor.newBuilder()
                        .setType(Sensors.SensorType.DRIVING_STATUS)
                        .build()
                )
                addSensors(
                    Control.Service.SensorSourceService.Sensor.newBuilder()
                        .setType(Sensors.SensorType.NIGHT)
                        .build()
                )
                if (hasLocation) {
                    addSensors(
                        Control.Service.SensorSourceService.Sensor.newBuilder()
                            .setType(Sensors.SensorType.LOCATION)
                            .build()
                    )
                }
            }.build()
        }.build()
        builder.addServices(sensorService)

        // 2. Video Service (Channel 2)
        val videoService = Control.Service.newBuilder().apply {
            id = CHANNEL_VIDEO
            mediaSinkService = Control.Service.MediaSinkService.newBuilder().apply {
                availableType = Media.MediaCodecType.MEDIA_CODEC_VIDEO_H264_BP
                audioType = Media.AudioStreamType.NONE
                availableWhileInCall = true
                addVideoConfigs(
                    Control.Service.MediaSinkService.VideoConfiguration.newBuilder().apply {
                        codecResolution = Control.Service.MediaSinkService.VideoConfiguration.VideoCodecResolutionType._1280x720
                        frameRate = Control.Service.MediaSinkService.VideoConfiguration.VideoFrameRateType._60
                        setDensity(densityDpi)
                        setPixelAspectRatioE4(10000)
                        setMarginWidth(marginWidth)
                        setMarginHeight(marginHeight)
                        setVideoCodecType(Media.MediaCodecType.MEDIA_CODEC_VIDEO_H264_BP)
                    }.build()
                )
            }.build()
        }.build()
        builder.addServices(videoService)

        // 3. Touchscreen Input Service (Channel 3)
        val inputService = Control.Service.newBuilder().apply {
            id = CHANNEL_INPUT
            inputSourceService = Control.Service.InputSourceService.newBuilder().apply {
                touchscreen = Control.Service.InputSourceService.TouchConfig.newBuilder().apply {
                    setWidth(width)
                    setHeight(height)
                }.build()
                addAllKeycodesSupported(SUPPORTED_KEYCODES)
            }.build()
        }.build()
        builder.addServices(inputService)

        // 4. System Sounds Audio Service (Channel 5) - Required to maintain link
        val systemAudioService = Control.Service.newBuilder().apply {
            id = CHANNEL_AUDIO_SYSTEM
            mediaSinkService = Control.Service.MediaSinkService.newBuilder().apply {
                availableType = Media.MediaCodecType.MEDIA_CODEC_AUDIO_PCM
                audioType = Media.AudioStreamType.SYSTEM
                addAudioConfigs(
                    Media.AudioConfiguration.newBuilder().apply {
                        sampleRate = 16000
                        numberOfBits = 16
                        numberOfChannels = 1
                    }.build()
                )
            }.build()
        }.build()
        builder.addServices(systemAudioService)

        // 5. Speech / Voice Guidance Audio Service (Channel 4) - 16kHz Mono PCM
        val speechAudioService = Control.Service.newBuilder().apply {
            id = CHANNEL_AUDIO_SPEECH
            mediaSinkService = Control.Service.MediaSinkService.newBuilder().apply {
                availableType = Media.MediaCodecType.MEDIA_CODEC_AUDIO_PCM
                audioType = Media.AudioStreamType.SPEECH
                addAudioConfigs(
                    Media.AudioConfiguration.newBuilder().apply {
                        sampleRate = 16000
                        numberOfBits = 16
                        numberOfChannels = 1
                    }.build()
                )
            }.build()
        }.build()
        builder.addServices(speechAudioService)

        // 6. Media Audio Service (Channel 6) - 48kHz Stereo PCM
        val mediaAudioService = Control.Service.newBuilder().apply {
            id = CHANNEL_AUDIO_MEDIA
            mediaSinkService = Control.Service.MediaSinkService.newBuilder().apply {
                availableType = Media.MediaCodecType.MEDIA_CODEC_AUDIO_PCM
                audioType = Media.AudioStreamType.MEDIA
                addAudioConfigs(
                    Media.AudioConfiguration.newBuilder().apply {
                        sampleRate = 48000
                        numberOfBits = 16
                        numberOfChannels = 2
                    }.build()
                )
            }.build()
        }.build()
        builder.addServices(mediaAudioService)

        if (microphone) {
            val pcm = Media.AudioConfiguration.newBuilder().setSampleRate(16000)
                .setNumberOfBits(16).setNumberOfChannels(1)
            val source = Control.Service.MediaSourceService.newBuilder()
                .setType(Media.MediaCodecType.MEDIA_CODEC_AUDIO_PCM).setAudioConfig(pcm)
            builder.addServices(Control.Service.newBuilder().setId(CHANNEL_MIC).setMediaSourceService(source))
        }
        return builder.build()
    }
}
