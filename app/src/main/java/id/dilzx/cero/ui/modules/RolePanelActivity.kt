package id.dilzx.cero.ui.modules

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.R
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.SecurityGuard
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.UserProfile
import id.dilzx.cero.databinding.ActivityRolePanelBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RolePanelActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRolePanelBinding
    private val availableRoles: List<String> by lazy {
        when (SecurityGuard.currentRole.lowercase()) {
            "owner" -> listOf("member", "vip", "reseller", "admin", "partner", "moderator", "owner")
            "moderator" -> listOf("member", "vip", "reseller", "admin", "partner")
            "partner" -> listOf("member", "vip", "reseller", "admin")
            "admin" -> listOf("member", "vip", "reseller")
            else -> listOf("member", "vip")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRolePanelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivRoleBg)
        BlurHelper.applySurfaceStyle(this, binding.roleHeaderBlur, binding.roleBlurRoot, 20f)
        BlurHelper.applySurfaceStyle(this, binding.cardRoleCreateBlur, binding.roleBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardRoleUsersBlur, binding.roleBlurRoot, 18f)

        binding.btnBackRole.setOnClickListener { finish() }
        binding.tvRoleSubtitle.text = "Role aktif Anda: ${SecurityGuard.currentRole.uppercase()}"
        binding.spRoleLevel.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, availableRoles)

        binding.btnRoleCreate.setOnClickListener { createUser() }
        binding.btnRefreshUsers.setOnClickListener { loadUsers() }

        loadUsers()
    }

    private fun createUser() {
        val u = binding.etRoleUser.text.toString().trim()
        val p = binding.etRolePass.text.toString()
        val role = binding.spRoleLevel.selectedItem?.toString() ?: "member"
        val exp = binding.etRoleExp.text.toString().trim().ifBlank { "2028-12-31" }

        if (u.length < 3 || p.length < 4) {
            Toast.makeText(this, "Username (min 3) & Password (min 4) wajib valid.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.adminCreateUser(mapOf("username" to u, "password" to p, "role" to role, "expired_date" to exp))
                withContext(Dispatchers.Main) {
                    if (res.ok) {
                        binding.etRoleUser.setText("")
                        binding.etRolePass.setText("")
                        Toast.makeText(this@RolePanelActivity, "Akun @$u ($role) berhasil dibuat.", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    } else {
                        Toast.makeText(this@RolePanelActivity, res.error ?: "Gagal membuat akun.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(this@RolePanelActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun loadUsers() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.adminListUsers()
                withContext(Dispatchers.Main) { renderUsers(res.data) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RolePanelActivity, "Gagal memuat daftar user: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun renderUsers(users: List<UserProfile>) {
        binding.llRoleUsersList.removeAllViews()
        for (user in users) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_neo_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.bottomMargin = 14
                layoutParams = lp
            }
            val info = TextView(this).apply {
                val onlineTag = if (user.isOnline) "ONLINE" else "OFFLINE"
                text = "@${user.username} • ${user.role.uppercase()}\nExp: ${user.expiredDate} • $onlineTag"
                setTextColor(ContextCompat.getColor(this@RolePanelActivity, R.color.cero_text_primary))
                textSize = 12f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnDel = Button(this).apply {
                text = "Hapus"
                isAllCaps = false
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@RolePanelActivity, R.color.cero_danger_red))
                setBackgroundResource(R.drawable.bg_input_formal)
                setOnClickListener { confirmDelete(user) }
            }
            row.addView(info)
            if (SecurityGuard.currentRole.lowercase() in listOf("owner", "admin", "moderator")) {
                row.addView(btnDel)
            }
            binding.llRoleUsersList.addView(row)
        }
    }

    private fun confirmDelete(user: UserProfile) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Akun")
            .setMessage("Hapus akun @${user.username} (${user.role})?")
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val res = ApiClient.cero.adminDeleteUser(user.id)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@RolePanelActivity, if (res.ok) "Akun dihapus." else (res.error ?: "Gagal."), Toast.LENGTH_SHORT).show()
                            loadUsers()
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { Toast.makeText(this@RolePanelActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
