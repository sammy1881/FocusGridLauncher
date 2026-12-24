package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class OnboardingStateTest {
    @Test fun `skip and choose finish onboarding`() {
        assertEquals(OnboardingState.Done, OnboardingState.skip())
        assertEquals(OnboardingState.Done, OnboardingState.choose("LIST"))
        assertEquals(OnboardingState.ChoosingLayout(), OnboardingState.choose(""))
    }
}
