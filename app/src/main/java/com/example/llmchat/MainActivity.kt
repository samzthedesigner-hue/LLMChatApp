package com.example.llmchat

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class ChatRequest(val messages: List<String>)
data class ChatResponse(val response: String)

interface ChatApi {
    @POST("chat")
    fun chat(@Body request: ChatRequest): Call<ChatResponse>
}

class MainActivity : AppCompatActivity() {
    private val messages = mutableListOf<String>()
    private lateinit var adapter: ChatAdapter
    private lateinit var api: ChatApi

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
        adapter = ChatAdapter(messages)
        recyclerView.adapter = adapter
        layout.addView(
            recyclerView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val input = EditText(this).apply { hint = "Type here..." }
        layout.addView(input, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

        val button = Button(this).apply { text = "Send" }
        layout.addView(button)
        setContentView(layout)

        val retrofit = Retrofit.Builder()
            .baseUrl("https://halves-movie-debtless.ngrok-free.dev/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        api = retrofit.create(ChatApi::class.java)

        button.setOnClickListener {
            val userMsg = input.text.toString().trim()
            if (userMsg.isNotEmpty()) {
                messages.add("You: $userMsg")
                input.text.clear()
                adapter.notifyItemInserted(messages.lastIndex)
                recyclerView.scrollToPosition(messages.lastIndex)

                api.chat(ChatRequest(messages.takeLast(6))).enqueue(object : Callback<ChatResponse> {
                    override fun onResponse(call: Call<ChatResponse>, response: Response<ChatResponse>) {
                        val botMsg = if (response.isSuccessful) response.body()?.response ?: "Empty server response" else "Server error: ${response.code()}"
                        messages.add("Bot: $botMsg")
                        adapter.notifyItemInserted(messages.lastIndex)
                        recyclerView.scrollToPosition(messages.lastIndex)
                    }

                    override fun onFailure(call: Call<ChatResponse>, t: Throwable) {
                        messages.add("Bot: Connection failed: ${t.localizedMessage ?: "Unknown error"}")
                        adapter.notifyItemInserted(messages.lastIndex)
                        recyclerView.scrollToPosition(messages.lastIndex)
                    }
                })
            }
        }
    }
}

class ChatAdapter(private val msgs: List<String>) : RecyclerView.Adapter<ChatAdapter.VH>() {
    class VH(val tv: android.widget.TextView) : RecyclerView.ViewHolder(tv)
    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int) =
        VH(android.widget.TextView(parent.context).apply { setPadding(16, 16, 16, 16) })
    override fun getItemCount() = msgs.size
    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.tv.text = msgs[position]
    }
}
