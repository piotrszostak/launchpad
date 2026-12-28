package app.olauncher.data

import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppListStateTest {
    private val mail = app("mail")
    private val bank = app("bank")

    @Test
    fun `nothing to show before the apps load, even when the private space is known`() {
        assertNull(AppListState().rows(showPrivateSpace = true))
        assertNull(AppListState().with(PrivateSpace(false, listOf(bank))).rows(true))
    }

    @Test
    fun `without a private space there are only apps`() {
        assertEquals(listOf(mail), AppListState().with(listOf(mail)).rows(true))
    }

    @Test
    fun `an unlocked private space comes last under its header`() {
        val state = AppListState(listOf(mail), PrivateSpace(false, listOf(bank)))
        val header = AppModel.PrivateSpaceHeader(isLocked = false)
        assertEquals(listOf(mail, header, bank), state.rows(true))
    }

    @Test
    fun `a locked private space shows only its header`() {
        val state = AppListState(listOf(mail), PrivateSpace(true, listOf(bank)))
        assertEquals(listOf(mail, AppModel.PrivateSpaceHeader(isLocked = true)), state.rows(true))
    }

    @Test
    fun `pickers leave the private space out`() {
        val state = AppListState(listOf(mail), PrivateSpace(false, listOf(bank)))
        assertEquals(listOf(mail), state.rows(showPrivateSpace = false))
    }

    @Test
    fun `a reload with the same apps counts as a change`() {
        val state = AppListState(listOf(mail))
        assertNotEquals(state, state.with(listOf(mail)))
    }

    private fun app(name: String) =
        AppModel.App(name, null, name, null, false, Process.myUserHandle())
}
