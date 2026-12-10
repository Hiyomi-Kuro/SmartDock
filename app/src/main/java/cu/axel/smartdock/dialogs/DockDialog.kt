package cu.axel.smartdock.dialogs

import android.content.Context
import android.view.ViewGroup
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import cu.axel.smartdock.R
import cu.axel.smartdock.glass.GlassRole
import cu.axel.smartdock.glass.GlassStyle
import cu.axel.smartdock.glass.GlassSurfaceDrawable
import cu.axel.smartdock.glass.GlassWindowBlurController
import cu.axel.smartdock.utils.ColorUtils

class DockDialog(context: Context, val asOverlay: Boolean = false) : MaterialAlertDialogBuilder(
    context,
    if (asOverlay) R.style.AppTheme_Dock_Dialog else R.style.MaterialAlertDialog_Material3
) {

    override fun show(): AlertDialog? {
        val dialog = create()
        if (asOverlay) {
            val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val radiusPx = 24f * context.resources.displayMetrics.density
            val background = GlassSurfaceDrawable(
                context, GlassStyle.POPUP, radiusPx, GlassRole.SURFACE
            )
            background.updateFromPreferences(sharedPreferences)
            val colors = ColorUtils.getMainColors(sharedPreferences, context)
            background.setTintColor(colors[0])
            dialog.window?.setBackgroundDrawable(background)
        }
        // On Android 12+ this is the standard, panel-sized way to get a real
        // backdrop blur. It is a no-op when the system has blur disabled.
        GlassWindowBlurController.applyDialogBlur(context, dialog.window)
        return dialog.also { it.show() }
    }
}
