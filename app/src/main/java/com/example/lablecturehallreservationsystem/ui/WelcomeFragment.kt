package com.example.lablecturehallreservationsystem.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.lablecturehallreservationsystem.R
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.FragmentWelcomeBinding

/**
 * Entry screen displaying app title, core capabilities, and navigation to Log In or Register.
 */
class WelcomeFragment : Fragment() {

    private var _binding: FragmentWelcomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWelcomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sessionManager = SessionManager(requireContext())
        if (sessionManager.isLoggedIn) {
            findNavController().navigate(R.id.action_welcome_to_dashboard)
            return
        }

        binding.btnWelcomeLogin.setOnClickListener {
            findNavController().navigate(R.id.action_welcome_to_login)
        }

        binding.btnWelcomeRegister.setOnClickListener {
            findNavController().navigate(R.id.action_welcome_to_register)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
