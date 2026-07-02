package vcmsa.projects.wilproject

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ForgotPassword : AppCompatActivity() {
    private lateinit var etNewPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnResetPassword: Button
    private lateinit var btnBack: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var tvSuccessMessage: TextView
    private lateinit var database: EddieDatabase
    private lateinit var userDao: UserDao

    // This would typically come from the previous activity (email verification)
    private var userEmail: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_forgot_password)

        // Get user email from intent (from previous verification step)
        userEmail = intent.getStringExtra("USER_EMAIL")

        // Initialize database
        database = EddieDatabase.getDatabase(applicationContext)
        userDao = database.userDao()

        initializeViews()
        setupClickListeners()
        setupPasswordValidation()

        // Handle edge-to-edge display
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun initializeViews() {
        etNewPassword = findViewById(R.id.etNewPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnResetPassword = findViewById(R.id.btnResetPassword)
        btnBack = findViewById(R.id.btnBack)
        progressBar = findViewById(R.id.progressBar)
        tvSuccessMessage = findViewById(R.id.tvSuccessMessage)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            onBackPressed()
        }

        btnResetPassword.setOnClickListener {
            handlePasswordReset()
        }
    }

    private fun setupPasswordValidation() {
        val passwordTextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validatePasswords()
            }
        }

        etNewPassword.addTextChangedListener(passwordTextWatcher)
        etConfirmPassword.addTextChangedListener(passwordTextWatcher)
    }

    private fun validatePasswords() {
        val newPassword = etNewPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        // Check if passwords match and are not empty
        val doPasswordsMatch = newPassword == confirmPassword && newPassword.isNotEmpty()

        // Update button state
        btnResetPassword.isEnabled = doPasswordsMatch
        btnResetPassword.alpha = if (btnResetPassword.isEnabled) 1.0f else 0.5f

        // Show/hide error messages
        if (confirmPassword.isNotEmpty() && !doPasswordsMatch) {
            etConfirmPassword.error = "Passwords do not match"
        } else {
            etConfirmPassword.error = null
        }
    }

    private fun handlePasswordReset() {
        val newPassword = etNewPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        // Final validation
        if (newPassword.isEmpty()) {
            showError("Please enter a new password")
            return
        }

        if (newPassword != confirmPassword) {
            showError("Passwords do not match")
            return
        }

        // Show loading state
        setLoadingState(true)

        lifecycleScope.launch {
            // Simulate API call delay
            delay(1500L)

            // Update password in database
            val success = updatePasswordInDatabase(newPassword)

            // Hide loading state
            setLoadingState(false)

            if (success) {
                showSuccessMessage()
                // Navigate to login after delay
                Handler(Looper.getMainLooper()).postDelayed({
                    navigateToLogin()
                }, 3000)
            } else {
                showError("Failed to reset password. Please try again.")
            }
        }
    }

    private suspend fun updatePasswordInDatabase(newPassword: String): Boolean {
        return try {
            userEmail?.let { email ->
                val user = userDao.getUserByEmail(email)
                user?.let {
                    // Update the user's password
                    val updatedUser = it.copy(password = newPassword)
                    userDao.updateUser(updatedUser)
                    true
                } ?: false
            } ?: false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun setLoadingState(isLoading: Boolean) {
        btnResetPassword.isEnabled = !isLoading
        progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
        btnResetPassword.text = if (isLoading) "Resetting..." else "Reset Password"

        // Disable form fields during loading
        etNewPassword.isEnabled = !isLoading
        etConfirmPassword.isEnabled = !isLoading
    }

    private fun showSuccessMessage() {
        tvSuccessMessage.visibility = android.view.View.VISIBLE
        // Hide form when success is shown
        findViewById<LinearLayout>(R.id.formSection).visibility = android.view.View.GONE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, Login::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        navigateToLogin()
    }
}