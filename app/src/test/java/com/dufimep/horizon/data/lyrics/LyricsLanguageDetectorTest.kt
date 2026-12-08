package com.dufimep.horizon.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsLanguageDetectorTest {

    @Test
    fun detectsAsianScripts() {
        assertEquals("ja", LyricsLanguageDetector.detect("君のことが好きだよ ずっと"))
        assertEquals("ko", LyricsLanguageDetector.detect("너를 사랑해 오늘도"))
        assertEquals("zh", LyricsLanguageDetector.detect("我真的很喜欢你"))
        assertEquals("ru", LyricsLanguageDetector.detect("Я тебя люблю навсегда"))
        assertEquals("ar", LyricsLanguageDetector.detect("أحبك كثيرا يا حبيبي"))
        assertEquals("th", LyricsLanguageDetector.detect("ฉันรักคุณมากเลย"))
    }

    @Test
    fun detectsIndonesianAndEnglish() {
        assertEquals("id", LyricsLanguageDetector.detect("Aku cinta kamu dan aku tidak ingin pergi"))
        assertEquals("en", LyricsLanguageDetector.detect("I love you and I will never let you go"))
    }

    @Test
    fun leavesAmbiguousTextUnknown() {
        assertNull(LyricsLanguageDetector.detect("la la la"))
        assertNull(LyricsLanguageDetector.detect(""))
    }

    @Test
    fun returnsReadableLabels() {
        assertEquals("Jepang", LyricsLanguageDetector.label("ja"))
        assertEquals("Indonesia", LyricsLanguageDetector.label("id"))
        assertNull(LyricsLanguageDetector.label("xx"))
    }
}
