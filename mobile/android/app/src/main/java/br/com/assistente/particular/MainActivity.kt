package br.com.assistente.particular

import android.app.Activity
import android.os.Bundle
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private lateinit var endereco: EditText
    private lateinit var token: EditText
    private lateinit var resultado: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(32, 48, 32, 32)

        val titulo = TextView(this)
        titulo.text = "ASSISTENTE PARTICULAR"
        titulo.textSize = 24f
        layout.addView(titulo)

        endereco = EditText(this)
        endereco.hint = "Endereço do servidor"
        endereco.setText("http://100.96.171.26:8765")
        layout.addView(endereco)

        token = EditText(this)
        token.hint = "Chave de acesso"
        token.inputType = 129
        layout.addView(token)

        val botao = Button(this)
        botao.text = "TESTAR CONEXÃO"
        botao.setOnClickListener { testarServidor() }
        layout.addView(botao)

        resultado = TextView(this)
        resultado.text = "Aguardando conexão..."
        layout.addView(resultado)

        setContentView(layout)
    }

    private fun testarServidor() {
        val base = endereco.text.toString().trim().trimEnd('/')
        val chave = token.text.toString().trim()

        resultado.text = "Conectando..."

        Thread {
            try {
                val conexao = URL("$base/private/status")
                    .openConnection() as HttpURLConnection

                conexao.requestMethod = "GET"
                conexao.connectTimeout = 8000
                conexao.readTimeout = 8000
                conexao.setRequestProperty(
                    "Authorization",
                    "Bearer $chave"
                )

                val codigo = conexao.responseCode
                conexao.disconnect()

                runOnUiThread {
                    resultado.text = if (codigo == 200) {
                        "NÚCLEO CONECTADO E AUTENTICADO"
                    } else {
                        "Resposta do servidor: HTTP $codigo"
                    }
                }
            } catch (erro: Exception) {
                runOnUiThread {
                    resultado.text = "Falha: ${erro.message}"
                }
            }
        }.start()
    }
}
