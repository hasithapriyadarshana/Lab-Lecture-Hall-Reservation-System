package com.example.lablecturehallreservationsystem.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.data.AuthResult
import com.example.lablecturehallreservationsystem.data.ReservationRepository
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.FragmentLoginBinding
import com.example.lablecturehallreservationsystem.validation.AuthValidator

/**
 * Authenticates users against SQLite using User ID and Password, with validation and Forgot Password support.
 */
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ReservationRepository
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ReservationRepository(requireContext())
        sessionManager = SessionManager(requireContext())

        binding.btnSignIn.setOnClickListener { attemptLogin() }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        binding.btnForgotPassword.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_forgot_password)
        }

        binding.btnGoToRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }

        binding.chipDemoStudent.setOnClickListener { fillDemoCredentials("STU202401", "pass123") }
        binding.chipDemoLecturer.setOnClickListener { fillDemoCredentials("LEC1001", "teach123") }
        binding.chipDemoCoordinator.setOnClickListener { fillDemoCredentials("ADM001", "admin123") }
    }

    private fun fillDemoCredentials(userId: String, password: String) {
        binding.tilUserId.error = null
        binding.tilPassword.error = null
        binding.tvLoginError.isVisible = false
        binding.etUserId.setText(userId)
        binding.etPassword.setText(password)
    }

    private fun attemptLogin() {
        val rawUserId = binding.etUserId.text?.toString().orEmpty()
        val rawPassword = binding.etPassword.text?.toString().orEmpty()

        binding.tilUserId.error = null
        binding.tilPassword.error = null
        binding.tvLoginError.isVisible = false

        val userIdCheck = AuthValidator.validateUserId(rawUserId)
        if (!userIdCheck.isValid) {
            binding.tilUserId.error = userIdCheck.errorMessage
            binding.etUserId.requestFocus()
            return
        }

        val passwordCheck = AuthValidator.validatePassword(rawPassword)
        if (!passwordCheck.isValid) {
            binding.tilPassword.error = passwordCheck.errorMessage
            binding.etPassword.requestFocus()
            return
        }

        when (val result = repository.authenticate(rawUserId, rawPassword)) {
            is AuthResult.Success -> {
                sessionManager.currentUserId = result.user.userId
                findNavController().navigate(R.id.action_login_to_dashboard)
            }
            is AuthResult.Failure -> {
                binding.tvLoginError.text = result.message
                binding.tvLoginError.isVisible = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
