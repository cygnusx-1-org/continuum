package ru.otus.pandina.tests

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.preference.PreferenceManager
import androidx.test.platform.app.InstrumentationRegistry
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.otus.pandina.screens.MainScreen
import ru.otus.pandina.screens.navigation.NavigationViewLayout
import ru.otus.pandina.screens.navigation.settings.SettingsScreen
import ru.otus.pandina.screens.navigation.settings.ThemeScreen
import ru.otus.pandina.screens.navigation.settings.notification.NotificationScreen
import ru.otus.pandina.utils.OnScreen

class SettingsTest : BaseTest() {

    private val targetContext: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * The file the settings screens on this path actually write to.
     *
     * Deliberately not [SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE], whose name is a trap: that
     * constant is the legacy "ml.docilealligator.infinityforreddit_preferences" file, and only
     * APIKeysPreferenceFragment opts into it. Everything else uses AppModule's @Named("default"),
     * which is PreferenceManager.getDefaultSharedPreferences — "<applicationId>_preferences". Read
     * the wrong one and every assertion here comes back null.
     */
    private fun defaultPreferences(): SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(targetContext)

    /**
     * Every test here changes a real setting that outlives the test process, so each needs to put it
     * back. Without this they leak into each other -- setLightThemeTest asserting a white background
     * only means anything if setDarkThemeTest has not just left the install dark, and a test that
     * fails halfway through would otherwise poison every run after it.
     */
    private fun SharedPreferences.reset(vararg keys: String) {
        edit().apply { keys.forEach { remove(it) } }.commit()
    }

    fun openSettings() {
        run {
            step("Open navigation drawer") {
                MainScreen {
                    navButton {
                        isVisible()
                        click()
                    }
                }
                NavigationViewLayout {
                    navBanner.isVisible()
                    settings.isVisible()
                    nawDrawerRecyclerView {
                        scrollToEnd()
                    }
                }
            }
            step("Open settings") {
                NavigationViewLayout.settings.click()
                SettingsScreen {
                    screenTittle {
                        isVisible()
                        hasText("Settings")
                    }
                }
            }
        }
    }

    @Test
    fun disableNotificationTest() {
        before {
            openSettings()
        }.after {
            defaultPreferences().reset(SharedPreferencesUtils.ENABLE_NOTIFICATION_KEY)
        }.run {
            step("Open notifications screen and disable notifications") {
                SettingsScreen.notification.click()
                NotificationScreen {
                    screenTitle {
                        isVisible()
                        hasText("Notification")
                    }
                    enableNotifications.isVisible()
                    notificationInterval.isVisible()
                    notificationSwitch.click()
                    notificationInterval.doesNotExist()
                    notificationSwitch.click()
                    notificationInterval.isVisible()
                }
            }
        }
    }

    @Test
    fun setDarkThemeTest() {
        before {
            openSettings()
        }.after {
            defaultPreferences().reset(SharedPreferencesUtils.THEME_KEY)
        }.run {
            step("Open Theme screen and set dark theme") {
                SettingsScreen.theme.click()

                ThemeScreen {
                    themeRecycler {
                        // Click on the "Theme" preference item
                        childWith<ThemeScreen.ThemeRecyclerItem> {
                            withDescendant { withText("Theme") }
                        }.click()
                    }
                }

                assertTrue("theme dialog did not open", OnScreen.waitForText("Dark Theme"))
                onView(withText("Dark Theme")).perform(click())

                ThemeScreen {
                    themeRecycler {
                        // Verify the Theme item now shows "Dark Theme" in summary
                        childWith<ThemeScreen.ThemeRecyclerItem> {
                            withDescendant { withText("Theme") }
                        }.summary.hasText("Dark Theme")
                    }
                }
            }
        }
    }

    @Test
    fun setLightThemeTest() {
        before {
            openSettings()
        }.after {
            defaultPreferences().reset(SharedPreferencesUtils.THEME_KEY)
        }.run {
            step("Open Theme screen and set light theme") {
                SettingsScreen.theme.click()

                ThemeScreen {
                    themeRecycler {
                        // Click on the "Theme" preference item
                        childWith<ThemeScreen.ThemeRecyclerItem> {
                            withDescendant { withText("Theme") }
                        }.click()
                    }
                }

                assertTrue("theme dialog did not open", OnScreen.waitForText("Light Theme"))
                onView(withText("Light Theme")).perform(click())

                ThemeScreen {
                    themeRecycler {
                        // Verify the Theme item now shows "Light Theme" in summary
                        childWith<ThemeScreen.ThemeRecyclerItem> {
                            withDescendant { withText("Theme") }
                        }.summary.hasText("Light Theme")
                    }
                    frame.hasBackgroundColor(Color.WHITE)
                }
            }
        }
    }
}
