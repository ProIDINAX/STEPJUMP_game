package com.example.myappy2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class HighScoreAdapter : RecyclerView.Adapter<HighScoreAdapter.ViewHolder>() {
    
    private var highScores: List<HighScore> = emptyList()
    
    fun updateScores(scores: List<HighScore>) {
        highScores = scores
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_high_score, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val score = highScores[position]
        holder.bind(score, position + 1)
    }
    
    override fun getItemCount(): Int = highScores.size
    
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val positionText: TextView = itemView.findViewById(R.id.positionText)
        private val playerNameText: TextView = itemView.findViewById(R.id.playerNameText)
        private val scoreText: TextView = itemView.findViewById(R.id.scoreText)
        
        fun bind(highScore: HighScore, position: Int) {
            positionText.text = position.toString()
            playerNameText.text = highScore.playerName.take(9)
            scoreText.text = highScore.score.toString()
        }
    }
} 