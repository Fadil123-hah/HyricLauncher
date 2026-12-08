package id.web.dilzx.am.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import com.google.android.material.bottomsheet.BottomSheetDialog
import id.web.dilzx.am.R
import id.web.dilzx.am.databinding.DialogPermissionsBinding

/**
 * Minimal, restrained permission sheet shown on launch only when
 * notification or background battery permissions are still missing.
 */
object PermissionSheetDialog {

    fun show(
        context: Context,
        needsNotification: Boolean,
        needsBatteryExemption: Boolean,
        onAllow: () -> Unit,
        onLater: () -> Unit
    ): BottomSheetDialog {
        val dialog = BottomSheetDialog(context, R.style.Theme_DilzxAM_BottomSheet)
        val binding = DialogPermissionsBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)
        dialog.setCancelable(true)

        binding.rowNotif.visibility = if (needsNotification) View.VISIBLE else View.GONE
        binding.rowBattery.visibility = if (needsBatteryExemption) View.VISIBLE else View.GONE

        binding.btnAllowPermissions.setOnClickListener {
            dialog.dismiss()
            onAllow()
        }
        binding.btnLaterPermissions.setOnClickListener {
            dialog.dismiss()
            onLater()
        }

        dialog.show()
        return dialog
    }
}
