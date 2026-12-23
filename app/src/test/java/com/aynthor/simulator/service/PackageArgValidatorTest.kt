package com.aynthor.simulator.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageArgValidatorTest {

    @Test
    fun validPackageNames_areAccepted() {
        assertTrue(VirtualDisplayUserService.isValidPackageName("com.droids.app"))
        assertTrue(VirtualDisplayUserService.isValidPackageName("io.github.azahar_emu.azahar"))
        assertTrue(VirtualDisplayUserService.isValidPackageName("org.citra.citra_emu"))
        assertTrue(VirtualDisplayUserService.isValidPackageName("com.example.app2"))
    }

    @Test
    fun invalidPackageNames_areRejected() {
        assertFalse(VirtualDisplayUserService.isValidPackageName(""))
        assertFalse(VirtualDisplayUserService.isValidPackageName("-f"))
        assertFalse(VirtualDisplayUserService.isValidPackageName("singleword"))
        assertFalse(VirtualDisplayUserService.isValidPackageName("com.example;id"))
        assertFalse(VirtualDisplayUserService.isValidPackageName("com.example app"))
        assertFalse(VirtualDisplayUserService.isValidPackageName("com..example"))
        assertFalse(VirtualDisplayUserService.isValidPackageName("1com.example"))
    }

    @Test
    fun validActivityNames_areAccepted() {
        assertTrue(VirtualDisplayUserService.isValidActivityName(".MainActivity"))
        assertTrue(VirtualDisplayUserService.isValidActivityName("com.aynthor.simulator.MainActivity"))
        assertTrue(VirtualDisplayUserService.isValidActivityName("com.example.Outer\$InnerActivity"))
    }

    @Test
    fun invalidActivityNames_areRejected() {
        assertFalse(VirtualDisplayUserService.isValidActivityName(""))
        assertFalse(VirtualDisplayUserService.isValidActivityName("--flag"))
        assertFalse(VirtualDisplayUserService.isValidActivityName("com.example.Main;rm"))
        assertFalse(VirtualDisplayUserService.isValidActivityName("com.example.Main Activity"))
        assertFalse(VirtualDisplayUserService.isValidActivityName("com/example/Main"))
    }
}
