
package br.com.assistente.particular

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.Manifest
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import org.json.JSONObject

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var endereco: EditText
    private lateinit var token: EditText
    private lateinit var resultado: TextView
    private lateinit var falar: Button

    private var voz: TextToSpeech? = null
    private val PERMISSAO_MICROFONE = 200

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        voz = TextToSpeech(this, this)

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

        val conectar = Button(this)
        conectar.text = "TESTAR CONEXÃO"
        conectar.setOnClickListener { testarServidor() }
        layout.addView(conectar)

        falar = Button(this)
        falar.text = "OUVIR COMANDO"
        falar.isEnabled = false
        falar.setOnClickListener { ouvirComando() }
        layout.addView(falar)

        resultado = TextView(this)
        resultado.text = "Aguardando conexão..."
        layout.addView(resultado)

        setContentView(layout)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val idioma = voz?.setLanguage(Locale("pt", "BR"))

            runOnUiThread {
                resultado.text = if (idioma != null &&
                    idioma >= TextToSpeech.LANG_AVAILABLE) {
                    "Voz em português preparada."
                } else {
                    "Idioma português indisponível no TTS."
                }
            }
        }
    }

    private fun verificarMicrofone(): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                PERMISSAO_MICROFONE
            )
            return false
        }
        return true
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == PERMISSAO_MICROFONE) {
            val autorizado = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED

            falar.isEnabled = autorizado

            resultado.text = if (autorizado) {
                "Microfone autorizado. Pode falar!"
            } else {
                "Permissão do microfone negada."
            }
        }
    }

    private fun ouvirComando() {
        if (!verificarMicrofone()) return

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Pode falar")

        try {
            startActivityForResult(intent, 100)
        } catch (erro: Exception) {
            resultado.text = "Reconhecimento de voz indisponível."
        }
    }

    @Deprecated("Compatibilidade com reconhecimento de voz")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            val textos = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val comando = textos?.firstOrNull()

            if (!comando.isNullOrBlank()) {
                resultado.text = "Você disse: $comando"
                enviarComando(comando)
            }
        }
    }

    private fun enviarComando(comando: String) {
        val base = endereco.text.toString().trim().trimEnd('/')
        val chave = token.text.toString().trim()

        resultado.text = "Enviando comando..."

        Thread {
            var conexao: HttpURLConnection? = null

            try {
                conexao = URL("$base/private/command")
                    .openConnection() as HttpURLConnection

                conexao.requestMethod = "POST"
                conexao.connectTimeout = 10000
                conexao.readTimeout = 10000
                conexao.doOutput = true

                conexao.setRequestProperty(
                    "Content-Type", "application/json"
                )
                conexao.setRequestProperty(
                    "Authorization", "Bearer $chave"
                )

                val corpo = JSONObject()
                    .put("texto", comando)
                    .toString()

                conexao.outputStream.use {
                    it.write(corpo.toByteArray(Charsets.UTF_8))
                }

                val codigo = conexao.responseCode

                val fluxo = if (codigo in 200..299) {
                    conexao.inputStream
                } else {
                    conexao.errorStream
                }

                val resposta = fluxo.bufferedReader().use {
                    it.readText()
                }

                if (codigo !in 200..299) {
                    throw Exception("Servidor respondeu HTTP $codigo")
                }

                val mensagem = JSONObject(resposta)
                    .getString("resposta")

                runOnUiThread {
                    resultado.text = mensagem
                    voz?.speak(
                        mensagem,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "resposta"
                    )
                }

            } catch (erro: Exception) {
                runOnUiThread {
                    resultado.text = "Falha: ${erro.message}"
                }
            } finally {
                conexao?.disconnect()
            }
        }.start()
    }

    private fun testarServidor() {
        val base = endereco.text.toString().trim().trimEnd('/')
        val chave = token.text.toString().trim()

        resultado.text = "Conectando..."

        Thread {
            var conexao: HttpURLConnection? = null

            try {
                conexao = URL("$base/private/status")
                    .openConnection() as HttpURLConnection

                conexao.requestMethod = "GET"
                conexao.connectTimeout = 8000
                conexao.readTimeout = 8000

                conexao.setRequestProperty(
                    "Authorization", "Bearer $chave"
                )

                val codigo = conexao.responseCode

                runOnUiThread {
                    resultado.text = if (codigo == 200) {
                        "NÚCLEO CONECTADO E AUTENTICADO"
                    } else {
                        "Resposta do servidor: HTTP $codigo"
                    }

                    falar.isEnabled = codigo == 200
                }

            } catch (erro: Exception) {
                runOnUiThread {
                    resultado.text = "Falha: ${erro.message}"
                    falar.isEnabled = false
                }
            } finally {
                conexao?.disconnect()
            }
        }.start()
    }

    override fun onDestroy() {
        voz?.stop()
        voz?.shutdown()
        super.onDestroy()
    }
}
