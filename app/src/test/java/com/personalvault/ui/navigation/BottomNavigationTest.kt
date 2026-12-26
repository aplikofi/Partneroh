package com.personalvault.ui.navigation

import com.personalvault.ui.components.AppModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BottomNavigationTest {

    @Test
    fun bottomNavItems_restoredToOriginalOrder() {
        assertEquals(4, bottomNavItems.size)

        // Left items: Today, Habits
        assertEquals(2, leftNavItems.size)
        assertEquals(Screen.Today, leftNavItems[0].screen)
        assertEquals(Screen.Habits, leftNavItems[1].screen)

        // Right items: Tasks, Statistics
        assertEquals(2, rightNavItems.size)
        assertEquals(Screen.Tasks, rightNavItems[0].screen)
        assertEquals(Screen.Statistics, rightNavItems[1].screen)
    }

    @Test
    fun rupeeVectorIcon_isDefined() {
        val moneyIcon = AppIcons.Money
        assertNotNull(moneyIcon)
        assertEquals("Money", moneyIcon.name)
    }

    @Test
    fun appModule_hasFourModulesInOrder() {
        val modules = AppModule.values()
        assertEquals(4, modules.size)
        assertEquals(AppModule.HABITS, modules[0])
        assertEquals(AppModule.MONEY, modules[1])
        assertEquals(AppModule.ALARMS, modules[2])
        assertEquals(AppModule.POMODORO, modules[3])
    }
}
