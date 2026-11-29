package org.piepmeyer.gauguin.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.koin.android.ext.android.inject
import org.piepmeyer.gauguin.R
import org.piepmeyer.gauguin.databinding.ActivityAboutBinding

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

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.root,
        ) { v, insets ->
            val innerPadding =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                        or WindowInsetsCompat.Type.displayCutout(),
                )
            v.setPadding(
                innerPadding.left,
                innerPadding.top,
                innerPadding.right,
                innerPadding.bottom,
            )

            WindowInsetsCompat.CONSUMED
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
