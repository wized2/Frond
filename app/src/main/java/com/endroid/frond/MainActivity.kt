package com.endroid.frond

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                setText(R.string.empty_widgets)
                setTextColor(getColor(R.color.text))
                textSize = 18f
                gravity = Gravity.CENTER
            },
        )
    }
}
