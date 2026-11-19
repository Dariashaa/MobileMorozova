package com.example.mobilemorozova.presentation.booking

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.mobilemorozova.presentation.main.MainActivity

class BookingSuccessActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(28,28,28,28); setBackgroundColor(-1) }
        root.addView(TextView(this).apply { text="✓"; textSize=64f; setTextColor(0xFF5D3B91.toInt()); gravity=Gravity.CENTER })
        root.addView(TextView(this).apply { text="Удачной поездки!"; textSize=25f; setTextColor(0xFF263044.toInt()); gravity=Gravity.CENTER; setPadding(0,16,0,12) })
        root.addView(TextView(this).apply { text="Ваше бронирование успешно создано."; textSize=16f; gravity=Gravity.CENTER; setTextColor(0xFF555555.toInt()) })
        val mine=Button(this).apply { text="Перейти к своим бронированиям" }
        mine.setOnClickListener { startActivity(Intent(this,MyBookingsActivity::class.java)); finish() }
        root.addView(mine,LinearLayout.LayoutParams(-1,54).apply { topMargin=28 })
        val home=Button(this).apply { text="Домой" }
        home.setOnClickListener { startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)); finish() }
        root.addView(home,LinearLayout.LayoutParams(-1,54).apply { topMargin=12 })
        setContentView(root)
    }
}
