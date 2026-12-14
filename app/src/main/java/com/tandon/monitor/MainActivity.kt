package com.tandon.monitor

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var tvWaterLevel: TextView
    private lateinit var progressWater: ProgressBar
    private lateinit var tvPumpStatus: TextView
    private lateinit var switchAutoMode: SwitchMaterial
    private lateinit var btnManualPump: MaterialButton
    private lateinit var tvConnectionInfo: TextView

    private var isPumpOn = false
    private var isAutoMode = false
    private var isUpdatingSwitchFromFirebase = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvWaterLevel = findViewById(R.id.tvWaterLevel)
        progressWater = findViewById(R.id.progressWater)
        tvPumpStatus = findViewById(R.id.tvPumpStatus)
        switchAutoMode = findViewById(R.id.switchAutoMode)
        btnManualPump = findViewById(R.id.btnManualPump)
        tvConnectionInfo = findViewById(R.id.tvConnectionInfo)

        val db = FirebaseDatabase.getInstance()
        val connectedRef = db.getReference(".info/connected")
        val tandonRef = db.getReference("tandon")

        // 0. Pantau status koneksi aktif ke Firebase Realtime Database
        connectedRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val isConnected = snapshot.getValue(Boolean::class.java) ?: false
                if (isConnected) {
                    tvConnectionInfo.text = "Status: Terhubung ke Firebase"
                    tvConnectionInfo.setTextColor(Color.parseColor("#1B5E20"))
                } else {
                    tvConnectionInfo.text = "Status: Terputus (Menghubungkan ulang...)"
                    tvConnectionInfo.setTextColor(Color.parseColor("#B3261E"))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                tvConnectionInfo.text = "Status: Gagal (${error.message})"
                tvConnectionInfo.setTextColor(Color.parseColor("#B3261E"))
            }
        })

        // 1. Baca semua perubahan data dari node "tandon" secara real-time
        tandonRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val level = snapshot.child("level").getValue(Int::class.java) ?: 0
                val clampedLevel = level.coerceIn(0, 100)
                tvWaterLevel.text = "$clampedLevel%"
                progressWater.progress = clampedLevel

                isAutoMode = snapshot.child("autoMode").getValue(Boolean::class.java) ?: false
                isPumpOn = snapshot.child("pumpActive").getValue(Boolean::class.java)
                    ?: snapshot.child("manualPump").getValue(Boolean::class.java)
                    ?: false

                isUpdatingSwitchFromFirebase = true
                switchAutoMode.isChecked = isAutoMode
                isUpdatingSwitchFromFirebase = false

                updatePumpUi()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Database error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })

        // 2. Kontrol switch Mode Otomatis
        switchAutoMode.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitchFromFirebase) return@setOnCheckedChangeListener

            isAutoMode = isChecked
            tandonRef.child("autoMode").setValue(isChecked)

            if (isChecked) {
                tandonRef.child("manualPump").setValue(false)
            }
            updatePumpUi()
        }

        // 3. Tombol Toggle Manual (Nyalakan <-> Matikan)
        btnManualPump.setOnClickListener {
            if (isAutoMode) {
                Toast.makeText(this, "Matikan Mode Otomatis dulu untuk kontrol manual", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val nextState = !isPumpOn
            isPumpOn = nextState
            updatePumpUi()

            val updates = mapOf(
                "manualPump" to nextState,
                "pumpActive" to nextState
            )
            tandonRef.updateChildren(updates).addOnFailureListener { e ->
                Toast.makeText(this, "Gagal mengirim perintah: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        updatePumpUi()
    }

    private fun updatePumpUi() {
        if (isPumpOn) {
            tvPumpStatus.text = "Status Pompa: MENYALA"
            tvPumpStatus.setTextColor(Color.parseColor("#1B5E20"))
            btnManualPump.text = "MATIKAN POMPA (MANUAL)"
            btnManualPump.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#B3261E"))
        } else {
            tvPumpStatus.text = "Status Pompa: MATI"
            tvPumpStatus.setTextColor(Color.parseColor("#49454F"))
            btnManualPump.text = "NYALAKAN POMPA (MANUAL)"
            btnManualPump.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#6750A4"))
        }

        btnManualPump.isEnabled = !isAutoMode
        btnManualPump.alpha = if (isAutoMode) 0.5f else 1.0f
    }
}
