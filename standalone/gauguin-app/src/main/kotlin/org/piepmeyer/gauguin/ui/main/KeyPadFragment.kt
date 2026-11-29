package org.piepmeyer.gauguin.ui.main

import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.game.Game
import org.piepmeyer.gauguin.options.GameVariant
import kotlin.math.roundToInt

class KeyPadFragment : Fragment() {
    private val game: Game by inject()
    private val viewModel: MainViewModel by inject()
    private var rendered: Pair<GameVariant, KeyPadLayout>? = null
    private var removeWindowListener: (() -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        LinearLayout(inflater.context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        rendered = null
        val keypad = view as LinearLayout
        val window = requireActivity().findViewById<View>(R.id.mainConstraintLayout)
        window.doOnLayout { renderKeys(keypad, window) }
        val resize = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> renderKeys(keypad, window) }
        window.addOnLayoutChangeListener(resize)
        removeWindowListener = { window.removeOnLayoutChangeListener(resize) }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.gameStateWithGrid.collect { renderKeys(keypad, window) }
                }
                launch {
                    viewModel.fastFinishingModeState.collect {
                        keypad.visibility = if (game.isInFastFinishingMode()) View.INVISIBLE else View.VISIBLE
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        removeWindowListener?.invoke()
        removeWindowListener = null
        rendered = null
        super.onDestroyView()
    }

    private fun renderKeys(keypad: LinearLayout, window: View) {
        if (window.width <= 0 || window.height <= 0) return
        val density = resources.displayMetrics.density
        val variant = game.grid.variant
        val layout = keyPadLayout(
            (window.width / density).roundToInt(), (window.height / density).roundToInt(),
            variant.possibleDigits.size, resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
        val key = variant to layout
        if (key == rendered) return
        rendered = key
        keypad.removeAllViews()

        val visibleDigits = ((variant.possibleDigits.size + layout.columns - 1) / layout.columns) * layout.columns
        val available = variant.options.digitSetting.numbers
        val digits = if (variant.options.digitSetting.zeroOnKeyPadShouldBePlacedAtLast()) {
            available.toMutableList().apply {
                remove(0)
                add(visibleDigits - 1, 0)
            }.take(visibleDigits)
        } else available.filter { it in variant.possibleDigits }
        val gap = (layout.gap * density).roundToInt()
        for ((rowIndex, values) in digits.chunked(layout.columns).withIndex()) {
            val row = LinearLayout(keypad.context).apply { orientation = LinearLayout.HORIZONTAL }
            keypad.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                if (rowIndex > 0) topMargin = gap
            })
            for ((column, digit) in values.withIndex()) {
                val keyView = layoutInflater.inflate(R.layout.view_keypad_button, row, false) as MaterialButton
                val text = variant.options.numeralSystem.displayableString(digit)
                val split = (text.length + 1) / 2
                keyView.text = if (text.length > 4) text.substring(0, split) + "\n" + text.substring(split) else text
                keyView.isEnabled = digit in variant.possibleDigits
                keyView.setOnClickListener { game.enterPossibleNumber(digit) }
                keyView.setOnLongClickListener {
                    game.enterNumber(digit)
                    true
                }
                row.addView(keyView, LinearLayout.LayoutParams(
                    (layout.keyWidth * density).roundToInt(), (layout.keyHeight * density).roundToInt(),
                ).apply { if (column > 0) marginStart = gap })
            }
        }
        keypad.visibility = if (game.isInFastFinishingMode()) View.INVISIBLE else View.VISIBLE
    }
}
