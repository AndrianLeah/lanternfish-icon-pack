package io.github.andrianleah.lanternfish.iconpack.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What an error says of itself stays only where Android writes it about code alone. */
class SentencesTest {
    private fun stays(message: String) = assertEquals(message, sentence(message))

    @Test
    fun aNullReferenceSaysWhichMethodOrField() {
        stays("Attempt to invoke virtual method 'java.lang.String com.example.Card.title()' on a null object reference")
        stays("Attempt to invoke interface method 'void java.util.List.add(int, java.lang.Object[])' on a null object reference")
        stays("Attempt to read from field 'int com.example.Card\$Look.width' on a null object reference")
        stays("Attempt to write to field 'long[] com.example.Card.times' on a null object reference")
        stays("Attempt to get length of null array")
        stays("Attempt to read from null array")
    }

    @Test
    fun aNullReferenceInNewerAndroidAlsoSaysWhere() = stays(
        "Attempt to read from field 'int com.example.Card.width' on a null object reference in method 'void com.example.Row.draw(float)'",
    )

    @Test
    fun anIndexSaysWhichAndOfHowMany() {
        stays("Index: 5, Size: 3")
        stays("Index 5 out of bounds for length 3")
        stays("length=3; index=5")
        stays("length=3; index=-1")
        stays("fromIndex: 4 > toIndex: 2")
        stays("toIndex = 9")
    }

    @Test
    fun aClassThatIsAnotherSaysWhichTwo() {
        stays("java.lang.Integer cannot be cast to java.lang.String")
        stays("com.example.Card\$Look cannot be cast to kotlin.jvm.functions.Function0")
        stays("k9 cannot be cast to zn0")
        stays("java.lang.Integer cannot be cast to a")
    }

    @Test
    fun noMemoryLeftSaysHowMuchWasAskedFor() {
        stays("Failed to allocate a 8294412 byte allocation with 2097152 free bytes and 3MB until OOM")
        stays(
            "Failed to allocate a 24 byte allocation with 1048 free bytes and 1048B until OOM, target footprint 201326592, " +
                "growth limit 201326592",
        )
        stays("pthread_create (1040KB stack) failed: Try again")
    }

    @Test
    fun whatKotlinSaysOfItsOwnNamesStays() {
        stays("lateinit property player has not been initialized")
        stays("Parameter specified as non-null is null: method com.example.Card.show, parameter title")
    }

    @Test
    fun aMissingMethodSaysWhichWithoutTheFolderItLookedIn() = assertEquals("No virtual method show(I)V in class Lcom/example/Card; or its super classes", sentence(
            "No virtual method show(I)V in class Lcom/example/Card; or its super classes (declaration of 'com.example.Card' " +
                "appears in /data/app/~~aGVsbG8=/io.example-d29ybGQ=/base.apk!classes2.dex)",
        ))

    @Test
    fun whateverMayHoldAnAppsNameAPackageOrAnAddressGoes() {
        val anybodys = listOf(
            "com.netflix.ninja",
            "Package com.netflix.ninja not found",
            "Application package com.netflix.ninja not found",
            "ComponentInfo{com.netflix.ninja/com.netflix.ninja.MainActivity}",
            "Unable to find explicit activity class {com.netflix.ninja/com.netflix.ninja.MainActivity}; have you declared this activity in your AndroidManifest.xml?",
            "No Activity found to handle Intent { act=android.settings.MANAGE_UNKNOWN_APP_SOURCES dat=package:com.netflix.ninja }",
            "Permission Denial: starting Intent { act=android.intent.action.MAIN cmp=com.netflix.ninja/.MainActivity } from ProcessRecord{2f1 3045:u0a81} requires null",
            "Drawable com.netflix.ninja:drawable/banner with resource ID #0x7f020003",
            "Resource ID #0x7f020003 type #0x1 is not valid",
            "Key \"com.netflix.ninja\" was already used. If you are using LazyColumn/Row please make sure you provide a unique key for each item.",
            "Invalid icon name: netflix for Netflix",
            "netflix is not in packages.json",
            "A request names 1 to 10 apps, not 0",
            "“Meteor shower, all night” is not a number",
            "「流星群」は見つかりません",
            "For input string: \"1.234\"",
            "Unable to resolve host \"api.github.com\": No address associated with hostname",
            "/data/user/0/io.example/cache/updates/pack.apk: open failed: ENOENT (No such file or directory)",
            "java.lang.IllegalArgumentException: com.netflix.ninja",
            "maya@example.com",
            "",
        )
        anybodys.forEach { assertNull(it, sentence(it)) }
        assertNull(sentence(null))
    }

    @Test
    fun oneThatBeginsAsItMayAndGoesOnGoes() {
        assertNull(sentence("Index: 5, Size: 3 in Netflix, Plex"))
        assertNull(sentence("Attempt to get length of null array\nNetflix, Plex"))
        assertNull(sentence("Netflix, Plex: Index: 5, Size: 3"))
        assertNull(sentence("Attempt to invoke virtual method 'netflix plex' on a null object reference"))
        assertNull(sentence("lateinit property on an empty beach has not been initialized"))
        assertNull(sentence("beach cannot be cast to rain"))
        assertNull(sentence("k9 cannot be cast to Kai"))
        assertNull(sentence("Index: 123456789012, Size: 3"))
    }
}
