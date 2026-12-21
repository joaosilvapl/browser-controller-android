package pl.joaosilva.browsercontroller.web

import kotlinx.coroutines.delay

/** One step in an automation script. Add new step types here as the app grows. */
sealed interface ScriptStep {
    data class Navigate(val url: String) : ScriptStep
    data class ScrollDown(val pixels: Int = 600) : ScriptStep
    data class ScrollUp(val pixels: Int = 600) : ScriptStep
    data class ClickText(val text: String) : ScriptStep
    data class ClickSelector(val selector: String) : ScriptStep
    data class Wait(val millis: Long) : ScriptStep
}

/** Runs [steps] in order against [controller]. Cancellation stops the run. */
suspend fun runScript(
    controller: BrowserController,
    steps: List<ScriptStep>,
    onLog: (String) -> Unit
) {
    onLog("Script started (${steps.size} steps)")
    steps.forEachIndexed { index, step ->
        onLog("Step ${index + 1}: $step")
        when (step) {
            is ScriptStep.Navigate -> controller.load(step.url)
            is ScriptStep.ScrollDown -> controller.scrollDown(step.pixels)
            is ScriptStep.ScrollUp -> controller.scrollUp(step.pixels)
            is ScriptStep.ClickText -> controller.clickByText(step.text)
            is ScriptStep.ClickSelector -> controller.clickBySelector(step.selector)
            is ScriptStep.Wait -> delay(step.millis)
        }
        delay(400) // let the page react between steps
    }
    onLog("Script finished")
}

/** Example script used by the "Run demo script" button. */
val demoScript = listOf(
    ScriptStep.ScrollDown(700),
    ScriptStep.Wait(800),
    ScriptStep.ScrollDown(700),
    ScriptStep.Wait(800),
    ScriptStep.ScrollUp(700),
    ScriptStep.Wait(500)
)
