package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class BuiltInTokenTest {
    @Test fun builtInTokenIsUsedForEveryone() {
        assertEquals("pk.app.token", MapboxRest.pick("pk.app.token", ""))
        assertEquals("pk.app.token", MapboxRest.pick("pk.app.token", "pk.own.token"))
    }

    @Test fun ownTokenIsUsedWhenNoneIsBuiltIn() {
        assertEquals("pk.own.token", MapboxRest.pick("", " pk.own.token\n"))
        assertEquals("", MapboxRest.pick("", ""))
    }
}
