package cat.rellotgeparlant.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceVolumeTest {
    @Test fun fullIsMax() = assertEquals(7, VoiceVolume.indexFor(100, 7))
    @Test fun halfRounds() = assertEquals(4, VoiceVolume.indexFor(50, 7))
    @Test fun lowestIsNeverSilent() = assertEquals(1, VoiceVolume.indexFor(10, 7))
    @Test fun finerScale() = assertEquals(2, VoiceVolume.indexFor(10, 15))
    @Test fun noRange() = assertEquals(0, VoiceVolume.indexFor(100, 0))

    @Test fun percentOfMax() = assertEquals(100, VoiceVolume.percentFor(7, 7))
    @Test fun percentRounds() = assertEquals(14, VoiceVolume.percentFor(1, 7))
    @Test fun percentClampedToSliderRange() {
        assertEquals(10, VoiceVolume.percentFor(0, 7))
        assertEquals(100, VoiceVolume.percentFor(9, 7))
        assertEquals(100, VoiceVolume.percentFor(0, 0))
    }
}
