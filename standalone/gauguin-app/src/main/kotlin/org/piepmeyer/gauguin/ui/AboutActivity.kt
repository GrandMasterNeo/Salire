package org.piepmeyer.gauguin.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.updateLayoutParams
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.koin.android.ext.android.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.databinding.ActivityAboutBinding
import kotlin.math.roundToInt

class AboutActivity : AppCompatActivity() {
    private val activityUtils: ActivityUtils by inject()

    private lateinit var binding: ActivityAboutBinding

    public override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        activityUtils.configureTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        activityUtils.configureMainContainerBackground(binding.root)
        activityUtils.configureRootView(binding.root)

        activityUtils.configureFullscreen(this)

        binding.root.fitSystemInsets()
        binding.root.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            val density = resources.displayMetrics.density
            val frameHeight = artworkHeight((view.width / density).toInt(), (view.height / density).toInt(), 136)
            val height = (frameHeight * density).toInt()
            val art = binding.aboutPicture.drawable
            val width = (height * (art.intrinsicWidth.toFloat() / art.intrinsicHeight)).roundToInt()
            val params = binding.aboutPicture.layoutParams
            if (height > 0 && (height != params.height || width != params.width)) {
                binding.aboutPicture.updateLayoutParams {
                    this.height = height
                    this.width = width
                }
            }
        }

        binding.aboutVersion.text = getString(R.string.about_salire_version, getString(R.string.versionName))
        binding.aboutEthicalPrinciples.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ethical_principles)
                .setMessage(getString(R.string.ethical_principles_heading) + "\n\n" + getString(R.string.ethical_principles_text))
                .setPositiveButton(R.string.about_button_close, null)
                .show()
        }
        binding.aboutLicenses.setOnClickListener { showSalireLicenses() }
        binding.aboutClose.setOnClickListener {
            finishAfterTransition()
        }
    }
}

internal fun Context.showSalireLicenses() {
    val license = resources.openRawResource(R.raw.gpl_v3).bufferedReader().use { it.readText() }
    MaterialAlertDialogBuilder(this)
        .setTitle(R.string.setting_licenses_title)
        .setMessage(getString(R.string.setting_licenses_notice) + "\n\n" + license)
        .setPositiveButton(R.string.about_button_close, null)
        .show()
}
