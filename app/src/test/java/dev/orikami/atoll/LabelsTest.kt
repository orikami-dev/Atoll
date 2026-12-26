package dev.orikami.atoll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LabelsTest {
    @Test fun appUsesActivityLabelWhenReal() {
        assertEquals("Breeze", Labels.app(" Breeze ", "Autre", "dev.orikami.breeze", "dev.orikami.breeze.MainActivity"))
    }

    @Test fun appNeverShowsThePackageOrClassName() {
        assertEquals("Appareils", Labels.app("org.droidtv.devices", "Appareils", "org.droidtv.devices", "org.droidtv.devices.Main"))
        assertEquals("Appareils", Labels.app("org.droidtv.devices.Main", "Appareils", "org.droidtv.devices", "org.droidtv.devices.Main"))
        assertEquals("Devices", Labels.app(null, "org.droidtv.devices", "org.droidtv.devices", "x.Main"))
        assertEquals("Devices", Labels.app("", "  ", "org.droidtv.devices", "x.Main"))
    }

    @Test fun appKeepsRealNamesThatContainADot() {
        assertEquals("france.tv", Labels.app("france.tv", null, "fr.francetv.pluzz", "fr.francetv.pluzz.Main"))
    }

    @Test fun sourceShowsThePortThenTheDeviceName() {
        assertEquals("HDMI 1 · Console de jeux", Labels.source("HDMI 1", "Console de jeux&GAME_CONSOLE"))
        assertEquals("HDMI 4 · Ordinateur", Labels.source("HDMI 4", "Ordinateur&COMPUTER"))
    }

    @Test fun sourceIgnoresNullAndEmptyCustomNames() {
        assertEquals("HDMI 3", Labels.source("HDMI 3", "null"))
        assertEquals("HDMI 2", Labels.source("HDMI 2", null))
        assertEquals("HDMI 2", Labels.source("HDMI 2", "  "))
        assertEquals("HDMI 2", Labels.source("HDMI 2", "hdmi 2"))
    }

    @Test fun sourceFallsBackToTheCustomNameThenToNothing() {
        assertEquals("Console", Labels.source(null, "Console&GAME_CONSOLE"))
        assertNull(Labels.source("null", "null"))
        assertNull(Labels.source(null, null))
    }
}
