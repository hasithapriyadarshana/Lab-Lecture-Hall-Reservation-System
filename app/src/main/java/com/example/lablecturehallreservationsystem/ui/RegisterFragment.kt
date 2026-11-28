package com.example.lablecturehallreservationsystem.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.data.AuthResult
import com.example.lablecturehallreservationsystem.data.ReservationRepository
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.FragmentRegisterBinding
import com.example.lablecturehallreservationsystem.model.UserRole
import com.example.lablecturehallreservationsystem.validation.AuthValidator

/**
 * Registers a new user profile in SQLite and navigates directly to the Dashboard.
 */
class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ReservationRepository
    private lateinit var sessionManager: SessionManager
    private var selectedRole: UserRole = UserRole.STUDENT

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ReservationRepository(requireContext())
        sessionManager = SessionManager(requireContext())

        val roles = listOf(UserRole.STUDENT, UserRole.LECTURER, UserRole.COORDINATOR)
        val roleAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            roles.map { it.displayName }
        )
        binding.actvRegRole.setAdapter(roleAdapter)
        binding.actvRegRole.setText(selectedRole.displayName, false)
        binding.actvRegRole.setOnItemClickListener { _, _, position, _ ->
            selectedRole = roles[position]
        }

        binding.btnCreateAccount.setOnClickListener { attemptRegistration() }
    }

    private fun attemptRegistration() {
        val userId = binding.etRegUserId.text?.toString().orEmpty()
        val fullName = binding.etRegFullName.text?.toString().orEmpty()
        val email = binding.etRegEmail.text?.toString().orEmpty()
        val department = binding.etRegDepartment.text?.toString().orEmpty()
        val password = binding.etRegPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etRegConfirmPassword.text?.toString().orEmpty()

        binding.tilRegUserId.error = null
        binding.tilRegFullName.error = null
        binding.tilRegEmail.error = null
        binding.tilRegDepartment.error = null
        binding.tilRegPassword.error = null
        binding.tilRegConfirmPassword.error = null
        binding.tvRegisterError.isVisible = false

        val idCheck = AuthValidator.validateUserId(userId)
        if (!idCheck.isValid) {
            binding.tilRegUserId.error = idCheck.errorMessage
            return
        }
        val nameCheck = AuthValidator.validateFullName(fullName)
        if (!nameCheck.isValid) {
            binding.tilRegFullName.error = nameCheck.errorMessage
            return
        }
        val emailCheck = AuthValidator.validateEmail(email)
        if (!emailCheck.isValid) {
            binding.tilRegEmail.error = emailCheck.errorMessage
            return
        }
        val deptCheck = AuthValidator.validateDepartment(department)
        if (!deptCheck.isValid) {
            binding.tilRegDepartment.error = deptCheck.errorMessage
            return
        }
        val passCheck = AuthValidator.validatePassword(password)
        if (!passCheck.isValid) {
            binding.tilRegPassword.error = passCheck.errorMessage
            return
        }
        val confirmCheck = AuthValidator.validatePasswordConfirmation(password, confirmPassword)
        if (!confirmCheck.isValid) {
            binding.tilRegConfirmPassword.error = confirmCheck.errorMessage
            return
        }

        when (
            val result = repository.registerUser(
                rawUserId = userId,
                rawFullName = fullName,
                rawEmail = email,
                rawDepartment = department,
                role = selectedRole,
                rawPassword = password
            )
        ) {
            is AuthResult.Success -> {
                sessionManager.currentUserId = result.user.userId
                findNavController().navigate(R.id.action_register_to_dashboard)
            }
            is AuthResult.Failure -> {
                binding.tvRegisterError.text = result.message
                binding.tvRegisterError.isVisible = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
