package com.fsm.taskflow

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.fsm.taskflow.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.FirebaseNetworkException

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener {
            val fullName = binding.etFullName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()
            val confirmPassword = binding.etConfirmPassword.text.toString()

            binding.tilFullName.error = null
            binding.tilEmail.error = null
            binding.tilPassword.error = null
            binding.tilConfirmPassword.error = null

            var isValid = true
            if (fullName.isEmpty()) {
                binding.tilFullName.error = "Le nom est requis"
                isValid = false
            }
            if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = "Format d'email invalide"
                isValid = false
            }
            if (password.length < 8) {
                binding.tilPassword.error = "Le mot de passe doit contenir au moins 8 caractères"
                isValid = false
            }
            if (password != confirmPassword) {
                binding.tilConfirmPassword.error = "Les mots de passe ne correspondent pas"
                isValid = false
            }

            if (isValid) {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val user = auth.currentUser
                            val profileUpdates = userProfileChangeRequest {
                                displayName = fullName
                            }
                            user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                                user.sendEmailVerification()
                                Toast.makeText(this, "Compte créé ! Vérifiez votre email.", Toast.LENGTH_LONG).show()
                                startActivity(Intent(this, MainActivity::class.java))
                                finishAffinity()
                            }
                        } else {
                            val errorMsg = when (task.exception) {
                                is FirebaseAuthUserCollisionException -> "Cet email est déjà associé à un compte."
                                is FirebaseAuthWeakPasswordException -> "Le mot de passe est trop faible."
                                is FirebaseNetworkException -> "Erreur de connexion Internet."
                                else -> "Erreur d'inscription : ${task.exception?.localizedMessage}"
                            }
                            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                        }
                    }
            }
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }
    }
}
