package com.example.myfirstapp

import android.content.Context
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat

class TodoAdapter(context: Context, private val items: MutableList<TodoItem>) :
    ArrayAdapter<TodoItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)

        val textView = view.findViewById<TextView>(android.R.id.text1)
        val todoItem = getItem(position)

        if (todoItem != null) {
            textView.text = todoItem.text
            textView.setPadding(20, 15, 20, 15)
            textView.textSize = 18f

            // ВАЖНО: Всегда сбрасываем все флаги перед установкой новых
            textView.paintFlags = 0

            if (todoItem.isCompleted) {
                // Выполненный товар - перечеркнутый, серый, курсив
                textView.paintFlags = textView.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                textView.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                textView.setTypeface(null, Typeface.ITALIC)
                textView.alpha = 0.7f
            } else {
                // Невыполненный товар - черный, жирный
                textView.setTextColor(ContextCompat.getColor(context, android.R.color.black))
                textView.setTypeface(null, Typeface.BOLD)
                textView.alpha = 1f
            }
        }

        // Добавляем закругленный фон для каждого элемента
        view.setBackgroundResource(R.drawable.rounded_bg_white)

        return view
    }
}

// Класс для хранения данных о задаче
data class TodoItem(
    var text: String,
    var isCompleted: Boolean = false
)