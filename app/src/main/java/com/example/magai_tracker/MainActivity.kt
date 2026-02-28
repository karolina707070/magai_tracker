package com.example.magai_tracker

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    lateinit var db: DatabaseHelper
    lateinit var tabLayout: TabLayout
    lateinit var recycler: RecyclerView
    lateinit var adapter: GoalAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = DatabaseHelper(this)
        tabLayout = findViewById(R.id.TabLayout)
        recycler = findViewById(R.id.list)

        recycler.layoutManager = LinearLayoutManager(this)

        loadData(0)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                loadData(tab?.position ?: 0)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            showDialog(null)
        }
    }

    fun loadData(tabPosition: Int) {
        val allGoals = db.getAllGoals()
        val goals = if (tabPosition == 0) {

            allGoals.filter { !it.isCompleted }.sortedBy {
                try {
                    val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    format.parse(it.deadline)
                } catch (e: Exception) {
                    Date(0)
                }
            }
        } else {
            allGoals.filter { it.isCompleted }
        }

        adapter = GoalAdapter(goals,
            { goal -> showDialog(goal) },
            { goal ->
                AlertDialog.Builder(this)
                    .setTitle("Удаление")
                    .setMessage("Удалить цель?")
                    .setPositiveButton("Да") { _, _ ->
                        db.deleteGoal(goal.id)
                        loadData(tabLayout.selectedTabPosition)
                    }
                    .setNegativeButton("Нет", null)
                    .show()
                true
            },
            { goal ->
                val newProgress = goal.progress + 20
                if (newProgress >= 100) {
                    val updated = goal.copy(progress = 100, isCompleted = true)
                    db.updateGoal(updated)
                } else {
                    val updated = goal.copy(progress = newProgress)
                    db.updateGoal(updated)
                }
                loadData(tabLayout.selectedTabPosition)
            }
        )
        recycler.adapter = adapter
    }

    fun showDialog(goal: Goal?) {
        val dialogView = layoutInflater.inflate(R.layout.create_goal, null)
        val name = dialogView.findViewById<EditText>(R.id.etName)
        val desc = dialogView.findViewById<EditText>(R.id.etDescription)
        val date = dialogView.findViewById<EditText>(R.id.etDeadline)
        val total = dialogView.findViewById<EditText>(R.id.etTotal)

        if (goal != null) {
            name.setText(goal.title)
            desc.setText(goal.description)
            date.setText(goal.deadline)
            total.setText(goal.total)
        }

        date.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                date.setText("$d.${m+1}.$y")
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        AlertDialog.Builder(this)
            .setTitle(if (goal == null) "Новая цель" else "Редактировать")
            .setView(dialogView)
            .setPositiveButton("Сохранить") { _, _ ->
                if (goal == null) {
                    val newGoal = Goal(
                        title = name.text.toString(),
                        description = desc.text.toString(),
                        deadline = date.text.toString(),
                        total = total.text.toString(),
                        progress = 0,
                        isCompleted = false
                    )
                    db.addGoal(newGoal)
                } else {
                    val updated = goal.copy(
                        title = name.text.toString(),
                        description = desc.text.toString(),
                        deadline = date.text.toString(),
                        total = total.text.toString()
                    )
                    db.updateGoal(updated)
                }
                loadData(tabLayout.selectedTabPosition)
                Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}

class GoalAdapter(
    var items: List<Goal>,
    val onClick: (Goal) -> Unit,
    val onLongClick: (Goal) -> Boolean,
    val onComplete: (Goal) -> Unit
) : RecyclerView.Adapter<GoalAdapter.Holder>() {

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val title = v.findViewById<TextView>(R.id.textView2)
        val deadline = v.findViewById<TextView>(R.id.textView5)
        val remaining = v.findViewById<TextView>(R.id.textView6)
        val totalGoal = v.findViewById<TextView>(R.id.textView7)
        val progress = v.findViewById<ProgressBar>(R.id.progressBar2)
        val progressText = v.findViewById<TextView>(R.id.textView3)
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int): Holder {
        return Holder(LayoutInflater.from(p.context).inflate(R.layout.goal_active, p, false))
    }

    override fun onBindViewHolder(h: Holder, i: Int) {
        val goal = items[i]

        h.title.text = goal.title
        h.deadline.text = "Дедлайн: ${goal.deadline}"
        h.totalGoal.text = "Цель: ${goal.total}"

        val days = try {
            val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val deadlineDate = format.parse(goal.deadline)
            val diff = deadlineDate.time - System.currentTimeMillis()
            (diff / (1000 * 60 * 60 * 24)).toInt()
        } catch (e: Exception) {
            0
        }

        h.remaining.text = if (days > 0) "Осталось: $days дней" else "Просрочено"

        if (days < 0 && !goal.isCompleted) {
            h.itemView.setBackgroundColor(h.itemView.context.getColor(android.R.color.holo_red_light))
        } else {
            h.itemView.setBackgroundColor(h.itemView.context.getColor(android.R.color.white))
        }

        h.progress.progress = goal.progress
        h.progressText.text = "${goal.progress}%"

        h.itemView.setOnClickListener { onClick(goal) }
        h.itemView.setOnLongClickListener { onLongClick(goal) }
    }

    override fun getItemCount() = items.size

    fun updateList(newList: List<Goal>) {
        items = newList
        notifyDataSetChanged()
    }
}

data class Goal(
    val id: Int = 0,
    val title: String = "",
    val description: String = "",
    val deadline: String = "",
    val total: String = "",
    val progress: Int = 0,
    val isCompleted: Boolean = false
)