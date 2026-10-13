package com.example.mayoramobilelanjut.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.UtsFeatureItem

class UtsRubricAdapter(
    private val context: Context
) : RecyclerView.Adapter<UtsRubricAdapter.RubricViewHolder>() {

    private var items: List<UtsFeatureItem> = emptyList()

    fun setItems(list: List<UtsFeatureItem>) {
        this.items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RubricViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_rubric, parent, false)
        return RubricViewHolder(view)
    }

    override fun onBindViewHolder(holder: RubricViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class RubricViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvRubricNum: TextView = itemView.findViewById(R.id.tvRubricNum)
        private val tvRubricName: TextView = itemView.findViewById(R.id.tvRubricName)
        private val tvRubricCategory: TextView = itemView.findViewById(R.id.tvRubricCategory)
        private val tvRubricBobot: TextView = itemView.findViewById(R.id.tvRubricBobot)
        private val tvRubricStatus: TextView = itemView.findViewById(R.id.tvRubricStatus)
        private val tvRubricExplanation: TextView = itemView.findViewById(R.id.tvRubricExplanation)

        fun bind(item: UtsFeatureItem) {
            tvRubricNum.text = item.number.toString()
            tvRubricName.text = item.name
            tvRubricCategory.text = item.category
            tvRubricBobot.text = "Bobot ${item.bobot}"
            tvRubricStatus.text = if (item.isPresent) "✓ Ada" else "Belum"
            tvRubricExplanation.text = item.explanation
        }
    }
}
