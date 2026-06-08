package com.example.my_app

import android.animation.ObjectAnimator
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.*
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import android.app.Dialog
import com.google.firebase.firestore.ListenerRegistration

data class Meal(
    val name: String? = null,
    val input: String? = null,
    val calories: Long = 0,
    val protein: Long = 0,
    val advice: String? = null
)

class Fuel : BaseActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var mealAdapter: MealAdapter
    private val mealList = mutableListOf<Meal>()
    private var isAdviceExpanded = false
    private var addMealDialog: Dialog? = null
    private var mealListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fuel)
        setupBottomNav()
        setupUpperNav()

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val userId = sharedPref.getString("USER_ID", "test_user_1") ?: "test_user_1"

        // --- UI COMPONENTS ---
        val tvProteinValue = findViewById<TextView>(R.id.proteinValue)
        val tvProteinGoal = findViewById<TextView>(R.id.proteinGoal)
        val tvCalorieValue = findViewById<TextView>(R.id.calorieValue)
        val tvCalorieGoal = findViewById<TextView>(R.id.calorieGoal)
        val tvAiAdvice = findViewById<TextView>(R.id.AiAdvice)
        val btnExpand = findViewById<ImageView>(R.id.expand_advice)
        val proteinMeter = findViewById<ProgressBar>(R.id.proteinMeter)
        val calorieMeter = findViewById<ProgressBar>(R.id.calorieMeter)
        val btnReset = findViewById<TextView>(R.id.btn_reset_progress)
        val rvRecentMeals = findViewById<RecyclerView>(R.id.rvRecentMeals)

        mealAdapter = MealAdapter(mealList)
        rvRecentMeals.layoutManager = LinearLayoutManager(this)
        rvRecentMeals.adapter = mealAdapter

        // --- 1. AI ADVICE EXPANDER (FIXED & BACK) ---
        btnExpand.setOnClickListener {
            if (!isAdviceExpanded) {
                tvAiAdvice.maxLines = 100
                btnExpand.animate().rotation(90f).setDuration(300).start()
                isAdviceExpanded = true
            } else {
                tvAiAdvice.maxLines = 3
                btnExpand.animate().rotation(270f).setDuration(300).start()
                isAdviceExpanded = false
            }
        }

        // --- 2. LIVE STATS & GOALS LISTENER ---
        db.collection("users").document(userId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null && snapshot.exists()) {
                    val currentCal = snapshot.getLong("total_calories")?.toInt() ?: 0
                    val currentProt = snapshot.getLong("total_protein")?.toInt() ?: 0
                    val goalProt = snapshot.getLong("daily_goal_protein")?.toInt() ?: 150
                    val goalCal = snapshot.getLong("daily_goal_calories")?.toInt() ?: 2500

                    tvProteinValue.text = "${currentProt}g"
                    tvCalorieValue.text = "$currentCal"
                    tvProteinGoal.text = "Goal: ${goalProt}g"
                    tvCalorieGoal.text = "Goal: ${goalCal}kcal"

                    animateMeter(proteinMeter, currentProt, goalProt)
                    animateMeter(calorieMeter, currentCal, goalCal)
                }
            }

        // --- 3. RECENT MEALS & ADVICE LISTENER ---
        db.collection("users").document(userId).collection("meals")
            .orderBy("processed_at", Query.Direction.DESCENDING)
            .limit(10)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    mealList.clear()
                    var latestAdviceSet = false
                    for (doc in snapshot) {
                        val meal = doc.toObject(Meal::class.java)
                        mealList.add(meal)

                        if (!latestAdviceSet) {
                            val advice = doc.getString("advice")
                            if (!advice.isNullOrEmpty()) {
                                tvAiAdvice.text = advice
                                latestAdviceSet = true
                            }
                        }
                    }
                    if (!latestAdviceSet) tvAiAdvice.text = "Track your nutrition to get AI tips!"
                    mealAdapter.notifyDataSetChanged()
                }
            }

        // --- 4. ADD MEAL DIALOG (LOADER + AUTO DISMISS) ---
        findViewById<View>(R.id.btn_add_meal).setOnClickListener {
            addMealDialog = Dialog(this)
            addMealDialog?.setContentView(R.layout.dialog_add_meal)
            addMealDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)

            val etMeal = addMealDialog?.findViewById<EditText>(R.id.etMeal)
            val btnSave = addMealDialog?.findViewById<TextView>(R.id.save)
            val loader = addMealDialog?.findViewById<ProgressBar>(R.id.saveLoader)

            btnSave?.setOnClickListener {
                val input = etMeal?.text.toString().trim()
                if (input.isNotEmpty()) {
                    btnSave.visibility = View.GONE
                    loader?.visibility = View.VISIBLE
                    addMealDialog?.setCancelable(false)

                    val mealData = hashMapOf(
                        "input" to input,
                        "status" to "pending",
                        "processed_at" to com.google.firebase.Timestamp.now()
                    )

                    db.collection("users").document(userId).collection("meals")
                        .add(mealData)
                        .addOnSuccessListener { docRef ->
                            // Specific check for AI completion
                            mealListener = docRef.addSnapshotListener { snapshot, _ ->
                                if (snapshot != null && snapshot.exists()) {
                                    if (snapshot.getString("status") == "completed") {
                                        addMealDialog?.dismiss()
                                        mealListener?.remove()
                                        Toast.makeText(this, "Success!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        .addOnFailureListener {
                            btnSave.visibility = View.VISIBLE
                            loader?.visibility = View.GONE
                            addMealDialog?.setCancelable(true)
                            Toast.makeText(this, "Error!", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            addMealDialog?.show()
        }

        // --- 5. RESET BUTTON ---
        btnReset.setOnClickListener {
            db.collection("users").document(userId)
                .update(mapOf("total_calories" to 0, "total_protein" to 0))
                .addOnSuccessListener {
                    db.collection("users").document(userId).collection("meals").get()
                        .addOnSuccessListener { snap ->
                            val batch = db.batch()
                            for (doc in snap) batch.delete(doc.reference)
                            batch.commit().addOnSuccessListener {
                                mealList.clear()
                                mealAdapter.notifyDataSetChanged()
                                tvAiAdvice.text = "Stats reset."
                            }
                        }
                }
        }
    }

    private fun animateMeter(pb: ProgressBar, curr: Int, goal: Int) {
        pb.max = if (goal > 0) goal else 100
        ObjectAnimator.ofInt(pb, "progress", curr).apply {
            duration = 1000
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    inner class MealAdapter(private val meals: List<Meal>) : RecyclerView.Adapter<MealAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvMealName)
            val stats: TextView = v.findViewById(R.id.tvMealStats)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_meal, parent, false))
        override fun onBindViewHolder(holder: VH, pos: Int) {
            val m = meals[pos]
            holder.name.text = m.name ?: m.input ?: "Meal"
            holder.stats.text = "${m.protein}g Protein | ${m.calories} Cal"
        }
        override fun getItemCount() = meals.size
    }
}