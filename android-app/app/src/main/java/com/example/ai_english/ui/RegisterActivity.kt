package com.example.ai_english.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ai_english.databinding.ActivityRegisterBinding
import com.example.ai_english.model.RegisterReq
import com.example.ai_english.net.ApiClient
import com.example.ai_english.util.TokenStore
import kotlinx.coroutines.launch

/**
 * 注册页。
 * 客户端只做"明显不合规"的前置校验（长度、两次输入一致），
 * 用户名是否重复仍由服务端判断 —— 客户端查重不可靠。
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var b: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.tvBackLogin.setOnClickListener { finish() }
        b.btnRegister.setOnClickListener { register() }
    }

    private fun register() {
        val username = b.etUsername.text?.toString()?.trim().orEmpty()
        val password = b.etPassword.text?.toString().orEmpty()
        val confirm = b.etConfirm.text?.toString().orEmpty()

        b.layoutUsername.error = null
        b.layoutPassword.error = null
        b.layoutConfirm.error = null

        if (username.length !in 3..20) {
            b.layoutUsername.error = "用户名需要 3-20 位"
            return
        }
        if (password.length !in 6..32) {
            b.layoutPassword.error = "密码需要 6-32 位"
            return
        }
        if (password != confirm) {
            b.layoutConfirm.error = "两次输入的密码不一致"
            return
        }

        b.btnRegister.isEnabled = false
        b.progress.visibility = View.VISIBLE

        lifecycleScope.launch {
            val resp = ApiClient.call(this@RegisterActivity) {
                ApiClient.api.register(RegisterReq(username, password, username))
            }
            b.progress.visibility = View.GONE
            b.btnRegister.isEnabled = true
            if (resp == null) return@launch

            TokenStore.token = resp.token
            TokenStore.nickname = resp.user?.nickname ?: username
            ApiClient.toast(this@RegisterActivity, "注册成功，开始学习吧")

            val intent = Intent(this@RegisterActivity, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}
