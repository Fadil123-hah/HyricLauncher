package id.dilzx.cero.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.R
import id.dilzx.cero.core.*
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.SocketManager
import id.dilzx.cero.databinding.FragmentProfileBinding
import id.dilzx.cero.ui.auth.LoginActivity
import id.dilzx.cero.ui.main.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = ThemeManager.saveCustomWallpaper(requireContext(), uri)
            if (saved) {
                (requireActivity() as MainActivity).applyVisualTheme()
                Toast.makeText(requireContext(), "Background custom diterapkan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val mainAct = requireActivity() as MainActivity
        refreshSurfaceBlur()

        binding.tvProfileUsername.text = "@${SecurityGuard.currentUsername} (username permanen • ${SecurityGuard.currentRole.uppercase()})"
        binding.etEditDisplayName.setText(SecurityGuard.currentDisplayName)
        binding.swFpsHud.isChecked = ThemeManager.isFpsHudEnabled(requireContext())

        loadLatestProfile()

        binding.btnSaveProfile.setOnClickListener { saveProfile() }

        binding.btnModeGlass.setOnClickListener {
            ThemeManager.setThemeMode(requireContext(), ThemeManager.MODE_GLASS)
            mainAct.applyVisualTheme()
            refreshSurfaceBlur()
            Toast.makeText(requireContext(), "Mode Glass (Real Blur) aktif.", Toast.LENGTH_SHORT).show()
        }

        binding.btnModeNeo.setOnClickListener {
            ThemeManager.setThemeMode(requireContext(), ThemeManager.MODE_NEO)
            mainAct.applyVisualTheme()
            refreshSurfaceBlur()
            Toast.makeText(requireContext(), "Mode Neo (Solid Formal) aktif.", Toast.LENGTH_SHORT).show()
        }

        binding.btnBgCeroGray.setOnClickListener {
            ThemeManager.setWallpaperPreset(requireContext(), ThemeManager.BG_CERO_GRAY)
            mainAct.applyVisualTheme()
        }

        binding.btnBgCeroCyber.setOnClickListener {
            ThemeManager.setWallpaperPreset(requireContext(), ThemeManager.BG_CERO_CYBER)
            mainAct.applyVisualTheme()
        }

        binding.btnBgGraphite.setOnClickListener {
            ThemeManager.setWallpaperPreset(requireContext(), ThemeManager.BG_FORMAL_GRAPHITE)
            mainAct.applyVisualTheme()
        }

        binding.btnBgGallery.setOnClickListener {
            pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        binding.swFpsHud.setOnCheckedChangeListener { _, checked ->
            ThemeManager.setFpsHudEnabled(requireContext(), checked)
            mainAct.applyVisualTheme()
        }

        binding.btnLogout.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                try { ApiClient.cero.logout() } catch (_: Exception) {}
                withContext(Dispatchers.Main) {
                    SocketManager.disconnect()
                    SecurityGuard.clearSession()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    requireActivity().finishAffinity()
                }
            }
        }
    }

    private fun refreshSurfaceBlur() {
        val mainAct = requireActivity() as MainActivity
        BlurHelper.applySurfaceStyle(mainAct, binding.cardProfileBlur, mainAct.getBlurRoot(), 18f)
        BlurHelper.applySurfaceStyle(mainAct, binding.cardThemeBlur, mainAct.getBlurRoot(), 18f)
        val isGlass = ThemeManager.isGlassMode(requireContext())
        binding.btnModeGlass.setBackgroundResource(if (isGlass) R.drawable.bg_btn_primary else R.drawable.bg_neo_card)
        binding.btnModeNeo.setBackgroundResource(if (!isGlass) R.drawable.bg_btn_primary else R.drawable.bg_neo_card)
        binding.btnModeGlass.setTextColor(requireContext().getColor(if (isGlass) R.color.cero_accent_contrast else R.color.cero_text_primary))
        binding.btnModeNeo.setTextColor(requireContext().getColor(if (!isGlass) R.color.cero_accent_contrast else R.color.cero_text_primary))
    }

    private fun loadLatestProfile() {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.me()
                val u = resp.user ?: return@launch
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    SecurityGuard.currentDisplayName = u.displayName
                    binding.etEditDisplayName.setText(u.displayName)
                    binding.etEditBio.setText(u.bio)
                }
            } catch (_: Exception) {}
        }
    }

    private fun saveProfile() {
        val displayName = binding.etEditDisplayName.text.toString().trim()
        val bio = binding.etEditBio.text.toString().trim()
        if (displayName.isEmpty()) {
            Toast.makeText(requireContext(), "Nama tampilan tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.updateProfile(mapOf("display_name" to displayName, "bio" to bio))
                withContext(Dispatchers.Main) {
                    if (resp.ok && resp.user != null) {
                        SecurityGuard.currentDisplayName = resp.user.displayName
                        Toast.makeText(requireContext(), "Profil berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), resp.error ?: "Gagal memperbarui profil.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
