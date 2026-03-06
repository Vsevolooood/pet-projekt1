package com.example.myfirstapp

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: TodoAdapter
    private lateinit var dbHelper: DBHell
    private val todoItems = mutableListOf<TodoItem>()

    // Для хранения позиций и соответствующих rowid
    private val itemRowIds = mutableMapOf<Int, Long>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Log.d("MainActivity", "onCreate started")

        try {
            // Инициализируем БД
            dbHelper = DBHell(this)
            Log.d("MainActivity", "DBHelper initialized")

            // Загружаем сохраненные элементы
            loadItemsFromDB()

            val listV = findViewById<ListView>(R.id.listV)
            val users: EditText = findViewById(R.id.userToch)
            val button: Button = findViewById(R.id.add)
            val toggleButton = findViewById<Button>(R.id.toggleListButton)
            val mainLayout = findViewById<View>(R.id.main)

            Log.d("MainActivity", "Views initialized")

            // Инициализируем кастомный адаптер
            adapter = TodoAdapter(this, todoItems)
            listV.adapter = adapter
            Log.d("MainActivity", "Adapter initialized, items count: ${todoItems.size}")

            // Добавляем кнопку очистки списка (долгое нажатие на заголовок)
            findViewById<View>(R.id.textView).setOnLongClickListener {
                showClearAllDialog(mainLayout)
                true
            }

            // Одиночное нажатие - перечеркивание текста и обновление в БД
            listV.setOnItemClickListener { parent, view, position, id ->
                try {
                    val todoItem = todoItems[position]
                    todoItem.isCompleted = !todoItem.isCompleted

                    // Получаем rowid для этой позиции и обновляем в БД
                    val rowId = itemRowIds[position]
                    if (rowId != null) {
                        dbHelper.updateFoodItem(todoItem, rowId)
                    } else {
                        Log.e("MainActivity", "rowId is null for position $position")
                    }

                    adapter.notifyDataSetChanged()

                    val status = if (todoItem.isCompleted) "куплено" else "не куплено"
                    showSnackbar("Товар отмечен как $status", mainLayout)
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error in item click listener", e)
                    showSnackbar("Ошибка при обновлении", mainLayout)
                }
            }

            // Долгое нажатие - удаление элемента
            listV.setOnItemLongClickListener { parent, view, position, id ->
                try {
                    val todoItem = todoItems[position]
                    val deletedText = todoItem.text
                    val rowId = itemRowIds[position]

                    // Удаляем элемент из списка
                    todoItems.removeAt(position)
                    itemRowIds.remove(position)

                    // Обновляем индексы в map
                    updateItemRowIdsMap()

                    adapter.notifyDataSetChanged()

                    // Snackbar с возможностью отмены
                    Snackbar.make(mainLayout, "Товар удален: $deletedText", Snackbar.LENGTH_LONG)
                        .setAction("Отмена") {
                            try {
                                // Восстанавливаем элемент
                                todoItems.add(position, TodoItem(deletedText, false))

                                // Восстанавливаем в БД
                                dbHelper.addFoodItem(TodoItem(deletedText, false))

                                // Перезагружаем все заново для правильных rowid
                                reloadAllItems()
                                showSnackbar("Товар восстановлен", mainLayout)
                            } catch (e: Exception) {
                                Log.e("MainActivity", "Error restoring item", e)
                            }
                        }
                        .addCallback(object : Snackbar.Callback() {
                            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                                if (event != DISMISS_EVENT_ACTION && rowId != null) {
                                    try {
                                        // Пользователь не нажал "Отмена", удаляем из БД
                                        dbHelper.deleteFoodItem(rowId)
                                        Log.d("MainActivity", "Item deleted from DB: $rowId")
                                    } catch (e: Exception) {
                                        Log.e("MainActivity", "Error deleting from DB", e)
                                    }
                                }
                            }
                        })
                        .show()
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error in long click listener", e)
                    showSnackbar("Ошибка при удалении", mainLayout)
                }

                true
            }

            button.setOnClickListener {
                try {
                    val text = users.text.toString().trim()
                    if (text.isNotEmpty()) {
                        // Добавляем в список
                        val newItem = TodoItem(text, false)
                        todoItems.add(0, newItem)

                        // Добавляем в БД
                        dbHelper.addFoodItem(newItem)

                        // Перезагружаем все для правильных rowid
                        reloadAllItems()

                        users.text.clear()
                        showSnackbar("Товар добавлен!", mainLayout)

                        if (listV.visibility == View.GONE) {
                            listV.visibility = View.VISIBLE
                            toggleButton.text = "Скрыть список"
                        }
                    } else {
                        showSnackbar("Введите название товара", mainLayout)
                    }
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error adding item", e)
                    showSnackbar("Ошибка при добавлении", mainLayout)
                }
            }

            toggleButton.setOnClickListener {
                if (listV.visibility == View.VISIBLE) {
                    listV.visibility = View.GONE
                    toggleButton.text = "Показать список"
                } else {
                    listV.visibility = View.VISIBLE
                    toggleButton.text = "Скрыть список"
                }
            }

        } catch (e: Exception) {
            Log.e("MainActivity", "Fatal error in onCreate", e)
            Toast.makeText(this, "Ошибка при запуске: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadItemsFromDB() {
        try {
            todoItems.clear()
            itemRowIds.clear()

            val db = dbHelper.readableDatabase
            val cursor = db.rawQuery("SELECT rowid, * FROM food ORDER BY rowid DESC", null)

            Log.d("MainActivity", "Loaded cursor with ${cursor.count} items")

            var position = 0
            with(cursor) {
                while (moveToNext()) {
                    val rowId = getLong(getColumnIndexOrThrow("rowid"))
                    val item = TodoItem(
                        text = getString(getColumnIndexOrThrow(DBHell.COLUMN_NAME)),
                        isCompleted = getInt(getColumnIndexOrThrow(DBHell.COLUMN_COMPLETED)) == 1
                    )
                    todoItems.add(item)
                    itemRowIds[position] = rowId
                    position++
                }
            }
            cursor.close()
            db.close()

            Log.d("MainActivity", "Loaded ${todoItems.size} items from DB")
        } catch (e: Exception) {
            Log.e("MainActivity", "Error loading from DB", e)
        }
    }

    private fun reloadAllItems() {
        try {
            todoItems.clear()
            itemRowIds.clear()

            val db = dbHelper.readableDatabase
            val cursor = db.rawQuery(
                "SELECT rowid, * FROM food ORDER BY rowid DESC",
                null
            )

            var position = 0
            with(cursor) {
                while (moveToNext()) {
                    val rowId = getLong(getColumnIndexOrThrow("rowid"))
                    val item = TodoItem(
                        text = getString(getColumnIndexOrThrow(DBHell.COLUMN_NAME)),
                        isCompleted = getInt(getColumnIndexOrThrow(DBHell.COLUMN_COMPLETED)) == 1
                    )
                    todoItems.add(item)
                    itemRowIds[position] = rowId
                    position++
                }
            }
            cursor.close()
            db.close()

            adapter.notifyDataSetChanged()
            Log.d("MainActivity", "Reloaded ${todoItems.size} items")
        } catch (e: Exception) {
            Log.e("MainActivity", "Error reloading items", e)
        }
    }

    private fun updateItemRowIdsMap() {
        // Просто перезагружаем все при изменении
        reloadAllItems()
    }

    private fun showClearAllDialog(mainLayout: View) {
        AlertDialog.Builder(this)
            .setTitle("Очистить список")
            .setMessage("Вы уверены, что хотите удалить все товары?")
            .setPositiveButton("Да") { _, _ ->
                try {
                    val count = todoItems.size
                    todoItems.clear()
                    itemRowIds.clear()
                    dbHelper.deleteAllFoodItems()
                    adapter.notifyDataSetChanged()
                    showSnackbar("Список очищен ($count товаров удалено)", mainLayout)
                    Log.d("MainActivity", "Cleared all items")
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error clearing all items", e)
                }
            }
            .setNegativeButton("Нет", null)
            .show()
    }

    private fun showSnackbar(message: String, view: View) {
        try {
            Snackbar.make(view, message, Snackbar.LENGTH_SHORT)
                .setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE)
                .show()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error showing snackbar", e)
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        try {
            dbHelper.close()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error closing DB", e)
        }
        super.onDestroy()
    }
}