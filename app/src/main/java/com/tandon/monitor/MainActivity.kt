package com.tandon.monitor

import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class MainActivity : AppCompatActivity() {

    private lateinit var dbRef: DatabaseReference
    private var isPompaOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvPersentase = findViewById<TextView>(R.id.tvPersentase)
        val pbLevelAir = findViewById<ProgressBar>(R.id.pbLevelAir)
        val tvStatusPompa = findViewById<TextView>(R.id.tvStatusPompa)
        val switchOtomatis = findViewById<Switch>(R.id.switchOtomatis)
        val btnPompa = findViewById<Button>(R.id.btnPompa)

        dbRef = FirebaseDatabase.getInstance().getReference("tandon")

        // Pantau perubahan data realtime dari ESP32-S3
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val persen = snapshot.child("persentase").getValue(Int::class.java) ?: 0
                val autoMode = snapshot.child("mode_otomatis").getValue(Boolean::class.java) ?: true
                isPompaOn = snapshot.child("pompa_status").getValue(Boolean::class.java) ?: false

                tvPersentase.text = "$persen%"
                pbLevelAir.progress = persen
                switchOtomatis.isChecked = autoMode

                tvStatusPompa.text = if (isPompaOn) "Status Pompa: MENYALA" else "Status Pompa: MATI"
                btnPompa.isEnabled = !autoMode
                btnPompa.text = if (isPompaOn) "MATIKAN POMPA" else "NYALAKAN POMPA"
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // Ubah mode Otomatis / Manual
        switchOtomatis.setOnCheckedChangeListener { _, isChecked ->
            dbRef.child("mode_otomatis").setValue(isChecked)
        }

        // Kontrol manual pompa saat Mode Otomatis dimatikan
        btnPompa.setOnClickListener {
            dbRef.child("pompa_status").setValue(!isPompaOn)
        }
    }
}
