package dev.orikami.atoll

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test fun partsOfTheDay() {
        assertEquals(Greeting.NIGHT, Greeting.part(0))
        assertEquals(Greeting.NIGHT, Greeting.part(4))
        assertEquals(Greeting.MORNING, Greeting.part(5))
        assertEquals(Greeting.MORNING, Greeting.part(11))
        assertEquals(Greeting.AFTERNOON, Greeting.part(12))
        assertEquals(Greeting.AFTERNOON, Greeting.part(17))
        assertEquals(Greeting.EVENING, Greeting.part(18))
        assertEquals(Greeting.EVENING, Greeting.part(22))
        assertEquals(Greeting.NIGHT, Greeting.part(23))
    }
}
