package com.vknxworks.tapoctrl.data

import com.vknxworks.tapoctrl.tapo.TapoException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefusedSignInTest {
    @Test fun onlyARefusalStopsAskingByItself() {
        assertTrue(refusedSignIn(TapoException.WrongAccount()))
        assertTrue(refusedSignIn(TapoException.Locked(1800)))
        assertFalse(refusedSignIn(null))
        assertFalse(refusedSignIn(TapoException.Unreachable(null)))
        assertFalse(refusedSignIn(TapoException.NoAccount()))
        assertFalse(refusedSignIn(TapoException.DeviceError(-1)))
    }
}
