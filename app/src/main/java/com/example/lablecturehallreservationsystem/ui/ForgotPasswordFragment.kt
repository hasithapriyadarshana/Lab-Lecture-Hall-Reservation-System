package com.example.lablecturehallreservationsystem.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.lablecturehallreservationsystem.data.AuthResult
import com.example.lablecturehallreservationsystem.data.ReservationRepository
import com.example.lablecturehallreservationsystem.databinding.FragmentForgotPasswordBinding
import com.example.lablecturehallreservationsystem.validation.AuthValidator
import com.google.android.material.snackbar.Snackbar

/**
 * Verifies User ID and registered email to reset the account password in SQLite.
 */
class ForgotPasswordFragment : Fragment() {

    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ReservationRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ReservationRepository(requireContext())
        binding.btnResetPassword.setOnClickListener { attemptReset() }
    }

    private fun attemptReset() {
        val userId = binding.etForgotUserId.text?.toString().orEmpty()
        val email = binding.etForgotEmail.text?.toString().orEmpty()
        val newPassword = binding.etForgotNewPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etForgotConfirmPassword.text?.toString().orEmpty()

        binding.tilForgotUserId.error = null
        binding.tilForgotEmail.error = null
        binding.tilForgotNewPassword.error = null
        binding.tilForgotConfirmPassword.error = null
        binding.tvForgotError.isVisible = false

        val idCheck = AuthValidator.validateUserId(userId)
        if (!idCheck.isValid) {
            binding.tilForgotUserId.error = idCheck.errorMessage
            return
        }
        val emailCheck = AuthValidator.validateEmail(email)
        if (!emailCheck.isValid) {
            binding.tilForgotEmail.error = emailCheck.errorMessage
            return
        }
        val passCheck = AuthValidator.validatePassword(newPassword)
        if (!passCheck.isValid) {
            binding.tilForgotNewPassword.error = passCheck.errorMessage
            return
        }
        val confirmCheck = AuthValidator.validatePasswordConfirmation(newPassword, confirmPassword)
        if (!confirmCheck.isValid) {
            binding.tilForgotConfirmPassword.error = confirmCheck.errorMessage
            return
        }

        when (val result = repository.resetPassword(userId, email, newPassword)) {
            is AuthResult.Success -> {
                Snackbar.make(
                    binding.root,
                    "Password updated for ${result.user.userId}. You can now sign in.",
                    Snackbar.LENGTH_LONG
                ).show()
                findNavController().navigateUp()
            }
            is AuthResult.Failure -> {
                binding.tvForgotError.text = result.message
                binding.tvForgotError.isVisible = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
