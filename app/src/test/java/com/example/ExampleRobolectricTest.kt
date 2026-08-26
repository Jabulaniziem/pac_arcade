package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.PacGameEngine
import com.example.model.Difficulty
import com.example.model.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun readStringFromContext() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Pac Arcade", appName)
  }

  @Test
  fun testGameEngineInitialization() {
    val engine = PacGameEngine(Difficulty.NORMAL)
    assertEquals(Difficulty.NORMAL, engine.difficulty)
    assertEquals(3, engine.lives)
    assertTrue(engine.totalPellets > 0)
    assertEquals(engine.totalPellets, engine.pelletsLeft)
    assertEquals(4, engine.ghosts.size)
  }

  @Test
  fun testDifficultySettings() {
    val easyEngine = PacGameEngine(Difficulty.EASY)
    assertEquals(4, easyEngine.lives)
    assertEquals(3, easyEngine.ghosts.size)

    val insaneEngine = PacGameEngine(Difficulty.INSANE)
    assertEquals(1, insaneEngine.lives)
    assertEquals(5, insaneEngine.ghosts.size)
  }
}

